# SpacedRep Complete Feature Inventory

**Application:** SpacedRep (`com.spacedrep.app`)  
**Version:** `1.1.0` (`versionCode = 2`)  
**Date:** November 10, 2026  
**Implementation:** Clean-Room Native Android (Kotlin, Jetpack Compose, Room SQLite, WorkManager)  
**Access Model:** 100% Free & Open (All paywalls, subscriptions, and restrictions removed)

---

## 1. Onboarding & First-Time User Experience
- **F-ONB-01: SpacedRep Onboarding Carousel [Verified]**
  - Page 1: "Welcome to SpacedRep" — "Master any subject with the power of Spaced Repetition. Study smarter, retain longer."
  - Page 2: "The Forgetting Curve" — "Studies show we forget 90% of what we learn within a week if we don't actively reinforce it."
  - Page 3: "Optimal Spaced Repetition" — "SpacedRep calculates the scientifically optimal interval for each topic to guarantee lifelong memory retention."
  - Page 4: "Ready to Begin?" — Inspiration presets (Anatomy, Company Law, Algorithms, Ancient History) to start studying with 1 tap.
- **F-ONB-02: Study Guide & Tutorial Re-access [Verified]**
  - Always re-accessible from Settings -> Help & Guides -> "Study Guide & Tutorial".

---

## 2. Navigation Architecture (4-Destination Balanced Shell & Swipe Pager)
- **F-NAV-01: 4-Tab Balanced Navigation Bar [Verified]**
  - **Tab 1: Home (`Screen.Home`):** Dashboard with today's study workload, live overdue/due counts, quick review launcher, streak counter, 7-day upcoming workload preview, and direct top-right Calendar shortcut.
  - **Tab 2: Topics (`Screen.Tasks`):** Complete topic catalog with instant search, interactive status chips (`All`, `Unseen`, `Learning`, `Developing`, `Mastered`), project selector, and batch multi-select.
  - **Tab 3: Analytics (`Screen.Analytics`):** Deep statistics dashboard with 7 timeframe filters, 52-week activity heatmap with "Last active" badge, rating distribution, mastery stages, workload forecast, and study insights.
  - **Tab 4: Settings (`Screen.Settings`):** Appearance & Personalization (8 presets), Notification categories & sound previews, FSRS-6 algorithm parameters, SAF JSON backup/restore, Privacy & Legal, Developer Credits (`Developed by Ved`), and database management.
- **F-NAV-02: Homepage Horizontal Swipe Navigation (`HorizontalPager`) [Verified]**
  - Smooth left-right gesture swiping between the 4 primary tabs (Home, Topics, Analytics, Settings) without tab switching lag.
  - Bidirectional synchronization between pager state and bottom navigation bar selection.
  - Back handler returning to Home (page 0) before exiting application.
- **F-NAV-03: Calendar Access & Shortcut [Verified]**
  - Accessible directly via the dedicated top-right action icon on the Home screen.
  - Monthly calendar grid with day workload dots, day inspection, and unfiltered review schedules with smooth back navigation to Home.

---

## 3. Topic & Project Management
- **F-TOP-01: Topic Creation & Editing [Verified]**
  - Name, optional Project grouping, optional reference Notes.
  - Soft keyboard padding (`.imePadding()`) and vertical scrolling.
- **F-TOP-02: Project Management [Verified]**
  - Create project on the fly.
  - Rename project across all associated topics with cascade update.
  - Delete project (with option to delete topics or keep them unassigned).
- **F-TOP-03: Multi-Select Batch Operations [Verified]**
  - Long press or tap in multi-select mode to select topics.
  - Batch delete topics with confirmation dialog.
  - Batch move topics to another project.
- **F-TOP-04: Topic Reschedule & Progress Reset [Verified]**
  - Quick chips ("Today", "Tomorrow", "3 Days", "1 Week") to adjust review date.
  - "Reset Progress to Unseen" button with confirmation dialog.
- **F-TOP-05: FSRS Memory Metrics Inspection [Verified]**
  - Inspect current Stability, Difficulty, Review Count, and Next Practice Date.

