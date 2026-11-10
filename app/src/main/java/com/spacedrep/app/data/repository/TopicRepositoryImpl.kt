package com.spacedrep.app.data.repository

import com.spacedrep.app.core.algorithm.FsrsEngine
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.dao.ReviewLogDao
import com.spacedrep.app.data.local.dao.TopicDao
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.local.entity.TopicEntity
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.domain.repository.TopicRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit

class TopicRepositoryImpl(
    private val topicDao: TopicDao,
    private val reviewLogDao: ReviewLogDao,
    private val fsrsEngine: FsrsEngine = FsrsEngine(),
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() }
) : TopicRepository {

    companion object {
        const val MAX_BACKUP_PAYLOAD_BYTES = 10 * 1024 * 1024 // 10 MB guard against OOM/malicious DoS
        const val MAX_IMPORT_TOPICS = 10_000
        const val MAX_IMPORT_LOGS = 100_000
        const val MAX_FIELD_NAME_LEN = 250
        const val MAX_FIELD_NOTES_LEN = 10_000
    }

    private fun getEndOfTodayTimestamp(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return calendar.timeInMillis
    }

    override fun getAllTopics(): Flow<List<Topic>> {
        return topicDao.getAllTopicsFlow().map { list ->
            list.map { Topic.fromEntity(it) }
        }
    }

    override fun getDueTopics(): Flow<List<Topic>> {
        return topicDao.getDueTopicsFlow(getEndOfTodayTimestamp()).map { list ->
            list.map { Topic.fromEntity(it) }
        }
    }

    override fun getAllReviewLogs(): Flow<List<ReviewLogEntity>> {
        return reviewLogDao.getAllLogsFlow()
    }

    override fun getLogsForTopic(topicId: String): Flow<List<ReviewLogEntity>> {
        return reviewLogDao.getLogsForTopicFlow(topicId)
    }

    override fun getDistinctProjects(): Flow<List<String>> {
        return topicDao.getDistinctProjectsFlow()
    }

    override fun getCalendarDueCounts(): Flow<List<CalendarDayCount>> {
        return topicDao.getCalendarDueCountsFlow()
    }

    override suspend fun getTopicById(id: String): Topic? {
        return topicDao.getTopicById(id)?.let { Topic.fromEntity(it) }
    }

    override suspend fun saveTopic(
        name: String,
        project: String?,
        notes: String?,
        initialRevisionDate: Long?,
        targetRetention: Double,
        maxInterval: Int,
        topicReminderEnabled: Boolean,
        topicReminderSound: String?,
        topicReminderHour: Int?,
        topicReminderMinute: Int?
    ): Topic {
        val now = System.currentTimeMillis()
        val safeInitialDate = initialRevisionDate?.coerceAtMost(now)

        // If an initial revision date is specified (retrospective scheduling):
        // Calculate initial interval from that reference date using standard FSRS parameters.
        val (stability, difficulty, scheduledDays, state, reviewCount, lastReview, nextPracticeDate) =
            if (safeInitialDate != null) {
                val s0 = fsrsEngine.initialStability(Rating.GOOD)
                val d0 = fsrsEngine.initialDifficulty(Rating.GOOD)
                val interval = fsrsEngine.calculateInterval(s0, targetRetention, maxInterval)
                val nextDue = safeInitialDate + TimeUnit.DAYS.toMillis(interval.toLong())
                InitialTopicSchedule(
                    stability = s0,
                    difficulty = d0,
                    scheduledDays = interval,
                    state = State.REVIEW.value,
                    reviewCount = 1,
                    lastReview = safeInitialDate,
                    nextPracticeDate = nextDue
                )
            } else {
                InitialTopicSchedule(
                    stability = 0.0,
                    difficulty = 0.0,
                    scheduledDays = 0,
                    state = State.NEW.value,
                    reviewCount = 0,
                    lastReview = null,
                    nextPracticeDate = now
                )
            }

        val entity = TopicEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().take(MAX_FIELD_NAME_LEN),
            project = project?.trim()?.take(MAX_FIELD_NAME_LEN)?.ifEmpty { null },
            notes = notes?.trim()?.take(MAX_FIELD_NOTES_LEN)?.ifEmpty { null },
            stability = stability,
            difficulty = difficulty,
            elapsedDays = 0,
            scheduledDays = scheduledDays,
            state = state,
            reviewCount = reviewCount,
            lastReview = lastReview,
            initialRevisionDate = safeInitialDate,
            nextPracticeDate = nextPracticeDate,
            createdAt = now,
            updatedAt = now,
            topicReminderEnabled = topicReminderEnabled,
            topicReminderSound = topicReminderSound,
            topicReminderHour = topicReminderHour?.coerceIn(0, 23),
            topicReminderMinute = topicReminderMinute?.coerceIn(0, 59)
        )
        topicDao.upsertTopic(entity)
        return Topic.fromEntity(entity)
    }

    override suspend fun updateTopic(topic: Topic) {
        val updated = topic.copy(updatedAt = System.currentTimeMillis())
        topicDao.updateTopic(updated.toEntity())
    }

    override suspend fun updateTopicDetails(
        topic: Topic,
        name: String,
        project: String?,
        notes: String?,
        initialRevisionDate: Long?,
        targetRetention: Double,
        maxInterval: Int,
        topicReminderEnabled: Boolean,
        topicReminderSound: String?,
        topicReminderHour: Int?,
        topicReminderMinute: Int?
    ) {
        val now = System.currentTimeMillis()
        val safeInitialDate = initialRevisionDate?.coerceAtMost(now)
        val noSubsequentReviews = topic.reviewCount <= (if (topic.initialRevisionDate != null) 1 else 0)
        val cleanName = name.trim().take(MAX_FIELD_NAME_LEN)
        val cleanProject = project?.trim()?.take(MAX_FIELD_NAME_LEN)?.ifEmpty { null }
        val cleanNotes = notes?.trim()?.take(MAX_FIELD_NOTES_LEN)?.ifEmpty { null }

        val updated = if (noSubsequentReviews && safeInitialDate != null && safeInitialDate != topic.initialRevisionDate) {
            val s0 = fsrsEngine.initialStability(Rating.GOOD)
            val d0 = fsrsEngine.initialDifficulty(Rating.GOOD)
            val interval = fsrsEngine.calculateInterval(s0, targetRetention, maxInterval)
            val nextDue = safeInitialDate + TimeUnit.DAYS.toMillis(interval.toLong())
            topic.copy(
                name = cleanName,
                project = cleanProject,
                notes = cleanNotes,
                initialRevisionDate = safeInitialDate,
                lastReview = safeInitialDate,
                stability = s0,
                difficulty = d0,
                scheduledDays = interval,
                state = State.REVIEW,
                reviewCount = 1,
                nextPracticeDate = nextDue,
                updatedAt = now,
                topicReminderEnabled = topicReminderEnabled,
                topicReminderSound = topicReminderSound,
                topicReminderHour = topicReminderHour?.coerceIn(0, 23),
                topicReminderMinute = topicReminderMinute?.coerceIn(0, 59)
            )
        } else {
            topic.copy(
                name = cleanName,
                project = cleanProject,
                notes = cleanNotes,
                updatedAt = now,
                topicReminderEnabled = topicReminderEnabled,
                topicReminderSound = topicReminderSound,
                topicReminderHour = topicReminderHour?.coerceIn(0, 23),
                topicReminderMinute = topicReminderMinute?.coerceIn(0, 59)
            )
        }
        topicDao.updateTopic(updated.toEntity())
    }

    override suspend fun deleteTopic(id: String) {
        topicDao.deleteTopic(id)
    }

    override suspend fun deleteTopics(ids: List<String>) {
        topicDao.deleteTopics(ids)
    }

    override suspend fun batchMoveToProject(ids: List<String>, newProject: String?) {
        val sanitized = newProject?.trim()?.ifEmpty { null }
        topicDao.batchMoveToProject(ids, sanitized)
    }

    override suspend fun renameProject(oldProject: String, newProject: String) {
        val sanitized = newProject.trim()
        if (sanitized.isNotEmpty() && oldProject != sanitized) {
            topicDao.renameProject(oldProject, sanitized)
        }
    }

    override suspend fun deleteProject(projectName: String, deleteTopics: Boolean) {
        if (deleteTopics) {
            topicDao.deleteTopicsByProject(projectName)
        } else {
            topicDao.dissociateProject(projectName)
        }
    }

    override suspend fun reviewTopic(
        topicId: String,
        rating: Rating,
        targetRetention: Double,
        maxInterval: Int
    ): Topic? {
        val topic = getTopicById(topicId) ?: return null
        val now = System.currentTimeMillis()

        val fsrsResult = fsrsEngine.reviewTopic(
            currentStability = topic.stability,
            currentDifficulty = topic.difficulty,
            lastReviewTime = topic.lastReview,
            currentState = topic.state,
            currentReviewCount = topic.reviewCount,
            rating = rating,
            targetRetention = targetRetention,
            maxInterval = maxInterval,
            currentTime = now
        )

        val updatedTopic = topic.copy(
            stability = fsrsResult.stability,
            difficulty = fsrsResult.difficulty,
            scheduledDays = fsrsResult.scheduledDays,
            elapsedDays = fsrsResult.elapsedDays,
            state = fsrsResult.state,
            reviewCount = fsrsResult.reviewCount,
            lastReview = now,
            nextPracticeDate = fsrsResult.nextPracticeDate,
            updatedAt = now
        )

        var resultTopic: Topic? = null
        runInTransaction {
            topicDao.updateTopic(updatedTopic.toEntity())

            // Record history log atomically
            reviewLogDao.insertLog(
                ReviewLogEntity(
                    taskId = topicId,
                    project = topic.project,
                    rating = rating.value,
                    stability = fsrsResult.stability,
                    difficulty = fsrsResult.difficulty,
                    scheduledDays = fsrsResult.scheduledDays,
                    elapsedDays = fsrsResult.elapsedDays,
                    previousState = topic.state.value,
                    newState = fsrsResult.state.value,
                    reviewDate = now
                )
            )
            resultTopic = updatedTopic
        }

        return resultTopic
    }

    override suspend fun rescheduleTopic(topicId: String, newPracticeDate: Long): Topic? {
        val topic = getTopicById(topicId) ?: return null
        val updated = topic.copy(
            nextPracticeDate = newPracticeDate,
            updatedAt = System.currentTimeMillis()
        )
        topicDao.updateTopic(updated.toEntity())
        return updated
    }

    override suspend fun resetTopicProgress(topicId: String): Topic? {
        val topic = getTopicById(topicId) ?: return null
        val now = System.currentTimeMillis()
        val updated = topic.copy(
            stability = 0.0,
            difficulty = 0.0,
            elapsedDays = 0,
            scheduledDays = 0,
            state = State.NEW,
            reviewCount = 0,
            lastReview = null,
            nextPracticeDate = now,
            updatedAt = now
        )
        topicDao.updateTopic(updated.toEntity())
        return updated
    }

    override suspend fun exportBackupJson(): String {
        val allEntities = topicDao.getAllTopicsList()
        val allLogs = reviewLogDao.getAllLogs()

        val root = JSONObject().apply {
            put("version", 2)
            put("exportedAt", System.currentTimeMillis())
            put("app", "SpacedRep")

            val tasksArray = JSONArray()
            allEntities.forEach { t ->
                val obj = JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("project", t.project ?: JSONObject.NULL)
                    put("notes", t.notes ?: JSONObject.NULL)
                    put("stability", t.stability)
                    put("difficulty", t.difficulty)
                    put("elapsedDays", t.elapsedDays)
                    put("scheduledDays", t.scheduledDays)
                    put("state", t.state)
                    put("reviewCount", t.reviewCount)
                    put("lastReview", t.lastReview ?: JSONObject.NULL)
                    put("initialRevisionDate", t.initialRevisionDate ?: JSONObject.NULL)
                    put("nextPracticeDate", t.nextPracticeDate)
                    put("createdAt", t.createdAt)
                    put("updatedAt", t.updatedAt)
                    put("topicReminderEnabled", t.topicReminderEnabled)
                    put("topicReminderSound", t.topicReminderSound ?: JSONObject.NULL)
                    put("topicReminderHour", t.topicReminderHour ?: JSONObject.NULL)
                    put("topicReminderMinute", t.topicReminderMinute ?: JSONObject.NULL)
                }
                tasksArray.put(obj)
            }
            put("tasks", tasksArray)

            val logsArray = JSONArray()
            allLogs.forEach { l ->
                val obj = JSONObject().apply {
                    put("id", l.id)
                    put("taskId", l.taskId)
                    put("project", l.project ?: JSONObject.NULL)
                    put("rating", l.rating)
                    put("stability", l.stability)
                    put("difficulty", l.difficulty)
                    put("scheduledDays", l.scheduledDays)
                    put("elapsedDays", l.elapsedDays)
                    put("previousState", l.previousState)
                    put("newState", l.newState)
                    put("sessionId", l.sessionId ?: JSONObject.NULL)
                    put("reviewDate", l.reviewDate)
                }
                logsArray.put(obj)
            }
            put("reviewLogs", logsArray)
        }

        return root.toString(2)
    }

    override suspend fun importBackupJson(jsonString: String): Result<Int> {
        return try {
            if (jsonString.length > MAX_BACKUP_PAYLOAD_BYTES) {
                return Result.failure(IllegalArgumentException("Backup file exceeds maximum safe size limit (10 MB)."))
            }
            val trimmed = jsonString.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("{")) {
                return Result.failure(IllegalArgumentException("Invalid backup format: expected JSON object."))
            }

            val root = JSONObject(trimmed)
            val version = root.optInt("version", -1)
            if (version !in 1..2) {
                return Result.failure(IllegalArgumentException("Unsupported backup version ($version). Expected version 1 or 2."))
            }

            val tasksArray = root.optJSONArray("tasks")
                ?: return Result.failure(IllegalArgumentException("Invalid backup: missing 'tasks' array."))
            if (tasksArray.length() > MAX_IMPORT_TOPICS) {
                return Result.failure(IllegalArgumentException("Backup exceeds maximum supported topic count ($MAX_IMPORT_TOPICS)."))
            }

            val logsArray = root.optJSONArray("reviewLogs")
            if (logsArray != null && logsArray.length() > MAX_IMPORT_LOGS) {
                return Result.failure(IllegalArgumentException("Backup exceeds maximum supported review log count ($MAX_IMPORT_LOGS)."))
            }

            val now = System.currentTimeMillis()
            val maxAllowedFutureTime = now + 86_400_000L // 1 day timezone tolerance

            // Pre-validate all entities before modifying any database tables
            val importedEntitiesMap = linkedMapOf<String, TopicEntity>()
            for (i in 0 until tasksArray.length()) {
                val obj = tasksArray.optJSONObject(i) ?: continue
                val rawName = obj.optString("name", "").trim().take(MAX_FIELD_NAME_LEN)
                if (rawName.isEmpty()) continue

                val topicId = obj.optString("id", "").trim().ifBlank { UUID.randomUUID().toString() }
                val rawStability = obj.optDouble("stability", 0.0)
                val stability = if (!rawStability.isNaN() && !rawStability.isInfinite()) rawStability.coerceAtLeast(0.0) else 0.0
                val rawDifficulty = obj.optDouble("difficulty", 0.0)
                val difficulty = if (!rawDifficulty.isNaN() && !rawDifficulty.isInfinite()) rawDifficulty.coerceIn(0.0, 10.0) else 0.0
                val state = obj.optInt("state", 0).coerceIn(0, 3)
                val reviewCount = obj.optInt("reviewCount", 0).coerceAtLeast(0)

                val lastReview = if (obj.isNull("lastReview")) null else obj.optLong("lastReview", 0L).takeIf { it in 1..maxAllowedFutureTime }
                val initialRevDate = if (obj.isNull("initialRevisionDate")) null else obj.optLong("initialRevisionDate", 0L).takeIf { it in 1..maxAllowedFutureTime }

                val remHour = if (obj.isNull("topicReminderHour")) null else obj.optInt("topicReminderHour", -1).takeIf { it in 0..23 }
                val remMin = if (obj.isNull("topicReminderMinute")) null else obj.optInt("topicReminderMinute", -1).takeIf { it in 0..59 }
                val remSound = if (obj.isNull("topicReminderSound")) null else obj.optString("topicReminderSound", "").trim().take(64).ifEmpty { null }

                importedEntitiesMap[topicId] = TopicEntity(
                    id = topicId,
                    name = rawName,
                    project = if (obj.isNull("project")) null else obj.optString("project", "").trim().take(MAX_FIELD_NAME_LEN).ifEmpty { null },
                    notes = if (obj.isNull("notes")) null else obj.optString("notes", "").trim().take(MAX_FIELD_NOTES_LEN).ifEmpty { null },
                    stability = stability,
                    difficulty = difficulty,
                    elapsedDays = obj.optInt("elapsedDays", 0).coerceAtLeast(0),
                    scheduledDays = obj.optInt("scheduledDays", 0).coerceAtLeast(0),
                    state = state,
                    reviewCount = reviewCount,
                    lastReview = lastReview,
                    initialRevisionDate = initialRevDate,
                    nextPracticeDate = obj.optLong("nextPracticeDate", now).let { if (it <= 0L) now else it },
                    createdAt = obj.optLong("createdAt", now).let { if (it <= 0L || it > maxAllowedFutureTime) now else it },
                    updatedAt = obj.optLong("updatedAt", now).let { if (it <= 0L || it > maxAllowedFutureTime) now else it },
                    userId = null,
                    topicReminderEnabled = obj.optBoolean("topicReminderEnabled", true),
                    topicReminderSound = remSound,
                    topicReminderHour = remHour,
                    topicReminderMinute = remMin
                )
            }

            if (importedEntitiesMap.isEmpty() && tasksArray.length() > 0) {
                return Result.failure(IllegalArgumentException("Backup contained no valid topics to restore."))
            }

            val existingTopicIds = topicDao.getAllTopicsList().map { it.id }.toSet()
            val validTopicIds = existingTopicIds + importedEntitiesMap.keys

            val importedLogsMap = linkedMapOf<String, ReviewLogEntity>()
            if (logsArray != null && logsArray.length() > 0) {
                for (i in 0 until logsArray.length()) {
                    val obj = logsArray.optJSONObject(i) ?: continue
                    val taskId = obj.optString("taskId", "").trim()
                    // Enforce FK integrity before DB insert so orphan logs cannot abort valid transaction
                    if (taskId.isEmpty() || !validTopicIds.contains(taskId)) continue

                    val logId = obj.optString("id", "").trim().ifBlank { UUID.randomUUID().toString() }
                    val rating = obj.optInt("rating", 3).coerceIn(1, 4)
                    val reviewDate = obj.optLong("reviewDate", 0L).let {
                        if (it <= 0L || it > maxAllowedFutureTime) now else it
                    }
                    val rawLogStab = obj.optDouble("stability", 0.0)
                    val rawLogDiff = obj.optDouble("difficulty", 0.0)

                    importedLogsMap[logId] = ReviewLogEntity(
                        id = logId,
                        taskId = taskId,
                        project = if (obj.isNull("project")) null else obj.optString("project", "").trim().take(MAX_FIELD_NAME_LEN).ifEmpty { null },
                        rating = rating,
                        stability = if (!rawLogStab.isNaN() && !rawLogStab.isInfinite()) rawLogStab.coerceAtLeast(0.0) else 0.0,
                        difficulty = if (!rawLogDiff.isNaN() && !rawLogDiff.isInfinite()) rawLogDiff.coerceIn(0.0, 10.0) else 0.0,
                        scheduledDays = obj.optInt("scheduledDays", 0).coerceAtLeast(0),
                        elapsedDays = obj.optInt("elapsedDays", 0).coerceAtLeast(0),
                        previousState = obj.optInt("previousState", 0).coerceIn(0, 3),
                        newState = obj.optInt("newState", 0).coerceIn(0, 3),
                        sessionId = if (obj.isNull("sessionId")) null else obj.optString("sessionId", "").trim().take(64).ifEmpty { null },
                        reviewDate = reviewDate
                    )
                }
            }

            // Persist all validated records atomically inside a single transaction
            runInTransaction {
                if (importedEntitiesMap.isNotEmpty()) {
                    topicDao.upsertTopics(importedEntitiesMap.values.toList())
                }
                if (importedLogsMap.isNotEmpty()) {
                    reviewLogDao.insertLogs(importedLogsMap.values.toList())
                }
            }

            Result.success(importedEntitiesMap.size)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Failed to parse backup file."))
        }
    }

    override suspend fun getDueCount(): Int {
        return topicDao.getDueCount(getEndOfTodayTimestamp())
    }

    override suspend fun clearAllData() {
        runInTransaction {
            reviewLogDao.deleteAllLogs()
            topicDao.deleteAllTopics()
        }
    }
}

private data class InitialTopicSchedule(
    val stability: Double,
    val difficulty: Double,
    val scheduledDays: Int,
    val state: Int,
    val reviewCount: Int,
    val lastReview: Long?,
    val nextPracticeDate: Long
)
