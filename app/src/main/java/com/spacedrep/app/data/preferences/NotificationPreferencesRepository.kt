package com.spacedrep.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.spacedrep.app.domain.model.CategoryNotificationConfig
import com.spacedrep.app.domain.model.NotificationCategory
import com.spacedrep.app.domain.model.NotificationImportanceLevel
import com.spacedrep.app.domain.model.NotificationSettings
import com.spacedrep.app.domain.model.NotificationSoundOption
import com.spacedrep.app.domain.repository.NotificationSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.notificationDataStore: DataStore<Preferences> by preferencesDataStore(name = "spacedrep_notifications")

class NotificationPreferencesRepository(private val context: Context) : NotificationSettingsRepository {

    private fun enabledKey(cat: NotificationCategory) = booleanPreferencesKey("${cat.key}_enabled")
    private fun soundKey(cat: NotificationCategory) = stringPreferencesKey("${cat.key}_sound")
    private fun vibrateKey(cat: NotificationCategory) = booleanPreferencesKey("${cat.key}_vibrate")
    private fun importanceKey(cat: NotificationCategory) = stringPreferencesKey("${cat.key}_importance")
    private fun hourKey(cat: NotificationCategory) = intPreferencesKey("${cat.key}_hour")
    private fun minuteKey(cat: NotificationCategory) = intPreferencesKey("${cat.key}_minute")

    override val settingsFlow: Flow<NotificationSettings> = context.notificationDataStore.data.map { prefs ->
        val defaults = NotificationSettings()
        NotificationSettings(
            dailySummary = readConfig(prefs, NotificationCategory.DAILY_SUMMARY, defaults.dailySummary),
            generalStudy = readConfig(prefs, NotificationCategory.GENERAL, defaults.generalStudy),
            topicReminders = readConfig(prefs, NotificationCategory.TOPIC, defaults.topicReminders)
        )
    }

    override suspend fun getSettings(): NotificationSettings = settingsFlow.first()

    private fun readConfig(
        prefs: Preferences,
        category: NotificationCategory,
        defaultConfig: CategoryNotificationConfig
    ): CategoryNotificationConfig {
        return CategoryNotificationConfig(
            enabled = prefs[enabledKey(category)] ?: defaultConfig.enabled,
            sound = NotificationSoundOption.fromKey(prefs[soundKey(category)] ?: defaultConfig.sound.key),
            vibrationEnabled = prefs[vibrateKey(category)] ?: defaultConfig.vibrationEnabled,
            importance = NotificationImportanceLevel.fromKey(prefs[importanceKey(category)] ?: defaultConfig.importance.key),
            hour = (prefs[hourKey(category)] ?: defaultConfig.hour).coerceIn(0, 23),
            minute = (prefs[minuteKey(category)] ?: defaultConfig.minute).coerceIn(0, 59)
        )
    }

    override suspend fun updateCategoryConfig(category: NotificationCategory, config: CategoryNotificationConfig) {
        context.notificationDataStore.edit { prefs ->
            prefs[enabledKey(category)] = config.enabled
            prefs[soundKey(category)] = config.sound.key
            prefs[vibrateKey(category)] = config.vibrationEnabled
            prefs[importanceKey(category)] = config.importance.key
            prefs[hourKey(category)] = config.hour.coerceIn(0, 23)
            prefs[minuteKey(category)] = config.minute.coerceIn(0, 59)
        }
    }

    override suspend fun clearAll() {
        context.notificationDataStore.edit { it.clear() }
    }
}
