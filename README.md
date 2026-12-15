<div align="center">
  <img src="website/public/favicon/favicon.svg" alt="SpacedRep Logo" width="96" height="96" />
  <h1>SpacedRep</h1>
  <p><strong>Remember more. Revise smarter. Learn for life.</strong></p>

  [![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
  [![Platform](https://img.shields.io/badge/Android-8.0%E2%80%9315%20(API%2026%E2%80%9335)-3DDC84.svg)](https://developer.android.com)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](https://kotlinlang.org)
  [![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.12.01-4285F4.svg)](https://developer.android.com/jetpack/compose)
  [![Scheduler](https://img.shields.io/badge/Algorithm-FSRS--6%20(21%20weights)-4F46E5.svg)](app/src/main/java/com/spacedrep/app/core/algorithm/FsrsEngine.kt)
  [![Website](https://img.shields.io/badge/Website-spacedrep.pages.dev-646CFF.svg)](https://spacedrep.pages.dev/)
  [![Access](https://img.shields.io/badge/Access-100%25%20Free%20%26%20Ad--Free-10B981.svg)](#project-philosophy)
</div>

<br />

SpacedRep is an independent, open-source, offline-first spaced-repetition and study-management Android application powered by the **FSRS-6 (Free Spaced Repetition Scheduler)** model, accompanied by a standalone product introduction and direct APK download website at **[spacedrep.pages.dev](https://spacedrep.pages.dev/)** ([`website/`](website/)).

Learners often juggle scattered notes and revisit topics inconsistently—either cramming too early or forgetting critical concepts before an exam. SpacedRep organizes topics into projects, schedules each revision around memory stability and recall difficulty, visualizes genuine historical review consistency, supports direct verified APK updates, and stays completely free without ads, paywalls, or developer cloud tracking.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Implemented Features](#implemented-features)
- [Screenshots & Previews](#screenshots--previews)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Installation & Development](#installation--development)
- [Privacy & Data Storage](#privacy--data-storage)
- [Project Philosophy](#project-philosophy)
- [Direct APK Download & In-App Updates](#direct-apk-download--in-app-updates)
- [Developer Credits](#developer-credits)
- [Contribution & Licence](#contribution--licence)
- [Disclaimer](#disclaimer)

---

## Project Overview

- **What it does:** Helps you organise study topics across subjects/projects, log prior study dates when migrating from paper or existing notes, rate recall on due topics, and inspect real analytics and upcoming schedules.
- **Who it is for:** Students, competitive exam candidates, self-taught engineers, medical/law learners, and anyone building long-term recall habits.
- **How spaced repetition & FSRS-6 work in SpacedRep:** Instead of reviewing every subject on a fixed calendar cadence, [`FsrsEngine`](app/src/main/java/com/spacedrep/app/core/algorithm/FsrsEngine.kt) tracks memory **Stability ($S$)**, **Difficulty ($D$)**, and **Retrievability ($R$)** using the 21-parameter FSRS-6 weight vector ([`FsrsWeights.DEFAULT`](app/src/main/java/com/spacedrep/app/core/algorithm/FsrsWeights.kt)). Rating a review as **Relearn**, **Hard**, **Good**, or **Easy** computes the next practice date scaled by your configurable **Target Retention** ($80\%–95\%$) and **Maximum Interval** cap ($1–36,500\text{ days}$).

---

## Implemented Features

Every capability listed below is verified in the Kotlin/Compose Android implementation:

| Category | Implemented Capabilities | Key Files |
| :--- | :--- | :--- |
| **FSRS-6 Spaced Repetition** | 21-parameter FSRS-6 state machine (`NEW`, `LEARNING`, `REVIEW`, `RELEARNING`); 4 feedback ratings (`Relearn`, `Hard`, `Good`, `Easy`) with live interval previews; adjustable Target Retention ($80\%–95\%$) and Max Interval ($1–36,500\text{ days}$). | [`FsrsEngine.kt`](app/src/main/java/com/spacedrep/app/core/algorithm/FsrsEngine.kt), [`ConfidenceRatingSheet.kt`](app/src/main/java/com/spacedrep/app/presentation/components/ConfidenceRatingSheet.kt), [`FsrsSettingsScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/settings/FsrsSettingsScreen.kt) |
| **New Card & Immediate First Revision** | Newly added topics default to *"Not revised yet (Due today — Unseen)"* without artificial 3-day delays; clicking any new or due topic card directly triggers its first revision/study session; long-press and dedicated edit button for modifications. | [`AddEditTopicSheet.kt`](app/src/main/java/com/spacedrep/app/presentation/components/AddEditTopicSheet.kt), [`TasksScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/tasks/TasksScreen.kt) |
| **Retrospective Scheduling** | Optional *"Date last revised"* selector on topic creation (`Today`, `Yesterday`, `1 Week Ago`, custom past calendar date disabling future dates, or `"Not revised yet"`); anchors initial stability/difficulty cleanly without creating fake review logs; locks once interactive reviews begin. | [`AddEditTopicSheet.kt`](app/src/main/java/com/spacedrep/app/presentation/components/AddEditTopicSheet.kt), [`TopicRepositoryImpl.kt`](app/src/main/java/com/spacedrep/app/data/repository/TopicRepositoryImpl.kt) |
| **Topics, Projects & Calendar** | Topic CRUD with notes, search, sort & filter sheet, mastery stage pills (`All`, `Unseen`, `Learning`, `Developing`, `Mastered`), batch multi-select move/delete, project rename/delete cascade, quick reschedule chips, progress reset, swipeable 4-tab `HorizontalPager` with `beyondViewportPageCount = 1`, and monthly Calendar view. | [`HomeScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/home/HomeScreen.kt), [`TasksScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/tasks/TasksScreen.kt), [`CalendarScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/calendar/CalendarScreen.kt) |
| **Analytics & Activity Heatmap** | 7 timeframe filters (`Today` to `All Time`), per-project scope, 52-week heatmap built strictly from historical `review_logs` on background thread with authoritative `"Last active"` badge, 14-day trend, rating distribution, mastery stage bars, 7D/30D forecast, streaks/best weekday, study insights, full Review History modal, plus 7 Memory Insights (Challenging Topics Radar with one-tap review/edit, Interval Distribution & Median Horizon, empirical Forgetting Curve, Time-of-Day Recall Accuracy, Overdue Debt Aging & catch-up pacing, 30-Day Intake vs. Graduation Velocity, Study Session Depth). | [`AnalyticsCalculator.kt`](app/src/main/java/com/spacedrep/app/domain/analytics/AnalyticsCalculator.kt), [`ExpandedAnalyticsCalculator.kt`](app/src/main/java/com/spacedrep/app/domain/analytics/ExpandedAnalyticsCalculator.kt), [`AnalyticsScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/analytics/AnalyticsScreen.kt) |
| **32-Language Localization & RTL** | Full native-script UI, notification, widget, and FSRS localization across **32 languages** (all 22 Indian Scheduled Languages + 10 International languages using canonical `"id"` for Indonesian); searchable first-launch Language Picker, Settings switcher, `AppCompatDelegate.setApplicationLocales()`, `locales_config.xml`, and full RTL layout mirroring (`ar`, `ur`, `ks`, `sd`). | [`SupportedLanguages.kt`](app/src/main/java/com/spacedrep/app/core/localization/SupportedLanguages.kt), [`LanguagePickerScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/language/LanguagePickerScreen.kt), [`locales_config.xml`](app/src/main/res/xml/locales_config.xml) |
| **Interactive Tour & Help Guide** | 6-step spotlight tour (`1 / 6` .. `6 / 6`) guiding first-time users across Home, Creating a Project, Adding a Topic, Rating a Review, Analytics, and Settings (with automatic v1.1.0 upgrade protection), plus a searchable accordion **Help & User Guide** (7 in-depth articles + `Replay App Tour`). | [`SpotlightTourOverlay.kt`](app/src/main/java/com/spacedrep/app/presentation/components/SpotlightTourOverlay.kt), [`HelpGuideScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/help/HelpGuideScreen.kt), [`OnboardingTourRepository.kt`](app/src/main/java/com/spacedrep/app/data/preferences/OnboardingTourRepository.kt) |
| **Home Screen Due Widget** | Resizable `AppWidgetProvider` (`2×2` compact to `4×2`/`4×3` expanded) showing today's total due reviews and per-project due counts in Light/Dark adaptive colors; header opens Home, tapping any project opens its filtered due reviews; auto-refreshes on mutations, WorkManager schedule, and midnight date rollover. | [`SpacedRepDueWidgetProvider.kt`](app/src/main/java/com/spacedrep/app/service/widget/SpacedRepDueWidgetProvider.kt), [`WidgetDueCalculator.kt`](app/src/main/java/com/spacedrep/app/service/widget/WidgetDueCalculator.kt), [`SpacedRepWidgetUpdater.kt`](app/src/main/java/com/spacedrep/app/service/widget/SpacedRepWidgetUpdater.kt) |
| **Themes & Adaptive Layout** | 8 theme presets (`Productive`, `Minimal`, `Matrix`, `AMOLED`, `Ocean`, `Forest`, `Sunset`, `Material You`), System/Light/Dark modes, 8 accent swatches, 4 font scale tiers, `Comfortable`/`Compact` density, reduced motion, haptics, plus responsive `NavigationBar`/`NavigationRail`, two-pane tablets, foldable Book/Tabletop hinge avoidance, and 200% font support. | [`ThemeTokens.kt`](app/src/main/java/com/spacedrep/app/core/theme/ThemeTokens.kt), [`AdaptiveSpec.kt`](app/src/main/java/com/spacedrep/app/core/theme/AdaptiveSpec.kt), [`AppearanceSettingsScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/settings/AppearanceSettingsScreen.kt) |
| **Categorized Notifications** | Independent toggles, custom times (`AdaptiveTimePickerDialog`), importance, vibration, and per-topic custom overrides across Daily Summary, General Study, and Topic-Specific reminders; 6 sound choices (`Default`, `Soft bell`, `Gentle chime`, `Digital`, `Subtle notification`, `Silent`) backed by local `.wav` assets with live audio preview; reboot/timezone rescheduling via `ReminderBootReceiver` + `WorkManager`. | [`NotificationSettingsScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/settings/NotificationSettingsScreen.kt), [`NotificationChannelHelper.kt`](app/src/main/java/com/spacedrep/app/service/notification/NotificationChannelHelper.kt), [`ReminderScheduler.kt`](app/src/main/java/com/spacedrep/app/service/notification/ReminderScheduler.kt) |
| **Offline Storage & Backup** | Offline Room SQLite (`spacedrep.db`, v4) + DataStore preferences; portable v1/v2 `.json` export/import via Android Storage Access Framework (`CreateDocument`/`OpenDocument`) or text paste inside atomic validated Room transactions; one-tap complete local data deletion. | [`AppDatabase.kt`](app/src/main/java/com/spacedrep/app/data/local/AppDatabase.kt), [`SettingsScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/settings/SettingsScreen.kt) |
| **Direct APK & In-App Updater** | Direct universal APK distribution via GitHub Releases and [spacedrep.pages.dev](https://spacedrep.pages.dev/); throttled 24-hour startup + WorkManager update checks, manual check in Settings, SHA-256 checksum & package-ID verification, scoped `FileProvider`, and user-approved Android installer flow. | [`UpdateCheckWorker.kt`](app/src/main/java/com/spacedrep/app/service/update/UpdateCheckWorker.kt), [`ApkDownloaderAndVerifier.kt`](app/src/main/java/com/spacedrep/app/service/update/ApkDownloaderAndVerifier.kt), [`UpdateDialog.kt`](app/src/main/java/com/spacedrep/app/presentation/components/UpdateDialog.kt) |
| **About & Voluntary Support** | Dedicated About & Support screen featuring creator attribution, contact & links, app version/build info, and voluntary peer-to-peer UPI creator tips (`spacedrep@upi`) with preset quick chips (₹49, ₹99, ₹199, ₹499), custom input validation, copy UPI ID, and interactive QR code toggle without paywalls, subscriptions, or feature gates. | [`AboutSupportScreen.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/about/AboutSupportScreen.kt), [`UpiConfig.kt`](app/src/main/java/com/spacedrep/app/presentation/screens/about/UpiConfig.kt), [`QrCodeEncoder.kt`](app/src/main/java/com/spacedrep/app/presentation/components/QrCodeEncoder.kt) |

---

## Screenshots & Previews

Genuine application captures verified on physical Android hardware (**OnePlus Nord CE `EB2101`, Android 13**) and Jetpack Compose adaptive configuration captures:

| Home (Phone Portrait Dark) | Review Calendar (Phone Light) | Topic Sheet + Live IME |
| :---: | :---: | :---: |
| ![SpacedRep Home Portrait](screenshots/responsive/device_01_initial_portrait.png) | ![SpacedRep Calendar Light](screenshots/responsive/device_08_light_portrait_calendar.png) | ![Add Topic Sheet with Keyboard](screenshots/responsive/device_06_topics_ime_portrait.png) |

| Analytics & 52-Week Heatmap (Two-Pane) | Appearance & 8 Theme Presets | Foldable Book Posture (Hinge-Aware) |
| :---: | :---: | :---: |
| ![Analytics Dashboard](screenshots/responsive/07_expanded_980x740_analytics_twopane.png) | ![Appearance Themes](screenshots/responsive/08_expanded_980x740_appearance_twopane.png) | ![Foldable Book Layout](screenshots/responsive/09_foldable_book_760x840_home.png) |

Additional verified captures across landscape orientations, camera cutout insets, gestural navigation, compact landscape time-input pickers, and `320dp` at `200%` font scale are stored in [`screenshots/responsive/`](screenshots/responsive/).

---

## Technology Stack

### Android Application (`app/`)
- **Language & Build:** Kotlin `2.0.21`, Android Gradle Plugin `8.7.3`, Gradle `8.12`, JDK `21`, KSP `2.0.21-1.0.27`
- **SDK Targets:** `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26` (Android 8.0 – 15)
- **UI & Adaptive Layout:** Jetpack Compose (BOM `2024.12.01`), Material 3, `material3-window-size-class`, `androidx.compose.material3.adaptive:adaptive:1.0.0`, `androidx.window:window:1.3.0`, Navigation Compose `2.8.5`
- **Persistence & Scheduling:** Room `2.6.1` (schema v4 + automated migrations `1->2->3->4`), Jetpack DataStore Preferences `1.1.1`, WorkManager `2.10.0`, pure Kotlin FSRS-6 DSR engine
- **Testing:** JUnit 4 (`4.13.2`), Kotlinx Coroutines Test (`1.9.0`), `org.json:json` (`20240303`), Room Testing (`2.6.1`), AndroidX Test JUnit (`1.2.1`), Espresso (`3.6.1`), Window Testing (`1.3.0`)

### Product Website (`website/`)
- **Stack:** React `18.3.1`, TypeScript `5.7.2`, Vite `6`, Tailwind CSS `4`, Lucide React `0.468+`

---

## Project Structure

```text
SpacedRep/
├── app/
│   ├── schemas/                       # Exported Room schema JSON (v4) for migration verification
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── res/                   # Vector icons, 4 bundled notification WAV tones, XML rules
│   │   │   └── java/com/spacedrep/app/
│   │   │       ├── core/algorithm/    # FsrsEngine, FsrsModels, FsrsWeights (21 params)
│   │   │       ├── core/theme/        # Theme, ThemeTokens (8 presets), AdaptiveSpec
│   │   │       ├── data/              # Room AppDatabase, entities, DAOs, repositories, DataStore
│   │   │       ├── domain/            # Domain models, AnalyticsCalculator, repository interfaces
│   │   │       ├── presentation/      # TasksViewModel, screens/, components/, preview/
│   │   │       └── service/           # Notification channels, WorkManager worker, BootReceiver
│   │   ├── test/                      # 7 JVM unit test suites (41 tests)
│   │   └── androidTest/               # Migration, UI & multi-size/foldable instrumentation tests (8 tests)
│   ├── build.gradle.kts
│   └── proguard-rules.pro             # R8 rules & production log stripping
├── docs/legal/                        # Final static HTML legal hub, privacy policy & terms
├── gradle/wrapper/                    # Gradle 8.12 wrapper
├── screenshots/responsive/            # Verified application captures across screen classes
├── website/                           # Standalone React + TypeScript + Vite introduction website
│   ├── public/                        # Favicons, OG image, 404.html, optimized WebP screenshots
│   └── src/                           # Modular components, sections, interactive FSRS-6 demo & data
├── .gitignore
├── keystore.properties.example        # Safe upload keystore configuration template
├── local.properties.example           # Safe Android SDK path template
├── build.gradle.kts
├── settings.gradle.kts
└── *.md                               # Architecture, schema, test, security & responsive docs
```

---

## Installation & Development

### 1. Clone the Repository
```bash
git clone https://github.com/vedsmalve/spacedrep.git
cd spacedrep
```

### 2. Android Application Setup
- **In Android Studio:** Open the cloned root directory directly in Android Studio (JDK 21 recommended). Android Studio creates an untracked `local.properties` automatically pointing to your Android SDK.
- **Via CLI (Windows PowerShell example):** Copy `local.properties.example` to `local.properties` and set `sdk.dir` (or export `ANDROID_HOME` and `JAVA_HOME` pointing to JDK 21):

```powershell
# Build Debug APK
.\gradlew.bat assembleDebug

# Run all JVM unit tests (Debug + Release) and Android Lint
.\gradlew.bat test lint

# Run Room migration and Compose instrumentation tests on a connected Android device/emulator
.\gradlew.bat connectedDebugAndroidTest
```

- **Install Debug APK on a Connected Device:**
```powershell
adb install -r app\build\outputs\apk\debug\SpacedRep-debug.apk
```

- **Optional Release Signing Setup:** Never commit signing credentials or `.jks` keystores. Copy [`keystore.properties.example`](keystore.properties.example) to an untracked `keystore.properties` in the project root with your upload key details before running `.\gradlew.bat bundleRelease`.

### 3. Product Website (`website/`)
Requires Node.js `v20+` and npm `v10+`:

```powershell
cd website
npm install

# Run local development server (HMR at http://localhost:5173)
npm run dev

# Run strict TypeScript check and build static bundle into website/dist/
npm run build
```

See [`website/README.md`](website/README.md) for deployment steps when you are ready to publish the static bundle.

---

## Privacy & Data Storage

- **Offline-First Local Storage:** Topics, historical review logs, notes, and FSRS metrics are stored locally inside Android's private sandbox database (`spacedrep.db`), while theme and notification settings reside in Jetpack DataStore and local SharedPreferences (`spacedrep_prefs.xml`).
- **No Developer Cloud Servers or Ads:** SpacedRep does not use user accounts, ad SDKs, crash telemetry harvesting study notes, or remote sync servers. Network manifest configuration sets `cleartextTrafficPermitted="false"` ([`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml)).
- **Android Auto Backup & Manual Exports:** OS backup rules ([`backup_rules.xml`](app/src/main/res/xml/backup_rules.xml), [`data_extraction_rules.xml`](app/src/main/res/xml/data_extraction_rules.xml)) explicitly scope backups to `spacedrep.db`, `spacedrep_prefs.xml`, and `datastore`. Manual `.json` exports generated via Android's document picker are unencrypted portable text files managed by the user.
- **Public & Website Legal Disclosures:** [`docs/legal/`](docs/legal/index.html) and the website legal views (`/privacy`, `/terms`) provide finalized, deployment-ready disclosures (`Effective Date: November 10, 2026`) ready to be served over HTTPS for Google Play Console compliance.

---

## Project Philosophy

**SpacedRep is intended to remain completely free.**
- No advertisements.
- No paid subscriptions.
- No premium feature restrictions.
- No paywalls or compulsory fees.

---

## Direct APK Download & In-App Updates

- **Official Website:** Download the latest signed universal APK from [https://spacedrep.pages.dev/](https://spacedrep.pages.dev/) or [GitHub Releases](https://github.com/vedsmalve/spacedrep/releases).
- **In-App Update System:** SpacedRep checks `https://api.github.com/repos/vedsmalve/spacedrep/releases/latest` at most once every 24 hours (plus manual checks in `Settings -> App Updates`). Downloaded APKs are saved in app-private storage, verified against the release SHA-256 checksum and `com.spacedrep.app` package identity, and installed only after explicit user confirmation via Android's system package installer (`REQUEST_INSTALL_PACKAGES`). Note: `REQUEST_INSTALL_PACKAGES` is declared solely for direct APK updates and would require a separate Play Console compliance review if Google Play distribution is pursued later.

---

## Support / Sponsor SpacedRep

SpacedRep is **100% free** and contains no advertisements, subscriptions, paywalls, or feature restrictions. Voluntary creator contributions help support ongoing maintenance and development:

- **International (GitHub / Website / App Build):** [Buy Me a Coffee](https://buymeacoffee.com/85g9ud6uzm) (also configured in [`.github/FUNDING.yml`](.github/FUNDING.yml); controlled in Android builds via `-PenableExternalDonations=false` when building store-restricted binaries)
- **India (Android App):** Voluntary UPI ID `spacedrep@upi`

---

## Developer Credits

- **Developer:** Ved
- **Email:** [vedsmalve@yahoo.com](mailto:vedsmalve@yahoo.com)
- **Official Website:** [https://spacedrep.pages.dev/](https://spacedrep.pages.dev/)
- **GitHub Repository:** [https://github.com/vedsmalve/spacedrep](https://github.com/vedsmalve/spacedrep)
- **Buy Me a Coffee:** [https://buymeacoffee.com/85g9ud6uzm](https://buymeacoffee.com/85g9ud6uzm)
- **Voluntary UPI ID (Android App):** `spacedrep@upi`
- **Attribution:**
  - Developed by Ved.
  - Made with ❤️ in India.
  - Dedicated to all lifelong learners.

---

## Contribution & Licence

- **Contributions:** Community contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and [SECURITY.md](SECURITY.md) before opening an issue or pull request. Verify `.\gradlew.bat testDebugUnitTest` (and `cd website && npm run build` for site changes).
- **Licence:** SpacedRep is licensed under the **Apache License 2.0** — see [LICENSE](LICENSE) for full terms, including copyright and patent grants.

---

## Disclaimer

SpacedRep is an independent educational Android application developed from original code and design assets and is not affiliated with, endorsed by, or connected to other spaced-repetition applications. Review intervals computed via the FSRS-6 model serve as a study-planning aid and do not guarantee academic performance or examination outcomes.

---

### Additional Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — Layered clean architecture & ViewModel reactive flows
- [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) — Room v4 SQLite schema & migration specs
- [SCHEDULING_ALGORITHM.md](SCHEDULING_ALGORITHM.md) — FSRS-6 equations & weight documentation
- [SECURITY_AUDIT_REPORT.md](SECURITY_AUDIT_REPORT.md) — OWASP MASVS security verification report
- [DATA_INVENTORY.md](DATA_INVENTORY.md) — Data & permission inventory for store compliance
- [TEST_REPORT.md](TEST_REPORT.md) — Unit, Lint & physical device test results
- [RESPONSIVE_AUDIT.md](RESPONSIVE_AUDIT.md) — Multi-device & foldable display audit
- [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) — Theme token & navigation architecture specs
- [RELEASE_GUIDE.md](RELEASE_GUIDE.md) — Keystore setup, universal APK build, SHA-256 & GitHub Releases guide
- [CONTRIBUTING.md](CONTRIBUTING.md) — Community contribution guidelines & setup
