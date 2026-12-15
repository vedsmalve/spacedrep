package com.spacedrep.app.domain.analytics

import androidx.compose.runtime.Immutable
import java.time.LocalDate

enum class AnalyticsTimeframe(val label: String, val days: Int?) {
    TODAY("Today", 1),
    LAST_7_DAYS("7 Days", 7),
    LAST_30_DAYS("30 Days", 30),
    LAST_90_DAYS("90 Days", 90),
    LAST_6_MONTHS("6 Months", 180),
    LAST_12_MONTHS("1 Year", 365),
    ALL_TIME("All Time", null)
}

@Immutable
data class DailyActivity(
    val date: LocalDate,
    val dateString: String, // yyyy-MM-dd
    val reviewCount: Int,
    val intensity: Int, // 0..4
    val isFuture: Boolean = false
)

@Immutable
data class RatingBreakdown(
    val ratingValue: Int,
    val name: String,
    val count: Int,
    val percentage: Double
)

@Immutable
data class MasteryStageBreakdown(
    val stageName: String,
    val count: Int,
    val percentage: Double
)

@Immutable
data class ProjectAnalytics(
    val projectName: String,
    val totalTopics: Int,
    val masteredTopics: Int,
    val developingTopics: Int,
    val learningTopics: Int,
    val unseenTopics: Int,
    val dueTopics: Int,
    val overdueTopics: Int,
    val totalReviews: Int,
    val masteryPercentage: Double
)

@Immutable
data class ForecastDay(
    val date: LocalDate,
    val dayLabel: String, // "Mon", "Tue", etc.
    val dateLabel: String, // "Nov 10"
    val scheduledCount: Int
)

@Immutable
data class DailyTrendPoint(
    val date: LocalDate,
    val label: String, // e.g. "Nov 10" or "M"
    val reviewCount: Int,
    val successCount: Int,
    val retentionPercent: Double
)

enum class StudyInsightType {
    STREAK,
    RETENTION_GOOD,
    RETENTION_LOW,
    LEECH,
    SPIKE,
    WEEKDAY
}

@Immutable
data class StudyInsight(
    val title: String,
    val description: String,
    val category: InsightCategory,
    val type: StudyInsightType? = null,
    val countArg: Int = 0,
    val primaryArg: String = "",
    val secondaryArg: String = ""
)

enum class InsightCategory {
    SUCCESS,
    WARNING,
    INFO,
    TREND
}

enum class IntervalHorizonBucket {
    ONE_TO_THREE,
    FOUR_TO_SEVEN,
    EIGHT_TO_TWENTY_ONE,
    TWENTY_TWO_TO_FIFTY_NINE,
    SIXTY_PLUS
}

@Immutable
data class IntervalBucketCount(
    val bucket: IntervalHorizonBucket,
    val count: Int
)

@Immutable
data class IntervalDistributionData(
    val buckets: List<IntervalBucketCount> = emptyList(),
    val medianIntervalDays: Double = 0.0,
    val averageIntervalDays: Double = 0.0,
    val activeTopicCount: Int = 0
)

enum class ForgettingIntervalGroup {
    SHORT,   // 1-3 days
    MEDIUM,  // 4-14 days
    LONG,    // 15-29 days
    MATURE   // 30+ days
}

@Immutable
data class ForgettingCurvePoint(
    val group: ForgettingIntervalGroup,
    val totalSamples: Int,
    val successSamples: Int,
    val recallPercent: Double?,
    val hasSufficientSamples: Boolean
)

@Immutable
data class ForgettingCurveData(
    val points: List<ForgettingCurvePoint> = emptyList(),
    val totalEvaluatedReviews: Int = 0
)

enum class StudyTimeWindow {
    MORNING,    // 5:00 - 10:59
    AFTERNOON,  // 11:00 - 16:59
    EVENING,    // 17:00 - 21:59
    NIGHT       // 22:00 - 4:59
}

@Immutable
data class TimeOfDayWindowStats(
    val window: StudyTimeWindow,
    val totalReviews: Int,
    val successReviews: Int,
    val recallPercent: Double
)

@Immutable
data class TimeOfDayPerformanceData(
    val windows: List<TimeOfDayWindowStats> = emptyList(),
    val bestWindow: StudyTimeWindow? = null,
    val totalReviewsAnalyzed: Int = 0
)

