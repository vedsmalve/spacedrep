# SpacedRep Database Schema & Data Architecture

**Application:** SpacedRep (`com.spacedrep.app`)  
**Database File:** `spacedrep.db`  
**Current Version:** 4  
**ORM Framework:** Android Room (SQLite) 2.6.1 + KSP (`exportSchema = true`)  
**Date:** November 10, 2026

---

## 1. Database Overview & Migration History

SpacedRep persists all study topics, user settings, and historical review logs in an offline-first SQLite database. Theme and Notification Category customizations reside in Jetpack DataStore (`spacedrep_appearance.preferences_pb` and `spacedrep_notifications.preferences_pb`).

### Schema Migration History
- **Version 1 (Initial Build):** Standard tables `tasks`, `user_settings`, and initial `review_logs`.
- **Version 2 (Analytics & Statistics Upgrade):** Enhanced `review_logs` with denormalized project keys, elapsed review intervals, state transition trackers, and session grouping to support real-time querying without expensive joins.
- **Version 3 (Retrospective Topic Scheduling):** Added `initial_revision_date` column to `tasks` table to store the historical date a topic was first studied/revised.
- **Version 4 (Monetization Removal & Per-Topic Reminders):** Safely rebuilt `user_settings` table to remove legacy `is_premium` column (preserving existing retention, reminder, and theme settings), and added `topic_reminder_enabled`, `topic_reminder_sound`, `topic_reminder_hour`, and `topic_reminder_minute` columns to `tasks`.

```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE review_logs ADD COLUMN project TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE review_logs ADD COLUMN elapsed_days INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE review_logs ADD COLUMN previous_state INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE review_logs ADD COLUMN new_state INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE review_logs ADD COLUMN session_id TEXT DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_review_logs_project ON review_logs(project)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN initial_revision_date INTEGER DEFAULT NULL")
    }
}
```

---

## 2. Table Specifications

### Table 1: `tasks` (Study Topics)

Stores the core topic definitions and FSRS-6 spaced repetition memory parameters.

| Column Name | SQLite Type | Nullable | Default | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `TEXT` (UUID) | No | Primary Key | Unique topic identifier |
| `name` | `TEXT` | No | - | Topic title/name |
| `project` | `TEXT` | Yes | `NULL` | Associated project/subject name (or `null` for "No Project") |
| `notes` | `TEXT` | Yes | `NULL` | Markdown or reference study notes |
| `stability` | `REAL` | No | `0.0` | Current FSRS memory stability $S$ (in days) |
| `difficulty` | `REAL` | No | `0.0` | Current FSRS difficulty $D$ (scale 1.0 - 10.0) |
| `elapsed_days` | `INTEGER` | No | `0` | Days elapsed between previous two reviews |
| `scheduled_days`| `INTEGER` | No | `0` | Assigned interval in days until next review |
| `state` | `INTEGER` | No | `0` | FSRS State: `0=Unseen`, `1=Learning`, `2=Review`, `3=Relearning` |
| `review_count` | `INTEGER` | No | `0` | Total completed review sessions for this topic |
| `last_review` | `INTEGER` | Yes | `NULL` | Epoch milliseconds of the last review |
| `initial_revision_date` | `INTEGER` | Yes | `NULL` | Epoch milliseconds of the historical initial study/revision date |
| `next_practice_date` | `INTEGER` | No | - | Epoch milliseconds when topic is next due |
| `created_at` | `INTEGER` | No | `now` | Creation timestamp |
| `updated_at` | `INTEGER` | No | `now` | Modification timestamp |
| `user_id` | `TEXT` | Yes | `NULL` | Optional local account reference |
| `topic_reminder_enabled` | `INTEGER` | No | `1` (true) | Enable due reminder alert for this topic |
| `topic_reminder_sound` | `TEXT` | Yes | `NULL` | Optional per-topic sound key override (`NULL` = inherit category default) |
| `topic_reminder_hour` | `INTEGER` | Yes | `NULL` | Optional custom trigger hour `0..23` (`NULL` = category default) |
| `topic_reminder_minute` | `INTEGER` | Yes | `NULL` | Optional custom trigger minute `0..59` (`NULL` = category default) |

**Indexes on `tasks`:**
- `index_tasks_next_practice_date`: Accelerated To-Do and calendar queries.
- `index_tasks_project`: Fast grouping and project filters.
- `index_tasks_state`: Direct status queries (Unseen, Learning, Developing, Mastered).

