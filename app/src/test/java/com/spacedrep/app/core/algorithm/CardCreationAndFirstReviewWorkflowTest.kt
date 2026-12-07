package com.spacedrep.app.core.algorithm

import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.dao.ReviewLogDao
import com.spacedrep.app.data.local.dao.TopicDao
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.local.entity.TopicEntity
import com.spacedrep.app.data.repository.TopicRepositoryImpl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class CardCreationAndFirstReviewWorkflowTest {

    private lateinit var fakeTopicDao: FakeTopicDao
    private lateinit var fakeReviewLogDao: FakeReviewLogDao
    private lateinit var fsrsEngine: FsrsEngine
    private lateinit var repository: TopicRepositoryImpl

    @Before
    fun setup() {
        fakeTopicDao = FakeTopicDao()
        fakeReviewLogDao = FakeReviewLogDao()
        fsrsEngine = FsrsEngine()
        repository = TopicRepositoryImpl(fakeTopicDao, fakeReviewLogDao, fsrsEngine)
    }

    @Test
    fun testNewCardDefaultCreation_isDueImmediately_withZeroReviews() = runBlocking {
        val beforeCreation = System.currentTimeMillis()

        // When a topic is saved without initialRevisionDate (the default in AddEditTopicSheet)
        val created = repository.saveTopic(
            name = "Organic Chemistry Reactions",
            project = "Chemistry",
            notes = "SN1 and SN2 mechanisms",
            initialRevisionDate = null
        )

        val afterCreation = System.currentTimeMillis()

        // 1. Initial State verification
        assertEquals(State.NEW, created.state)
        assertEquals(0, created.reviewCount)
        assertNull("lastReview must be null for brand new card", created.lastReview)
        assertNull("initialRevisionDate must be null for brand new card", created.initialRevisionDate)
        assertEquals(0.0, created.stability, 0.001)
        assertEquals(0.0, created.difficulty, 0.001)

        // 2. Scheduled date must be <= now (immediately due upon creation)
        assertTrue(
            "New card's nextPracticeDate must be set to creation time (<= afterCreation)",
            created.nextPracticeDate <= afterCreation
        )
        assertTrue(
            "New card's nextPracticeDate must be >= beforeCreation",
            created.nextPracticeDate >= beforeCreation
        )

        // 3. No review log record inserted on creation
        assertEquals(0, fakeReviewLogDao.logs.size)

        // 4. Verification in repository / DAO queues:
        // Must appear immediately in due queue
        val dueCount = repository.getDueCount()
        assertEquals(1, dueCount)

        val dueTopics = repository.getDueTopics().first()
        assertEquals(1, dueTopics.size)
        assertEquals(created.id, dueTopics[0].id)
        assertEquals("Organic Chemistry Reactions", dueTopics[0].name)

        // Must appear in all topics list
        val allTopics = repository.getAllTopics().first()
        assertEquals(1, allTopics.size)
        assertEquals(created.id, allTopics[0].id)
    }

    @Test
    fun testFirstReviewWorkflow_ratingGood_transitionsToReviewState() = runBlocking {
        val topic = repository.saveTopic(
            name = "Euler's Identity",
            project = "Math",
            notes = "e^(i*pi) + 1 = 0",
            initialRevisionDate = null
        )

        val beforeReview = System.currentTimeMillis()

        // User performs first revision and rates GOOD
        val reviewed = repository.reviewTopic(
            topicId = topic.id,
            rating = Rating.GOOD,
            targetRetention = 0.90,
            maxInterval = 36500
        )

        assertNotNull(reviewed)
        requireNotNull(reviewed)

        // 1. State transitions to REVIEW
        assertEquals(State.REVIEW, reviewed.state)
        // 2. Review count increments to 1
        assertEquals(1, reviewed.reviewCount)
        // 3. lastReview is updated to approximately now
        assertNotNull(reviewed.lastReview)
        assertTrue(reviewed.lastReview!! >= beforeReview)
        // 4. Stability and difficulty are initialized via FSRS
        assertTrue("Stability must be positive after GOOD rating", reviewed.stability > 0.0)
        assertTrue("Difficulty must be positive after GOOD rating", reviewed.difficulty > 0.0)

        // 5. Next practice date is scheduled into the future (interval >= 1 day)
        assertTrue(
            "Next review must be in the future after rating GOOD",
            reviewed.nextPracticeDate > beforeReview
        )
        val intervalDays = TimeUnit.MILLISECONDS.toDays(reviewed.nextPracticeDate - beforeReview)
        assertTrue("Interval must be at least 1 day for GOOD", intervalDays >= 1)

        // 6. Exactly one review log created
        assertEquals(1, fakeReviewLogDao.logs.size)
        val log = fakeReviewLogDao.logs[0]
        assertEquals(topic.id, log.taskId)
        assertEquals(Rating.GOOD.value, log.rating)
        assertEquals(State.NEW.value, log.previousState) // State prior to review
        assertTrue(log.reviewDate >= beforeReview)
    }

    @Test
    fun testFirstReviewWorkflow_ratingAgain_transitionsToLearning() = runBlocking {
        val topic = repository.saveTopic(
            name = "Mitochondrial Electron Transport",
            project = "Biology",
            notes = "Complex I to IV",
            initialRevisionDate = null
        )

        val beforeReview = System.currentTimeMillis()

        // User fails first recall, rates AGAIN
        val reviewed = repository.reviewTopic(
            topicId = topic.id,
            rating = Rating.AGAIN,
            targetRetention = 0.90,
            maxInterval = 36500
        )

        assertNotNull(reviewed)
        requireNotNull(reviewed)

        // 1. State transitions to LEARNING
        assertEquals(State.LEARNING, reviewed.state)
        // 2. Review count is 1
        assertEquals(1, reviewed.reviewCount)
        assertNotNull(reviewed.lastReview)
        assertTrue(reviewed.lastReview!! >= beforeReview)

        // 3. One review log created with rating AGAIN (value = 1)
        assertEquals(1, fakeReviewLogDao.logs.size)
        val log = fakeReviewLogDao.logs[0]
        assertEquals(Rating.AGAIN.value, log.rating)
        assertEquals(State.NEW.value, log.previousState)
    }

    @Test
    fun testFirstReviewWorkflow_ratingEasy_givesLongerIntervalThanGood() = runBlocking {
        val topicGood = repository.saveTopic("Card 1", "P", "Notes", null)
        val topicEasy = repository.saveTopic("Card 2", "P", "Notes", null)

        val reviewedGood = repository.reviewTopic(topicGood.id, Rating.GOOD, 0.90, 36500)
        val reviewedEasy = repository.reviewTopic(topicEasy.id, Rating.EASY, 0.90, 36500)

        assertNotNull(reviewedGood)
        assertNotNull(reviewedEasy)
        requireNotNull(reviewedGood)
        requireNotNull(reviewedEasy)

        // EASY should give greater or equal stability and longer interval than GOOD
        assertTrue(reviewedEasy.stability > reviewedGood.stability)
        assertTrue(reviewedEasy.nextPracticeDate >= reviewedGood.nextPracticeDate)
        assertEquals(2, fakeReviewLogDao.logs.size)
    }

    @Test
    fun testExplicitRetrospectiveDate_stillTriggersRetrospectiveScheduling() = runBlocking {
        val threeDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(3)

        // When user explicitly chooses an initial revision date
        val topic = repository.saveTopic(
            name = "Historical Topic",
            project = "History",
            notes = "French Revolution",
            initialRevisionDate = threeDaysAgo
        )

        // Must preserve retrospective behavior
        assertEquals(State.REVIEW, topic.state)
        assertEquals(1, topic.reviewCount)
        assertEquals(threeDaysAgo, topic.lastReview)
        assertEquals(threeDaysAgo, topic.initialRevisionDate)
        // 0 review logs inserted on creation
        assertEquals(0, fakeReviewLogDao.logs.size)
    }

    // --- Fake In-Memory DAOs for JVM Unit Tests ---

    private class FakeTopicDao : TopicDao {
        val topics = mutableMapOf<String, TopicEntity>()

        override fun getAllTopicsFlow(): Flow<List<TopicEntity>> = flowOf(topics.values.toList())
        override suspend fun getAllTopicsList(): List<TopicEntity> = topics.values.toList()
        override suspend fun getTopicById(id: String): TopicEntity? = topics[id]
        override fun getDueTopicsFlow(endOfDayTimestamp: Long): Flow<List<TopicEntity>> =
            flowOf(topics.values.filter { it.nextPracticeDate <= endOfDayTimestamp })

        override suspend fun getDueCount(endOfDayTimestamp: Long): Int =
            topics.values.count { it.nextPracticeDate <= endOfDayTimestamp }

        override fun getDistinctProjectsFlow(): Flow<List<String>> =
            flowOf(topics.values.mapNotNull { it.project }.distinct())

        override fun getCalendarDueCountsFlow(): Flow<List<CalendarDayCount>> = flowOf(emptyList())

        override suspend fun upsertTopic(topic: TopicEntity) {
            topics[topic.id] = topic
        }

        override suspend fun upsertTopics(topics: List<TopicEntity>) {
            topics.forEach { this.topics[it.id] = it }
        }

        override suspend fun updateTopic(topic: TopicEntity) {
            topics[topic.id] = topic
        }

        override suspend fun deleteTopic(id: String) {
            topics.remove(id)
        }

        override suspend fun deleteTopics(ids: List<String>) {
            ids.forEach { topics.remove(it) }
        }

        override suspend fun batchMoveToProject(ids: List<String>, newProject: String?, now: Long) {
            ids.forEach { id ->
                topics[id]?.let { topics[id] = it.copy(project = newProject, updatedAt = now) }
            }
        }

        override suspend fun renameProject(oldProject: String, newProject: String, now: Long) {
            topics.values.filter { it.project == oldProject }.forEach {
                topics[it.id] = it.copy(project = newProject, updatedAt = now)
            }
        }

        override suspend fun dissociateProject(projectName: String, now: Long) {
            topics.values.filter { it.project == projectName }.forEach {
                topics[it.id] = it.copy(project = null, updatedAt = now)
            }
        }

        override suspend fun deleteTopicsByProject(projectName: String) {
            val toRemove = topics.values.filter { it.project == projectName }.map { it.id }
            toRemove.forEach { topics.remove(it) }
        }

        override suspend fun deleteAllTopics() {
            topics.clear()
        }
    }

    private class FakeReviewLogDao : ReviewLogDao {
        val logs = mutableListOf<ReviewLogEntity>()

        override fun getLogsForTopicFlow(taskId: String): Flow<List<ReviewLogEntity>> =
            flowOf(logs.filter { it.taskId == taskId })

        override fun getLogsForProjectFlow(project: String): Flow<List<ReviewLogEntity>> =
            flowOf(logs.filter { it.project == project })

        override fun getAllLogsFlow(): Flow<List<ReviewLogEntity>> = flowOf(logs.toList())
        override fun getTotalReviewsCountFlow(): Flow<Int> = flowOf(logs.size)

        override suspend fun insertLog(log: ReviewLogEntity) {
            logs.add(log)
        }

        override suspend fun insertLogs(logs: List<ReviewLogEntity>) {
            this.logs.addAll(logs)
        }

        override suspend fun getAllLogs(): List<ReviewLogEntity> = logs.toList()
        override suspend fun deleteAllLogs() {
            logs.clear()
        }
    }
}
