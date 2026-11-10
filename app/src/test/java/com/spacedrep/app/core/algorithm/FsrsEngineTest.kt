package com.spacedrep.app.core.algorithm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class FsrsEngineTest {

    private val engine = FsrsEngine()

    @Test
    fun testInitialStabilityMatchesVerifiedWeights() {
        assertEquals(0.2172, engine.initialStability(Rating.AGAIN), 0.0001)
        assertEquals(1.1771, engine.initialStability(Rating.HARD), 0.0001)
        assertEquals(3.2602, engine.initialStability(Rating.GOOD), 0.0001)
        assertEquals(16.1507, engine.initialStability(Rating.EASY), 0.0001)
    }

    @Test
    fun testFirstReviewCalculations() {
        val now = System.currentTimeMillis()
        val resultGood = engine.reviewTopic(
            currentStability = 0.0,
            currentDifficulty = 0.0,
            lastReviewTime = null,
            currentState = State.NEW,
            currentReviewCount = 0,
            rating = Rating.GOOD,
            targetRetention = 0.90,
            maxInterval = 36500,
            currentTime = now
        )

        assertEquals(3.2602, resultGood.stability, 0.001)
        assertEquals(3, resultGood.scheduledDays)
        assertEquals(State.REVIEW, resultGood.state)
        assertEquals(1, resultGood.reviewCount)
        assertEquals(now + TimeUnit.DAYS.toMillis(3), resultGood.nextPracticeDate)
    }

    @Test
    fun testFirstReviewAgainSetsLearningState() {
        val now = System.currentTimeMillis()
        val resultAgain = engine.reviewTopic(
            currentStability = 0.0,
            currentDifficulty = 0.0,
            lastReviewTime = null,
            currentState = State.NEW,
            currentReviewCount = 0,
            rating = Rating.AGAIN,
            targetRetention = 0.90,
            maxInterval = 36500,
            currentTime = now
        )

        assertEquals(0.2172, resultAgain.stability, 0.001)
        assertEquals(State.LEARNING, resultAgain.state)
        assertEquals(1, resultAgain.reviewCount)
    }

    @Test
    fun testFirstReviewEasyGivesLongInterval() {
        val now = System.currentTimeMillis()
        val resultEasy = engine.reviewTopic(
            currentStability = 0.0,
            currentDifficulty = 0.0,
            lastReviewTime = null,
            currentState = State.NEW,
            currentReviewCount = 0,
            rating = Rating.EASY,
            targetRetention = 0.90,
            maxInterval = 36500,
            currentTime = now
        )

        assertEquals(16.1507, resultEasy.stability, 0.001)
        assertEquals(16, resultEasy.scheduledDays)
        assertEquals(State.REVIEW, resultEasy.state)
    }

    @Test
    fun testSubsequentReviewIncreasesStability() {
        val day1 = System.currentTimeMillis()
        val firstResult = engine.reviewTopic(
            currentStability = 0.0,
            currentDifficulty = 0.0,
            lastReviewTime = null,
            currentState = State.NEW,
            currentReviewCount = 0,
            rating = Rating.GOOD,
            targetRetention = 0.90,
            maxInterval = 36500,
            currentTime = day1
        )

        // 3 days later:
        val day4 = day1 + TimeUnit.DAYS.toMillis(3)
        val secondResult = engine.reviewTopic(
            currentStability = firstResult.stability,
            currentDifficulty = firstResult.difficulty,
            lastReviewTime = day1,
            currentState = firstResult.state,
            currentReviewCount = firstResult.reviewCount,
            rating = Rating.GOOD,
            targetRetention = 0.90,
            maxInterval = 36500,
            currentTime = day4
        )

        assertTrue("Stability should increase after successful review", secondResult.stability > firstResult.stability)
        assertTrue("Scheduled days should increase", secondResult.scheduledDays > firstResult.scheduledDays)
        assertEquals(2, secondResult.reviewCount)
    }

    @Test
    fun testMasteryLevelThresholds() {
        assertEquals(MasteryLevel.UNSEEN, MasteryLevel.fromScheduledDays(0))
        assertEquals(MasteryLevel.UNSEEN, MasteryLevel.fromScheduledDays(1))
        assertEquals(MasteryLevel.LEARNING, MasteryLevel.fromScheduledDays(2))
        assertEquals(MasteryLevel.LEARNING, MasteryLevel.fromScheduledDays(6))
        assertEquals(MasteryLevel.DEVELOPING, MasteryLevel.fromScheduledDays(7))
        assertEquals(MasteryLevel.DEVELOPING, MasteryLevel.fromScheduledDays(21))
        assertEquals(MasteryLevel.MASTERED, MasteryLevel.fromScheduledDays(22))
        assertEquals(MasteryLevel.MASTERED, MasteryLevel.fromScheduledDays(100))
    }

    @Test
    fun testMaxIntervalClamping() {
        val interval = engine.calculateInterval(
            stability = 500.0,
            targetRetention = 0.90,
            maxInterval = 365
        )
        assertEquals(365, interval)
    }

    @Test
    fun testRetentionScalingChangesInterval() {
        val stability = 10.0
        val intervalStandard = engine.calculateInterval(stability, targetRetention = 0.90)
        val intervalHighRetention = engine.calculateInterval(stability, targetRetention = 0.95)
        val intervalLowRetention = engine.calculateInterval(stability, targetRetention = 0.80)

        assertEquals(10, intervalStandard)
        assertTrue("Higher retention requires shorter review interval", intervalHighRetention < intervalStandard)
        assertTrue("Lower retention allows longer review interval", intervalLowRetention > intervalStandard)
    }

    @Test
    fun testShortTermStabilityFormula() {
        val initialS = 3.26
        val shortTermGood = engine.shortTermStability(initialS, Rating.GOOD)
        val shortTermEasy = engine.shortTermStability(initialS, Rating.EASY)

        assertTrue(shortTermGood >= initialS)
        assertTrue(shortTermEasy >= shortTermGood)
    }
}
