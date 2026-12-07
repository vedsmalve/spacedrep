package com.spacedrep.app.service.update

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.StatFs
import com.spacedrep.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

object ApkDownloaderAndVerifier {

    private val isDownloading = AtomicBoolean(false)
    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    fun resetState() {
        if (!isDownloading.get()) {
            _downloadState.value = DownloadState.Idle
        }
    }

    suspend fun downloadAndVerify(
        context: Context,
        metadata: UpdateMetadata,
        wifiOnly: Boolean
    ): DownloadState = withContext(Dispatchers.IO) {
        if (!isDownloading.compareAndSet(false, true)) {
            return@withContext _downloadState.value
        }

        try {
            // 1. Network & Wi-Fi constraint check
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork
            val caps = network?.let { cm.getNetworkCapabilities(it) }
            if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                val fail = DownloadState.Failed("No active internet connection.")
                _downloadState.value = fail
                return@withContext fail
            }
            if (wifiOnly && !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                !caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            ) {
                val fail = DownloadState.Failed("Wi-Fi-only download is enabled in Settings.")
                _downloadState.value = fail
                return@withContext fail
            }

            // 2. App-private updates directory & storage check
            val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
            val requiredBytes = (metadata.apkSizeBytes.takeIf { it > 0L } ?: (25L * 1024L * 1024L)) + (20L * 1024L * 1024L)
            val stat = StatFs(updatesDir.absolutePath)
            if (stat.availableBytes < requiredBytes) {
                val fail = DownloadState.Failed("Insufficient internal storage space to download update.")
                _downloadState.value = fail
                return@withContext fail
            }

            val tempFile = File(updatesDir, "${UpdateConfig.CANONICAL_APK_NAME}.part")
            val finalFile = File(updatesDir, UpdateConfig.CANONICAL_APK_NAME)
            if (tempFile.exists()) tempFile.delete()

            _downloadState.value = DownloadState.Downloading(0, 0L, metadata.apkSizeBytes)

            // 3. Stream download over HTTPS
            val conn = (URL(metadata.apkDownloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "SpacedRep-Android/${BuildConfig.VERSION_NAME}")
            }

            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                conn.disconnect()
                val fail = DownloadState.Failed("Download failed (HTTP $responseCode).")
                _downloadState.value = fail
                return@withContext fail
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: metadata.apkSizeBytes
            var downloadedBytes = 0L

            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var lastProgress = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val pct = if (totalBytes > 0L) ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
                        if (pct != lastProgress) {
                            lastProgress = pct
                            _downloadState.value = DownloadState.Downloading(pct, downloadedBytes, totalBytes)
                        }
                    }
                    output.fd.sync()
                }
            }
            conn.disconnect()

            if (downloadedBytes == 0L) {
                tempFile.delete()
                val fail = DownloadState.Failed("Downloaded APK file was empty.")
                _downloadState.value = fail
                return@withContext fail
            }

            // 4. Integrity & Identity Verification
            _downloadState.value = DownloadState.Verifying

            val actualSha256 = computeSha256(tempFile)
            val expectedSha256 = metadata.sha256?.lowercase()
            if (expectedSha256 != null && actualSha256 != expectedSha256) {
                tempFile.delete()
                val fail = DownloadState.Failed(
                    "Security check failed: APK SHA-256 checksum does not match the published release."
                )
                _downloadState.value = fail
                return@withContext fail
            }

            // Verify APK archive package identity and versionCode
            val archiveError = verifyApkArchive(context, tempFile)
            if (archiveError != null) {
                tempFile.delete()
                val fail = DownloadState.Failed(archiveError)
                _downloadState.value = fail
                return@withContext fail
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            val ready = DownloadState.ReadyToInstall(finalFile, metadata)
            _downloadState.value = ready
            ready
        } catch (e: Exception) {
            val fail = DownloadState.Failed("Download interrupted: ${e.localizedMessage ?: "network error"}")
            _downloadState.value = fail
            fail
        } finally {
            isDownloading.set(false)
        }
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = fis.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Suppress("DEPRECATION")
    private fun verifyApkArchive(context: Context, apkFile: File): String? {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val pkgInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            ?: return "Downloaded file is not a valid Android APK package."

        if (pkgInfo.packageName != BuildConfig.APPLICATION_ID) {
            return "APK package ID (${pkgInfo.packageName}) does not match ${BuildConfig.APPLICATION_ID}."
        }

        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            pkgInfo.versionCode.toLong()
        }
        if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
            return "Downloaded APK version ($archiveVersionCode) is not newer than installed version (${BuildConfig.VERSION_CODE})."
        }

        // Optional production signing certificate SHA-256 verification once configured
        val expectedCertSha = UpdateConfig.EXPECTED_SIGNING_CERT_SHA256?.uppercase()?.replace(":", "")
        if (!expectedCertSha.isNullOrBlank()) {
            val certMatched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val sigs = pkgInfo.signingInfo?.apkContentsSigners ?: emptyArray()
                sigs.any { sig ->
                    val sha = MessageDigest.getInstance("SHA-256")
                        .digest(sig.toByteArray())
                        .joinToString("") { "%02X".format(it) }
                    sha == expectedCertSha
                }
            } else {
                val sigs = pkgInfo.signatures ?: emptyArray()
                sigs.any { sig ->
                    val sha = MessageDigest.getInstance("SHA-256")
                        .digest(sig.toByteArray())
                        .joinToString("") { "%02X".format(it) }
                    sha == expectedCertSha
                }
            }
            if (!certMatched) {
                return "Security check failed: APK signing certificate does not match the official SpacedRep release key."
            }
        }

        return null
    }
}
