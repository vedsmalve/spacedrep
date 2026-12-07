package com.spacedrep.app.domain.model

import androidx.compose.runtime.Immutable
import com.spacedrep.app.core.algorithm.MasteryLevel
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.data.local.entity.TopicEntity

@Immutable
data class Topic(
    val id: String,
    val name: String,
    val project: String? = null,
    val notes: String? = null,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val elapsedDays: Int = 0,
    val scheduledDays: Int = 0,
    val state: State = State.NEW,
    val reviewCount: Int = 0,
    val lastReview: Long? = null,
    val initialRevisionDate: Long? = null,
    val nextPracticeDate: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val userId: String? = null,
    val topicReminderEnabled: Boolean = true,
    val topicReminderSound: String? = null,
    val topicReminderHour: Int? = null,
    val topicReminderMinute: Int? = null
) {
    val masteryLevel: MasteryLevel
        get() = MasteryLevel.fromScheduledDays(scheduledDays)

    fun toEntity(): TopicEntity = TopicEntity(
        id = id,
        name = name,
        project = project,
        notes = notes,
        stability = stability,
        difficulty = difficulty,
        elapsedDays = elapsedDays,
        scheduledDays = scheduledDays,
        state = state.value,
        reviewCount = reviewCount,
        lastReview = lastReview,
        initialRevisionDate = initialRevisionDate,
        nextPracticeDate = nextPracticeDate,
        createdAt = createdAt,
        updatedAt = updatedAt,
        userId = userId,
        topicReminderEnabled = topicReminderEnabled,
        topicReminderSound = topicReminderSound,
        topicReminderHour = topicReminderHour,
        topicReminderMinute = topicReminderMinute
    )

    companion object {
        fun fromEntity(entity: TopicEntity): Topic = Topic(
            id = entity.id,
            name = entity.name,
            project = entity.project,
            notes = entity.notes,
            stability = entity.stability,
            difficulty = entity.difficulty,
            elapsedDays = entity.elapsedDays,
            scheduledDays = entity.scheduledDays,
            state = State.fromValue(entity.state),
            reviewCount = entity.reviewCount,
            lastReview = entity.lastReview,
            initialRevisionDate = entity.initialRevisionDate,
            nextPracticeDate = entity.nextPracticeDate,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            userId = entity.userId,
            topicReminderEnabled = entity.topicReminderEnabled,
            topicReminderSound = entity.topicReminderSound,
            topicReminderHour = entity.topicReminderHour,
            topicReminderMinute = entity.topicReminderMinute
        )
    }
}
