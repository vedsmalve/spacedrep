# SpacedRep — Complete Initial Codebase & Architecture Audit

**Audit Date:** November 10, 2026  
**Workspace:** `SpacedRep (local workspace root)`  
**Application ID:** `com.spacedrep.app` (Debug suffix: `.debug`)  
**Namespace:** `com.spacedrep.app`  
**Version:** `versionCode = 1`, `versionName = "1.0.0"`  
**SDK & Toolchain:** `compileSdk 35`, `targetSdk 35`, `minSdk 26`, Kotlin `2.0.21`, AGP `8.7.3`, Gradle `8.12`, JDK `21.0.13+9`  
**Database:** Room `2.6.1`, SQLite DB `spacedrep.db`, Schema Version `3` (`MIGRATION_1_2`, `MIGRATION_2_3`)  
**Restoration Backup:** Created at scratch archive `SpacedRep_src_backup.zip` (`92,561` bytes)  
**Connected Test Device:** OnePlus Nord CE (`EB2101`, `82041fb1`, Android 13)  
**Baseline Test Run:** `./gradlew.bat test` — **PASSED** (`51 actionable tasks`, all existing unit tests passed)

---

## 1. Existing Architecture Inventory

| Layer | Component | Purpose | Classification |
| :--- | :--- | :--- | :--- |
| **App / Lifecycle** | [`SpacedRepApplication.kt`](app/src/main/java/com/spacedrep/app/SpacedRepApplication.kt) | Manual DI container (`AppDatabase`, repos) and launches reminder scheduling on startup | **Verified working** |
| **Navigation / Host** | [`MainActivity.kt`](app/src/main/java/com/spacedrep/app/MainActivity.kt) | 4-tab balanced bottom bar + `HorizontalPager` (Home, Topics, Analytics, Settings) + Calendar/FSRS/Donation routes | **Partially implemented** *(contains Donation route; nested horizontal scroll risk)* |
| **Algorithm (FSRS-6)** | [`FsrsEngine.kt`](app/src/main/java/com/spacedrep/app/core/algorithm/FsrsEngine.kt), [`FsrsModels.kt`](app/src/main/java/com/spacedrep/app/core/algorithm/FsrsModels.kt), [`FsrsWeights.kt`](app/src/main/java/com/spacedrep/app/core/algorithm/FsrsWeights.kt) | Pure Kotlin FSRS-6 DSR spaced repetition engine with 21 weights | **Verified working** *(needs expanded edge-case/DST/timezone testing)* |
| **Database** | [`AppDatabase.kt`](app/src/main/java/com/spacedrep/app/data/local/AppDatabase.kt), DAOs, Entities | Room v3 (`tasks`, `review_logs`, `user_settings`) | **Implemented but not adequately tested** *(contains `is_premium` column; lacks Room migration tests and transactional import)* |
| **Repositories** | [`TopicRepositoryImpl.kt`](app/src/main/java/com/spacedrep/app/data/repository/TopicRepositoryImpl.kt), [`SettingsRepositoryImpl.kt`](app/src/main/java/com/spacedrep/app/data/repository/SettingsRepositoryImpl.kt) | CRUD, FSRS scheduling, retrospective initialization, JSON backup/restore, settings persistence | **Partially implemented** *(no `@Transaction` on import, clipboard-only export, exposes `setPremium`)* |
| **ViewModel** | [`TasksViewModel.kt`](app/src/main/java/com/spacedrep/app/presentation/TasksViewModel.kt) | Reactive `StateFlow` pipelines for topics, projects, due queue, analytics | **Verified working** *(lacks loading/error state modeling, topic history lookup, extended appearance/notification controls)* |
| **Home & Topics UI** | [`HomeScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/home/HomeScreen.kt), [`TasksScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/tasks/TasksScreen.kt) | Today's review load, overdue/due lists, project grouping, multi-select, filter chips | **Verified working** *(hardcoded colors, "Task" vs "Topic" label inconsistency)* |
| **Legacy Dead Screen** | [`TodoScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/todo/TodoScreen.kt) | Unused legacy To-do screen | **Dead code** |
| **Calendar** | [`CalendarScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/calendar/CalendarScreen.kt) | Unfiltered monthly due grid, tap day inspection, top-right Home shortcut | **Verified working** *(hardcoded colors, uses `SimpleDateFormat` default locale risk)* |
| **Analytics & Heatmap** | [`AnalyticsCalculator.kt`](app/src/main/java/com/spacedrep/app/domain/analytics/AnalyticsCalculator.kt), [`AnalyticsScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/analytics/AnalyticsScreen.kt) | Timeframes, 52-week heatmap, "Last active" badge, rating/mastery breakdown, forecast | **Partially implemented** *(uses `isSystemInDarkTheme()` directly, cached `zoneId`, hardcoded `"Target: 90%"`, missing historical review trend chart)* |
| **Retrospective Scheduling** | [`AddEditTopicSheet.kt`](app/src/main/java/com/spacedrep/app/presentation/components/AddEditTopicSheet.kt) | "Date last revised" picker rejecting future dates | **Partially implemented** *(no option for "Unseen / Not yet revised" when adding via UI; midnight timestamp can be sensitive across DST shifts)* |
| **Topic Review History** | `ReviewLogDao.getLogsForTopicFlow` | Database query exists in DAO | **Not implemented** *(never surfaced in UI or repository)* |
| **Themes & Personalization** | [`Theme.kt`](app/src/main/java/com/spacedrep/app/core/theme/Theme.kt), [`Color.kt`](app/src/main/java/com/spacedrep/app/core/theme/Color.kt) | System/Light/Dark single Indigo palette | **Not implemented** *(missing 8 presets, dynamic color toggle, font scaling, density, reduced motion, haptics, design-token propagation)* |
| **Notifications** | [`DailyReminderWorker.kt`](app/src/main/java/com/spacedrep/app/service/notification/DailyReminderWorker.kt) | Single hardcoded 9:00 AM daily reminder via WorkManager | **Partially implemented** *(no categories, no sound presets/previews, no custom time, no vibration/importance/per-topic options, no reboot/timezone reschedule receiver)* |
| **Monetization / Donations** | [`DonationConfig.kt`](app/src/main/java/com/spacedrep/app/core/config/DonationConfig.kt), [`DonationScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/donation/DonationScreen.kt), [`QrCodeGenerator.kt`](app/src/main/java/com/spacedrep/app/core/util/QrCodeGenerator.kt) | Active UPI donation screen, `spacedrep@upi`, ZXing QR dependency, `isPremium` fields | **Must be completely removed** (Part 8 requirement) |
| **Legal, Privacy & Credits** | `SettingsScreen.kt` (minimal "About" text only) | Basic v1.0.0 label & Delete All button | **Not implemented** *(missing Privacy Policy, Terms, OSS Licenses, HTML legal pages, Developer Credits footer, Play Store checklist)* |
| **Security & Build** | [`app/build.gradle.kts`](app/build.gradle.kts), `AndroidManifest.xml`, `res/xml/*` | `usesCleartextTraffic=false`, scoped backup XMLs, JSON bounds clamping | **Partially implemented** *(`isMinifyEnabled = false` in release build, non-transactional JSON restore, clipboard-only JSON backup exposure, missing `data_extraction` / security audit docs)* |

