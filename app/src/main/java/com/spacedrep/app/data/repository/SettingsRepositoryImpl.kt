package com.spacedrep.app.data.repository

import com.spacedrep.app.data.local.dao.UserSettingsDao
import com.spacedrep.app.data.local.entity.UserSettingsEntity
import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.model.UserSettings
import com.spacedrep.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val settingsDao: UserSettingsDao
) : SettingsRepository {

    override fun getSettingsFlow(): Flow<UserSettings> {
        return settingsDao.getSettingsFlow().map { entity ->
            entity?.let { UserSettings.fromEntity(it) } ?: UserSettings()
        }
    }

    override suspend fun getSettings(): UserSettings {
        val existing = settingsDao.getSettings()
        return if (existing != null) {
            UserSettings.fromEntity(existing)
        } else {
            val defaultSettings = UserSettingsEntity()
            settingsDao.upsertSettings(defaultSettings)
            UserSettings.fromEntity(defaultSettings)
        }
    }

    override suspend fun updateRetention(retention: Double) {
        val current = getSettings()
        val clamped = retention.coerceIn(0.70, 0.99)
        val updated = current.copy(requestRetention = clamped, updatedAt = System.currentTimeMillis())
        settingsDao.upsertSettings(updated.toEntity())
    }

    override suspend fun updateMaxInterval(maxInterval: Int) {
        val current = getSettings()
        val clamped = maxInterval.coerceIn(1, 36500)
        val updated = current.copy(maximumInterval = clamped, updatedAt = System.currentTimeMillis())
        settingsDao.upsertSettings(updated.toEntity())
    }

    override suspend fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        val current = getSettings()
        val updated = current.copy(
            reminderEnabled = enabled,
            reminderHour = hour,
            reminderMinute = minute,
            updatedAt = System.currentTimeMillis()
        )
        settingsDao.upsertSettings(updated.toEntity())
    }

    override suspend fun updateTheme(mode: ThemeMode) {
        val current = getSettings()
        val updated = current.copy(themeMode = mode, updatedAt = System.currentTimeMillis())
        settingsDao.upsertSettings(updated.toEntity())
    }

    override suspend fun resetSettings() {
        settingsDao.deleteSettings()
        settingsDao.upsertSettings(UserSettingsEntity())
    }
}
