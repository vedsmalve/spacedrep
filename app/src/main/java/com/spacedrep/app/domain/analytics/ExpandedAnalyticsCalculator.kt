package com.spacedrep.app.domain.analytics

import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.domain.model.Topic
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil

/**
 * Pure JVM calculations for the 7 expanded v1.2.0 Analytics cards.
 * Executed on Dispatchers.Default via AnalyticsCalculator without blocking UI rendering.
 */
internal object ExpandedAnalyticsCalculator {

    const val SESSION_GAP_MILLIS = 30L * 60L * 1000L
    const val MIN_FORGETTING_SAMPLES = 3

    fun computeChallengingTopics(
        topics: List<Topic>,
        historicalLogs: List<ReviewLogEntity>
    ): List<ChallengingTopicItem> {
        if (topics.isEmpty() || historicalLogs.isEmpty()) return emptyList()
        val logsByTopic = historicalLogs.groupBy { it.taskId }

        return topics.mapNotNull { topic ->
            val logs = logsByTopic[topic.id].orEmpty()
            val lapses = logs.count { it.rating == Rating.AGAIN.value }
            if (lapses <= 0) return@mapNotNull null
            val lastRating = logs.maxByOrNull { it.reviewDate }?.rating
            ChallengingTopicItem(
                topicId = topic.id,
                topicName = topic.name,
                projectName = topic.project,
                lapseCount = lapses,
                totalReviews = logs.size,
                lastRatingValue = lastRating,
                difficulty = topic.difficulty,
                stability = topic.stability
            )
        }.sortedWith(
            compareByDescending<ChallengingTopicItem> { it.lapseCount }
                .thenByDescending { it.difficulty }
                .thenBy { it.stability }
        ).take(5)
    }

    fun computeIntervalDistribution(topics: List<Topic>): IntervalDistributionData {
        val active = topics.filter { (it.reviewCount > 0 || it.state != State.NEW) && it.scheduledDays >= 1 }
        val sortedIntervals = active.map { it.scheduledDays }.sorted()

        val counts = linkedMapOf(
            IntervalHorizonBucket.ONE_TO_THREE to 0,
            IntervalHorizonBucket.FOUR_TO_SEVEN to 0,
            IntervalHorizonBucket.EIGHT_TO_TWENTY_ONE to 0,
            IntervalHorizonBucket.TWENTY_TWO_TO_FIFTY_NINE to 0,
            IntervalHorizonBucket.SIXTY_PLUS to 0
        )

        for (days in sortedIntervals) {
            val bucket = when {
                days <= 3 -> IntervalHorizonBucket.ONE_TO_THREE
                days <= 7 -> IntervalHorizonBucket.FOUR_TO_SEVEN
                days <= 21 -> IntervalHorizonBucket.EIGHT_TO_TWENTY_ONE
                days <= 59 -> IntervalHorizonBucket.TWENTY_TWO_TO_FIFTY_NINE
                else -> IntervalHorizonBucket.SIXTY_PLUS
            }
            counts[bucket] = (counts[bucket] ?: 0) + 1
        }

        val median = if (sortedIntervals.isEmpty()) {
            0.0
        } else {
            val mid = sortedIntervals.size / 2
            if (sortedIntervals.size % 2 == 1) {
                sortedIntervals[mid].toDouble()
            } else {
                (sortedIntervals[mid - 1] + sortedIntervals[mid]) / 2.0
            }
        }

        val avg = if (sortedIntervals.isEmpty()) 0.0 else sortedIntervals.average()

        return IntervalDistributionData(
            buckets = counts.entries.map { IntervalBucketCount(it.key, it.value) },
            medianIntervalDays = median,
            averageIntervalDays = avg,
            activeTopicCount = active.size
        )
    }

