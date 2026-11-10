# Test Report — SpacedRep Complete Master Verification

**Project:** SpacedRep (Free, Non-Monetized Native Android Spaced Repetition Application)  
**Date:** November 10, 2026  
**Version Prepared:** `1.1.0` (`versionCode = 2`)  
**Build Tool:** Gradle 8.12 (via Gradle Wrapper)  
**JDK:** Eclipse Adoptium Temurin OpenJDK 21 LTS (`jdk-21.0.13+9`)  
**Android SDK:** `compileSdk 35` | `targetSdk 35` | `minSdk 26`  
**Kotlin:** `2.0.21` | **Compose Compiler Plugin:** `2.0.21` | **KSP:** `2.0.21-1.0.27`

---

## 1. Executive Summary

This report records the exact automated JVM unit tests, Android Lint analysis, real SQLite database migration tests, and Compose instrumentation UI tests executed on the connected physical device (**OnePlus Nord CE `EB2101`, Android 13**).

- **JVM Unit Test Suite (`.\gradlew.bat test`):** **41 unit tests** across 7 test suites executed cleanly on both `testDebugUnitTest` and `testReleaseUnitTest` (**82 total executions, 0 failures, 0 errors, 0 skipped**).
- **Android Lint (`.\gradlew.bat lint` with `abortOnError = true`):** **PASSED** (`0 errors, 27 warnings` — 17 `GradleDependency`, 4 `ObsoleteSdkInt`, 6 `UnusedResources`; report at `app/build/reports/lint-results-debug.html`).
- **Debug & Release Builds (`.\gradlew.bat assembleDebug assembleRelease`):** **PASSED** — produced `app/build/outputs/apk/debug/SpacedRep-debug.apk` (`19,437,259 bytes`) and R8-minified/shrunk `app/build/outputs/apk/release/SpacedRep-release.apk` (`2,256,384 bytes`, unsigned; release keystore config untouched).
- **Physical Device Instrumentation Suite (`.\gradlew.bat connectedDebugAndroidTest` on `EB2101 - 13`):** **8/8 tests PASSED** (`0 failures`, `0 errors`, `0 skipped`).

---

## 2. Automated JVM Unit Test Results (`testDebugUnitTest` / `testReleaseUnitTest`)

### 2.1 `FsrsEngineTest` (9/9 Passed)
| Test Case | Invariant Verified | Status |
| :--- | :--- | :---: |
| `testInitialStabilityMatchesVerifiedWeights` | Initial $S_0$ matches $[0.2172, 1.1771, 3.2602, 16.1507]$ | **PASSED** |
| `testFirstReviewCalculations` | First review `Good` transitions `NEW -> REVIEW`, computes $D_0$, sets $+3\text{d}$ interval | **PASSED** |
| `testFirstReviewAgainSetsLearningState` | First review `Again` sets `State.LEARNING` (not `RELEARNING`) | **PASSED** |
| `testFirstReviewEasyGivesLongInterval` | Rating `Easy` produces $\sim 16\text{d}$ stability and `REVIEW` state | **PASSED** |
| `testSubsequentReviewIncreasesStability` | Successful recall expands stability via power-law retrievability | **PASSED** |
| `testShortTermStabilityFormula` | Same-day review stability scales accurately via $w_{17}..w_{19}$ | **PASSED** |
| `testRetentionScalingChangesInterval` | Higher retention tightens intervals; lower retention widens intervals | **PASSED** |
| `testMaxIntervalClamping` | Intervals bounded cleanly by `maximumInterval` | **PASSED** |
| `testMasteryLevelThresholds` | Unseen $\le 1\text{d}$, Learning $2..6\text{d}$, Developing $7..21\text{d}$, Mastered $> 21\text{d}$ | **PASSED** |

