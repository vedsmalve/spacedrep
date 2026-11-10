package com.spacedrep.app.domain.repository

import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.domain.model.Topic
import kotlinx.coroutines.flow.Flow

interface TopicRepository {
    fun getAllTopics(): Flow<List<Topic>>
    fun getDueTopics(): Flow<List<Topic>>
    fun getAllReviewLogs(): Flow<List<com.spacedrep.app.data.local.entity.ReviewLogEntity>>
    fun getLogsForTopic(topicId: String): Flow<List<com.spacedrep.app.data.local.entity.ReviewLogEntity>>
    fun getDistinctProjects(): Flow<List<String>>
    fun getCalendarDueCounts(): Flow<List<CalendarDayCount>>
    suspend fun getTopicById(id: String): Topic?
    suspend fun saveTopic(
        name: String,
        project: String?,
        notes: String?,
        initialRevisionDate: Long? = null,
        targetRetention: Double = 0.90,
        maxInterval: Int = 36500,
        topicReminderEnabled: Boolean = true,
        topicReminderSound: String? = null,
        topicReminderHour: Int? = null,
        topicReminderMinute: Int? = null
    ): Topic
    suspend fun updateTopic(topic: Topic)
    suspend fun updateTopicDetails(
        topic: Topic,
        name: String,
        project: String?,
        notes: String?,
        initialRevisionDate: Long?,
        targetRetention: Double = 0.90,
        maxInterval: Int = 36500,
        topicReminderEnabled: Boolean = topic.topicReminderEnabled,
        topicReminderSound: String? = topic.topicReminderSound,
        topicReminderHour: Int? = topic.topicReminderHour,
        topicReminderMinute: Int? = topic.topicReminderMinute
    )
    suspend fun deleteTopic(id: String)
    suspend fun deleteTopics(ids: List<String>)
    suspend fun batchMoveToProject(ids: List<String>, newProject: String?)
    suspend fun renameProject(oldProject: String, newProject: String)
    suspend fun deleteProject(projectName: String, deleteTopics: Boolean)
    suspend fun reviewTopic(topicId: String, rating: Rating, targetRetention: Double, maxInterval: Int): Topic?
    suspend fun rescheduleTopic(topicId: String, newPracticeDate: Long): Topic?
    suspend fun resetTopicProgress(topicId: String): Topic?
    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(jsonString: String): Result<Int>
    suspend fun getDueCount(): Int
    suspend fun clearAllData()
}
