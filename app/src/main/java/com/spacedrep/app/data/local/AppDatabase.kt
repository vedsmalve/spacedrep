package com.spacedrep.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.spacedrep.app.data.local.dao.ReviewLogDao
import com.spacedrep.app.data.local.dao.TopicDao
import com.spacedrep.app.data.local.dao.UserSettingsDao
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.local.entity.TopicEntity
import com.spacedrep.app.data.local.entity.UserSettingsEntity

@Database(
    entities = [
        TopicEntity::class,
        UserSettingsEntity::class,
        ReviewLogEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun topicDao(): TopicDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun reviewLogDao(): ReviewLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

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

        /**
         * Version 4:
         * 1. Completely removes legacy `is_premium` monetization column from `user_settings`
         *    via safe table rebuild (preserving user data).
         * 2. Adds per-topic notification customization columns to `tasks`.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_settings_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        user_id TEXT,
                        request_retention REAL NOT NULL,
                        maximum_interval INTEGER NOT NULL,
                        reminder_enabled INTEGER NOT NULL,
                        reminder_hour INTEGER NOT NULL,
                        reminder_minute INTEGER NOT NULL,
                        theme_mode TEXT NOT NULL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO user_settings_new (
                        id, user_id, request_retention, maximum_interval,
                        reminder_enabled, reminder_hour, reminder_minute,
                        theme_mode, created_at, updated_at
                    )
                    SELECT
                        id, user_id, request_retention, maximum_interval,
                        reminder_enabled, reminder_hour, reminder_minute,
                        theme_mode, created_at, updated_at
                    FROM user_settings
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE user_settings")
                db.execSQL("ALTER TABLE user_settings_new RENAME TO user_settings")

                db.execSQL("ALTER TABLE tasks ADD COLUMN topic_reminder_enabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tasks ADD COLUMN topic_reminder_sound TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN topic_reminder_hour INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN topic_reminder_minute INTEGER DEFAULT NULL")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spacedrep.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
