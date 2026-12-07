package com.spacedrep.app.service.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GitHubReleaseParserTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val validReleaseJson = """
        {
          "tag_name": "v1.2.0",
          "draft": false,
          "prerelease": false,
          "published_at": "2026-12-07T10:00:00Z",
          "body": "- Faster swiping\n- In-app updater",
          "assets": [
            {
              "name": "SpacedRep-universal.apk",
              "size": 19500000,
              "browser_download_url": "https://github.com/vedsmalve/spacedrep/releases/download/v1.2.0/SpacedRep-universal.apk"
            },
            {
              "name": "SpacedRep-update.json",
              "size": 512,
              "browser_download_url": "https://github.com/vedsmalve/spacedrep/releases/download/v1.2.0/SpacedRep-update.json"
            }
          ]
        }
    """.trimIndent()

    private val validMetadataJson = """
        {
          "applicationId": "com.spacedrep.app",
          "versionName": "1.2.0",
          "versionCode": 3,
          "releaseTag": "v1.2.0",
          "apkAssetName": "SpacedRep-universal.apk",
          "apkDownloadUrl": "https://github.com/vedsmalve/spacedrep/releases/download/v1.2.0/SpacedRep-universal.apk",
          "sha256": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
          "minimumSupportedSdk": 26,
          "releaseNotes": "Performance improvements and in-app updater.",
          "publishedAt": "2026-12-07T10:00:00Z",
          "releaseChannel": "stable"
        }
    """.trimIndent()

    @Test
    fun testParseRelease_newerVersion_returnsUpdateAvailable() {
        val result = GitHubReleaseParser.parseRelease(
            releaseJson = validReleaseJson,
            updateMetadataJson = validMetadataJson,
            currentApplicationId = "com.spacedrep.app",
            currentVersionCode = 2,
            deviceSdkInt = 33
        )
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val meta = (result as UpdateCheckResult.UpdateAvailable).metadata
        assertEquals("1.2.0", meta.versionName)
        assertEquals(3, meta.versionCode)
        assertEquals(19500000L, meta.apkSizeBytes)
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", meta.sha256)
    }

    @Test
    fun testParseRelease_equalOrLowerVersionCode_returnsUpToDate() {
        val equalResult = GitHubReleaseParser.parseRelease(
            releaseJson = validReleaseJson,
            updateMetadataJson = validMetadataJson,
            currentApplicationId = "com.spacedrep.app",
            currentVersionCode = 3,
            deviceSdkInt = 33
        )
        assertTrue(equalResult is UpdateCheckResult.UpToDate)

        val higherLocalResult = GitHubReleaseParser.parseRelease(
            releaseJson = validReleaseJson,
            updateMetadataJson = validMetadataJson,
            currentApplicationId = "com.spacedrep.app",
            currentVersionCode = 4,
            deviceSdkInt = 33
        )
        assertTrue(higherLocalResult is UpdateCheckResult.UpToDate)
    }

    @Test
    fun testParseRelease_ignoresPrereleaseAndDraft() {
        val prereleaseJson = validReleaseJson.replace("\"prerelease\": false", "\"prerelease\": true")
        val res1 = GitHubReleaseParser.parseRelease(prereleaseJson, null, null, "com.spacedrep.app", 2, 33)
        assertTrue(res1 is UpdateCheckResult.NoReleasePublished)

        val draftJson = validReleaseJson.replace("\"draft\": false", "\"draft\": true")
        val res2 = GitHubReleaseParser.parseRelease(draftJson, null, null, "com.spacedrep.app", 2, 33)
        assertTrue(res2 is UpdateCheckResult.NoReleasePublished)
    }

    @Test
    fun testParseRelease_missingApkAsset_returnsInvalidMetadata() {
        val noApkJson = """
            {
              "tag_name": "v1.2.0",
              "draft": false,
              "prerelease": false,
              "assets": []
            }
        """.trimIndent()
        val result = GitHubReleaseParser.parseRelease(noApkJson, null, null, "com.spacedrep.app", 2, 33)
        assertTrue(result is UpdateCheckResult.InvalidMetadata)
    }

    @Test
    fun testParseRelease_packageMismatch_returnsInvalidMetadata() {
        val mismatchMeta = validMetadataJson.replace("com.spacedrep.app", "com.other.app")
        val result = GitHubReleaseParser.parseRelease(validReleaseJson, mismatchMeta, null, "com.spacedrep.app", 2, 33)
        assertTrue(result is UpdateCheckResult.InvalidMetadata)
        assertTrue((result as UpdateCheckResult.InvalidMetadata).message.contains("Package mismatch"))
    }

    @Test
    fun testParseRelease_unsupportedMinSdk_returnsInvalidMetadata() {
        val result = GitHubReleaseParser.parseRelease(validReleaseJson, validMetadataJson, null, "com.spacedrep.app", 2, 24)
        assertTrue(result is UpdateCheckResult.InvalidMetadata)
    }

    @Test
    fun testParseRelease_malformedJson_returnsInvalidMetadata() {
        val result = GitHubReleaseParser.parseRelease("{not-json", null, null, "com.spacedrep.app", 2, 33)
        assertTrue(result is UpdateCheckResult.InvalidMetadata)
    }

    @Test
    fun testExtractSha256Hex_andComputeFileSha256() {
        val raw = "E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855  SpacedRep-universal.apk\n"
        val extracted = GitHubReleaseParser.extractSha256Hex(raw)
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", extracted)

        assertNull(GitHubReleaseParser.extractSha256Hex("not-a-sha"))

        val emptyFile = tempFolder.newFile("empty.bin")
        val computed = ApkDownloaderAndVerifier.computeSha256(emptyFile)
        assertEquals(extracted, computed)
        assertNotNull(computed)
    }
}
