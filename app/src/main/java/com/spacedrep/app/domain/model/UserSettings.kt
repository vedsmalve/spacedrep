package com.spacedrep.app.domain.model

import com.spacedrep.app.data.local.entity.UserSettingsEntity

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromString(value: String): ThemeMode = runCatching {
            valueOf(value.uppercase())
        }.getOrDefault(SYSTEM)
    }
}

data class UserSettings(
    val id: String = "default_settings",
    val userId: String? = null,
    val requestRetention: Double = 0.90,
    val maximumInterval: Int = 36500,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toEntity(): UserSettingsEntity = UserSettingsEntity(
        id = id,
        userId = userId,
        requestRetention = requestRetention,
        maximumInterval = maximumInterval,
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        themeMode = themeMode.name,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromEntity(entity: UserSettingsEntity): UserSettings = UserSettings(
            id = entity.id,
            userId = entity.userId,
            requestRetention = entity.requestRetention,
            maximumInterval = entity.maximumInterval,
            reminderEnabled = entity.reminderEnabled,
            reminderHour = entity.reminderHour,
            reminderMinute = entity.reminderMinute,
            themeMode = ThemeMode.fromString(entity.themeMode),
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }
}
