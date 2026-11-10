package com.spacedrep.app.domain.analytics

import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.domain.model.Topic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

class AnalyticsCalculatorTest {

    private val zoneId = ZoneId.of("UTC")

    @Test
    fun testEmptyDataReturnsSafeDefaults() {
        val data = AnalyticsCalculator.calculate(emptyList(), emptyList(), zoneId = zoneId)
        assertEquals(0, data.totalTopics)
        assertEquals(0, data.totalReviews)
        assertEquals(0, data.reviewsToday)
        assertEquals(0, data.currentStreak)
        assertEquals(0, data.longestStreak)
        assertNull(data.latestActivityDate)
        assertEquals("No activity recorded yet", data.latestActivityLabel)
        assertEquals(0.0, data.overallMasteryPercentage, 0.001)
        assertEquals(52 * 7, data.heatmapDays.size)
        assertEquals(14, data.historicalTrend14Days.size)
        assertEquals(4, data.ratingDistribution.size)
        assertEquals(4, data.masteryDistribution.size)
    }

    @Test
    fun testTopicCreationWithoutReviewDoesNotCreateHeatmapActivity() {
        val fixedNow = ZonedDateTime.of(2026, 6, 15, 14, 0, 0, 0, zoneId)
        val nowMillis = fixedNow.toInstant().toEpochMilli()
        val topics = listOf(
            Topic(
                id = "t-retro",
                name = "Retrospective Topic",
                initialRevisionDate = fixedNow.minusDays(5).toInstant().toEpochMilli(),
                reviewCount = 1,
                state = State.REVIEW,
                scheduledDays = 3,
                nextPracticeDate = fixedNow.minusDays(2).toInstant().toEpochMilli()
            )
        )

        val data = AnalyticsCalculator.calculate(topics, emptyList(), zoneId = zoneId, nowMillis = nowMillis)
        assertNull(data.latestActivityDate)
        assertEquals(0, data.totalReviews)
        assertEquals(0, data.reviewsToday)
        val todayCell = data.heatmapDays.first { it.date == fixedNow.toLocalDate() }
        assertEquals(0, todayCell.reviewCount)
        assertEquals(0, todayCell.intensity)
        assertEquals(1, data.overdueReviews)
    }

    @Test
    fun testMidnightBoundaryAndMultipleReviewsSameDay() {
        val today = LocalDate.of(2026, 5, 10)
        val nowMillis = today.atTime(20, 0).atZone(zoneId).toInstant().toEpochMilli()
        val beforeMidnight = LocalDate.of(2026, 5, 9).atTime(23, 59, 59).atZone(zoneId).toInstant().toEpochMilli()
        val afterMidnight1 = today.atTime(0, 0, 1).atZone(zoneId).toInstant().toEpochMilli()
        val afterMidnight2 = today.atTime(10, 15, 0).atZone(zoneId).toInstant().toEpochMilli()
        val afterMidnight3 = today.atTime(18, 30, 0).atZone(zoneId).toInstant().toEpochMilli()

        val logs = listOf(
            ReviewLogEntity(taskId = "t1", rating = 3, reviewDate = beforeMidnight),
            ReviewLogEntity(taskId = "t2", rating = 4, reviewDate = afterMidnight1),
            ReviewLogEntity(taskId = "t3", rating = 3, reviewDate = afterMidnight2),
            ReviewLogEntity(taskId = "t4", rating = 2, reviewDate = afterMidnight3)
        )

        val data = AnalyticsCalculator.calculate(emptyList(), logs, zoneId = zoneId, nowMillis = nowMillis)
        assertEquals(today, data.latestActivityDate)
        assertEquals(3, data.reviewsToday)
        assertEquals(2, data.currentStreak)

        val may9Cell = data.heatmapDays.first { it.date == LocalDate.of(2026, 5, 9) }
        val may10Cell = data.heatmapDays.first { it.date == today }
        assertEquals(1, may9Cell.reviewCount)
        assertEquals(1, may9Cell.intensity)
        assertEquals(3, may10Cell.reviewCount)
        assertEquals(2, may10Cell.intensity)
    }

    @Test
    fun testMonthYearAndLeapYearHeatmapBoundaries() {
        // Year & month boundary: Dec 31, 2025 & Jan 1, 2026
        val now = LocalDate.of(2026, 2, 15).atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        val dec31 = LocalDate.of(2025, 12, 31).atTime(15, 0).atZone(zoneId).toInstant().toEpochMilli()
        val jan1 = LocalDate.of(2026, 1, 1).atTime(15, 0).atZone(zoneId).toInstant().toEpochMilli()
        val jan31 = LocalDate.of(2026, 1, 31).atTime(15, 0).atZone(zoneId).toInstant().toEpochMilli()

        val logs = listOf(
            ReviewLogEntity(taskId = "t1", rating = 3, reviewDate = dec31),
            ReviewLogEntity(taskId = "t2", rating = 4, reviewDate = jan1),
            ReviewLogEntity(taskId = "t3", rating = 3, reviewDate = jan31)
        )

        val data = AnalyticsCalculator.calculate(emptyList(), logs, zoneId = zoneId, nowMillis = now)
        assertEquals(LocalDate.of(2026, 1, 31), data.latestActivityDate)
        assertEquals(1, data.heatmapDays.first { it.date == LocalDate.of(2025, 12, 31) }.reviewCount)
        assertEquals(1, data.heatmapDays.first { it.date == LocalDate.of(2026, 1, 1) }.reviewCount)
        assertEquals(1, data.heatmapDays.first { it.date == LocalDate.of(2026, 1, 31) }.reviewCount)
        // Current day has no reviews -> must remain empty
        assertEquals(0, data.heatmapDays.first { it.date == LocalDate.of(2026, 2, 15) }.reviewCount)
    }

