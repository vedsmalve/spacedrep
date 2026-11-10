package com.spacedrep.app.core.algorithm

import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.dao.ReviewLogDao
import com.spacedrep.app.data.local.dao.TopicDao
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.local.entity.TopicEntity
import com.spacedrep.app.data.repository.TopicRepositoryImpl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class RetrospectiveSchedulingTest {

    private lateinit var fakeTopicDao: FakeTopicDao
    private lateinit var fakeReviewLogDao: FakeReviewLogDao
    private lateinit var fsrsEngine: FsrsEngine
    private lateinit var repository: TopicRepositoryImpl

    private val oneDayMs = TimeUnit.DAYS.toMillis(1)

    @Before
    fun setup() {
        fakeTopicDao = FakeTopicDao()
        fakeReviewLogDao = FakeReviewLogDao()
        fsrsEngine = FsrsEngine()
        repository = TopicRepositoryImpl(fakeTopicDao, fakeReviewLogDao, fsrsEngine)
    }

    @Test
    fun testRetrospectiveTopic_addedWithTodayDate_scheduledInFuture() = runBlocking {
        val today = System.currentTimeMillis()
        val topic = repository.saveTopic(
            name = "Calculus Derivatives",
            project = "Math",
            notes = "Product rule and chain rule",
            initialRevisionDate = today
        )

        // S0(Good) = 3.26 days -> interval = 3 days
        val expectedInterval = fsrsEngine.calculateInterval(
            stability = fsrsEngine.initialStability(Rating.GOOD),
            targetRetention = 0.90,
            maxInterval = 36500
        )
        assertEquals(3, expectedInterval)

        // Next due date must be today + 3 days (in the future)
        assertTrue("Next practice date should be in the future", topic.nextPracticeDate > today)
        assertEquals(today + TimeUnit.DAYS.toMillis(3), topic.nextPracticeDate)
        assertEquals(State.REVIEW, topic.state)
        assertEquals(1, topic.reviewCount)
        assertEquals(today, topic.lastReview)
        assertEquals(today, topic.initialRevisionDate)

        // 0 fake review logs should be created
        assertEquals(0, fakeReviewLogDao.logs.size)
    }

    @Test
    fun testRetrospectiveTopic_addedWithYesterdayDate_scheduledInFuture() = runBlocking {
        val now = System.currentTimeMillis()
        val yesterday = now - oneDayMs
        val topic = repository.saveTopic(
            name = "Mitosis Stages",
            project = "Biology",
            notes = "Prophase to Telophase",
            initialRevisionDate = yesterday
        )

        // Next due date is yesterday + 3 days = now + 2 days (in the future)
        assertTrue("Next practice date should still be in the future for yesterday + 3 days", topic.nextPracticeDate > now)
        assertEquals(yesterday + TimeUnit.DAYS.toMillis(3), topic.nextPracticeDate)
        assertEquals(State.REVIEW, topic.state)
        assertEquals(1, topic.reviewCount)
        assertEquals(0, fakeReviewLogDao.logs.size)
    }

    @Test
    fun testRetrospectiveTopic_addedOneMonthAgo_immediatelyDueOrOverdue() = runBlocking {
        val now = System.currentTimeMillis()
        val oneMonthAgo = now - TimeUnit.DAYS.toMillis(30)
        val topic = repository.saveTopic(
            name = "French Verb Conjugation",
            project = "Languages",
            notes = "Subjunctive mood",
            initialRevisionDate = oneMonthAgo
        )

        // 30 days ago + 3 days = 27 days ago (in the past, thus overdue/due immediately)
        assertTrue("Next practice date must be in the past (overdue)", topic.nextPracticeDate <= now)
        assertEquals(oneMonthAgo + TimeUnit.DAYS.toMillis(3), topic.nextPracticeDate)
        assertEquals(State.REVIEW, topic.state)
        assertEquals(1, topic.reviewCount)

        // Verify topic creation timestamp remains actual creation time
        assertTrue("createdAt must reflect current time, not historical date", topic.createdAt >= now - 5000)
        assertEquals(oneMonthAgo, topic.initialRevisionDate)
        assertEquals(0, fakeReviewLogDao.logs.size)
    }

    @Test
    fun testRetrospectiveTopic_addedSeveralMonthsAgo_overdue() = runBlocking {
        val now = System.currentTimeMillis()
        val ninetyDaysAgo = now - TimeUnit.DAYS.toMillis(90)
        val topic = repository.saveTopic(
            name = "Organic Chemistry Reactions",
            project = "Chemistry",
            notes = "Aldol condensation",
            initialRevisionDate = ninetyDaysAgo
        )

        // 90 days ago + 3 days = 87 days ago
        assertTrue("Topic must be overdue", topic.nextPracticeDate <= now)
        assertEquals(ninetyDaysAgo + TimeUnit.DAYS.toMillis(3), topic.nextPracticeDate)
        assertEquals(0, fakeReviewLogDao.logs.size)
    }

    @Test
    fun testStandardTopic_withoutHistoricalDate_isUnseenAndScheduledForNow() = runBlocking {
        val now = System.currentTimeMillis()
        val topic = repository.saveTopic(
            name = "New Chapter",
            project = "History",
            notes = "Not revised yet",
            initialRevisionDate = null
        )

        assertNull(topic.initialRevisionDate)
        assertNull(topic.lastReview)
        assertEquals(0, topic.reviewCount)
        assertEquals(State.NEW, topic.state)
        assertEquals(0.0, topic.stability, 0.001)
        assertEquals(0.0, topic.difficulty, 0.001)
        assertTrue(topic.nextPracticeDate <= now + 1000)
        assertEquals(0, fakeReviewLogDao.logs.size)
    }

    @Test
    fun testSubsequentReview_usesTrueElapsedDaysFromHistoricalRevision() = runBlocking {
        val now = System.currentTimeMillis()
        // Topic was revised 10 days ago
        val tenDaysAgo = now - TimeUnit.DAYS.toMillis(10)
        val topic = repository.saveTopic(
            name = "Binary Search Tree",
            project = "Algorithms",
            notes = "Balancing rules",
            initialRevisionDate = tenDaysAgo
        )

        assertEquals(1, topic.reviewCount)
        assertEquals(0, fakeReviewLogDao.logs.size)

        // Now user reviews this topic today with Rating.GOOD
        val reviewedTopic = repository.reviewTopic(
            topicId = topic.id,
            rating = Rating.GOOD,
            targetRetention = 0.90,
            maxInterval = 36500
        )

        assertNotNull(reviewedTopic)
        reviewedTopic!!

        // Review count must now be 2
        assertEquals(2, reviewedTopic.reviewCount)
        // Elapsed days should be 10 days
        assertEquals(10, reviewedTopic.elapsedDays)
        // Exactly 1 review log created for this active review session
        assertEquals(1, fakeReviewLogDao.logs.size)
        assertEquals(reviewedTopic.id, fakeReviewLogDao.logs[0].taskId)
        assertEquals(Rating.GOOD.value, fakeReviewLogDao.logs[0].rating)

        // Next review date must be scheduled after today
        assertTrue("Subsequent review must schedule into the future", reviewedTopic.nextPracticeDate > now)
        // Initial revision date remains preserved
        assertEquals(tenDaysAgo, reviewedTopic.initialRevisionDate)
    }

    @Test
    fun testEditTopic_initialRevisionDateCanBeChangedIfNoSubsequentReviews() = runBlocking {
        val now = System.currentTimeMillis()
        val tenDaysAgo = now - TimeUnit.DAYS.toMillis(10)
        val topic = repository.saveTopic(
            name = "Linear Algebra",
            project = "Math",
            notes = "Eigenvalues",
            initialRevisionDate = tenDaysAgo
        )

        assertEquals(tenDaysAgo, topic.initialRevisionDate)
        assertEquals(1, topic.reviewCount)

        // User changes date to 20 days ago
        val twentyDaysAgo = now - TimeUnit.DAYS.toMillis(20)
        repository.updateTopicDetails(
            topic = topic,
            name = "Linear Algebra Updated",
            project = "Math",
            notes = "Eigenvectors",
            initialRevisionDate = twentyDaysAgo
        )

        val updated = fakeTopicDao.getTopicById(topic.id)
        assertNotNull(updated)
        assertEquals("Linear Algebra Updated", updated!!.name)
        assertEquals(twentyDaysAgo, updated.initialRevisionDate)
        assertEquals(twentyDaysAgo, updated.lastReview)
        assertEquals(twentyDaysAgo + TimeUnit.DAYS.toMillis(3), updated.nextPracticeDate)
    }

    @Test
    fun testEditTopic_initialRevisionDateCannotBeOverwrittenIfSubsequentReviewsExist() = runBlocking {
        val now = System.currentTimeMillis()
        val tenDaysAgo = now - TimeUnit.DAYS.toMillis(10)
        val topic = repository.saveTopic(
            name = "Microbiology",
            project = "Biology",
            notes = "Bacteria cultures",
            initialRevisionDate = tenDaysAgo
        )

        // Perform a subsequent review
        val afterReview = repository.reviewTopic(
            topicId = topic.id,
            rating = Rating.GOOD,
            targetRetention = 0.90,
            maxInterval = 36500
        )!!

        assertEquals(2, afterReview.reviewCount)
        val recordedNextPractice = afterReview.nextPracticeDate
        val recordedStability = afterReview.stability

        // Attempt to edit initial revision date after reviews have taken place
        val attemptNewDate = now - TimeUnit.DAYS.toMillis(50)
        repository.updateTopicDetails(
            topic = afterReview,
            name = "Microbiology Renamed",
            project = "Biology",
            notes = "Updated notes",
            initialRevisionDate = attemptNewDate
        )

        val result = fakeTopicDao.getTopicById(topic.id)
        assertNotNull(result)
        assertEquals("Microbiology Renamed", result!!.name)
        // Initial revision date and stability must remain preserved and NOT overwritten
        assertEquals(tenDaysAgo, result.initialRevisionDate)
        assertEquals(recordedStability, result.stability, 0.001)
        assertEquals(recordedNextPractice, result.nextPracticeDate)
    }

    @Test
    fun testRetrospectiveTopic_leapYearAndMonthYearBoundaries() = runBlocking {
        val zone = java.time.ZoneId.of("UTC")
        // 1. Leap year: 2024-02-29 + 3 days = 2024-03-03
        val leapDayMillis = java.time.LocalDate.of(2024, 2, 29).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val leapTopic = repository.saveTopic("Leap Year Calculus", "Math", null, initialRevisionDate = leapDayMillis)
        val leapDue = java.time.Instant.ofEpochMilli(leapTopic.nextPracticeDate).atZone(zone).toLocalDate()
        assertEquals(java.time.LocalDate.of(2024, 3, 3), leapDue)

        // 2. Year boundary: 2025-12-30 + 3 days = 2026-01-02
        val dec30Millis = java.time.LocalDate.of(2025, 12, 30).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val yearRolloverTopic = repository.saveTopic("Constitutional Law", "Law", null, initialRevisionDate = dec30Millis)
        val yearRolloverDue = java.time.Instant.ofEpochMilli(yearRolloverTopic.nextPracticeDate).atZone(zone).toLocalDate()
        assertEquals(java.time.LocalDate.of(2026, 1, 2), yearRolloverDue)

        // 3. Future date clamp guard: if caller tries passing far future date, clamp safely <= now
        val futureMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)
        val clampedTopic = repository.saveTopic("Clamped Topic", null, null, initialRevisionDate = futureMillis)
        assertTrue(clampedTopic.initialRevisionDate!! <= System.currentTimeMillis())
        assertEquals(0, fakeReviewLogDao.logs.size)
    }

    @Test
    fun testPerTopicNotificationCustomizationPersists() = runBlocking {
        val saved = repository.saveTopic(
            name = "Neuroanatomy",
            project = "Medicine",
            notes = "Cranial nerves",
            initialRevisionDate = null,
            topicReminderEnabled = true,
            topicReminderSound = "gentle_chime",
            topicReminderHour = 18,
            topicReminderMinute = 45
        )
        assertTrue(saved.topicReminderEnabled)
        assertEquals("gentle_chime", saved.topicReminderSound)
        assertEquals(18, saved.topicReminderHour)
        assertEquals(45, saved.topicReminderMinute)
    }

    // --- Fake In-Memory DAOs for pure JVM testing ---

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
