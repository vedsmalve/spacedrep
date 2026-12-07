# Architecture Design: Native Android Spaced Repetition App

**Document Version:** 1.0.0  
**Design Pattern:** Clean Architecture + Model-View-ViewModel (MVVM) + Unidirectional Data Flow (UDF)

---

## 1. Architectural Layers

The application is structured into three cleanly decoupled layers:

```
┌─────────────────────────────────────────────────────────────┐
│                     PRESENTATION LAYER                      │
│   Jetpack Compose UI Screens, Components, Navigation        │
│   ViewModels (StateFlow, UI State, Event Handlers)          │
└──────────────────────────────┬──────────────────────────────┘
                               │ Observes UI State / Sends Events
┌──────────────────────────────▼──────────────────────────────┐
│                        DOMAIN LAYER                         │
│   Pure Kotlin Data Models (Topic, Project, ReviewLog)       │
│   FSRS-6 Algorithm Engine (FsrsScheduler, WeightMatrix)     │
│   Use Cases / Business Logic Interactors:                   │
│   • CalculateNextReviewUseCase                              │
│   • RecordReviewRatingUseCase                               │
│   • GetDueTopicsUseCase                                     │
│   • ManageProjectsUseCase                                   │
│   • ComputeMasteryStatsUseCase                              │
└──────────────────────────────┬──────────────────────────────┘
                               │ Calls Repository Interfaces
┌──────────────────────────────▼──────────────────────────────┐
│                         DATA LAYER                          │
│   Room Database (TopicDao, SettingsDao, ReviewLogDao)       │
│   DataStore Preferences (Theme, Entitlements, Auth)         │
│   WorkManager Schedulers (DailyReminderWorker)              │
│   Cloud Sync Provider Interface (Import/Export, REST/Sync)  │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Unidirectional Data Flow (UDF)

```mermaid
sequenceDiagram
    participant User
    participant ComposeUI as Compose UI Screen
    participant VM as ViewModel
    participant UC as UseCase (Domain)
    participant FSRS as FSRS Engine
    participant Repo as TopicRepository
    participant DB as Room Database

    User->>ComposeUI: Taps "Mark task done" & selects "Good" (Rating 3)
    ComposeUI->>VM: onEvent(TopicEvent.SubmitReview(topicId, Rating.GOOD))
    VM->>UC: recordReview(topicId, Rating.GOOD, currentTime)
    UC->>Repo: getTopic(topicId)
    Repo-->>UC: Topic
    UC->>FSRS: computeNextReview(topic, Rating.GOOD, targetRetention, maxInterval)
    FSRS-->>UC: UpdatedTopic (new S, new D, new nextPracticeDate, state=Review)
    UC->>Repo: updateTopic(updatedTopic)
    UC->>Repo: insertReviewLog(reviewLog)
    Repo->>DB: SQL UPDATE tasks ... & INSERT INTO review_logs ...
    DB-->>Repo: Flow emits updated list
    Repo-->>VM: Flow<List<Topic>> emits
    VM-->>ComposeUI: UIState updated (Topic removed from To-Do, count decremented)
    ComposeUI-->>User: Checkbox animation & shows next task or "All done!"
```

---

## 3. Package Structure

```
app/src/main/java/com/spacedrep/app/
│
├── core/
│   ├── algorithm/           # Pure Kotlin FSRS-6 math engine
│   │   ├── FsrsEngine.kt
│   │   ├── FsrsWeights.kt
│   │   └── FsrsModels.kt
│   ├── common/              # DateTime utilities, Extensions, Dispatchers
│   └── theme/               # Material 3 ColorScheme, Typography, Theme.kt
│
├── data/
│   ├── local/               # Room database, Entities, DAOs, TypeConverters
│   │   ├── AppDatabase.kt
│   │   ├── dao/
│   │   │   ├── TopicDao.kt
│   │   │   └── SettingsDao.kt
│   │   └── entity/
│   │       ├── TopicEntity.kt
│   │       ├── SettingsEntity.kt
│   │       └── ReviewLogEntity.kt
│   ├── preferences/         # DataStore preferences repository
│   ├── repository/          # Repository implementations
│   └── sync/                # Cloud backup, JSON Import/Export
│
├── domain/
│   ├── model/               # Immutable domain models (Topic, Rating, State, etc.)
│   ├── repository/          # Repository interfaces
│   └── usecase/             # Business logic interactors
│       ├── CalculateReviewUseCase.kt
│       ├── GetDueTopicsUseCase.kt
│       └── ScheduleReminderUseCase.kt
│
├── presentation/
│   ├── navigation/          # Jetpack Navigation Compose routes & graphs
│   ├── components/          # Reusable Compose widgets (cards, pills, buttons)
│   ├── screens/
│   │   ├── onboarding/      # Onboarding carousel screen
│   │   ├── home/            # Home dashboard, streak, study load hero card & workload
│   │   ├── tasks/           # Catalog of all topics, filters, search, edit & review
│   │   ├── analytics/       # 52-week activity heatmap, recall stats, retention metrics
│   │   ├── calendar/        # Monthly review calendar & scheduled revisions
│   │   ├── settings/        # Themes, algorithm settings, notifications, backup & data
│   │   └── about/           # About & Support screen, developer attribution, UPI config
│   └── MainActivity.kt      # Single Activity entry point & SpacedRepSplashScreen
│
└── service/
    └── notification/        # WorkManager DailyReminderWorker & NotificationHelper
```

---

## 4. Background Scheduling & WorkManager

- **Worker:** `DailyReminderWorker : CoroutineWorker(context, params)`
- **Trigger Strategy:** Periodic work request configured to fire daily at the user's selected hour (default: 09:00 AM).
- **Notification Channel:** `study_reminders_channel` with importance `HIGH` and vibration.
- **Battery & Device Restarts:** `RECEIVE_BOOT_COMPLETED` broadcast receiver reschedules the WorkManager task on device reboot.
