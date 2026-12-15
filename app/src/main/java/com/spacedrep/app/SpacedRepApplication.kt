package com.spacedrep.app

import android.app.Application
import androidx.room.withTransaction
import com.spacedrep.app.data.local.AppDatabase
import com.spacedrep.app.data.preferences.AppearancePreferencesRepository
import com.spacedrep.app.data.preferences.LanguagePreferencesRepository
import com.spacedrep.app.data.preferences.LanguageRepository
import com.spacedrep.app.data.preferences.NotificationPreferencesRepository
import com.spacedrep.app.data.preferences.OnboardingTourPreferencesRepository
import com.spacedrep.app.data.preferences.OnboardingTourRepository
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
import com.spacedrep.app.service.widget.SpacedRepWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    val languageRepository: LanguageRepository by lazy {
        LanguagePreferencesRepository(this)
    }

    val onboardingTourRepository: OnboardingTourRepository by lazy {
        OnboardingTourPreferencesRepository(this)
    }

    private val _startupReady = MutableStateFlow(false)
    val startupReady: StateFlow<Boolean> = _startupReady.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = getSharedPreferences("spacedrep_prefs", MODE_PRIVATE)
                // Detect upgrading v1.1.0 users BEFORE initializing v1.2.0 DataStore flags
                val hasLegacyPrefs = prefs.getBoolean("completed_onboarding", false) ||
                    prefs.getBoolean("migrated_v4_prefs", false)
                val hasExistingTopics = database.topicDao().getAllTopicsList().isNotEmpty()
                val hasExistingLogs = database.reviewLogDao().getAllLogs().isNotEmpty()
                val hasStoredSettings = database.userSettingsDao().getSettings() != null
                val isExistingUser = hasLegacyPrefs || hasExistingTopics || hasExistingLogs || hasStoredSettings

                languageRepository.markLanguageSelectionCompletedIfExistingUser(isExistingUser = isExistingUser)
                onboardingTourRepository.initializeForExistingInstallIfNeeded(isExistingUser = isExistingUser)

                // Re-apply stored locale when running on Android 12 and below if AppCompat hasn't restored it yet
                val langPrefs = languageRepository.getPreferences()
                if (langPrefs.hasCompletedLanguageSelection) {
                    val currentAppLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
                    if (currentAppLocales.isEmpty && langPrefs.selectedLanguageTag != "en") {
                        LanguagePreferencesRepository.applyAppLocale(langPrefs.selectedLanguageTag)
                    }
                }

                // One-time sync of legacy Room preferences (reminder / themeMode) into DataStore if needed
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
                _startupReady.value = true

                ReminderScheduler.rescheduleAll(this@SpacedRepApplication)
                SpacedRepWidgetUpdater.schedulePeriodicRefresh(this@SpacedRepApplication)
                SpacedRepWidgetUpdater.refreshIfDateRolledOver(this@SpacedRepApplication)
                val updatePrefs = updatePreferencesRepository.getPreferences()
                UpdateCheckWorker.schedulePeriodicCheck(this@SpacedRepApplication, updatePrefs.autoCheckEnabled)
            } catch (_: Exception) {
                _startupReady.value = true
            }
        }
    }
}
