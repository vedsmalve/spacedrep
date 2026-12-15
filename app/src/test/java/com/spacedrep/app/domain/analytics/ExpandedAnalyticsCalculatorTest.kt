package com.spacedrep.app.domain.analytics

import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.domain.model.Topic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ExpandedAnalyticsCalculatorTest {

    private val zoneId = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 10)
    private val nowMillis = today.atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()

    @Test
    fun testChallengingTopicsRanksByLapseCountNotTotalReviews() {
        val tEasyPopular = Topic(
            id = "t-easy",
            name = "Easy Popular Topic",
            project = "General",
            difficulty = 3.0,
            stability = 45.0,
            reviewCount = 20,
            state = State.REVIEW,
            scheduledDays = 30
        )
        val tHardLapsed = Topic(
            id = "t-hard",
            name = "Article 356 Emergency Provisions",
            project = "Polity",
            difficulty = 8.7,
            stability = 1.4,
            reviewCount = 5,
            state = State.RELEARNING,
            scheduledDays = 1
        )
        val tModerateLapse = Topic(
            id = "t-mod",
            name = "Fiscal Deficit Ratio",
            project = "Economy",
            difficulty = 6.5,
            stability = 3.0,
            reviewCount = 4,
            state = State.LEARNING,
            scheduledDays = 3
        )

        val logs = mutableListOf<ReviewLogEntity>()
        repeat(20) {
            logs.add(ReviewLogEntity(taskId = "t-easy", rating = Rating.GOOD.value, reviewDate = nowMillis - it * 86400_000L))
        }
        repeat(4) {
            logs.add(ReviewLogEntity(taskId = "t-hard", rating = Rating.AGAIN.value, reviewDate = nowMillis - (it + 1) * 86400_000L))
        }
        logs.add(ReviewLogEntity(taskId = "t-hard", rating = Rating.HARD.value, reviewDate = nowMillis - 3600_000L))
        repeat(2) {
            logs.add(ReviewLogEntity(taskId = "t-mod", rating = Rating.AGAIN.value, reviewDate = nowMillis - (it + 2) * 86400_000L))
        }

        val result = ExpandedAnalyticsCalculator.computeChallengingTopics(
            listOf(tEasyPopular, tHardLapsed, tModerateLapse),
            logs
        )

        assertEquals(2, result.size)
        assertEquals("t-hard", result[0].topicId)
        assertEquals(4, result[0].lapseCount)
        assertEquals(Rating.HARD.value, result[0].lastRatingValue)
        assertEquals("t-mod", result[1].topicId)
        assertEquals(2, result[1].lapseCount)
    }

    @Test
    fun testIntervalDistributionBucketsAndMedianEvenOddCounts() {
        val activeTopics = listOf(1, 2, 5, 10, 25, 65).mapIndexed { idx, days ->
            Topic(
                id = "t-$idx",
                name = "Topic $idx",
                reviewCount = 2,
                state = State.REVIEW,
                scheduledDays = days
            )
        } + Topic(
            id = "t-unseen",
            name = "Unseen Topic",
            reviewCount = 0,
            state = State.NEW,
            scheduledDays = 0
        )

        val dist = ExpandedAnalyticsCalculator.computeIntervalDistribution(activeTopics)

        assertEquals(6, dist.activeTopicCount)
        // Sorted: [1, 2, 5, 10, 25, 65] -> even count -> median = (5 + 10) / 2.0 = 7.5
        assertEquals(7.5, dist.medianIntervalDays, 0.001)
        assertEquals((1 + 2 + 5 + 10 + 25 + 65) / 6.0, dist.averageIntervalDays, 0.001)

        val byBucket = dist.buckets.associate { it.bucket to it.count }
        assertEquals(2, byBucket[IntervalHorizonBucket.ONE_TO_THREE])      // 1, 2
        assertEquals(1, byBucket[IntervalHorizonBucket.FOUR_TO_SEVEN])      // 5
        assertEquals(1, byBucket[IntervalHorizonBucket.EIGHT_TO_TWENTY_ONE]) // 10
        assertEquals(1, byBucket[IntervalHorizonBucket.TWENTY_TWO_TO_FIFTY_NINE]) // 25
        assertEquals(1, byBucket[IntervalHorizonBucket.SIXTY_PLUS])         // 65
    }

    @Test
    fun testForgettingCurveDistinguishesNoDataAndInsufficientSamplesFromRealRetention() {
        val logs = listOf(
            // Short bucket (elapsedDays 1..3): 2 samples -> insufficient (< 3), still preserves real 50% recall
            ReviewLogEntity(taskId = "s1", rating = Rating.GOOD.value, elapsedDays = 2, reviewDate = nowMillis - 10_000L),
            ReviewLogEntity(taskId = "s2", rating = Rating.AGAIN.value, elapsedDays = 3, reviewDate = nowMillis - 20_000L),
            // Medium bucket (elapsedDays 4..14): 4 samples (3 Good/Easy, 1 Hard) -> 75.0%, sufficient
            ReviewLogEntity(taskId = "m1", rating = Rating.GOOD.value, elapsedDays = 5, reviewDate = nowMillis - 30_000L),
            ReviewLogEntity(taskId = "m2", rating = Rating.EASY.value, elapsedDays = 7, reviewDate = nowMillis - 40_000L),
            ReviewLogEntity(taskId = "m3", rating = Rating.GOOD.value, elapsedDays = 10, reviewDate = nowMillis - 50_000L),
            ReviewLogEntity(taskId = "m4", rating = Rating.HARD.value, elapsedDays = 14, reviewDate = nowMillis - 60_000L)
            // Long & Mature buckets: 0 samples -> recallPercent MUST be null (never fabricated 100%)
        )

        val curve = ExpandedAnalyticsCalculator.computeForgettingCurve(logs)
        assertEquals(6, curve.totalEvaluatedReviews)

        val shortPt = curve.points.first { it.group == ForgettingIntervalGroup.SHORT }
        assertEquals(2, shortPt.totalSamples)
        assertFalse(shortPt.hasSufficientSamples)
        assertEquals(50.0, shortPt.recallPercent ?: -1.0, 0.001)

        val medPt = curve.points.first { it.group == ForgettingIntervalGroup.MEDIUM }
        assertEquals(4, medPt.totalSamples)
        assertTrue(medPt.hasSufficientSamples)
        assertEquals(75.0, medPt.recallPercent ?: -1.0, 0.001)

        val maturePt = curve.points.first { it.group == ForgettingIntervalGroup.MATURE }
        assertEquals(0, maturePt.totalSamples)
        assertFalse(maturePt.hasSufficientSamples)
        assertNull(maturePt.recallPercent)
    }

    @Test
    fun testTimeOfDayPerformancePicksHighestRecallAmongQualifyingWindows() {
        val logs = mutableListOf<ReviewLogEntity>()
        // Morning (08:00): 4 reviews, 4 GOOD -> 100% recall
        repeat(4) {
            val ts = today.atTime(8, it * 5).atZone(zoneId).toInstant().toEpochMilli()
            logs.add(ReviewLogEntity(taskId = "m-$it", rating = Rating.GOOD.value, reviewDate = ts))
        }
        // Evening (20:00): 6 reviews, 3 GOOD + 3 AGAIN -> 50% recall (higher volume, lower accuracy)
        repeat(3) {
            val ts = today.atTime(20, it * 5).atZone(zoneId).toInstant().toEpochMilli()
            logs.add(ReviewLogEntity(taskId = "e-ok-$it", rating = Rating.GOOD.value, reviewDate = ts))
        }
        repeat(3) {
            val ts = today.atTime(20, 20 + it * 5).atZone(zoneId).toInstant().toEpochMilli()
            logs.add(ReviewLogEntity(taskId = "e-bad-$it", rating = Rating.AGAIN.value, reviewDate = ts))
        }

        val tod = ExpandedAnalyticsCalculator.computeTimeOfDayPerformance(logs, zoneId)
        assertEquals(StudyTimeWindow.MORNING, tod.bestWindow)
        val morning = tod.windows.first { it.window == StudyTimeWindow.MORNING }
        assertEquals(100.0, morning.recallPercent, 0.001)
        val evening = tod.windows.first { it.window == StudyTimeWindow.EVENING }
        assertEquals(50.0, evening.recallPercent, 0.001)
    }

    @Test
    fun testOverdueBacklogAgingAndCatchUpPacing() {
        val topics = listOf(
            Topic(id = "1", name = "A", nextPracticeDate = today.minusDays(2).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()),
            Topic(id = "2", name = "B", nextPracticeDate = today.minusDays(5).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()),
            Topic(id = "3", name = "C", nextPracticeDate = today.minusDays(10).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()),
            Topic(id = "4", name = "D", nextPracticeDate = today.minusDays(20).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()),
            // Future & today topics must NOT count as overdue
            Topic(id = "5", name = "E", nextPracticeDate = today.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()),
            Topic(id = "6", name = "F", nextPracticeDate = today.plusDays(3).atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli())
        )

        val backlog = ExpandedAnalyticsCalculator.computeOverdueBacklog(topics, zoneId, today)
        assertEquals(4, backlog.totalOverdue)
        assertEquals(3, backlog.suggestedCatchUpDays)
        assertEquals(2, backlog.extraReviewsPerDay) // ceil(4 / 3.0) = 2
        val byGroup = backlog.buckets.associate { it.group to it.count }
        assertEquals(1, byGroup[BacklogAgeGroup.ONE_TO_THREE])
        assertEquals(1, byGroup[BacklogAgeGroup.FOUR_TO_SEVEN])
        assertEquals(1, byGroup[BacklogAgeGroup.EIGHT_TO_FOURTEEN])
        assertEquals(1, byGroup[BacklogAgeGroup.FIFTEEN_PLUS])
    }

    @Test
    fun testIntakeVsGraduationVelocityFlagsExcessiveIntake() {
        val topics = (1..6).map { i ->
            Topic(
                id = "new-$i",
                name = "New Topic $i",
                createdAt = nowMillis - i * 86400_000L
            )
        }
        val logs = listOf(
            ReviewLogEntity(taskId = "new-1", rating = Rating.GOOD.value, scheduledDays = 21, reviewDate = nowMillis - 3600_000L)
        )

        val velocity = ExpandedAnalyticsCalculator.computeIntakeVsGraduation(topics, logs, zoneId, today, nowMillis)
        assertEquals(6, velocity.newTopics30d)
        assertEquals(1, velocity.graduatedTopics30d)
        assertTrue(velocity.ratioWarning)
    }

    @Test
    fun testStudySessionDepthSplitsOnGapGreaterThan30Minutes() {
        val base = today.atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val logs = listOf(
            // Session 1: 3 reviews separated by 10m each
            ReviewLogEntity(taskId = "a", rating = 3, reviewDate = base),
            ReviewLogEntity(taskId = "b", rating = 3, reviewDate = base + 10 * 60_000L),
            ReviewLogEntity(taskId = "c", rating = 4, reviewDate = base + 20 * 60_000L),
            // Session 2 after 35-minute break (> 30m): 1 review
            ReviewLogEntity(taskId = "d", rating = 2, reviewDate = base + 55 * 60_000L)
        )

        val depth = ExpandedAnalyticsCalculator.computeStudySessionDepth(logs, logs, zoneId, today)
        assertEquals(2, depth.totalSessions)
        assertEquals(2.0, depth.averageReviewsPerSession, 0.001)
        assertEquals(3, depth.longestSessionReviews)
        assertEquals(2, depth.sessionsThisWeek)
    }
}
