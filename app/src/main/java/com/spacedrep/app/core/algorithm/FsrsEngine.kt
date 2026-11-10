package com.spacedrep.app.core.algorithm

import java.util.concurrent.TimeUnit
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

class FsrsEngine(
    private val weights: DoubleArray = FsrsWeights.DEFAULT
) {
    init {
        require(weights.size == 21) { "Expected 21 parameters, got ${weights.size}" }
    }

    private val decay: Double = -weights[20] // -0.2
    private val factor: Double = 0.90.pow(1.0 / decay) - 1.0 // 0.9^(-5) - 1 ≈ 0.69348

    fun initialDifficulty(rating: Rating): Double {
        val g = rating.value
        val raw = weights[4] - exp(weights[5] * (g - 1)) + 1.0
        return raw.coerceIn(1.0, 10.0)
    }

    fun nextDifficulty(currentDifficulty: Double, rating: Rating): Double {
        val g = rating.value
        val deltaD = -(weights[6] * (g - 3))
        val linearD = currentDifficulty + deltaD * (10.0 - currentDifficulty) / 9.0
        val d0Good = initialDifficulty(Rating.GOOD)
        val meanReverted = weights[7] * d0Good + (1.0 - weights[7]) * linearD
        return meanReverted.coerceIn(1.0, 10.0)
    }

    fun initialStability(rating: Rating): Double {
        return max(weights[rating.value - 1], 0.001)
    }

    fun retrievability(elapsedDays: Double, stability: Double): Double {
        if (stability <= 0.0) return 0.0
        return (1.0 + factor * elapsedDays / stability).pow(decay)
    }

    fun nextStability(
        difficulty: Double,
        rating: Rating,
        retrievability: Double,
        stability: Double
    ): Double {
        return if (rating == Rating.AGAIN) {
            // Lapse
            val lapseS = weights[11] * difficulty.pow(-weights[12]) *
                    ((stability + 1.0).pow(weights[13]) - 1.0) *
                    exp((1.0 - retrievability) * weights[14])
            val maxLapse = stability / exp(weights[17] * weights[18])
            max(min(lapseS, maxLapse), 0.001)
        } else {
            // Successful recall
            val hardMultiplier = if (rating == Rating.HARD) weights[15] else 1.0
            val easyMultiplier = if (rating == Rating.EASY) weights[16] else 1.0
            val gain = exp(weights[8]) *
                    (11.0 - difficulty) *
                    stability.pow(-weights[9]) *
                    (exp((1.0 - retrievability) * weights[10]) - 1.0) *
                    hardMultiplier *
                    easyMultiplier
            val newS = stability * (1.0 + gain)
            max(newS, 0.001)
        }
    }

    fun shortTermStability(stability: Double, rating: Rating): Double {
        val r = exp(weights[17] * (rating.value - 3 + weights[18])) * stability.pow(-weights[19])
        val multiplier = if (rating == Rating.GOOD || rating == Rating.EASY) max(r, 1.0) else r
        return max(stability * multiplier, 0.001)
    }

    fun calculateInterval(
        stability: Double,
        targetRetention: Double = 0.90,
        maxInterval: Int = 36500
    ): Int {
        val intervalRaw = if (targetRetention == 0.90) {
            stability.roundToInt()
        } else {
            val retFactor = targetRetention.pow(1.0 / decay) - 1.0
            (stability / factor * retFactor).roundToInt()
        }
        return intervalRaw.coerceIn(1, maxInterval)
    }

    fun reviewTopic(
        currentStability: Double,
        currentDifficulty: Double,
        lastReviewTime: Long?,
        currentState: State,
        currentReviewCount: Int,
        rating: Rating,
        targetRetention: Double = 0.90,
        maxInterval: Int = 36500,
        currentTime: Long = System.currentTimeMillis()
    ): FsrsResult {
        val isFirstReview = currentState == State.NEW || currentStability <= 0.0

        val (newStability, newDifficulty) = if (isFirstReview) {
            Pair(initialStability(rating), initialDifficulty(rating))
        } else {
            val elapsedMillis = if (lastReviewTime != null) currentTime - lastReviewTime else 0L
            val elapsedDays = max(0.0, elapsedMillis.toDouble() / TimeUnit.DAYS.toMillis(1))

            if (elapsedDays < 1.0) {
                // Short-term / same-day review
                Pair(
                    shortTermStability(currentStability, rating),
                    nextDifficulty(currentDifficulty, rating)
                )
            } else {
                val r = retrievability(elapsedDays, currentStability)
                Pair(
                    nextStability(currentDifficulty, rating, r, currentStability),
                    nextDifficulty(currentDifficulty, rating)
                )
            }
        }

        val scheduledIntervalDays = calculateInterval(newStability, targetRetention, maxInterval)
        val nextPracticeDate = currentTime + TimeUnit.DAYS.toMillis(scheduledIntervalDays.toLong())

        val nextState = when (rating) {
            Rating.AGAIN -> if (isFirstReview) State.LEARNING else State.RELEARNING
            else -> State.REVIEW
        }

        val elapsedDaysActual = if (lastReviewTime != null) {
            max(0, TimeUnit.MILLISECONDS.toDays(currentTime - lastReviewTime).toInt())
        } else {
            0
        }

        return FsrsResult(
            stability = newStability,
            difficulty = newDifficulty,
            scheduledDays = scheduledIntervalDays,
            elapsedDays = elapsedDaysActual,
            state = nextState,
            nextPracticeDate = nextPracticeDate,
            reviewCount = currentReviewCount + 1
        )
    }
}