---

## 2. Detailed Issue Ledger

### ISSUE-01 — Monetization & Donation Features Present
- **Description:** The app currently includes UPI donation flows (`DonationScreen`, `DonationConfig`, `spacedrep@upi`, QR code generation via ZXing) and residual `isPremium` / `setPremium` flags in settings database/repository/ViewModel.
- **Evidence & Affected Files:** `DonationConfig.kt`, `DonationScreen.kt`, `QrCodeGenerator.kt`, `DonationConfigTest.kt`, `MainActivity.kt`, `SettingsScreen.kt`, `UserSettingsEntity.kt`, `UserSettings.kt`, `SettingsRepository.kt`, `SettingsRepositoryImpl.kt`, `TasksViewModel.kt`, `app/build.gradle.kts`, `proguard-rules.pro`.
- **Severity:** **Critical** (Direct violation of Part 8 mandate: *"Remove all donation and monetization functionality"*).
- **Recommended Solution:** Delete all donation/UPI/QR files, remove `com.google.zxing:core` dependency, remove `Screen.Donation` and Settings card, drop `isPremium`/`setPremium` cleanly via Room migration v3→v4, scrub docs/tests, and add regression verification.
- **Complexity:** Medium.
- **Testing Required:** Codebase keyword scan, compile check, navigation test, database migration test (v3→v4).