    fun computeForgettingCurve(scopedLogs: List<ReviewLogEntity>): ForgettingCurveData {
        val intervalLogs = scopedLogs.filter { it.elapsedDays >= 1 }
        val grouped = linkedMapOf<ForgettingIntervalGroup, MutableList<ReviewLogEntity>>(
            ForgettingIntervalGroup.SHORT to mutableListOf(),
            ForgettingIntervalGroup.MEDIUM to mutableListOf(),
            ForgettingIntervalGroup.LONG to mutableListOf(),
            ForgettingIntervalGroup.MATURE to mutableListOf()
        )

        for (log in intervalLogs) {
            val group = when {
                log.elapsedDays <= 3 -> ForgettingIntervalGroup.SHORT
                log.elapsedDays <= 14 -> ForgettingIntervalGroup.MEDIUM
                log.elapsedDays <= 29 -> ForgettingIntervalGroup.LONG
                else -> ForgettingIntervalGroup.MATURE
            }
            grouped[group]?.add(log)
        }

        val points = grouped.entries.map { (group, logs) ->
            val total = logs.size
            val success = logs.count { it.rating == Rating.GOOD.value || it.rating == Rating.EASY.value }
            val recallPct = if (total > 0) (success * 100.0 / total) else null
            ForgettingCurvePoint(
                group = group,
                totalSamples = total,
                successSamples = success,
                recallPercent = recallPct,
                hasSufficientSamples = total >= MIN_FORGETTING_SAMPLES
            )
        }

        return ForgettingCurveData(
            points = points,
            totalEvaluatedReviews = intervalLogs.size
        )
    }

    fun computeTimeOfDayPerformance(
        scopedLogs: List<ReviewLogEntity>,
        zoneId: ZoneId
    ): TimeOfDayPerformanceData {
        val grouped = linkedMapOf<StudyTimeWindow, MutableList<ReviewLogEntity>>(
            StudyTimeWindow.MORNING to mutableListOf(),
            StudyTimeWindow.AFTERNOON to mutableListOf(),
            StudyTimeWindow.EVENING to mutableListOf(),
            StudyTimeWindow.NIGHT to mutableListOf()
        )

        for (log in scopedLogs) {
            val hour = Instant.ofEpochMilli(log.reviewDate).atZone(zoneId).hour
            val window = when (hour) {
                in 5..10 -> StudyTimeWindow.MORNING
                in 11..16 -> StudyTimeWindow.AFTERNOON
                in 17..21 -> StudyTimeWindow.EVENING
                else -> StudyTimeWindow.NIGHT
            }
            grouped[window]?.add(log)
        }

        val stats = grouped.entries.map { (window, logs) ->
            val total = logs.size
            val success = logs.count { it.rating == Rating.GOOD.value || it.rating == Rating.EASY.value }
            val pct = if (total > 0) (success * 100.0 / total) else 0.0
            TimeOfDayWindowStats(
                window = window,
                totalReviews = total,
                successReviews = success,
                recallPercent = pct
            )
        }

        val candidatesWithThreePlus = stats.filter { it.totalReviews >= 3 }
        val pool = candidatesWithThreePlus.ifEmpty { stats.filter { it.totalReviews > 0 } }
        val bestWindow = pool.maxWithOrNull(
            compareBy<TimeOfDayWindowStats> { it.recallPercent }
                .thenBy { it.totalReviews }
        )?.window

        return TimeOfDayPerformanceData(
            windows = stats,
            bestWindow = bestWindow,
            totalReviewsAnalyzed = scopedLogs.size
        )
    }

    fun computeOverdueBacklog(
        topics: List<Topic>,
        zoneId: ZoneId,
        today: LocalDate
    ): OverdueBacklogData {
        val counts = linkedMapOf(
            BacklogAgeGroup.ONE_TO_THREE to 0,
            BacklogAgeGroup.FOUR_TO_SEVEN to 0,
            BacklogAgeGroup.EIGHT_TO_FOURTEEN to 0,
            BacklogAgeGroup.FIFTEEN_PLUS to 0
        )

        var totalOverdue = 0
        for (topic in topics) {
            val dueLocal = Instant.ofEpochMilli(topic.nextPracticeDate).atZone(zoneId).toLocalDate()
            if (dueLocal.isBefore(today)) {
                totalOverdue++
                val overdueDays = ChronoUnit.DAYS.between(dueLocal, today).toInt().coerceAtLeast(1)
                val group = when {
                    overdueDays <= 3 -> BacklogAgeGroup.ONE_TO_THREE
                    overdueDays <= 7 -> BacklogAgeGroup.FOUR_TO_SEVEN
                    overdueDays <= 14 -> BacklogAgeGroup.EIGHT_TO_FOURTEEN
                    else -> BacklogAgeGroup.FIFTEEN_PLUS
                }
                counts[group] = (counts[group] ?: 0) + 1
            }
        }

        val catchUpDays = when {
            totalOverdue == 0 -> 0
            totalOverdue <= 10 -> 3
            totalOverdue <= 40 -> 5
            else -> 7
        }
        val extraPerDay = if (catchUpDays > 0) ceil(totalOverdue.toDouble() / catchUpDays).toInt() else 0

        return OverdueBacklogData(
            totalOverdue = totalOverdue,
            buckets = counts.entries.map { BacklogAgeBucket(it.key, it.value) },
            suggestedCatchUpDays = catchUpDays,
            extraReviewsPerDay = extraPerDay
        )
    }

