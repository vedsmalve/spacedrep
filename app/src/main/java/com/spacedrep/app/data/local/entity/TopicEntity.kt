package com.spacedrep.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "tasks",
    indices = [
        Index("next_practice_date"),
        Index("project"),
        Index("state")
    ]
)
data class TopicEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val project: String? = null,
    val notes: String? = null,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    @ColumnInfo(name = "elapsed_days")
    val elapsedDays: Int = 0,
    @ColumnInfo(name = "scheduled_days")
    val scheduledDays: Int = 0,
    val state: Int = 0, // 0: Unseen, 1: Learning, 2: Review, 3: Relearning
    @ColumnInfo(name = "review_count")
    val reviewCount: Int = 0,
    @ColumnInfo(name = "last_review")
    val lastReview: Long? = null,
    @ColumnInfo(name = "initial_revision_date")
    val initialRevisionDate: Long? = null,
    @ColumnInfo(name = "next_practice_date")
    val nextPracticeDate: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "user_id")
    val userId: String? = null,
    @ColumnInfo(name = "topic_reminder_enabled")
    val topicReminderEnabled: Boolean = true,
    @ColumnInfo(name = "topic_reminder_sound")
    val topicReminderSound: String? = null,
    @ColumnInfo(name = "topic_reminder_hour")
    val topicReminderHour: Int? = null,
    @ColumnInfo(name = "topic_reminder_minute")
    val topicReminderMinute: Int? = null
)