### ISSUE-02 — Release R8 Minification Disabled & Signing Config Missing
- **Description:** `app/build.gradle.kts` sets `isMinifyEnabled = false` for release builds (contrary to prior docs). Release builds also lack `isShrinkResources = true`, `buildConfig = true`, and a clean untracked `keystore.properties` release signing hook.
- **Evidence & Affected Files:** `app/build.gradle.kts` (lines 22–29), `proguard-rules.pro`.
- **Severity:** **High** (OWASP MASVS build hardening & Play Store release requirement).
- **Recommended Solution:** Enable `isMinifyEnabled = true`, `isShrinkResources = true`, configure ProGuard rules cleanly (including stripping `android.util.Log` debug calls if any via `-assumenosideeffects`), and add conditional `keystore.properties` release signing without committing secrets.
- **Complexity:** Low–Medium.
- **Testing Required:** `assembleRelease`, `bundleRelease`, `testReleaseUnitTest`, verification on device or R8 output mapping/APK inspection.

### ISSUE-03 — Non-Transactional JSON Backup Import & Clipboard Leakage Risk
- **Description:** `TopicRepositoryImpl.importBackupJson` calls `topicDao.upsertTopics(...)` and `reviewLogDao.insertLogs(...)` in separate SQL operations without `database.withTransaction {}`, has no maximum payload size guard or `taskId` foreign-key verification (meaning an invalid `taskId` crashes FK insert AFTER overwriting tasks!), and export uses only clipboard (exposing study notes system-wide).
- **Evidence & Affected Files:** `TopicRepositoryImpl.kt` (lines 280–420), `SettingsScreen.kt` (lines 115–145).
- **Severity:** **High** (Data corruption / DoS / OWASP MASVS local data security).
- **Recommended Solution:** Wrap import inside Room `withTransaction`, add payload length limit, validate schema & foreign keys (`taskId` exists in imported or existing topics), avoid deleting existing data on failure, version JSON format (`version = 2` supporting settings while remaining backward-compatible with `version = 1`), and implement Android Storage Access Framework (`CreateDocument` / `OpenDocument`) file export/import alongside clear UI messaging.
- **Complexity:** Medium.
- **Testing Required:** Unit & DB tests for malformed JSON, missing FK, duplicate IDs, oversized strings, rollback atomicity, and SAF file roundtrip on device.