    fun computeIntakeVsGraduation(
        topics: List<Topic>,
        historicalLogs: List<ReviewLogEntity>,
        zoneId: ZoneId,
        today: LocalDate,
        nowMillis: Long
    ): IntakeVsGraduationData {
        val windowStartMillis = today.minusDays(29).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val newTopics30d = topics.count { it.createdAt in windowStartMillis..nowMillis }

        val logsBeforeWindow = historicalLogs.filter { it.reviewDate in 1L until windowStartMillis }
        val previouslyGraduatedTaskIds = logsBeforeWindow
            .filter { it.scheduledDays >= 21 }
            .mapTo(HashSet()) { it.taskId }

        val logsInWindow = historicalLogs.filter { it.reviewDate in windowStartMillis..nowMillis }
        val graduatedTaskIds30d = logsInWindow
            .filter { it.scheduledDays >= 21 && it.taskId !in previouslyGraduatedTaskIds }
            .mapTo(HashSet()) { it.taskId }

        val graduatedCount = graduatedTaskIds30d.size
        val reviews30d = logsInWindow.size
        val hasHistory = newTopics30d > 0 || reviews30d > 0 || graduatedCount > 0
        val warning = newTopics30d >= 5 &&
            newTopics30d > (graduatedCount * 2) &&
            reviews30d < newTopics30d * 2

        return IntakeVsGraduationData(
            newTopics30d = newTopics30d,
            graduatedTopics30d = graduatedCount,
            reviews30d = reviews30d,
            ratioWarning = warning,
            hasSufficientHistory = hasHistory
        )
    }

    fun computeStudySessionDepth(
        scopedLogs: List<ReviewLogEntity>,
        allHistoricalLogs: List<ReviewLogEntity>,
        zoneId: ZoneId,
        today: LocalDate
    ): StudySessionDepthData {
        val timeframeSessions = groupIntoSessions(scopedLogs)
        val totalSessions = timeframeSessions.size
        val avg = if (totalSessions == 0) 0.0 else scopedLogs.size.toDouble() / totalSessions
        val longest = timeframeSessions.maxOfOrNull { it.size } ?: 0

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekStartMillis = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val allSessions = groupIntoSessions(allHistoricalLogs)
        val sessionsThisWeek = allSessions.count { session ->
            session.firstOrNull()?.let { it.reviewDate >= weekStartMillis } ?: false
        }

        return StudySessionDepthData(
            totalSessions = totalSessions,
            averageReviewsPerSession = avg,
            longestSessionReviews = longest,
            sessionsThisWeek = sessionsThisWeek
        )
    }

    internal fun groupIntoSessions(logs: List<ReviewLogEntity>): List<List<ReviewLogEntity>> {
        if (logs.isEmpty()) return emptyList()
        val sorted = logs.sortedBy { it.reviewDate }
        val sessions = mutableListOf<MutableList<ReviewLogEntity>>()
        var current = mutableListOf<ReviewLogEntity>()
        var lastTimestamp: Long? = null

        for (log in sorted) {
            if (lastTimestamp == null || (log.reviewDate - lastTimestamp) > SESSION_GAP_MILLIS) {
                if (current.isNotEmpty()) sessions.add(current)
                current = mutableListOf(log)
            } else {
                current.add(log)
            }
            lastTimestamp = log.reviewDate
        }
        if (current.isNotEmpty()) sessions.add(current)
        return sessions
    }
}
