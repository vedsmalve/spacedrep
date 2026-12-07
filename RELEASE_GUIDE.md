# SpacedRep — Direct APK Release & Signing Guide

This guide explains how to safely create your production signing keystore, build a signed universal APK, and publish a GitHub Release for **SpacedRep** (`com.spacedrep.app`).

---

## 1. Existing Signing Identities & Upgrade Compatibility

- **Debug builds (`com.spacedrep.app.debug`):** Signed with your local Android debug keystore and use the `.debug` `applicationIdSuffix`.
- **Release builds (`com.spacedrep.app`):** Signed with your production upload/release keystore (`.jks`) once configured.
- **Upgrade behavior:** An already-installed **debug** build (`com.spacedrep.app.debug`) **cannot** be upgraded in-place to the production **release** APK (`com.spacedrep.app`) because both the `applicationId` and the signing certificate differ. Once users install your first **production-signed release APK** (`com.spacedrep.app`), all future APKs signed with that same release key will upgrade cleanly in-place while preserving all user data.

---

## 2. Create & Back Up Your Production Keystore (One-Time Setup)

Run `keytool` in a **private directory outside the Git repository** (never commit `.jks`, `.keystore`, `.p12`, or `keystore.properties`):

```powershell
keytool -genkeypair -v -keystore C:\Users\Ved` Malve\spacedrep-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias spacedrep_release
```

1. Store your keystore file and passwords in an encrypted password manager and an offline backup. **If you lose this keystore, existing users cannot upgrade in-place.**
2. Create `keystore.properties` in the repository root (already excluded by `.gitignore`):
   ```properties
   storeFile=C:/Users/Ved Malve/spacedrep-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=spacedrep_release
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. *(Optional extra pinning)* Print your release certificate's SHA-256 fingerprint:
   ```powershell
   keytool -list -v -keystore "C:\Users\Ved Malve\spacedrep-release.jks" -alias spacedrep_release
   ```
   Copy the **SHA256** hex string (without colons) into `UpdateConfig.EXPECTED_SIGNING_CERT_SHA256` in `app/src/main/java/com/spacedrep/app/service/update/UpdateModels.kt`.

---

## 3. Build Signed Universal APK, SHA-256 & Metadata

1. Increment `versionCode` and update `versionName` in `app/build.gradle.kts` when cutting a new release.
2. Run:
   ```powershell
   .\gradlew.bat prepareGitHubReleaseAssets
   ```
3. This builds the signed universal APK and outputs three ready-to-publish files into `app/build/release-assets/`:
   - `SpacedRep-universal.apk`
   - `SpacedRep-universal.apk.sha256`
   - `SpacedRep-update.json`

---

## 4. Publish a GitHub Release

1. Ensure CI checks pass on `main`.
2. Go to `https://github.com/vedsmalve/spacedrep/releases/new`.
3. Create a tag matching `v<versionName>` (for example, `v1.1.0`).
4. Upload **all three assets** from `app/build/release-assets/`:
   - `SpacedRep-universal.apk`
   - `SpacedRep-update.json`
   - `SpacedRep-universal.apk.sha256`
5. Write clear release notes and publish as a **Latest stable release** (not a draft or prerelease).
6. Both the official website (`https://spacedrep.pages.dev/`) and the in-app updater (`https://api.github.com/repos/vedsmalve/spacedrep/releases/latest`) will detect the release automatically.
