package com.spacedrep.app.service.update

import org.json.JSONObject

object GitHubReleaseParser {

    /**
     * Parses the GitHub Releases API `/releases/latest` JSON payload and optionally merges
     * authoritative metadata from `SpacedRep-update.json` and `SpacedRep-universal.apk.sha256`.
     */
    fun parseRelease(
        releaseJson: String,
        updateMetadataJson: String? = null,
        sha256FileContent: String? = null,
        currentApplicationId: String,
        currentVersionCode: Int,
        deviceSdkInt: Int
    ): UpdateCheckResult {
        return try {
            val root = JSONObject(releaseJson)

            // Ignore drafts and prereleases
            if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
                return UpdateCheckResult.NoReleasePublished
            }

            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isEmpty()) {
                return UpdateCheckResult.InvalidMetadata("Release tag is missing.")
            }

            val assets = root.optJSONArray("assets")
                ?: return UpdateCheckResult.InvalidMetadata("Release contains no downloadable assets.")

            var apkDownloadUrl: String? = null
            var apkSizeBytes = 0L
            var apkName = UpdateConfig.CANONICAL_APK_NAME

            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name == UpdateConfig.CANONICAL_APK_NAME) {
                    apkDownloadUrl = asset.optString("browser_download_url", "").trim().ifEmpty { null }
                    apkSizeBytes = asset.optLong("size", 0L)
                    apkName = name
                    break
                }
            }

            if (apkDownloadUrl == null) {
                return UpdateCheckResult.InvalidMetadata(
                    "Release $tagName does not contain ${UpdateConfig.CANONICAL_APK_NAME}."
                )
            }

            if (!apkDownloadUrl.startsWith("https://")) {
                return UpdateCheckResult.InvalidMetadata("Unsafe download URL scheme.")
            }

            val publishedAt = root.optString("published_at", "").trim()
            val releaseBody = root.optString("body", "").trim()

            // Parse optional authoritative SpacedRep-update.json metadata
            val metaObj = updateMetadataJson?.let { runCatching { JSONObject(it) }.getOrNull() }
            if (updateMetadataJson != null && metaObj == null) {
                return UpdateCheckResult.InvalidMetadata("Malformed ${UpdateConfig.UPDATE_METADATA_ASSET_NAME}.")
            }

            val remoteAppId = metaObj?.optString("applicationId", "")?.trim()?.ifEmpty { null }
                ?: currentApplicationId
            if (remoteAppId != currentApplicationId) {
                return UpdateCheckResult.InvalidMetadata(
                    "Package mismatch: expected $currentApplicationId but found $remoteAppId."
                )
            }

            val minSdk = metaObj?.optInt("minimumSupportedSdk", 26) ?: 26
            if (deviceSdkInt < minSdk) {
                return UpdateCheckResult.InvalidMetadata(
                    "This update requires Android SDK $minSdk or higher."
                )
            }

            val remoteVersionCode = metaObj?.optInt("versionCode", 0)?.takeIf { it > 0 }
                ?: deriveVersionCodeFromTag(tagName)
                ?: return UpdateCheckResult.InvalidMetadata("Could not determine remote versionCode.")

            val remoteVersionName = metaObj?.optString("versionName", "")?.trim()?.ifEmpty { null }
                ?: tagName.removePrefix("v")

            val metadataSha = metaObj?.optString("sha256", "")?.trim()?.ifEmpty { null }
            val fileSha = sha256FileContent?.let(::extractSha256Hex)
            val resolvedSha256 = (metadataSha ?: fileSha)?.lowercase()

            if (remoteVersionCode <= currentVersionCode) {
                return UpdateCheckResult.UpToDate
            }

            val resolvedNotes = metaObj?.optString("releaseNotes", "")?.trim()?.ifEmpty { null }
                ?: releaseBody.ifEmpty { "Bug fixes and improvements." }

            val channel = metaObj?.optString("releaseChannel", "stable")?.trim()?.ifEmpty { "stable" } ?: "stable"
            if (!channel.equals("stable", ignoreCase = true)) {
                return UpdateCheckResult.NoReleasePublished
            }

            UpdateCheckResult.UpdateAvailable(
                UpdateMetadata(
                    applicationId = remoteAppId,
                    versionName = remoteVersionName,
                    versionCode = remoteVersionCode,
                    releaseTag = tagName,
                    apkAssetName = apkName,
                    apkDownloadUrl = apkDownloadUrl,
                    sha256 = resolvedSha256,
                    minimumSupportedSdk = minSdk,
                    releaseNotes = resolvedNotes,
                    publishedAt = publishedAt,
                    releaseChannel = channel,
                    apkSizeBytes = apkSizeBytes
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.InvalidMetadata("Invalid release metadata: ${e.message ?: "parse error"}")
        }
    }

    fun findAssetDownloadUrl(releaseJson: String, assetName: String): String? {
        return runCatching {
            val root = JSONObject(releaseJson)
            val assets = root.optJSONArray("assets") ?: return null
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                if (asset.optString("name", "") == assetName) {
                    val url = asset.optString("browser_download_url", "").trim()
                    if (url.startsWith("https://")) return url
                }
            }
            null
        }.getOrNull()
    }

    fun extractSha256Hex(raw: String): String? {
        val token = raw.trim().split(Regex("\\s+")).firstOrNull()?.lowercase() ?: return null
        return if (token.length == 64 && token.all { it in '0'..'9' || it in 'a'..'f' }) token else null
    }

    /**
     * Fallback versionCode derivation from semantic tag like "v1.2.0" -> 10200,
     * only used if `SpacedRep-update.json` is absent.
     */
    internal fun deriveVersionCodeFromTag(tag: String): Int? {
        val clean = tag.trim().removePrefix("v").substringBefore("-")
        val parts = clean.split(".").mapNotNull { it.toIntOrNull() }
        if (parts.isEmpty() || parts.size > 3) return null
        val major = parts.getOrElse(0) { 0 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        return major * 10000 + minor * 100 + patch
    }
}