### ISSUE-04 — Theme & Personalization System Not Implemented + Heatmap Theme Bug
- **Description:** Only System/Light/Dark toggle with one Indigo palette exists. `AnalyticsScreen.kt` (`ActivityHeatmapCard`) queries `isSystemInDarkTheme()` directly rather than app theme state, causing broken heatmap contrast when overriding system theme. Multiple files hardcode `ReviewPrimary`, `SpacedRepPrimary`, `Color(0xFF757575)`.
- **Evidence & Affected Files:** `Color.kt`, `Theme.kt`, `AnalyticsScreen.kt` (line 323), `TasksScreen.kt` (line 771), `UserSettings.kt`.
- **Severity:** **High** (Part 6 incomplete & visual accessibility bug).
- **Recommended Solution:** Build a centralized Jetpack Compose Design Token System (`LocalSpacedRepTokens`) supporting 8 original theme presets (Minimal, Matrix, Productive, AMOLED, Ocean, Forest, Sunset, Material You / Dynamic), Light/Dark/System mode, accent selection, dynamic color toggle, font size scale (Small/Default/Large/XL), layout density (Comfortable/Compact), reduced animations, haptic feedback toggle, preview, and restore defaults—persisted in DataStore Preferences & applied universally across every component.
- **Complexity:** High.
- **Testing Required:** Preference persistence unit test, light/dark contrast check, physical device visual test across all presets and screens.

### ISSUE-05 — Notification System Lacks Categories, Bundled Sounds, Previews & Reliability Controls
- **Description:** Only a single 9:00 AM daily notification channel exists. No independent categories (Topic-specific, General study, Daily summary), no time selection, no vibration/importance control, no bundled original sounds or previews, and no boot/timezone reschedule broadcast receiver (`RECEIVE_BOOT_COMPLETED` permission is declared in manifest with NO receiver registered!).
- **Evidence & Affected Files:** `DailyReminderWorker.kt`, `AndroidManifest.xml` (line 6), `SettingsScreen.kt`, `SpacedRepApplication.kt`.
- **Severity:** **High** (Broken manifest declaration for boot persistence + incomplete Part 7).
- **Recommended Solution:** Create original bundled audio assets in `res/raw/` (Soft Bell, Gentle Chime, Digital, Subtle Notification), implement Notification Category & Sound Manager respecting Android O+ channel immutability cleanly (sound-keyed channels created cleanly without deleting user-tuned channels + direct System Channel Settings link + honest Android restriction explanation), implement Boot/Timezone/TimeChange receiver, custom time picker, per-topic reminder & optional sound override, and interactive preview player.
- **Complexity:** High.
- **Testing Required:** Android 13 runtime permission test, sound preview test, live notification firing & system channel verification on OnePlus Nord CE.

### ISSUE-06 — Analytics Gaps (Timezone Caching, Hardcoded Target %, Missing Historical Trend Chart & Topic History)
- **Description:**
  1. `AnalyticsCalculator` caches `ZoneId.systemDefault()` statically at class load (`object`).
  2. `AnalyticsScreen` hardcodes `"Target: 90% accuracy"` ignoring user setting (`settings.requestRetention`).
  3. `totalActiveDays` ignores selected `timeframe` while shown beneath timeframe-filtered `"Total Reviews"`.
  4. No historical daily/weekly review trend bar/line chart (only future forecast exists).
  5. Due & Overdue topic counts are omitted from Analytics overview cards.
  6. Per-topic review history (`reviewLogDao.getLogsForTopicFlow`) is completely disconnected from UI.
- **Evidence & Affected Files:** `AnalyticsCalculator.kt` (lines 16, 100), `AnalyticsScreen.kt` (line 253), `ReviewLogDao.kt` (line 13), `AddEditTopicSheet.kt`.
- **Severity:** **Medium–High** (Mathematical inaccuracy & missing Part 3.1 / 5.1 requirements).
- **Recommended Solution:** Pass `zoneId` & `nowMillis` into `AnalyticsCalculator.calculate()`, compute historical trend series + timeframe-scoped active days, label Historical Measurements vs Projected Estimates explicitly, fix target retention subtitle binding, and expose per-topic Review History + overall Review Log viewer.
- **Complexity:** Medium.
- **Testing Required:** Unit tests for midnight boundaries, month/year boundaries, leap year (`2024-02-29`), timezone switches, future/corrupt log rejection.