enum class BacklogAgeGroup {
    ONE_TO_THREE,
    FOUR_TO_SEVEN,
    EIGHT_TO_FOURTEEN,
    FIFTEEN_PLUS
}

@Immutable
data class BacklogAgeBucket(
    val group: BacklogAgeGroup,
    val count: Int
)

@Immutable
data class OverdueBacklogData(
    val totalOverdue: Int = 0,
    val buckets: List<BacklogAgeBucket> = emptyList(),
    val suggestedCatchUpDays: Int = 0,
    val extraReviewsPerDay: Int = 0
)

@Immutable
data class ChallengingTopicItem(
    val topicId: String,
    val topicName: String,
    val projectName: String?,
    val lapseCount: Int,
    val totalReviews: Int,
    val lastRatingValue: Int?,
    val difficulty: Double,
    val stability: Double
)

@Immutable
data class IntakeVsGraduationData(
    val newTopics30d: Int = 0,
    val graduatedTopics30d: Int = 0,
    val reviews30d: Int = 0,
    val ratioWarning: Boolean = false,
    val hasSufficientHistory: Boolean = false
)

@Immutable
data class StudySessionDepthData(
    val totalSessions: Int = 0,
    val averageReviewsPerSession: Double = 0.0,
    val longestSessionReviews: Int = 0,
    val sessionsThisWeek: Int = 0
)

@Immutable
data class AnalyticsDashboardData(
    val timeframe: AnalyticsTimeframe = AnalyticsTimeframe.LAST_30_DAYS,
    val selectedProject: String? = null,
    
    // Overview Metrics
    val totalProjects: Int = 0,
    val totalTopics: Int = 0,
    val totalReviews: Int = 0,
    val reviewsToday: Int = 0,
    val reviewsThisWeek: Int = 0,
    val reviewsThisMonth: Int = 0,
    val reviewsDueToday: Int = 0,
    val overdueReviews: Int = 0,
    val upcomingNext7Days: Int = 0,
    
    // Mastery & Retention
    val masteredCount: Int = 0,
    val developingCount: Int = 0,
    val learningCount: Int = 0,
    val unseenCount: Int = 0,
    val overallMasteryPercentage: Double = 0.0,
    val retentionRatePercentage: Double = 0.0, // (Good + Easy) / Total
    
    // Habit & Streak
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalActiveDays: Int = 0,
    val latestActivityDate: LocalDate? = null,
    val latestActivityLabel: String = "No activity yet",
    val averageDailyReviews: Double = 0.0,
    val averageWeeklyReviews: Double = 0.0,
    val consistencyPercentage: Double = 0.0,
    val bestWeekday: String = "N/A",
    val leastActiveWeekday: String = "N/A",
    
    // Detailed Visualizations
    val heatmapDays: List<DailyActivity> = emptyList(),
    val historicalTrend14Days: List<DailyTrendPoint> = emptyList(),
    val ratingDistribution: List<RatingBreakdown> = emptyList(),
    val masteryDistribution: List<MasteryStageBreakdown> = emptyList(),
    val projectBreakdowns: List<ProjectAnalytics> = emptyList(),
    val forecast7Days: List<ForecastDay> = emptyList(),
    val forecast30Days: List<ForecastDay> = emptyList(),
    val insights: List<StudyInsight> = emptyList(),
    
    // High-friction / Leech topics
    val leechTopics: List<com.spacedrep.app.domain.model.Topic> = emptyList(),
    val topMasteredTopics: List<com.spacedrep.app.domain.model.Topic> = emptyList(),

    // 7 Expanded v1.2.0 Analytics Insights
    val challengingTopics: List<ChallengingTopicItem> = emptyList(),
    val intervalDistribution: IntervalDistributionData = IntervalDistributionData(),
    val forgettingCurve: ForgettingCurveData = ForgettingCurveData(),
    val timeOfDayPerformance: TimeOfDayPerformanceData = TimeOfDayPerformanceData(),
    val overdueBacklog: OverdueBacklogData = OverdueBacklogData(),
    val intakeVsGraduation: IntakeVsGraduationData = IntakeVsGraduationData(),
    val studySessionDepth: StudySessionDepthData = StudySessionDepthData()
)