### 2.2 `RetrospectiveSchedulingTest` (10/10 Passed)
| Test Case | Invariant Verified | Status |
| :--- | :--- | :---: |
| `testRetrospectiveTopic_addedWithTodayDate_scheduledInFuture` | Today revision schedules `today + 3d` with 0 fake logs | **PASSED** |
| `testRetrospectiveTopic_addedWithYesterdayDate_scheduledInFuture` | Yesterday revision schedules `yesterday + 3d` with 0 fake logs | **PASSED** |
| `testRetrospectiveTopic_addedOneMonthAgo_immediatelyDueOrOverdue` | 30d-ago topic becomes immediately due/overdue; `createdAt` preserved | **PASSED** |
| `testRetrospectiveTopic_addedSeveralMonthsAgo_overdue` | 90d-ago topic schedules `-87d` overdue with 0 fake logs | **PASSED** |
| `testStandardTopic_withoutHistoricalDate_isUnseenAndScheduledForNow` | Topic without historical date starts `NEW`, 0 reviews, due immediately | **PASSED** |
| `testSubsequentReview_usesTrueElapsedDaysFromHistoricalRevision` | First interactive review computes elapsed days against `initialRevisionDate` | **PASSED** |
| `testEditTopic_initialRevisionDateCanBeChangedIfNoSubsequentReviews` | Editable prior to subsequent interactive reviews | **PASSED** |
| `testEditTopic_initialRevisionDateCannotBeOverwrittenIfSubsequentReviewsExist` | Locked cleanly once interactive reviews exist | **PASSED** |
| `testRetrospectiveTopic_leapYearAndMonthYearBoundaries` | Leap day `2024-02-29 + 3d = 2024-03-03`, year rollover `2025-12-30 -> 2026-01-02`, future date clamped $\le$ now | **PASSED** |
| `testPerTopicNotificationCustomizationPersists` | Per-topic reminder enable, custom sound key, custom hour/minute saved accurately | **PASSED** |

### 2.3 `AnalyticsCalculatorTest` (8/8 Passed)
| Test Case | Invariant Verified | Status |
| :--- | :--- | :---: |
| `testEmptyDataReturnsSafeDefaults` | Zero logs/topics returns safe defaults, null `latestActivityDate`, `"No activity recorded yet"` | **PASSED** |
| `testTopicCreationWithoutReviewDoesNotCreateHeatmapActivity` | Topic creation & retrospective creation produce 0 heatmap activity and empty today cell | **PASSED** |
| `testMidnightBoundaryAndMultipleReviewsSameDay` | `23:59:59` vs `00:00:01` day bucketing, multi-review daily intensity & streak | **PASSED** |
| `testMonthYearAndLeapYearHeatmapBoundaries` | Dec 31 $\rightarrow$ Jan 1 $\rightarrow$ Jan 31 bucketing; empty today cell when idle | **PASSED** |
| `testMalformedNegativeAndFutureTimestampsStrictlyExcluded` | `<= 0` and future `> nowMillis` timestamps excluded from counts & last active date | **PASSED** |
| `testTimezoneBoundaryChangesDayBucketAccurately` | Dynamic `ZoneId` shifts `2026-06-10T22:00Z` to June 10 (UTC) vs June 11 (IST) | **PASSED** |
| `testStreakAndConsistencyAndTrendCalculation` | Streaks, retention %, mastery %, 14-day trend series, period totals (`reviewsToday`, `reviewsThisWeek`) | **PASSED** |
| `testWorkloadForecast` | 7-day and 30-day future schedule projection counts | **PASSED** |

### 2.4 `SecurityAndBackupTest` (5/5 Passed)
| Test Case | Invariant Verified | Status |
| :--- | :--- | :---: |
| `testExportV2AndImportBackwardCompatibility` | Backup JSON v2 roundtrip preserves topics & per-topic reminder configs | **PASSED** |
| `testImportSanitizesBoundsAndSkipsOrphanForeignKeyLogs` | Clamps rating (`1..4`), difficulty (`0..10`), state (`0..3`), stability ($\ge 0$), rejects future dates, skips orphan `taskId` logs | **PASSED** |
| `testImportRejectsOversizedPayloadAndInvalidJsonWithoutCorruptingExistingData` | Rejects $>10\text{ MB}$, invalid JSON, and wrong backup version safely | **PASSED** |
| `testAtomicTransactionRollbackPreventsPartialImport` | Simulated transaction failure leaves zero partial topics/logs | **PASSED** |
| `testRegressionZeroMonetizationClassesOrFieldsRemain` | Runtime classpath verification confirming absence of `DonationConfig`, `DonationScreen`, `QrCodeGenerator`, and `UserSettings.isPremium` | **PASSED** |

