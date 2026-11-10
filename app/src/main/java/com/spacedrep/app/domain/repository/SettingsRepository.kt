package com.spacedrep.app.domain.repository

import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getSettingsFlow(): Flow<UserSettings>
    suspend fun getSettings(): UserSettings
    suspend fun updateRetention(retention: Double)
    suspend fun updateMaxInterval(maxInterval: Int)
    suspend fun updateReminder(enabled: Boolean, hour: Int, minute: Int)
    suspend fun updateTheme(mode: ThemeMode)
    suspend fun resetSettings()
}
