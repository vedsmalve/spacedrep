package com.spacedrep.app.domain.model

import androidx.annotation.RawRes
import com.spacedrep.app.R

enum class NotificationCategory(
    val key: String,
    val title: String,
    val description: String
) {
    TOPIC(
        key = "topic",
        title = "Topic-Specific Reminders",
        description = "Targeted alerts for individual topics that are due or have custom reminder times"
    ),
    GENERAL(
        key = "general",
        title = "General Study Reminders",
        description = "Evening nudge to maintain momentum when topics remain unreviewed"
    ),
    DAILY_SUMMARY(
        key = "daily",
        title = "Daily Study Summary",
        description = "Morning summary showing overdue and due topic counts for the day"
    )
}

enum class NotificationSoundOption(
    val key: String,
    val displayName: String,
    @RawRes val rawResId: Int? = null
) {
    DEFAULT("default", "Default", null),
    SOFT_BELL("soft_bell", "Soft bell", R.raw.sound_soft_bell),
    GENTLE_CHIME("gentle_chime", "Gentle chime", R.raw.sound_gentle_chime),
    DIGITAL("digital", "Digital", R.raw.sound_digital),
    SUBTLE("subtle", "Subtle notification", R.raw.sound_subtle),
    SILENT("silent", "Silent", null);

    companion object {
        fun fromKey(value: String?): NotificationSoundOption =
            entries.find { it.key == value || it.name == value } ?: DEFAULT
    }
}

enum class NotificationImportanceLevel(
    val key: String,
    val displayName: String
) {
    LOW("low", "Low (Quiet / Minimized)"),
    DEFAULT("default", "Default (Standard Alert)"),
    HIGH("high", "High (Heads-up Banner)");

    companion object {
        fun fromKey(value: String?): NotificationImportanceLevel =
            entries.find { it.key == value || it.name == value } ?: DEFAULT
    }
}

data class CategoryNotificationConfig(
    val enabled: Boolean,
    val sound: NotificationSoundOption,
    val vibrationEnabled: Boolean,
    val importance: NotificationImportanceLevel,
    val hour: Int,
    val minute: Int
)

data class NotificationSettings(
    val dailySummary: CategoryNotificationConfig = CategoryNotificationConfig(
        enabled = false,
        sound = NotificationSoundOption.DEFAULT,
        vibrationEnabled = true,
        importance = NotificationImportanceLevel.DEFAULT,
        hour = 9,
        minute = 0
    ),
    val generalStudy: CategoryNotificationConfig = CategoryNotificationConfig(
        enabled = false,
        sound = NotificationSoundOption.GENTLE_CHIME,
        vibrationEnabled = true,
        importance = NotificationImportanceLevel.DEFAULT,
        hour = 19,
        minute = 0
    ),
    val topicReminders: CategoryNotificationConfig = CategoryNotificationConfig(
        enabled = false,
        sound = NotificationSoundOption.SOFT_BELL,
        vibrationEnabled = true,
        importance = NotificationImportanceLevel.HIGH,
        hour = 8,
        minute = 30
    )
) {
    fun configFor(category: NotificationCategory): CategoryNotificationConfig = when (category) {
        NotificationCategory.TOPIC -> topicReminders
        NotificationCategory.GENERAL -> generalStudy
        NotificationCategory.DAILY_SUMMARY -> dailySummary
    }
}