### 2.5 `ThemeNotificationAndViewModelTest` (4/4 Passed)
| Test Case | Invariant Verified | Status |
| :--- | :--- | :---: |
| `testAllEightThemePresetsMaintainReadableContrastInLightAndDarkModes` | Verifies contrast & luminance across all 8 presets (Productive, Minimal, Matrix, AMOLED, Ocean, Forest, Sunset, Material You) in Light & Dark | **PASSED** |
| `testFontSizesDensityAndNotificationOptionsEnumCompleteness` | Validates 4 font scale factors, 2 density levels, 3 notification categories, 6 sound presets & raw resources | **PASSED** |
| `testReminderSchedulerDelayRespectsDstAndTimezoneRollover` | Tests 23-hour spring-forward DST transition (`America/New_York` 2026-03-08) and same-day rollover delay | **PASSED** |
| `testViewModelAppearanceAndTopicFiltering` | Verifies `TasksViewModel` DataStore updates, toggles, and `restoreDefaultAppearance()` | **PASSED** |

### 2.6 `BackupSerializationTest` (1/1 Passed)
- `testBackupJsonStructureAndParsing` — **PASSED**.

### 2.7 `AdaptiveSpecTest` (4/4 Passed)
| Test Case | Invariant Verified | Status |
| :--- | :--- | :---: |
| `testWidthSizeClassBreakpointsCoverAllFiveTiers` | Verifies `COMPACT`, `MEDIUM`, `EXPANDED`, `LARGE`, `EXTRA_LARGE` thresholds (`<600`, `600..839`, `840..1199`, `1200..1599`, `>=1600`) | **PASSED** |
| `testNavigationChromeAndHeightClassSelection` | Verifies bottom bar vs `NavigationRail`, two-pane triggers, and height class (`<480`, `480..899`, `>=900`) | **PASSED** |
| `testFoldableBookAndTabletopPosturesAndHingeBounds` | Verifies `BOOK` / `TABLETOP` postures, separating hinge flags, hinge start & thickness bounds | **PASSED** |
| `testFontScaleCombinations` | Verifies combined `systemFontScale * appFontScaleMultiplier` high/extreme scaling flags | **PASSED** |

---

## 3. Physical Device Instrumentation & UI Tests (`EB2101 - 13`)

Executed directly on physical **OnePlus Nord CE (EB2101, Android 13)** via `.\gradlew.bat connectedDebugAndroidTest`:

| Instrumentation Test | Scope Verified | Duration | Result |
| :--- | :--- | :---: | :---: |
| `AppDatabaseMigrationTest.migrateV1ThroughV4PreservesAllTopicsLogsAndDropsIsPremium` | Real SQLite DB created at schema v1, migrated through `MIGRATION_1_2` $\rightarrow$ `MIGRATION_2_3` $\rightarrow$ `MIGRATION_3_4`, verified topic, log & settings preservation and `PRAGMA table_info(user_settings)` confirms `is_premium` dropped | 0.344s | **PASSED** |
| `SpacedRepUiTest.verifyNavigationCalendarTopicsThemesLegalZeroMonetizationAndCredits` | Live UI test confirming 4-tab bottom bar (no Calendar tab), Home Calendar icon navigation + Back, Add Topic sheet (`Date Last Revised` + `Create Topic`), Analytics Heatmap, Settings (`Appearance` 8 presets, `Notifications` 3 categories), Privacy Policy, Terms & Conditions, exact Developer Credits (`Developed by Ved`, `vedsmalve@yahoo.com`, `Made with Love in India`, `Dedicated to all lifelong learners.`), and absence of `"Support SpacedRep"` / `"Donate"` | 10.701s | **PASSED** |
| `ResponsiveAdaptiveUiTest.testNarrowPhone320dpPortraitAnd200PercentFontScaleNoCalendarOverflow` | Verifies `320dp × 640dp` + `2.0x` font scale renders Home & Calendar day grid inside window width with zero horizontal clip | 2.487s | **PASSED** |
| `ResponsiveAdaptiveUiTest.testLandscapeCompactPhone720x340UsesNavigationRailAndCompactTimeInput` | Verifies `720dp × 340dp` switches to `NavigationRail` on left edge and `AdaptiveTimePickerDialog` enters compact `TimeInput` fitting inside `340dp` height | 5.320s | **PASSED** |
| `ResponsiveAdaptiveUiTest.testMediumTabletAndExpandedTwoPaneCalendarAnalyticsAndAppearance` | Verifies `980dp × 740dp` Dark mode renders Two-Pane Calendar, Two-Pane Analytics, and Sticky Live Preview beside Appearance Theme Presets | 6.439s | **PASSED** |
| `ResponsiveAdaptiveUiTest.testFoldableBookAndTabletopPosturesRespectHingeGap` | Verifies `760dp × 840dp` Book posture vertical hinge (`370..390dp`) keeps left & right panes cleanly separated outside hinge bounds | 1.160s | **PASSED** |
| `ResponsiveAdaptiveUiTest.testFoldableTabletopPostureSplitsAboveAndBelowHorizontalHinge` | Verifies `720dp × 840dp` Tabletop horizontal hinge (`400..424dp`) places Hero/Forecast above fold and Due queue cleanly below fold | 1.267s | **PASSED** |
| `ResponsiveAdaptiveUiTest.testCameraCutoutWindowInsetsKeepNavigationAndActionsClear` | Dispatches synthetic left/top camera cutout `WindowInsetsCompat` (`140px`, `90px`) and verifies `NavigationRail` and `TopAppBar` actions clear cutout bounds | 2.066s | **PASSED** |

---

## 4. Physical Device Live ADB Matrix Verification (`OnePlus Nord CE EB2101`, Android 13)

- **Tested Live on Hardware (`1080×2400 @ 480dpi`, hardware punch-hole cutout `Rect(0, 0 - 150, 115)`):**
  - Native Portrait (`360×800dp`) Light & Dark modes (`device_01_initial_portrait.png`, `device_08_light_portrait_calendar.png`)
  - Native Landscape (`wm user-rotation lock 1`) & Reverse Landscape (`wm user-rotation lock 3`) verifying symmetric cutout clearance, `NavigationRail`, Two-Pane `Home` / `Analytics` / `Settings` (`device_02`–`device_04`, `device_09`)
  - Live landscape compact `TimeInput` dialog over `Notifications & Sounds` (`device_05_landscape_compact_timepicker.png`)
  - Live Android software IME keyboard on `AddEditTopicSheet` scrolling cleanly to `Save` (`device_06_topics_ime_portrait.png`, `device_06b_topics_ime_scrolled_save.png`)
  - Android 13 3-Button vs. Gestural Navigation overlay switching (`device_07_gestural_nav_portrait.png`)
  - Logcat verified clean of app crashes, ANRs, or SQLite exceptions (`PID=22995`).
- **Not Tested Directly via Standalone Emulator or ADB Display Resize:**
  - Standalone Android Emulator (no AVDs or system images installed in local Android SDK).
  - Direct ADB `wm size` / `wm density` / `settings put system` overrides (blocked by ColorOS 13 `WRITE_SECURE_SETTINGS` / `WRITE_SETTINGS` shell restrictions; covered instead via `DeviceConfigurationOverride` instrumentation and compiled multi-size Compose `@Preview`s).