---

## 4. Spaced Repetition Engine (FSRS-6)
- **F-SCH-01: 21-Parameter Weight Matrix [Verified]**
  - Verified default weights $[w_0 \dots w_{20}]$ matching the reference implementation.
- **F-SCH-02: 4 Feedback Ratings [Verified]**
  - `Again` (1), `Hard` (2), `Good` (3), `Easy` (4).
- **F-SCH-03: Scientifically Validated State Machine [Verified]**
  - First review `Again` $\rightarrow$ `State.LEARNING`.
  - Subsequent review `Again` $\rightarrow$ `State.RELEARNING`.
  - First review `Good` / `Easy` $\rightarrow$ `State.REVIEW`.
- **F-SCH-04: Configurable Target Retention [Verified]**
  - Default $90\%$, adjustable from $80\%$ to $95\%$ via Settings slider.
- **F-SCH-05: Maximum Interval Limit [Verified]**
  - Default $36,500$ days (100 years), user-configurable.

---

## 5. Comprehensive Statistics & Advanced Analytics
- **F-ANA-01: Interactive Timeframe Filtering [Verified]**
  - Filter across Today, 7 Days, 30 Days, 90 Days, 6 Months, 1 Year, All Time.
- **F-ANA-02: GitHub-Style Study Activity Heatmap with Authoritative Activity Date [Verified]**
  - Authoritative calculation of most recent actual activity date strictly from historical `review_logs` ($\le \text{now}$).
  - "Last active: [date]" pill badge prominently displayed in the heatmap card header.
  - 52-week weekday-aligned grid (Mon–Sun columns) with "M", "W", "F" row labels and auto-scroll to the current week.
  - Empty cell displayed for today if no review has occurred yet; informative empty state when 0 total reviews exist.
  - 5-level intensity gradient and interactive day inspection card showing date and review count on tap.
- **F-ANA-03: Recall Rating Analytics [Verified]**
  - Counts and percentages for Again, Hard, Good, Easy with multi-segment proportional bar.
- **F-ANA-04: Topic Mastery Distribution [Verified]**
  - Breakdown across Unseen ($\le 1\text{d}$), Learning ($2-6\text{d}$), Developing ($7-21\text{d}$), Mastered ($>21\text{d}$).
- **F-ANA-05: Workload Forecast (Next 7 & 30 Days) [Verified]**
  - Visual projection of upcoming review volume based on actual practice dates.
- **F-ANA-06: Project Performance Comparison [Verified]**
  - Comparison of topic count, mastery %, and review volume per project.
- **F-ANA-07: Habit & Consistency Metrics [Verified]**
  - Current streak, longest streak, active study days, average daily/weekly reviews, and best weekday.
- **F-ANA-08: Automated Study Insights [Verified]**
  - Data-derived observations: Retention alerts, Leech warnings, Workload spike notifications, and Habit trends.

---

## 6. Customized Reminders, Sounds & System Insets
- **F-NOT-01: Independent Notification Categories [Verified]**
  - Separate controls for **Daily Study Summary**, **General Study Reminders**, and **Topic-Specific Reminders**.
  - Independent toggles, preferred `HH:MM` schedules, vibration flags, and importance levels per category.
- **F-NOT-02: Bundled Original Sound Presets & Previews [Verified]**
  - 6 choices: `Default`, `Soft bell`, `Gentle chime`, `Digital`, `Subtle notification`, and `Silent` (with bundled local WAV assets in `res/raw/`).
  - Built-in audio preview player inside Notification Settings and Topic Editor before selection.
  - Per-topic reminder enable toggle, custom time, and per-topic sound override respected via Android notification channels.
- **F-NOT-03: Boot, App Update & Timezone Rescheduling [Verified]**
  - `ReminderBootReceiver` + DST-aware `ZonedDateTime` delay calculation via WorkManager with zero exact-alarm permissions.
- **F-NOT-04: Android 13+ Notification Permission & Channel Settings [Verified]**
  - Runtime permission launcher (`POST_NOTIFICATIONS`) + direct shortcut to Android System Channel Settings with transparent channel immutability guidance.
