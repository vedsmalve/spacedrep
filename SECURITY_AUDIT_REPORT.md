# SpacedRep — OWASP MASVS Security & Privacy Audit Report

**Application:** SpacedRep (`com.spacedrep.app`)  
**Audit Date:** November 10, 2026  
**Methodology:** OWASP Mobile Application Security Verification Standard (MASVS v2.x) & MASTG Checklist  
**Target Environment:** Android 8.0–15 (`minSdk 26`, `compileSdk 35`, `targetSdk 35`)

---

## 1. Executive Security Summary

SpacedRep operates as an **offline-first, non-monetized local-storage application** with zero remote developer servers, zero authentication tokens, zero payment gateways, zero advertising SDKs, and zero telemetry SDKs. During the audit of the initial codebase, several engineering and configuration security gaps were uncovered (disabled R8 minification in release builds, non-transactional JSON backup import lacking payload/foreign-key guards, clipboard exposure during backup export, residual UPI intent/monetization code, and missing manifest boot-receiver safeguards). All critical and high code-level findings have been remediated in this release.

---

## 2. MASVS Findings, Remediation & Residual Risk Ledger

| ID | OWASP MASVS Category | Finding Description | Severity | Affected File(s) | Status & Fix Applied |
| :--- | :--- | :--- | :---: | :--- | :--- |
| **SEC-01** | **MASVS-RESILIENCE / CODE** | Release build configuration set `isMinifyEnabled = false`, exposing un-obfuscated bytecode, unused resources, and debug logging calls in production APKs/AABs. | **High** | `app/build.gradle.kts`, `app/proguard-rules.pro` | **FIXED.** Enabled `isMinifyEnabled = true`, `isShrinkResources = true`, strict `lint { checkReleaseBuilds = true }`, and `-assumenosideeffects` to strip debug/verbose logs in release builds. |
| **SEC-02** | **MASVS-STORAGE / CODE** | `importBackupJson()` inserted topics and review logs without a Room transaction, had no payload size bound (OOM DoS vector), and did not validate `reviewLogs.taskId` foreign keys prior to insertion (causing partial data corruption on malformed backups). | **High** | `TopicRepositoryImpl.kt`, `SpacedRepApplication.kt` | **FIXED.** Wrapped DB restore & review writes inside `AppDatabase.withTransaction`, enforced 10 MB payload limit + 10k topic / 100k log caps + string length bounds (`250`/`10,000` chars), filtered non-finite floats, clamped ratings (`1..4`), states (`0..3`), difficulty (`0..10`), rejected future timestamps, and pre-validated foreign keys before modifying tables. |
| **SEC-03** | **MASVS-PLATFORM / PRIVACY** | Backup export wrote raw JSON directly to Android system `ClipboardManager`, exposing study notes to background clipboard listeners and cross-device clipboard sync on Android 13+. | **Medium** | `SettingsScreen.kt` | **FIXED.** Migrated primary backup export/restore to Android Storage Access Framework (`CreateDocument` / `OpenDocument`), writing directly to user-chosen URIs without copying user study data to the global clipboard. |
| **SEC-04** | **MASVS-PLATFORM** | Obsolete monetization routes (`DonationScreen`, `upi://pay` external `ACTION_VIEW` intents, `spacedrep@upi`, ZXing dependency, `is_premium` DB column) increased external intent attack surface and violated free-software policy. | **High** *(Policy)* / **Low** *(Tech)* | `DonationConfig.kt`, `DonationScreen.kt`, `QrCodeGenerator.kt`, `UserSettingsEntity.kt`, `app/build.gradle.kts` | **FIXED.** Completely removed all donation/UPI/QR files, removed `com.google.zxing:core`, and migrated Room DB v3→v4 to cleanly drop `is_premium` via safe table rebuild. |
| **SEC-05** | **MASVS-PLATFORM** | `AndroidManifest.xml` declared `RECEIVE_BOOT_COMPLETED` without registering a `BroadcastReceiver` to reschedule reminders after device restart/timezone changes. | **Medium** | `AndroidManifest.xml`, `ReminderBootReceiver.kt` | **FIXED.** Added `ReminderBootReceiver` with explicit `android:exported="false"` and strict `ALLOWED_ACTIONS` allowlist checking `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, and `TIME_SET`. |
| **SEC-06** | **MASVS-NETWORK** | Ensure cleartext HTTP traffic cannot be initiated by any library or web view. | **Medium** | `AndroidManifest.xml`, `network_security_config.xml` | **VERIFIED.** `android:usesCleartextTraffic="false"` and `<base-config cleartextTrafficPermitted="false">` enforced; zero WebViews or HTTP clients exist in the codebase. |
| **SEC-07** | **MASVS-STORAGE** | Ensure Android Auto Backup rules cover DataStore files added for themes and notifications while excluding temporary/cache storage. | **Medium** | `backup_rules.xml`, `data_extraction_rules.xml` | **FIXED.** Whitelisted `spacedrep.db`, `spacedrep_prefs.xml`, and `file/datastore` in both legacy `backup_rules.xml` and Android 12+ `data_extraction_rules.xml`. |
| **SEC-08** | **MASVS-PLATFORM** | Exact alarm permissions (`SCHEDULE_EXACT_ALARM`) unnecessary and restricted on Play Store. | **Low** | `AndroidManifest.xml`, `ReminderScheduler.kt` | **VERIFIED.** Zero exact alarm permissions requested; all reminders use WorkManager. |
| **SEC-09** | **MASVS-CRYPTO / AUTH** | Verify no hardcoded secrets, custom cryptography, or unsafe keystore configs are committed. | **Critical** *(Preventive)* | `app/build.gradle.kts`, repo scan | **VERIFIED.** Release signing reads strictly from untracked `keystore.properties` if present; zero private keys, passwords, API tokens, or custom crypto implementations exist in source control. |

---

## 3. Remaining Risks & Mitigations (Explicit Disclosure)

1. **Unencrypted Portable JSON Backups (Intentional Tradeoff):**
   - *Risk:* JSON backup files saved by the user via SAF are UTF-8 plaintext files. Any third-party app with user-granted file storage permission to that destination folder could read the exported `.json`.
   - *Mitigation / Disclosure:* Documented clearly in `SettingsScreen.kt` (Backup card notice) and `Privacy Policy`. Custom passphrase encryption can be evaluated in a future version using standard AES-GCM (`AndroidKeyStore` / PBKDF2) without risking irreversible silent key lockouts.
2. **Release Signing Key Configuration (Developer Action Required):**
   - *Risk:* An untracked production upload keystore (`keystore.properties` + `.jks`) must be generated locally by the developer before uploading `.aab` to Google Play Console.
   - *Mitigation:* Release signing hook in `app/build.gradle.kts` is prepared without committing secrets. Exact setup instructions are detailed in `GOOGLE_PLAY_CHECKLIST.md`.
3. **OEM Battery Optimization Impacts on Background Delivery:**
   - *Risk:* Android manufacturer task killers (e.g., aggressive Doze modes) can delay non-exact WorkManager study reminders beyond the configured minute.
   - *Mitigation:* Accurate disclosure placed in Terms & Notification Settings; no invasive exact-alarm or accessibility workarounds added.
