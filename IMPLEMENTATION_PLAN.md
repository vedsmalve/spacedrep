# Practical Implementation Plan: Native Android Spaced Repetition App

**Project Objective:** Build a complete, production-grade, independently developed native Android application with 100% feature parity to Review (`fred.tasks`), powered by original source code.

---

## 1. Complete Feature List
- **Onboarding Carousel:** 4-slide animated walkthrough explaining the forgetting curve, optimum revision, and starting with custom notes, plus quick-start preset inspiration topics.
- **Project Organization:** Multi-course/subject organization, project dropdown filtering, batch move topics to project, "No Project" fallback.
- **Topic Management:** Create, view, edit, delete topics with markdown notes. Single and batch deletion with confirmation.
- **Study & Confidence Rating:** Mark topics studied offline; choose from 4 confidence ratings (Relearn, Hard, Good, Easy) with live next-due preview.
- **Exact FSRS-6 Scheduling:** 21-parameter FSRS-6 algorithm dynamically calculating stability, difficulty, retrievability, and next review date.
- **Mastery Tracking:** 4 progression tiers: Unseen ($\le 1\text{d}$), Learning ($2-6\text{d}$), Developing ($7-21\text{d}$), Mastered ($> 21\text{d}$).
- **Review Calendar:** Interactive monthly calendar visualizing daily review load and day-by-day scheduled topics.
- **Daily Reminders:** Scheduled local morning reminder via `WorkManager` if topics are due.
- **Cloud Backup & Restore:** Complete JSON export/import and offline-first database synchronization.
- **Settings & Theme:** Dark, light, and system theme; configurable Target Retention (80-95%) and Maximum Interval (up to 100 years).
- **Entitlements / Premium:** Test entitlement engine toggling premium capabilities (sync, reminders).

---

## 2. Technology Stack & Tooling
- **Language:** Kotlin 2.0+
- **UI:** Jetpack Compose + Material Design 3
- **Local Storage:** Room Database 2.6+ (SQLite) + Jetpack DataStore Preferences
- **Background Tasks:** AndroidX WorkManager
- **Build System:** Gradle (Kotlin DSL) with Android Gradle Plugin 8.7+
- **JDK:** Java 25 (installed on workstation)

---

## 3. Development Milestones & Phased Execution

```mermaid
flowchart TD
    M1["Milestone 1: Project Scaffolding & Gradle Setup<br/>Build scripts, dependencies, M3 theme, typography"] --> M2
    M2["Milestone 2: FSRS-6 Engine & Unit Tests<br/>21-weight matrix, DSR math, interval calculations"] --> M3
    M3["Milestone 3: Data Layer & Room Database<br/>Entities, DAOs, migrations, reactive query flows"] --> M4
    M4["Milestone 4: Core Presentation & Navigation<br/>Main shell, tab bar, onboarding carousel, FAB"] --> M5
    M5["Milestone 5: Topics & Projects Management<br/>Topic creation, editing, deletion, batch operations"] --> M6
    M6["Milestone 6: Active Study & Confidence Rating<br/>To-Do queue, rating bottom sheet, live preview, celebration"] --> M7
    M7["Milestone 7: Review Calendar & Scheduling<br/>Monthly calendar grid, due date aggregates, day inspector"] --> M8
    M8["Milestone 8: Settings, Algorithm Config & Themes<br/>Retention slider, max interval, dark/light theme"] --> M9
    M9["Milestone 9: Reminders & Backup/Sync<br/>WorkManager notifications, JSON backup/restore"] --> M10
    M10["Milestone 10: Verification & Build Artifacts<br/>Unit tests, integration tests, APK build"]
```

---

## 4. Verification & Testing Strategy
1. **Unit Testing:**
   - Test FSRS calculations against expected values for Again, Hard, Good, Easy.
   - Verify interval clamping and maximum interval limits.
   - Verify mastery status transitions (1, 6, 21 days).
2. **Database Testing:**
   - Verify CRUD operations on `TopicEntity` and `SettingsEntity`.
   - Test reactive updates when topics are marked done.
3. **UI / Integration Testing:**
   - Verify end-to-end user journeys from onboarding to study completion.
