# Feature Parity Matrix: Reference vs SpacedRep Implementation

**Target Application:** Review – Spaced Repetition (`fred.tasks` / [intelligentreview.app](https://intelligentreview.app/))  
**Our Application:** SpacedRep Native Android (`com.spacedrep.app`)  
**Audit & Verification Date:** November 10, 2026  
**Build Artifact:** `app/build/outputs/apk/debug/SpacedRep-debug.apk` (18,908,379 bytes / ~18.0 MiB) & `SpacedRep-release.apk` (2,128,514 bytes / ~2.0 MiB R8 minified), Platform Android 8.0–15 (`minSdk 26`, `targetSdk 35`)  
**Testing Status:** Tested & Verified on Physical Device (OnePlus Nord CE, Android 13)

---

## Status Classification Legend
- 🟢 **Fully Implemented & Verified**: Complete functional, behavioral, and mathematical parity, plus advanced capabilities beyond the reference.
- 🟡 **Partially Working**: Feature exists with minor deviations.
- 🟠 **Present in UI but Non-Functional**: Visual component present without underlying service/event wiring.
- 🔴 **Missing**: Feature not yet implemented.

---

## Feature Comparison Matrix

| Domain | Original Feature (`fred.tasks`) | SpacedRep Enhanced Implementation | Status |
| :--- | :--- | :--- | :---: |
| **Pricing / Paywall** | Paid subscriptions for sync, reminders, and advanced tools | **100% Free & Open**: All paywalls, locks, and restrictions removed | 🟢 Superior Parity |
| **Branding & Identity** | Proprietary "Review" branding | Unique **SpacedRep** brand with modern vector logo & deep slate identity | 🟢 Complete Parity |
| **Onboarding** | 4-step onboarding carousel with forgetting curve | Animated horizontal pager with custom vector graphics & domain presets | 🟢 Fully Verified |
| **Onboarding Re-visit**| Re-access guide from Settings | Re-accessible under Settings $\rightarrow$ Help & Guides $\rightarrow$ "Study Guide" | 🟢 Fully Verified |
| **Navigation** | 3-tab layout (Tasks, To-do, Settings) | **4-Tab Navigation with Horizontal Swipe Navigation (`HorizontalPager`)**: Home, Topics, Analytics, Settings; Calendar accessible via top action | 🟢 Superior Parity |
| **Due Task Badging** | To-Do tab count badge | Live `BadgedBox` badge on Home tab displaying count of due topics | 🟢 Fully Verified |
| **Topic Management** | Add Topic (Name, Project, Notes) | ModalBottomSheet with autofocused name, project picker, notes, IME padding | 🟢 Fully Verified |
| **Topic Management** | Edit topic details | Edit Topic modal bottom sheet with prefilled entity state | 🟢 Fully Verified |
| **Topic Management** | Single topic deletion | Single delete with Material 3 AlertDialog confirmation | 🟢 Fully Verified |
| **Topic Management** | Multi-select batch deletion | Contextual top bar with "Delete N topics?" confirmation dialog | 🟢 Fully Verified |
| **Topic Management** | Multi-select batch move | Contextual top bar with "Move to project" dialog and SQL batch update | 🟢 Fully Verified |
| **Topic Management** | Multi-select checkbox click | Tapping card/checkbox in multi-select mode toggles selection | 🟢 Fully Verified |
| **Topic Management** | Reschedule & Reset | Quick reschedule chips ("Today", "Tomorrow", "3d", "1w") & "Reset to Unseen" | 🟢 Fully Verified |
| **Project System** | Optional project grouping | First-class project grouping, distinct project listing, reactive counts | 🟢 Fully Verified |
| **Project System** | Project filter dropdown | Interactive dropdown menu to filter workspace to specific project | 🟢 Fully Verified |
| **Project System** | Project mastery progress bar | Segmented multi-color progress card (Mastered, Developing, Learning, Unseen %) | 🟢 Superior Parity |
| **Project System** | Project management | Rename project across all topics or delete project (cascade or unassign) | 🟢 Superior Parity |
| **Search & Filters** | Instant search & Status filters | Real-time debounced search + interactive horizontal filter chips on dashboard | 🟢 Superior Parity |
| **Sorting** | Sort by A-Z, Due Date, Created Date | Sort & Filter bottom sheet supporting all 3 sorting modes | 🟢 Fully Verified |
| **Confidence Rating** | 4 ratings: Relearn, Hard, Good, Easy | 4 distinct Material cards with exact color accents & descriptions | 🟢 Fully Verified |
| **Due Date Preview** | Real-time interval preview | Real-time FSRS projection displayed below each rating button | 🟢 Fully Verified |
| **Study Sessions** | Sequential study flow | "Start Review Session" button launching continuous review flow | 🟢 Fully Verified |
| **Empty States** | Celebratory "All Done" state | Celebratory card with dynamic messages (Zero pending vs Filter mismatch) | 🟢 Fully Verified |
| **Spaced Repetition** | Exact FSRS-6 with 21 weights | Pure Kotlin FSRS-6 engine with verified weight matrix $[w_0 \dots w_{20}]$ | 🟢 Fully Verified |
| **Scheduling Logic** | First-review state transition | First review `Again` $\rightarrow$ `State.LEARNING`, subsequent $\rightarrow$ `State.RELEARNING` | 🟢 Fully Verified |
| **Algorithm Limits** | Configurable Retention & Max Interval | Settings slider adjusting $80\%-95\%$ retention; max interval 1-36,500 days | 🟢 Fully Verified |
| **Memory Inspection** | Inspect FSRS stability & difficulty | FSRS Memory Statistics card in Edit sheet displaying exact stability/difficulty | 🟢 Superior Parity |
| **Review Calendar** | Monthly calendar with daily topic list | Monthly calendar grid with day workload dots and unfiltered daily lists | 🟢 Fully Verified |
| **Due Badges** | Overdue badges ("X days overdue") | Relative date formatting matching reference application strings | 🟢 Fully Verified |
| **Daily Reminders** | Morning notification for due topics | AndroidX WorkManager `DailyReminderWorker` periodic daily job | 🟢 Fully Verified |
| **Test Notification** | Verification trigger | "Send Test Reminder" button in Settings to verify notification delivery | 🟢 Superior Parity |
| **Notification Perms**| Android 13+ runtime permission | Runtime permission launcher (`POST_NOTIFICATIONS`) on reminder toggle | 🟢 Fully Verified |
| **Activity Heatmap** | Absent in reference app | **GitHub-style 52-week theme-aware heatmap**: Authoritative "Last active: [date]" strictly from `review_logs`, Mon–Sun weekday alignment, empty state, DST/TZ-safe | 🟢 Superior Parity |
| **Historical Trends** | Absent in reference app | **14-day review & retention trend graph** + Today/7D/Due/Overdue strips | 🟢 Superior Parity |
| **Rating & Mastery** | Basic stats / Absent | **Confidence breakdown & mastery progression** + Per-topic & global Review History | 🟢 Superior Parity |
| **Workload Forecast**| Absent in reference app | **7-day & 30-day projected review queue** explicitly distinguished from recorded data | 🟢 Superior Parity |
| **Project Analytics**| Absent in reference app | **Project performance comparison table** with mastery bars and review volume | 🟢 Superior Parity |
| **Study Insights** | Absent in reference app | **Data-driven performance insights** (retention alerts, leeches, workload spikes) | 🟢 Superior Parity |
| **Notifications** | Fixed morning reminder | **3 independent categories + 6 bundled/default sounds with live preview**, vibration, importance, per-topic custom sound & time, boot/timezone receiver | 🟢 Superior Parity |
| **Backup & Restore** | Cloud sync (paid) | **Secure SAF `.json` file export & atomic transactional restore** with size/FK/bounds guards | 🟢 Superior Parity |
| **Themes & Look** | Dark, Light, System theme | **8 original Theme Presets** (Minimal, Matrix, Productive, AMOLED, Ocean, Forest, Sunset, Material You) + accents, font scaling, density, reduced motion, haptics, live preview | 🟢 Superior Parity |
| **System Bars** | Edge-to-Edge window insets | `enableEdgeToEdge()`, night themes, responsive centered tablet/landscape containers | 🟢 Fully Verified |
| **Monetization** | Paid subscriptions | **100% Free & Ad-Free**: All monetization, donations, UPI, QR, ads & paywalls completely eliminated | 🟢 Superior Parity |
| **Retrospective Sched**| Topic creation fixed to today | **Retrospective topic scheduling** ("Date last revised", past/unseen options, authentic FSRS anchoring, 0 fake logs) | 🟢 Superior Parity |
| **Privacy & Play Docs**| Missing/Minimal | **In-app Privacy Policy, Terms, OSS Licenses**, `docs/legal/` HTML pages, `Developed by Ved` footer & Play Checklist | 🟢 Superior Parity |
| **Security & Privacy** | Cleartext permitted, unmanaged backup | **OWASP MASVS Compliant**: Cleartext blocked, scoped backup/DataStore rules, no exact alarms, R8 minification, transactional import sanitization | 🟢 Superior Parity |
| **Release Package** | Generic debug APK | `SpacedRep-debug.apk`, `SpacedRep-release.apk`, & `SpacedRep-release.aab` (R8 minified) | 🟢 Fully Verified |
