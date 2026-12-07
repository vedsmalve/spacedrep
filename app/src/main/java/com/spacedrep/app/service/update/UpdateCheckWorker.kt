package com.spacedrep.app.service.update

import android.content.Context
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.spacedrep.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = UpdatePreferencesRepository(applicationContext)
        val prefs = repo.getPreferences()
        if (!prefs.autoCheckEnabled) {
            return Result.success()
        }

        val checkResult = UpdateChecker.checkForUpdates(
            context = applicationContext,
            prefsRepo = repo,
            forceNetwork = false
        )

        if (checkResult is UpdateCheckResult.UpdateAvailable && prefs.autoDownloadEnabled) {
            ApkDownloaderAndVerifier.downloadAndVerify(
                context = applicationContext,
                metadata = checkResult.metadata,
                wifiOnly = prefs.wifiOnlyDownload
            )
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "SpacedRepPeriodicUpdateCheck"

        fun schedulePeriodicCheck(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

object UpdateChecker {

    suspend fun checkForUpdates(
        context: Context,
        prefsRepo: UpdatePreferencesRepository,
        forceNetwork: Boolean
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val prefs = prefsRepo.getPreferences()
        val now = System.currentTimeMillis()

        // Throttle automatic checks to once per 24 hours; return cached result if within window
        if (!forceNetwork && prefs.lastCheckTimestamp > 0L &&
            (now - prefs.lastCheckTimestamp) < UpdateConfig.AUTO_CHECK_INTERVAL_MS
        ) {
            val cached = prefs.cachedReleaseJson
            if (!cached.isNullOrBlank()) {
                return@withContext GitHubReleaseParser.parseRelease(
                    releaseJson = cached,
                    currentApplicationId = BuildConfig.APPLICATION_ID,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    deviceSdkInt = Build.VERSION.SDK_INT
                )
            }
            return@withContext UpdateCheckResult.UpToDate
        }

        try {
            val releaseConn = (URL(UpdateConfig.LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SpacedRep-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = releaseConn.responseCode
            if (code == 404) {
                releaseConn.disconnect()
                prefsRepo.recordCheckResult(now, null)
                return@withContext UpdateCheckResult.NoReleasePublished
            }
            if (code == 403 || code == 429) {
                val remaining = releaseConn.getHeaderField("X-RateLimit-Remaining")
                releaseConn.disconnect()
                val msg = if (remaining == "0") {
                    "GitHub API rate limit reached. Please try again later."
                } else {
                    "GitHub API temporarily unavailable (HTTP $code)."
                }
                return@withContext UpdateCheckResult.RateLimited(msg)
            }
            if (code !in 200..299) {
                releaseConn.disconnect()
                return@withContext UpdateCheckResult.NetworkError("GitHub returned HTTP $code.")
            }

            val releaseJson = releaseConn.inputStream.bufferedReader().use { it.readText() }
            releaseConn.disconnect()

            // Optionally fetch SpacedRep-update.json and .sha256 if published as assets
            val metaUrl = GitHubReleaseParser.findAssetDownloadUrl(releaseJson, UpdateConfig.UPDATE_METADATA_ASSET_NAME)
            val metaJson = metaUrl?.let { fetchTextSafe(it) }

            val shaUrl = GitHubReleaseParser.findAssetDownloadUrl(releaseJson, UpdateConfig.CHECKSUM_ASSET_NAME)
            val shaText = shaUrl?.let { fetchTextSafe(it) }

            prefsRepo.recordCheckResult(now, releaseJson)

            GitHubReleaseParser.parseRelease(
                releaseJson = releaseJson,
                updateMetadataJson = metaJson,
                sha256FileContent = shaText,
                currentApplicationId = BuildConfig.APPLICATION_ID,
                currentVersionCode = BuildConfig.VERSION_CODE,
                deviceSdkInt = Build.VERSION.SDK_INT
            )
        } catch (e: Exception) {
            UpdateCheckResult.NetworkError("Could not reach GitHub: ${e.localizedMessage ?: "network error"}")
        }
    }

    private fun fetchTextSafe(httpsUrl: String): String? {
        if (!httpsUrl.startsWith("https://")) return null
        return runCatching {
            val conn = (URL(httpsUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SpacedRep-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            val text = if (code in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
            conn.disconnect()
            text
        }.getOrNull()
    }
}