---

### Table 2: `review_logs` (Review Logs & Analytics)

Captures every single completed spaced repetition review event. Powers the heatmap, streak tracking, rating distributions, and performance insights.

| Column Name | SQLite Type | Nullable | Default | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `TEXT` (UUID) | No | Primary Key | Unique log event identifier |
| `task_id` | `TEXT` (UUID) | No | FK -> `tasks.id` | Associated topic (Cascade delete) |
| `project` | `TEXT` | Yes | `NULL` | Project at time of review (for instant grouping) |
| `rating` | `INTEGER` | No | - | Rating selected: `1=Again`, `2=Hard`, `3=Good`, `4=Easy` |
| `stability` | `REAL` | No | - | Computed memory stability after this review |
| `difficulty` | `REAL` | No | - | Computed difficulty after this review |
| `scheduled_days`| `INTEGER` | No | - | Interval assigned to topic by this review |
| `elapsed_days` | `INTEGER` | No | `0` | Days elapsed since previous review |
| `previous_state`| `INTEGER` | No | `0` | State prior to this review |
| `new_state` | `INTEGER` | No | `0` | Resulting state after this review |
| `session_id` | `TEXT` | Yes | `NULL` | Optional review session batch identifier |
| `review_date` | `INTEGER` | No | `now` | Epoch milliseconds of the review event |

**Indexes on `review_logs`:**
- `index_review_logs_task_id`: Topic history lookups.
- `index_review_logs_review_date`: Fast timeframe and heatmap bucketing.
- `index_review_logs_project`: High-speed project performance queries.

---

### Table 3: `user_settings`

Persists user preferences, reminders, algorithm parameters, and theme state.

| Column Name | SQLite Type | Nullable | Default | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `TEXT` | No | Primary Key | Fixed ID `"default_settings"` |
| `user_id` | `TEXT` | Yes | `NULL` | Cloud sync user ID |
| `request_retention`| `REAL` | No | `0.90` | Target retention probability ($80\% - 95\%$) |
| `maximum_interval` | `INTEGER` | No | `36500` | Maximum interval limit in days |
| `reminder_enabled` | `INTEGER` | No | `0` (false) | Daily study notification toggle |
| `reminder_hour` | `INTEGER` | No | `9` | Notification trigger hour (0-23) |
| `reminder_minute` | `INTEGER` | No | `0` | Notification trigger minute (0-59) |
| `theme_mode` | `TEXT` | No | `"SYSTEM"` | `"SYSTEM"`, `"LIGHT"`, or `"DARK"` |
| `created_at` | `INTEGER` | No | `now` | Record creation timestamp |
| `updated_at` | `INTEGER` | No | `now` | Record modification timestamp |

---

## 3. Data Protection, Backup Rules & Sanitization

### Scoped Cloud Backup & Data Extraction
In accordance with OWASP MASVS recommendations and Android 12+ data protection policies, SpacedRep enforces strict backup whitelisting:
- **Android 12+ (`res/xml/data_extraction_rules.xml`):** Exclusively whitelists `database/spacedrep.db`, `sharedpref/spacedrep_prefs.xml`, and `file/datastore` for cloud and device transfers.
- **Android 11 & Below (`res/xml/backup_rules.xml`):** Whitelists only the SQLite database, shared preferences, and DataStore files.
- Cache, external directories, and runtime temporary storage are strictly excluded from automated cloud extraction.

### Defensive Import Sanitization & Transactional Integrity
When restoring from local JSON backups (version 1 or 2) via `TopicRepositoryImpl`:
- **Atomic SQLite Transaction:** Executed inside `AppDatabase.withTransaction`, rolling back completely if any write fails.
- **Size & DoS Bounding:** Rejects payloads exceeding `10 MB`, `10,000` topics, or `100,000` logs prior to DB writes; limits topic names/projects to `250` chars and notes to `10,000` chars.
- **Foreign-Key Pre-Validation:** Filters orphaned `reviewLogs` whose `taskId` matches neither existing nor imported topics.
- **Rating & State Clamping:** Clamps ratings (`1..4`), task states (`0..3`), difficulty (`0.0..10.0`), non-negative finite stability (`>= 0.0`), and rejects future timestamps (`<= System.currentTimeMillis()` + 1d tolerance).
