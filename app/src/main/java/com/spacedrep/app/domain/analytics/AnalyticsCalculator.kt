package com.spacedrep.app.domain.analytics

import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.core.algorithm.MasteryLevel
import com.spacedrep.app.domain.model.Topic
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object AnalyticsCalculator {

    private val dayLabelFormat = DateTimeFormatter.ofPattern("EEE")
    private val dateLabelFormat = DateTimeFormatter.ofPattern("MMM d")
    private val isoFormat = DateTimeFormatter.ISO_LOCAL_DATE

    fun calculate(
        allTopics: List<Topic>,
        allLogs: List<ReviewLogEntity>,
        timeframe: AnalyticsTimeframe = AnalyticsTimeframe.LAST_30_DAYS,
        selectedProject: String? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): AnalyticsDashboardData {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startOfToday = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endOfToday = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1

        // Filter topics by selected project if specified
        val filteredTopics = if (selectedProject != null) {
            allTopics.filter { it.project == selectedProject }
        } else {
            allTopics
        }

        // Filter logs by project AND strictly exclude malformed (<= 0) or future (> nowMillis) review events
        val filteredTopicIds = filteredTopics.mapTo(HashSet()) { it.id }
        val validHistoricalLogs = (if (selectedProject != null) {
            allLogs.filter { it.project == selectedProject || it.taskId in filteredTopicIds }
        } else {
            allLogs
        }).filter { it.reviewDate in 1L..nowMillis }

        // Filter valid logs by selected timeframe
        val cutoffTimestamp = timeframe.days?.let { days ->
            today.minusDays(days.toLong() - 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        } ?: 0L

        val logsInRange = validHistoricalLogs.filter { it.reviewDate >= cutoffTimestamp }

        // Overview metrics
        val totalProjects = allTopics.mapNotNull { it.project }.distinct().size
        val totalTopicsCount = filteredTopics.size
        val totalReviewsCount = logsInRange.size

        // Period review counts from actual review logs
        val weekStartMillis = today.minusDays(6).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthStartMillis = today.minusDays(29).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val reviewsToday = validHistoricalLogs.count { it.reviewDate in startOfToday..nowMillis }
        val reviewsThisWeek = validHistoricalLogs.count { it.reviewDate >= weekStartMillis }
        val reviewsThisMonth = validHistoricalLogs.count { it.reviewDate >= monthStartMillis }

        val dueTodayCount = filteredTopics.count { it.nextPracticeDate in 0..endOfToday }
        val overdueCount = filteredTopics.count { it.nextPracticeDate in 1 until startOfToday }
        val upcoming7DaysCount = filteredTopics.count {
            it.nextPracticeDate in (endOfToday + 1)..(endOfToday + 7L * 86400000L)
        }

        // Mastery counts based on verified scheduling thresholds
        val unseenCount = filteredTopics.count { it.scheduledDays <= 1 }
        val learningCount = filteredTopics.count { it.scheduledDays in 2..6 }
        val developingCount = filteredTopics.count { it.scheduledDays in 7..21 }
        val masteredCount = filteredTopics.count { it.scheduledDays > 21 }
        val overallMasteryPct = if (totalTopicsCount > 0) {
            (masteredCount.toDouble() / totalTopicsCount) * 100.0
        } else 0.0

        // Retention calculation: Good (3) + Easy (4) / Total in range
        val successReviews = logsInRange.count { it.rating >= 3 }
        val retentionRate = if (logsInRange.isNotEmpty()) {
            (successReviews.toDouble() / logsInRange.size) * 100.0
        } else 0.0

        // Habit & Streaks (computed strictly across valid qualifying historical review logs)
        val latestLog = validHistoricalLogs.maxByOrNull { it.reviewDate }
        val latestActivityDate: LocalDate? = latestLog?.let {
            Instant.ofEpochMilli(it.reviewDate).atZone(zoneId).toLocalDate()
        }

        val latestActivityLabel: String = when {
            latestActivityDate == null -> "No activity recorded yet"
            latestActivityDate == today -> "Today (${today.format(dateLabelFormat)})"
            latestActivityDate == today.minusDays(1) -> "Yesterday (${latestActivityDate.format(dateLabelFormat)})"
            else -> {
                val daysAgo = ChronoUnit.DAYS.between(latestActivityDate, today)
                "${latestActivityDate.format(dateLabelFormat)} ($daysAgo days ago)"
            }
        }

        val activeDatesSet = validHistoricalLogs.map {
            Instant.ofEpochMilli(it.reviewDate).atZone(zoneId).toLocalDate()
        }.toSet()

        val activeDatesInRangeSet = logsInRange.map {
            Instant.ofEpochMilli(it.reviewDate).atZone(zoneId).toLocalDate()
        }.toSet()

        val (currentStreak, longestStreak) = calculateStreaks(activeDatesSet, today)
        val totalActiveDays = activeDatesInRangeSet.size

        val daysCovered = timeframe.days ?: if (activeDatesSet.isNotEmpty()) {
            val minDate = activeDatesSet.minOrNull() ?: today
            ChronoUnit.DAYS.between(minDate, today).toInt().coerceAtLeast(1)
        } else 30

        val avgDailyReviews = if (daysCovered > 0) totalReviewsCount.toDouble() / daysCovered else 0.0
        val avgWeeklyReviews = avgDailyReviews * 7.0

        val consistencyPct = if (daysCovered > 0) {
            val activeInRange = activeDatesSet.count { !it.isBefore(today.minusDays(daysCovered.toLong() - 1)) }
            (activeInRange.toDouble() / daysCovered) * 100.0
        } else 0.0

        // Weekday activity distribution
        val weekdayCounts = mutableMapOf<java.time.DayOfWeek, Int>()
        java.time.DayOfWeek.entries.forEach { weekdayCounts[it] = 0 }
        logsInRange.forEach { log ->
            val dow = Instant.ofEpochMilli(log.reviewDate).atZone(zoneId).dayOfWeek
            weekdayCounts[dow] = (weekdayCounts[dow] ?: 0) + 1
        }
        val bestWeekday = weekdayCounts.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key?.name?.lowercase()
            ?.replaceFirstChar { it.uppercase() } ?: "None"
        val leastActiveWeekday = weekdayCounts.minByOrNull { it.value }?.key?.name?.lowercase()
            ?.replaceFirstChar { it.uppercase() } ?: "None"

        // Heatmap: 52 weeks aligned to Monday..Sunday, ending with the current week
        val heatmapDays = mutableListOf<DailyActivity>()
        val logCountsByDate = validHistoricalLogs.groupingBy {
            Instant.ofEpochMilli(it.reviewDate).atZone(zoneId).toLocalDate()
        }.eachCount()

        val currentWeekMonday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val totalWeeks = 52
        val gridStartDate = currentWeekMonday.minusWeeks((totalWeeks - 1).toLong())
        val totalGridDays = totalWeeks * 7

        for (i in 0 until totalGridDays) {
            val d = gridStartDate.plusDays(i.toLong())
            val isFuture = d.isAfter(today)
            val count = if (isFuture) 0 else (logCountsByDate[d] ?: 0)
            val intensity = when {
                isFuture || count == 0 -> 0
                count in 1..2 -> 1
                count in 3..5 -> 2
                count in 6..10 -> 3
                else -> 4
            }
            heatmapDays.add(
                DailyActivity(
                    date = d,
                    dateString = d.format(isoFormat),
                    reviewCount = count,
                    intensity = intensity,
                    isFuture = isFuture
                )
            )
        }

        // Historical 14-day Daily Review & Retention Trend
        val logsByLocalDate = validHistoricalLogs.groupBy {
            Instant.ofEpochMilli(it.reviewDate).atZone(zoneId).toLocalDate()
        }
        val historicalTrend14Days = (13L downTo 0L).map { daysBack ->
            val d = today.minusDays(daysBack)
            val dayLogs = logsByLocalDate[d].orEmpty()
            val okCount = dayLogs.count { it.rating >= 3 }
            val retPct = if (dayLogs.isNotEmpty()) (okCount.toDouble() / dayLogs.size) * 100.0 else 0.0
            DailyTrendPoint(
                date = d,
                label = d.format(dateLabelFormat),
                reviewCount = dayLogs.size,
                successCount = okCount,
                retentionPercent = retPct
            )
        }

        // Rating breakdown
        val rating1Count = logsInRange.count { it.rating == 1 }
        val rating2Count = logsInRange.count { it.rating == 2 }
        val rating3Count = logsInRange.count { it.rating == 3 }
        val rating4Count = logsInRange.count { it.rating == 4 }
        val totalR = logsInRange.size.toDouble().coerceAtLeast(1.0)

        val ratingDistribution = listOf(
            RatingBreakdown(1, "Again", rating1Count, (rating1Count / totalR) * 100.0),
            RatingBreakdown(2, "Hard", rating2Count, (rating2Count / totalR) * 100.0),
            RatingBreakdown(3, "Good", rating3Count, (rating3Count / totalR) * 100.0),
            RatingBreakdown(4, "Easy", rating4Count, (rating4Count / totalR) * 100.0)
        )

        // Mastery breakdown
        val totalT = totalTopicsCount.toDouble().coerceAtLeast(1.0)
        val masteryDistribution = listOf(
            MasteryStageBreakdown("Unseen", unseenCount, (unseenCount / totalT) * 100.0),
            MasteryStageBreakdown("Learning", learningCount, (learningCount / totalT) * 100.0),
            MasteryStageBreakdown("Developing", developingCount, (developingCount / totalT) * 100.0),
            MasteryStageBreakdown("Mastered", masteredCount, (masteredCount / totalT) * 100.0)
        )

        // Project Analytics (valid historical logs only)
        val projectGroups = allTopics.groupBy { it.project ?: "No Project" }
        val projectBreakdowns = projectGroups.map { (projName, pTopics) ->
            val targetProjectKey = if (projName == "No Project") null else projName
            val pLogs = allLogs.filter { it.project == targetProjectKey && it.reviewDate in 1L..nowMillis }
            val pMastered = pTopics.count { it.scheduledDays > 21 }
            val pDeveloping = pTopics.count { it.scheduledDays in 7..21 }
            val pLearning = pTopics.count { it.scheduledDays in 2..6 }
            val pUnseen = pTopics.count { it.scheduledDays <= 1 }
            val pDue = pTopics.count { it.nextPracticeDate in 0..endOfToday }
            val pOverdue = pTopics.count { it.nextPracticeDate in 1 until startOfToday }
            val pTotal = pTopics.size.coerceAtLeast(1)

            ProjectAnalytics(
                projectName = projName,
                totalTopics = pTopics.size,
                masteredTopics = pMastered,
                developingTopics = pDeveloping,
                learningTopics = pLearning,
                unseenTopics = pUnseen,
                dueTopics = pDue,
                overdueTopics = pOverdue,
                totalReviews = pLogs.size,
                masteryPercentage = (pMastered.toDouble() / pTotal) * 100.0
            )
        }.sortedByDescending { it.totalTopics }

        // Future workload forecast (Next 7 and 30 days)
        val forecast7Days = (0..6).map { offset ->
            val day = today.plusDays(offset.toLong())
            val dayStart = day.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val dayEnd = day.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
            val count = filteredTopics.count { it.nextPracticeDate in dayStart..dayEnd }
            ForecastDay(
                date = day,
                dayLabel = if (offset == 0) "Today" else day.format(dayLabelFormat),
                dateLabel = day.format(dateLabelFormat),
                scheduledCount = count
            )
        }

        val forecast30Days = (0..29).map { offset ->
            val day = today.plusDays(offset.toLong())
            val dayStart = day.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val dayEnd = day.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1
            val count = filteredTopics.count { it.nextPracticeDate in dayStart..dayEnd }
            ForecastDay(
                date = day,
                dayLabel = if (offset == 0) "Today" else day.format(dayLabelFormat),
                dateLabel = day.format(dateLabelFormat),
                scheduledCount = count
            )
        }

        // Leech topics (topics with repeated failures: reviewCount >= 2 and state is LEARNING or RELEARNING)
        val leechTopics = filteredTopics.filter {
            it.reviewCount >= 2 && (it.state == State.LEARNING || it.state == State.RELEARNING)
        }.sortedBy { it.stability }

        val topMasteredTopics = filteredTopics.filter {
            it.scheduledDays > 21
        }.sortedByDescending { it.stability }.take(5)

        // Data-driven Insights
        val insights = mutableListOf<StudyInsight>()

        if (currentStreak >= 3) {
            insights.add(
                StudyInsight(
                    title = "$currentStreak-Day Study Streak Active",
                    description = "Consistent daily recall solidifies synaptic connections. Keep reviewing today to preserve your momentum!",
                    category = InsightCategory.SUCCESS,
                    type = StudyInsightType.STREAK,
                    countArg = currentStreak
                )
            )
        }

        if (retentionRate >= 85.0 && logsInRange.size >= 5) {
            insights.add(
                StudyInsight(
                    title = "Optimal Memory Retention: ${retentionRate.toInt()}%",
                    description = "Your recall accuracy on Good/Easy aligns with the target retention threshold of the FSRS algorithm.",
                    category = InsightCategory.SUCCESS,
                    type = StudyInsightType.RETENTION_GOOD,
                    countArg = retentionRate.toInt()
                )
            )
        } else if (retentionRate < 75.0 && logsInRange.size >= 5) {
            insights.add(
                StudyInsight(
                    title = "Recall Dip Observed: ${retentionRate.toInt()}%",
                    description = "Retention is below target. Consider increasing your Target Retention in Settings to schedule shorter revision intervals.",
                    category = InsightCategory.WARNING,
                    type = StudyInsightType.RETENTION_LOW,
                    countArg = retentionRate.toInt()
                )
            )
        }

        if (leechTopics.isNotEmpty()) {
            insights.add(
                StudyInsight(
                    title = "${leechTopics.size} Concept${if (leechTopics.size > 1) "s" else ""} Need Simplification",
                    description = "Topics with repeated 'Again' or 'Hard' ratings may be too broad. Break '${leechTopics.first().name}' into smaller sub-topics.",
                    category = InsightCategory.WARNING,
                    type = StudyInsightType.LEECH,
                    countArg = leechTopics.size,
                    primaryArg = leechTopics.first().name
                )
            )
        }

        val heavyUpcomingDay = forecast7Days.drop(1).maxByOrNull { it.scheduledCount }
        if (heavyUpcomingDay != null && heavyUpcomingDay.scheduledCount >= 5) {
            insights.add(
                StudyInsight(
                    title = "Workload Spike on ${heavyUpcomingDay.dayLabel} (${heavyUpcomingDay.dateLabel})",
                    description = "${heavyUpcomingDay.scheduledCount} topics are scheduled for review. Consider studying in advance to smooth your revision load.",
                    category = InsightCategory.INFO,
                    type = StudyInsightType.SPIKE,
                    countArg = heavyUpcomingDay.scheduledCount,
                    primaryArg = heavyUpcomingDay.dayLabel,
                    secondaryArg = heavyUpcomingDay.dateLabel
                )
            )
        }

        if (bestWeekday != "None") {
            insights.add(
                StudyInsight(
                    title = "Peak Revision Day: $bestWeekday",
                    description = "You complete the highest volume of spaced repetitions on ${bestWeekday}s. Excellent habit pattern!",
                    category = InsightCategory.TREND,
                    type = StudyInsightType.WEEKDAY,
                    primaryArg = bestWeekday
                )
            )
        }

        val challengingTopics = ExpandedAnalyticsCalculator.computeChallengingTopics(filteredTopics, validHistoricalLogs)
        val intervalDistribution = ExpandedAnalyticsCalculator.computeIntervalDistribution(filteredTopics)
        val forgettingCurve = ExpandedAnalyticsCalculator.computeForgettingCurve(logsInRange)
        val timeOfDayPerformance = ExpandedAnalyticsCalculator.computeTimeOfDayPerformance(logsInRange, zoneId)
        val overdueBacklog = ExpandedAnalyticsCalculator.computeOverdueBacklog(filteredTopics, zoneId, today)
        val intakeVsGraduation = ExpandedAnalyticsCalculator.computeIntakeVsGraduation(
            topics = filteredTopics,
            historicalLogs = validHistoricalLogs,
            zoneId = zoneId,
            today = today,
            nowMillis = nowMillis
        )
        val studySessionDepth = ExpandedAnalyticsCalculator.computeStudySessionDepth(
            scopedLogs = logsInRange,
            allHistoricalLogs = validHistoricalLogs,
            zoneId = zoneId,
            today = today
        )

        return AnalyticsDashboardData(
            timeframe = timeframe,
            selectedProject = selectedProject,
            totalProjects = totalProjects,
            totalTopics = totalTopicsCount,
            totalReviews = totalReviewsCount,
            reviewsToday = reviewsToday,
            reviewsThisWeek = reviewsThisWeek,
            reviewsThisMonth = reviewsThisMonth,
            reviewsDueToday = dueTodayCount,
            overdueReviews = overdueCount,
            upcomingNext7Days = upcoming7DaysCount,
            masteredCount = masteredCount,
            developingCount = developingCount,
            learningCount = learningCount,
            unseenCount = unseenCount,
            overallMasteryPercentage = overallMasteryPct,
            retentionRatePercentage = retentionRate,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalActiveDays = totalActiveDays,
            latestActivityDate = latestActivityDate,
            latestActivityLabel = latestActivityLabel,
            averageDailyReviews = avgDailyReviews,
            averageWeeklyReviews = avgWeeklyReviews,
            consistencyPercentage = consistencyPct,
            bestWeekday = bestWeekday,
            leastActiveWeekday = leastActiveWeekday,
            heatmapDays = heatmapDays,
            historicalTrend14Days = historicalTrend14Days,
            ratingDistribution = ratingDistribution,
            masteryDistribution = masteryDistribution,
            projectBreakdowns = projectBreakdowns,
            forecast7Days = forecast7Days,
            forecast30Days = forecast30Days,
            insights = insights,
            leechTopics = leechTopics,
            topMasteredTopics = topMasteredTopics,
            challengingTopics = challengingTopics,
            intervalDistribution = intervalDistribution,
            forgettingCurve = forgettingCurve,
            timeOfDayPerformance = timeOfDayPerformance,
            overdueBacklog = overdueBacklog,
            intakeVsGraduation = intakeVsGraduation,
            studySessionDepth = studySessionDepth
        )
    }

    private fun calculateStreaks(activeDates: Set<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (activeDates.isEmpty()) return Pair(0, 0)

        // Current streak: check today or yesterday
        var current = 0
        var checkDate = if (activeDates.contains(today)) today else today.minusDays(1)

        while (activeDates.contains(checkDate)) {
            current++
            checkDate = checkDate.minusDays(1)
        }

        // Longest streak
        val sortedDates = activeDates.sorted()
        var longest = 0
        var currentRunning = 0
        var prevDate: LocalDate? = null

        for (d in sortedDates) {
            if (prevDate == null || d == prevDate.plusDays(1)) {
                currentRunning++
            } else if (d != prevDate) {
                currentRunning = 1
            }
            if (currentRunning > longest) {
                longest = currentRunning
            }
            prevDate = d
        }

        return Pair(current, longest)
    }
}
