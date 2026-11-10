package com.spacedrep.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val id: String = "default_settings",
    @ColumnInfo(name = "user_id")
    val userId: String? = null,
    @ColumnInfo(name = "request_retention")
    val requestRetention: Double = 0.90,
    @ColumnInfo(name = "maximum_interval")
    val maximumInterval: Int = 36500,
    @ColumnInfo(name = "reminder_enabled")
    val reminderEnabled: Boolean = false,
    @ColumnInfo(name = "reminder_hour")
    val reminderHour: Int = 9,
    @ColumnInfo(name = "reminder_minute")
    val reminderMinute: Int = 0,
    @ColumnInfo(name = "theme_mode")
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