- **F-SYS-01: Edge-to-Edge & System Bars [Verified]**
  - `enableEdgeToEdge()` enabled; adaptive Light/Dark system bar icons across all 8 theme presets.

---

## 7. Data Mobility, Backups & Privacy Control
- **F-DAT-01: Secure SAF JSON File Export [Verified]**
  - Versioned (`version = 2`) portable `.json` export via Android Storage Access Framework (`CreateDocument`) avoiding global clipboard leakage.
- **F-DAT-02: Transactional Atomic Restore & Validation [Verified]**
  - Restores v1 & v2 backups via `OpenDocument` or paste inside `AppDatabase.withTransaction`, enforcing 10 MB payload guard, foreign-key pre-verification, rating/state/difficulty clamping, and non-future timestamp validation.
- **F-DAT-03: Complete Local Data Deletion [Verified]**
  - "Delete All Local Study Data" action with confirmation dialog erasing topics, logs, settings, appearance, and reminder configs.

---

## 8. 100% Free, Non-Monetized & Ad-Free Architecture
- **F-FRE-01: Zero Monetization or Paywalls [Verified]**
  - Completely free for all students and lifelong learners.
  - Zero advertisements, zero subscriptions, zero in-app purchases, zero UPI/donation flows, zero QR payment gateways, and zero `is_premium` gating columns.

---

## 9. Appearance & Personalization System
- **F-THM-01: 8 Original Theme Presets [Verified]**
  - `Productive`, `Minimal`, `Matrix`, `AMOLED`, `Ocean`, `Forest`, `Sunset`, and `Material You` (Android 12+ wallpaper dynamic colors), each supporting System, Always Light, and Always Dark brightness modes.
- **F-THM-02: Accents, Typography Scale & Layout Density [Verified]**
  - 8 accessible accent swatches, Dynamic Color toggle, 4 font scaling presets (`Small`, `Default`, `Large`, `Extra Large`), `Comfortable` / `Compact` density, Reduced Animations, Haptic Feedback toggle, live preview card, and Restore Defaults.

---

## 10. Retrospective Scheduling, Review History & Legal Readiness
- **F-RET-01: Historical Revision Date Picker [Verified]**
  - Integrated "Date last revised" field in Add Topic modal (default Today), DST-safe noon normalization, quick chips (`Today`, `Yesterday`, `1 Week Ago`, `Not revised yet`), and `DatePickerDialog` blocking future dates.
- **F-RET-02: Authentic FSRS Initialization & Zero Fake Logs [Verified]**
  - Initializes $S_0(\text{Good}) = 3.2602$ and $D_0(\text{Good}) = 4.88$ anchored to the historical revision date without creating fabricated review logs.
- **F-RET-03: Per-Topic & Global Review History [Verified]**
  - Live review log inspection inside Topic Edit sheets and dedicated Review History modal from Analytics.
- **F-LEG-01: Privacy Policy, Terms, Open-Source Licenses & Credits [Verified]**
  - In-app `Settings -> Privacy & Legal` suite + responsive HTML pages in `docs/legal/` + `Developed by Ved` credits footer with `mailto:vedsmalve@yahoo.com`.

---

## 11. OWASP MASVS Mobile Security Hardening
- **F-SEC-01: Cleartext Traffic Disabled (`usesCleartextTraffic="false"` & `network_security_config.xml`) [Verified]**
- **F-SEC-02: Scoped Cloud Backup & Data Extraction (`backup_rules.xml` & `data_extraction_rules.xml`) [Verified]**
- **F-SEC-03: Permission Minimization (No `SCHEDULE_EXACT_ALARM`, boot receiver `exported="false"` allowlisted) [Verified]**
- **F-SEC-04: Production Release R8 Minification, Resource Shrinking & Log Stripping (`isMinifyEnabled = true`) [Verified]**
- **F-SEC-05: Conditional Untracked Signing Hook (`keystore.properties`) & Zero Hardcoded Secrets [Verified]**
