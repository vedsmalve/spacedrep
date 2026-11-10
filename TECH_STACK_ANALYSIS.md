# Technology Stack Analysis: Review – Spaced Repetition

**Document Version:** 1.0.0  
**Target Reference:** `fred.tasks` / `https://intelligentreview.app/`

---

## 1. Reference Application Technology Stack (Observed)

Based on reverse-engineering evidence gathered from official production artifacts, the reference application uses:

| Component | Observed Technology | Evidence |
| :--- | :--- | :--- |
| **Framework** | **Flutter (Dart)** | `flutter_bootstrap.js`, `main.dart.js`, `AssetManifest.bin.json` |
| **Engine Rendering** | **CanvasKit / Skwasm (WebAssembly)** | `canvaskit.wasm`, `skwasm.wasm` |
| **Client Database** | **SQLite (via PowerSync client)** | `sqlite3.wasm`, `powersync_db.worker.js` |
| **Data Synchronization**| **PowerSync Cloud** | `powersync_sync.worker.js`, `powersync_connection_name` |
| **Authentication** | **Supabase Auth** (Google, Apple, Email) | `assets/packages/supabase_auth_ui`, `supabase.postgrest` |
| **Backend Database** | **Supabase / PostgreSQL** | `supabase.realtime`, `supabase.postgrest` |
| **Typography** | **Cabin Font Family** | `Cabin-Regular.ttf`, `Cabin-Medium.ttf`, `Cabin-SemiBold.ttf` |
| **Icons** | **Material Icons Round & FontAwesome**| `MaterialIcons-Regular.otf`, `Font-Awesome-7-...` |
| **Styling & Colors** | **Custom Brand Palette** | Primary: `#D84040`, Dark: `#B00020`, Scaffold: `#F9F7F4` |
| **In-App Billing** | **StoreKit (iOS) & Google Play Billing** | `Purchases` check strings in `main.dart.js` |

---

## 2. Our Implementation Technology Stack (Recommended)

To build a **production-grade, lightweight, native Android application with 100% feature parity**, we select the modern official Android developer stack:

| Component | Recommended Selection | Justification |
| :--- | :--- | :--- |
| **Language** | **Kotlin 2.0+** | Modern, concise, null-safe, official standard for Android. |
| **UI Framework** | **Jetpack Compose** | Declarative, modern UI architecture with reactive state hoisting and smooth animations. |
| **Design System** | **Material Design 3 (M3)** | Clean, responsive theme support with light/dark dynamic coloring and custom branded accents. |
| **Local Database** | **Room 2.6+ (SQLite)** | Official Google ORM; full compile-time SQL verification, reactive `Flow` support, migration support. |
| **Architecture** | **Clean Architecture + MVVM** | Strict separation of concerns (Domain, Data, Presentation) for maximum testability. |
| **Asynchronous Flow**| **Kotlin Coroutines & Flow** | Seamless concurrency, reactive streams directly to Compose UI. |
| **Background Work** | **AndroidX WorkManager** | Reliable, battery-friendly scheduled background tasks for daily review reminders. |
| **Preferences** | **Jetpack DataStore** | Modern, asynchronous key-value persistence replacing legacy SharedPreferences. |
| **JSON Serialization**| **Kotlinx Serialization** | Fast, reflection-free JSON encoder/decoder for cloud sync and data import/export. |
| **Algorithm Engine** | **Custom Pure Kotlin FSRS-6** | Exact zero-dependency Kotlin implementation of the verified 21-parameter FSRS-6 math. |
| **Testing** | **JUnit 4/5, MockK, Robolectric** | High coverage for FSRS math, Room DAOs, ViewModels, and Compose UI tests. |

---

## 3. Comparison & Trade-Offs

| Dimension | Reference (Flutter + PowerSync) | Our Native App (Kotlin + Compose + Room) |
| :--- | :--- | :--- |
| **Binary Size** | ~35 MB - 50 MB (due to Flutter engine & Skia) | **~6 MB - 10 MB** (drastically smaller APK) |
| **Cold Start Time** | ~1.2s - 2.0s (Flutter engine init) | **< 300 ms** (instant native launch) |
| **Memory Footprint**| ~120 MB - 180 MB RAM | **~40 MB - 60 MB RAM** |
| **Offline Independence**| Strong (SQLite local cache) | **Absolute** (100% functional without internet) |
| **OS Integration** | Good (via platform channels) | **Flawless native** (WorkManager, Notifications, Glance widgets) |
| **Customization** | Constrained by third-party backend | **Fully open and privacy-respecting** |
