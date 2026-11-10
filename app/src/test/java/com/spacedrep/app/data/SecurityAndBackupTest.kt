package com.spacedrep.app.data

import com.spacedrep.app.core.algorithm.FsrsEngine
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.dao.ReviewLogDao
import com.spacedrep.app.data.local.dao.TopicDao
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.local.entity.TopicEntity
import com.spacedrep.app.data.repository.TopicRepositoryImpl
import com.spacedrep.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndBackupTest {

    @Test
    fun testExportV2AndImportBackwardCompatibility() = runBlocking {
        val topicDao = FakeTopicDao()
        val logDao = FakeReviewLogDao()
        val repo = TopicRepositoryImpl(topicDao, logDao, FsrsEngine())

        val created = repo.saveTopic(
            name = "Thermodynamics",
            project = "Physics",
            notes = "Entropy law",
            topicReminderEnabled = true,
            topicReminderSound = "soft_bell",
            topicReminderHour = 8,
            topicReminderMinute = 15
        )
        val exported = repo.exportBackupJson()
        assertTrue(exported.contains("\"version\": 2"))
        assertTrue(exported.contains("soft_bell"))

        // Import into clean repo
        val targetTopicDao = FakeTopicDao()
        val targetLogDao = FakeReviewLogDao()
        val targetRepo = TopicRepositoryImpl(targetTopicDao, targetLogDao, FsrsEngine())

        val result = targetRepo.importBackupJson(exported)
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())

        val restored = targetRepo.getTopicById(created.id)!!
        assertEquals("Thermodynamics", restored.name)
        assertEquals("soft_bell", restored.topicReminderSound)
        assertEquals(8, restored.topicReminderHour)
        assertEquals(15, restored.topicReminderMinute)
    }

    @Test
    fun testImportSanitizesBoundsAndSkipsOrphanForeignKeyLogs() = runBlocking {
        val topicDao = FakeTopicDao()
        val logDao = FakeReviewLogDao()
        val repo = TopicRepositoryImpl(topicDao, logDao, FsrsEngine())

        val validTopicId = "topic-123"
        val futureTime = System.currentTimeMillis() + 999_999_999L
        val maliciousJson = """
            {
              "version": 1,
              "tasks": [
                {
                  "id": "$validTopicId",
                  "name": "Malicious Topic",
                  "stability": -50.0,
                  "difficulty": 999.0,
                  "state": 42,
                  "reviewCount": -3,
                  "nextPracticeDate": 1000
                },
                {
                  "id": "empty-name",
                  "name": "   "
                }
              ],
              "reviewLogs": [
                {
                  "id": "log-1",
                  "taskId": "$validTopicId",
                  "rating": 99,
                  "stability": -10.0,
                  "difficulty": -5.0,
                  "reviewDate": $futureTime
                },
                {
                  "id": "log-orphan",
                  "taskId": "non-existent-topic",
                  "rating": 3,
                  "reviewDate": 1700000000000
                }
              ]
            }
        """.trimIndent()

        val result = repo.importBackupJson(maliciousJson)
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())

        val savedTopic = topicDao.getTopicById(validTopicId)!!
        assertEquals(0.0, savedTopic.stability, 0.001)
        assertEquals(10.0, savedTopic.difficulty, 0.001)
        assertEquals(3, savedTopic.state)
        assertEquals(0, savedTopic.reviewCount)

        // Only valid non-orphan log saved, rating clamped 99->4, difficulty clamped -5->0, stability clamped -10->0, reviewDate <= now+tolerance
        assertEquals(1, logDao.logs.size)
        val savedLog = logDao.logs[0]
        assertEquals(4, savedLog.rating)
        assertEquals(0.0, savedLog.stability, 0.001)
        assertEquals(0.0, savedLog.difficulty, 0.001)
        assertTrue(savedLog.reviewDate <= System.currentTimeMillis() + 5000L)
    }

    @Test
    fun testImportRejectsOversizedPayloadAndInvalidJsonWithoutCorruptingExistingData() = runBlocking {
        val topicDao = FakeTopicDao()
        val logDao = FakeReviewLogDao()
        val repo = TopicRepositoryImpl(topicDao, logDao, FsrsEngine())

        val existing = repo.saveTopic("Protected Topic", "Law", null)

        val oversized = "{" + "a".repeat(TopicRepositoryImpl.MAX_BACKUP_PAYLOAD_BYTES + 100) + "}"
        val bigRes = repo.importBackupJson(oversized)
        assertTrue(bigRes.isFailure)

        val garbageRes = repo.importBackupJson("not-json-at-all")
        assertTrue(garbageRes.isFailure)

        // Unsupported version rejected safely
        val wrongVerRes = repo.importBackupJson("""{"version": 99, "tasks": []}""")
        assertTrue(wrongVerRes.isFailure)

        // Existing user data remains untouched
        assertEquals(1, topicDao.topics.size)
        assertEquals("Protected Topic", topicDao.getTopicById(existing.id)?.name)
    }

    @Test
    fun testAtomicTransactionRollbackPreventsPartialImport() = runBlocking {
        val topicDao = FakeTopicDao()
        val logDao = FakeReviewLogDao()
        val rollbackRepo = TopicRepositoryImpl(
            topicDao = topicDao,
            reviewLogDao = logDao,
            runInTransaction = { block ->
                val snapshotTopics = topicDao.topics.toMap()
                val snapshotLogs = logDao.logs.toList()
                try {
                    block()
                } catch (e: Exception) {
                    topicDao.topics.clear()
                    topicDao.topics.putAll(snapshotTopics)
                    logDao.logs.clear()
                    logDao.logs.addAll(snapshotLogs)
                    throw e
                }
            }
        )

        rollbackRepo.saveTopic("Existing Safe Topic", "CS", null)
        // Simulate failure inside log insertion
        logDao.throwOnInsert = true

        val jsonWithLogs = """
            {
              "version": 2,
              "tasks": [{"id": "new-id", "name": "New Imported Topic"}],
              "reviewLogs": [{"id": "log-1", "taskId": "new-id", "rating": 3, "reviewDate": 1700000000000}]
            }
        """.trimIndent()

        val result = rollbackRepo.importBackupJson(jsonWithLogs)
        assertTrue(result.isFailure)
        // Atomic rollback ensures new-id was NOT persisted partially
        assertEquals(1, topicDao.topics.size)
        assertFalse(topicDao.topics.containsKey("new-id"))
    }

    @Test
    fun testRegressionZeroMonetizationClassesOrFieldsRemain() {
        val forbiddenClasses = listOf(
            "com.spacedrep.app.core.config.DonationConfig",
            "com.spacedrep.app.presentation.screens.donation.DonationScreenKt",
            "com.spacedrep.app.core.util.QrCodeGenerator"
        )
        forbiddenClasses.forEach { className ->
            val exists = try {
                Class.forName(className)
                true
            } catch (_: ClassNotFoundException) {
                false
            }
            assertFalse("Monetization class must be completely removed: $className", exists)
        }

        // Verify UserSettings domain model has zero 'isPremium' field
        val settingsFields = UserSettings::class.java.declaredFields.map { it.name }
        assertFalse("isPremium field must not exist on UserSettings", settingsFields.contains("isPremium"))
    }

    private class FakeTopicDao : TopicDao {
        val topics = mutableMapOf<String, TopicEntity>()
        override fun getAllTopicsFlow(): Flow<List<TopicEntity>> = flowOf(topics.values.toList())
        override suspend fun getAllTopicsList(): List<TopicEntity> = topics.values.toList()
        override suspend fun getTopicById(id: String): TopicEntity? = topics[id]
        override fun getDueTopicsFlow(endOfDayTimestamp: Long): Flow<List<TopicEntity>> = flowOf(emptyList())
        override suspend fun getDueCount(endOfDayTimestamp: Long): Int = 0
        override fun getDistinctProjectsFlow(): Flow<List<String>> = flowOf(emptyList())
        override fun getCalendarDueCountsFlow(): Flow<List<CalendarDayCount>> = flowOf(emptyList())
        override suspend fun upsertTopic(topic: TopicEntity) { topics[topic.id] = topic }
        override suspend fun upsertTopics(topics: List<TopicEntity>) { topics.forEach { this.topics[it.id] = it } }
        override suspend fun updateTopic(topic: TopicEntity) { topics[topic.id] = topic }
        override suspend fun deleteTopic(id: String) { topics.remove(id) }
        override suspend fun deleteTopics(ids: List<String>) { ids.forEach { topics.remove(it) } }
        override suspend fun batchMoveToProject(ids: List<String>, newProject: String?, now: Long) {}
        override suspend fun renameProject(oldProject: String, newProject: String, now: Long) {}
        override suspend fun dissociateProject(projectName: String, now: Long) {}
        override suspend fun deleteTopicsByProject(projectName: String) {}
        override suspend fun deleteAllTopics() { topics.clear() }
    }

    private class FakeReviewLogDao : ReviewLogDao {
        val logs = mutableListOf<ReviewLogEntity>()
        var throwOnInsert = false
        override fun getLogsForTopicFlow(taskId: String): Flow<List<ReviewLogEntity>> = flowOf(logs.filter { it.taskId == taskId })
        override fun getLogsForProjectFlow(project: String): Flow<List<ReviewLogEntity>> = flowOf(emptyList())
        override fun getAllLogsFlow(): Flow<List<ReviewLogEntity>> = flowOf(logs)
        override fun getTotalReviewsCountFlow(): Flow<Int> = flowOf(logs.size)
        override suspend fun insertLog(log: ReviewLogEntity) { logs.add(log) }
        override suspend fun insertLogs(logs: List<ReviewLogEntity>) {
            if (throwOnInsert) throw IllegalStateException("Simulated SQLite failure")
            this.logs.addAll(logs)
        }
        override suspend fun getAllLogs(): List<ReviewLogEntity> = logs.toList()
        override suspend fun deleteAllLogs() { logs.clear() }
    }
}
