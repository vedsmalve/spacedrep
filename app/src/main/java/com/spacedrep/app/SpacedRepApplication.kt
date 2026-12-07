package com.spacedrep.app

import android.app.Application
import androidx.room.withTransaction
import com.spacedrep.app.data.local.AppDatabase
import com.spacedrep.app.data.preferences.AppearancePreferencesRepository
import com.spacedrep.app.data.preferences.NotificationPreferencesRepository
import com.spacedrep.app.data.repository.SettingsRepositoryImpl
import com.spacedrep.app.data.repository.TopicRepositoryImpl
import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.repository.AppearanceRepository
import com.spacedrep.app.domain.repository.NotificationSettingsRepository
import com.spacedrep.app.domain.repository.SettingsRepository
import com.spacedrep.app.domain.repository.TopicRepository
import com.spacedrep.app.service.notification.ReminderScheduler
import com.spacedrep.app.service.update.UpdateCheckWorker
import com.spacedrep.app.service.update.UpdatePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SpacedRepApplication : Application() {

    val database by lazy { AppDatabase.getInstance(this) }

    val topicRepository: TopicRepository by lazy {
        TopicRepositoryImpl(
            topicDao = database.topicDao(),
            reviewLogDao = database.reviewLogDao(),
            runInTransaction = { block -> database.withTransaction { block() } }
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(database.userSettingsDao())
    }

    val appearanceRepository: AppearanceRepository by lazy {
        AppearancePreferencesRepository(this)
    }

    val notificationSettingsRepository: NotificationSettingsRepository by lazy {
        NotificationPreferencesRepository(this)
    }

    val updatePreferencesRepository: UpdatePreferencesRepository by lazy {
        UpdatePreferencesRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // One-time sync of legacy Room preferences (reminder / themeMode) into DataStore if needed
                val prefs = getSharedPreferences("spacedrep_prefs", MODE_PRIVATE)
                if (!prefs.getBoolean("migrated_v4_prefs", false)) {
                    val legacy = settingsRepository.getSettings()
                    if (legacy.themeMode != ThemeMode.SYSTEM) {
                        appearanceRepository.updateThemeMode(legacy.themeMode)
                    }
                    if (legacy.reminderEnabled) {
                        val notif = notificationSettingsRepository.getSettings()
                        if (!notif.dailySummary.enabled) {
                            notificationSettingsRepository.updateCategoryConfig(
                                com.spacedrep.app.domain.model.NotificationCategory.DAILY_SUMMARY,
                                notif.dailySummary.copy(
                                    enabled = true,
                                    hour = legacy.reminderHour,
                                    minute = legacy.reminderMinute
                                )
                            )
                        }
                    }
                    prefs.edit().putBoolean("migrated_v4_prefs", true).apply()
                }
                ReminderScheduler.rescheduleAll(this@SpacedRepApplication)
                val updatePrefs = updatePreferencesRepository.getPreferences()
                UpdateCheckWorker.schedulePeriodicCheck(this@SpacedRepApplication, updatePrefs.autoCheckEnabled)
            } catch (_: Exception) {
                // Prevent background init exceptions from impacting cold-start UI
            }
        }
    }
}
