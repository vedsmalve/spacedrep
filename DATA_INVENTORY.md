# SpacedRep — Authoritative Data Inventory & SDK Disclosure

**Application:** SpacedRep (`com.spacedrep.app`)  
**Inspection Date:** November 10, 2026  
**Source Verification Scope:** `AppDatabase.kt`, `AppearancePreferencesRepository.kt`, `NotificationPreferencesRepository.kt`, `MainActivity.kt`, `TopicRepositoryImpl.kt`, `DailyReminderWorker.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`

---

## 1. Comprehensive Application Data Inventory

| Data Category | Exact Fields Accessed / Stored | Purpose | Storage Location | Sharing / Transmission | Retention | Deletion Mechanism | User Control |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Study Topics (`tasks`)** | `id`, `name`, `project`, `notes`, `stability`, `difficulty`, `elapsed_days`, `scheduled_days`, `state`, `review_count`, `last_review`, `initial_revision_date`, `next_practice_date`, `created_at`, `updated_at`, `topic_reminder_enabled`, `topic_reminder_sound`, `topic_reminder_hour`, `topic_reminder_minute` | Core topic catalog, FSRS-6 scheduling state, per-topic reminders | Local App-Private SQLite (`spacedrep.db`, Room v4) | **None.** Zero remote servers or third-party sharing. *(Optional Android OS Auto Backup if enabled by user on Android Settings)* | Kept locally while app is installed or until user deletes | Topic/Project delete UI, `Settings -> Delete All Local Study Data`, or app uninstall | Create, edit, reschedule, reset, export JSON, or delete any/all records |
| **Review Logs (`review_logs`)** | `id`, `task_id`, `project`, `rating`, `stability`, `difficulty`, `scheduled_days`, `elapsed_days`, `previous_state`, `new_state`, `review_date` | Study activity heatmap, streak calculation, historical trend charts, topic history | Local App-Private SQLite (`spacedrep.db`, Room v4) | **None.** Zero remote transmission or analytics SDK upload. | Kept locally (cascade deleted if parent topic removed) | Topic deletion, `Delete All Local Study Data`, or uninstall | User-triggered JSON export or complete local purge |
| **Algorithm Preferences (`user_settings`)** | `request_retention`, `maximum_interval`, `reminder_enabled`, `reminder_hour`, `reminder_minute`, `theme_mode` | Persist FSRS parameters and baseline settings | Local App-Private SQLite (`spacedrep.db`, Room v4) | **None.** | Kept locally until reset or uninstall | `Delete All Local Study Data` or uninstall | Adjustable in FSRS Settings |
| **Appearance Settings** | `theme_preset`, `theme_mode`, `accent_option`, `dynamic_color`, `font_size`, `layout_density`, `reduced_animations`, `haptic_feedback` | UI personalization & accessibility preferences | Local App-Private Jetpack DataStore (`spacedrep_appearance.preferences_pb`) | **None.** | Kept locally | `Restore Default Appearance`, `Delete All Local Study Data`, or uninstall | Full control under `Settings -> Appearance & Personalization` |
| **Notification Preferences** | Per-category (`daily`, `general`, `topic`): `enabled`, `sound`, `vibrate`, `importance`, `hour`, `minute` | Reminder scheduling and Android channel configuration | Local App-Private Jetpack DataStore (`spacedrep_notifications.preferences_pb`) | **None.** | Kept locally | `Delete All Local Study Data` or uninstall | Enable/disable or tune per category in `Settings -> Notifications` |
| **Onboarding & Dedup State** | `completed_onboarding`, `migrated_v4_prefs` (`spacedrep_prefs.xml`), per-day notification IDs (`spacedrep_notif_dedup.xml`) | Skip onboarding after completion; prevent duplicate daily reminders | Local App-Private `SharedPreferences` | **None.** | Kept locally | App uninstall / clear app data | Re-open tutorial any time in Settings |
| **Manual JSON Backup Files** | Portable JSON (`version`, `exportedAt`, `app`, `tasks`, `reviewLogs`) | User-initiated backup and restore across devices/reinstalls | User-selected document location via Android SAF `CreateDocument` | User-controlled destination only (unencrypted JSON file) | Controlled by user | User deletes `.json` file via file manager | Explicitly initiated by user |

---

## 2. Third-Party Dependency & Network Audit

Inspecting `app/build.gradle.kts` confirms the complete runtime dependency list:
- **Jetpack / AndroidX Libraries:** `core-ktx`, `lifecycle-runtime-ktx`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`, `activity-compose`, `compose-bom` (`ui`, `material3`, `material-icons-extended`), `navigation-compose`, `room-runtime`, `room-ktx`, `datastore-preferences`, `work-runtime-ktx`.
- **Removed:** `com.google.zxing:core` (QR code dependency) removed alongside all donation/UPI/payment features.
- **Advertising / Analytics / Crash SDKs Present:** **None.** (Zero AdMob, Firebase Analytics, Crashlytics, Mixpanel, Sentry, or billing libraries are compiled into the application).
- **Network Requests Initiated by App Code:** **Zero.** `usesCleartextTraffic="false"` and `network_security_config.xml` block any cleartext HTTP traffic.
- **Logs & Diagnostics:** Release builds strip debug/verbose `android.util.Log` calls via ProGuard rules (`proguard-rules.pro`). Study notes and topic names are never logged externally or transmitted.

---

## 3. Storage & Encryption Boundaries (Accurate Disclosure)

1. **App-Private Sandbox (On Device):** Protected by Android's per-app UID isolation and OS File-Based Encryption (FBE) when the user's device lock screen is enabled. Not password-encrypted inside a custom SQLite wrapper (`SQLCipher` omitted by design to avoid non-recoverable key lockouts on backup/restore).
2. **Android OS Cloud Backup / Device Transfer:** Configured via `backup_rules.xml` and `data_extraction_rules.xml` to back up only `spacedrep.db`, `spacedrep_prefs.xml`, and `files/datastore/`. Whether Google/OEM cloud backup runs depends on the user's Android system backup settings.
3. **Exported JSON Backups:** Explicitly saved by the user as **unencrypted UTF-8 JSON** so backups remain human-readable, verifiable, and portable. Users are warned directly in the Backup UI to keep exported files in trusted storage.
