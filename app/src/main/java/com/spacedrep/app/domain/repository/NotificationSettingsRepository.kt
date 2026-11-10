package com.spacedrep.app.domain.repository

import com.spacedrep.app.domain.model.CategoryNotificationConfig
import com.spacedrep.app.domain.model.NotificationCategory
import com.spacedrep.app.domain.model.NotificationSettings
import kotlinx.coroutines.flow.Flow

interface NotificationSettingsRepository {
    val settingsFlow: Flow<NotificationSettings>
    suspend fun getSettings(): NotificationSettings
    suspend fun updateCategoryConfig(category: NotificationCategory, config: CategoryNotificationConfig)
    suspend fun clearAll()
}
