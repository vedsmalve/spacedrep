package com.spacedrep.app.service.update

import androidx.compose.runtime.Immutable
import java.io.File

object UpdateConfig {
    const val GITHUB_OWNER = "vedsmalve"
    const val GITHUB_REPO = "spacedrep"
    const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
    const val CANONICAL_APK_NAME = "SpacedRep-universal.apk"
    const val UPDATE_METADATA_ASSET_NAME = "SpacedRep-update.json"
    const val CHECKSUM_ASSET_NAME = "SpacedRep-universal.apk.sha256"
    const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours
    val EXPECTED_SIGNING_CERT_SHA256: String? = "342E4D73CD13DF8594E87B5F6F6196E9C9A8C0FD1040B8748B42BBD9280492C7"
}

@Immutable
data class UpdateMetadata(
    val applicationId: String,
    val versionName: String,
    val versionCode: Int,
    val releaseTag: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val sha256: String?,
    val minimumSupportedSdk: Int,
    val releaseNotes: String,
    val publishedAt: String,
    val releaseChannel: String,
    val apkSizeBytes: Long
)

@Immutable
data class UpdatePreferences(
    val autoCheckEnabled: Boolean = true,
    val autoDownloadEnabled: Boolean = false,
    val wifiOnlyDownload: Boolean = true,
    val lastCheckTimestamp: Long = 0L,
    val cachedReleaseJson: String? = null,
    val dismissedVersionCode: Int = 0
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(val metadata: UpdateMetadata) : UpdateCheckResult
    data object NoReleasePublished : UpdateCheckResult
    data class RateLimited(val message: String) : UpdateCheckResult
    data class NetworkError(val message: String) : UpdateCheckResult
    data class InvalidMetadata(val message: String) : UpdateCheckResult
}

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : DownloadState
    data object Verifying : DownloadState
    data class ReadyToInstall(
        val apkFile: File,
        val metadata: UpdateMetadata
    ) : DownloadState
    data class Failed(val message: String) : DownloadState
}
