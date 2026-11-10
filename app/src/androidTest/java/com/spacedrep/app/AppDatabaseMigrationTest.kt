package com.spacedrep.app

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spacedrep.app.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    private lateinit var context: Context
    private val testDbName = "migration_test_spacedrep.db"

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(testDbName)
    }

    @After
    fun cleanup() {
        context.deleteDatabase(testDbName)
    }

    @Test
    fun migrateV1ThroughV4PreservesAllTopicsLogsAndDropsIsPremium() = runBlocking {
        // 1. Manually create exact v1 SQLite database and insert legacy records
        val v1Callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tasks (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        project TEXT,
                        notes TEXT,
                        stability REAL NOT NULL,
                        difficulty REAL NOT NULL,
                        elapsed_days INTEGER NOT NULL,
                        scheduled_days INTEGER NOT NULL,
                        state INTEGER NOT NULL,
                        review_count INTEGER NOT NULL,
                        last_review INTEGER,
                        next_practice_date INTEGER NOT NULL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL,
                        user_id TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_next_practice_date ON tasks(next_practice_date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_project ON tasks(project)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_state ON tasks(state)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS review_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        task_id TEXT NOT NULL,
                        rating INTEGER NOT NULL,
                        stability REAL NOT NULL,
                        difficulty REAL NOT NULL,
                        scheduled_days INTEGER NOT NULL,
                        review_date INTEGER NOT NULL,
                        FOREIGN KEY(task_id) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_review_logs_task_id ON review_logs(task_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_review_logs_review_date ON review_logs(review_date)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_settings (
                        id TEXT NOT NULL PRIMARY KEY,
                        user_id TEXT,
                        request_retention REAL NOT NULL,
                        maximum_interval INTEGER NOT NULL,
                        reminder_enabled INTEGER NOT NULL,
                        reminder_hour INTEGER NOT NULL,
                        reminder_minute INTEGER NOT NULL,
                        theme_mode TEXT NOT NULL,
                        is_premium INTEGER NOT NULL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(testDbName)
                .callback(v1Callback)
                .build()
        )
        val v1Db = helper.writableDatabase
        v1Db.execSQL(
            """
            INSERT INTO tasks (id, name, project, notes, stability, difficulty, elapsed_days, scheduled_days, state, review_count, last_review, next_practice_date, created_at, updated_at, user_id)
            VALUES ('t1', 'Quantum Mechanics', 'Physics', 'Wave equation', 4.5, 5.2, 2, 5, 2, 2, 1700000000000, 1700400000000, 1699000000000, 1700000000000, NULL)
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            INSERT INTO review_logs (id, task_id, rating, stability, difficulty, scheduled_days, review_date)
            VALUES ('l1', 't1', 3, 4.5, 5.2, 5, 1700000000000)
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            INSERT INTO user_settings (id, user_id, request_retention, maximum_interval, reminder_enabled, reminder_hour, reminder_minute, theme_mode, is_premium, created_at, updated_at)
            VALUES ('default_settings', NULL, 0.88, 1000, 1, 8, 30, 'DARK', 1, 1699000000000, 1700000000000)
            """.trimIndent()
        )
        v1Db.close()
        helper.close()

        // 2. Open with Room v4 and all migrations (1 -> 2 -> 3 -> 4)
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, testDbName)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .build()

        // Verify Room schema validation passes and data survived intact
        val topics = migratedDb.topicDao().getAllTopicsList()
        assertEquals(1, topics.size)
        assertEquals("Quantum Mechanics", topics[0].name)
        assertEquals("Physics", topics[0].project)
        assertEquals(true, topics[0].topicReminderEnabled)

        val logs = migratedDb.reviewLogDao().getAllLogs()
        assertEquals(1, logs.size)
        assertEquals("t1", logs[0].taskId)

        val settings = migratedDb.userSettingsDao().getSettings()
        assertNotNull(settings)
        assertEquals(0.88, settings!!.requestRetention, 0.001)
        assertEquals("DARK", settings.themeMode)
        assertEquals(8, settings.reminderHour)

        // Verify is_premium column no longer exists in user_settings table
        val sqlite = migratedDb.openHelper.readableDatabase
        val cursor = sqlite.query("PRAGMA table_info(user_settings)")
        val columns = mutableListOf<String>()
        while (cursor.moveToNext()) {
            columns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
        cursor.close()
        assertFalse("Legacy is_premium column must be dropped in v4", columns.contains("is_premium"))
        assertTrue(columns.contains("request_retention"))

        migratedDb.close()
    }
}