### ISSUE-07 — Retrospective Scheduling UI Prevents Creating "Unseen / Not Revised Yet" Topics & Uses Midnight Anchor
- **Description:** `AddEditTopicSheet` defaults `selectedRevisionDate` to today (`00:00`) and offers no way to create a new Unseen topic (`initialRevisionDate = null`), causing newly added unstudied topics to immediately become `State.REVIEW` (`+3d`). Also anchoring at `00:00` local time risks crossing midnight on spring-forward/fall-back DST adjustments compared to `12:00` noon local anchor.
- **Evidence & Affected Files:** `AddEditTopicSheet.kt` (lines 47–57, 223–257).
- **Severity:** **Medium** (Workflow usability & DST boundary integrity).
- **Recommended Solution:** Default `"Date last revised"` to today's date as specified while adding an explicit `"Not revised yet (Unseen)"` option chip alongside `"Today"`, `"Yesterday"`, `"1 Week Ago"` (or a clear segmented toggle so default stays Today while Unseen remains 1 tap away), and anchor picked local calendar dates to local noon (`12:00`) in UI selection for DST safety while keeping FSRS epoch tests deterministic.
- **Complexity:** Low–Medium.
- **Testing Required:** Retrospective tests + DST/leap year/timezone tests + UI verification.

### ISSUE-08 — Missing Legal Pages, Open-Source Licenses, Developer Credits Footer & Play Store Compliance Docs
- **Description:** No Privacy Policy, Terms & Conditions, Open-Source Licenses viewer, Data Inventory, public responsive HTML legal pages (`docs/legal/`), Developer Credits footer (`Developed by Ved` / `vedsmalve@yahoo.com` / `Made with Love in India` / `Dedicated to all lifelong learners.`), or Google Play Policy readiness documentation exist.
- **Evidence & Affected Files:** `SettingsScreen.kt` (lines 367–400), repository root docs.
- **Severity:** **High** (Blocks Part 12, Part 13, Part 14).
- **Recommended Solution:** Build in-app `Privacy & Legal` screens + About/Credits footer matching exact required wording and clickable email intent, create responsive HTML pages in `docs/legal/` with clearly flagged hosting URL configuration placeholders, write accurate `DATA_INVENTORY.md`, `SECURITY_AUDIT_REPORT.md`, and `GOOGLE_PLAY_CHECKLIST.md`.
- **Complexity:** Medium.
- **Testing Required:** Link/intent testing (`mailto:`), theme consistency on all legal screens, HTML viewport rendering verification.

### ISSUE-09 — Horizontal Pager Nested Scroll & Terminology / Color Resource Polish
- **Description:**
  1. Nested `horizontalScroll` inside `ActivityHeatmapCard` and `LazyRow`s inside `HorizontalPager` can conflict at scroll boundaries.
  2. Inconsistent terminology ("Task" vs "Topic"), unused `TodoScreen.kt`, hardcoded `#757575` in `TasksScreen.kt` and `#D84040` in `res/values/colors.xml`, plus `Review` name leftover in `FsrsSettingsScreen.kt` (`"How Review Works"` / `"Review uses the FSRS..."`).
  3. Missing TalkBack content descriptions and 48dp minimum touch targets on smaller interactive widgets.
- **Evidence & Affected Files:** `MainActivity.kt`, `AnalyticsScreen.kt`, `TasksScreen.kt`, `FsrsSettingsScreen.kt`, `AddEditTopicSheet.kt`, `TodoScreen.kt`, `colors.xml`.
- **Severity:** **Medium** (UI/UX & accessibility quality).
- **Recommended Solution:** Standardize terminology to `"SpacedRep"` and `"Topic/Topics"`, remove `TodoScreen.kt`, refine splash/resource colors + night `themes.xml`, improve pager nested scroll behavior, add TalkBack semantics and 48dp touch targets cleanly.
- **Complexity:** Medium.
- **Testing Required:** Compose UI tests + TalkBack / accessibility & horizontal swipe testing on OnePlus Nord CE.