    @Test
    fun testMalformedNegativeAndFutureTimestampsStrictlyExcluded() {
        val today = LocalDate.of(2026, 8, 20)
        val nowMillis = today.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        val yesterdayMillis = today.minusDays(1).atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        val futureMillis = today.plusDays(3).atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()

        val logs = listOf(
            ReviewLogEntity(taskId = "t-zero", rating = 3, reviewDate = 0L),
            ReviewLogEntity(taskId = "t-neg", rating = 4, reviewDate = -50000L),
            ReviewLogEntity(taskId = "t-valid", rating = 3, reviewDate = yesterdayMillis),
            ReviewLogEntity(taskId = "t-future", rating = 4, reviewDate = futureMillis)
        )

        val data = AnalyticsCalculator.calculate(emptyList(), logs, AnalyticsTimeframe.ALL_TIME, zoneId = zoneId, nowMillis = nowMillis)
        assertEquals(1, data.totalReviews) // Only t-valid qualifies
        assertEquals(today.minusDays(1), data.latestActivityDate)
        assertTrue(data.latestActivityLabel.startsWith("Yesterday"))
    }

    @Test
    fun testTimezoneBoundaryChangesDayBucketAccurately() {
        // 2026-06-10T22:00:00Z is June 10 in UTC, but June 11 03:30 AM in Asia/Kolkata (+05:30)!
        val instant = ZonedDateTime.of(2026, 6, 10, 22, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        val logs = listOf(ReviewLogEntity(taskId = "t1", rating = 3, reviewDate = instant))

        val utcData = AnalyticsCalculator.calculate(emptyList(), logs, zoneId = ZoneId.of("UTC"), nowMillis = instant + 60_000L)
        val istData = AnalyticsCalculator.calculate(emptyList(), logs, zoneId = ZoneId.of("Asia/Kolkata"), nowMillis = instant + 60_000L)

        assertEquals(LocalDate.of(2026, 6, 10), utcData.latestActivityDate)
        assertEquals(LocalDate.of(2026, 6, 11), istData.latestActivityDate)
    }

    @Test
    fun testStreakAndConsistencyAndTrendCalculation() {
        val topicId = UUID.randomUUID().toString()
        val topic = Topic(id = topicId, name = "Test Topic", project = "Engineering", scheduledDays = 30, state = State.REVIEW)

        val today = LocalDate.of(2026, 10, 15)
        val nowMillis = today.atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()
        val todayMillis = today.atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()
        val yesterdayMillis = today.minusDays(1).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()
        val twoDaysAgoMillis = today.minusDays(2).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()

        val logs = listOf(
            ReviewLogEntity(taskId = topicId, rating = 3, stability = 5.0, difficulty = 5.0, scheduledDays = 5, reviewDate = twoDaysAgoMillis),
            ReviewLogEntity(taskId = topicId, rating = 4, stability = 15.0, difficulty = 4.0, scheduledDays = 15, reviewDate = yesterdayMillis),
            ReviewLogEntity(taskId = topicId, rating = 3, stability = 30.0, difficulty = 4.0, scheduledDays = 30, reviewDate = todayMillis)
        )

        val data = AnalyticsCalculator.calculate(listOf(topic), logs, AnalyticsTimeframe.LAST_7_DAYS, zoneId = zoneId, nowMillis = nowMillis)

        assertEquals(1, data.totalTopics)
        assertEquals(3, data.totalReviews)
        assertEquals(1, data.reviewsToday)
        assertEquals(3, data.reviewsThisWeek)
        assertEquals(3, data.currentStreak)
        assertEquals(3, data.longestStreak)
        assertEquals(100.0, data.retentionRatePercentage, 0.01)
        assertEquals(100.0, data.overallMasteryPercentage, 0.01)
        assertEquals(14, data.historicalTrend14Days.size)
        assertEquals(1, data.historicalTrend14Days.last().reviewCount)
        assertTrue(data.insights.isNotEmpty())
    }

    @Test
    fun testWorkloadForecast() {
        val today = LocalDate.of(2026, 7, 1)
        val nowMillis = today.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        val tomorrowStart = today.plusDays(1).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val threeDaysLater = today.plusDays(3).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()

        val topics = listOf(
            Topic(id = "1", name = "Topic 1", nextPracticeDate = tomorrowStart),
            Topic(id = "2", name = "Topic 2", nextPracticeDate = tomorrowStart),
            Topic(id = "3", name = "Topic 3", nextPracticeDate = threeDaysLater)
        )

        val data = AnalyticsCalculator.calculate(topics, emptyList(), zoneId = zoneId, nowMillis = nowMillis)
        assertEquals(7, data.forecast7Days.size)
        assertEquals(30, data.forecast30Days.size)
        assertEquals(2, data.forecast7Days[1].scheduledCount)
        assertEquals(1, data.forecast7Days[3].scheduledCount)
    }
}
