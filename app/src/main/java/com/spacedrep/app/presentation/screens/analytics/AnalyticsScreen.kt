package com.spacedrep.app.presentation.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.spacedrep.app.R
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.domain.analytics.*
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import com.spacedrep.app.presentation.localization.labelResId
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: TasksViewModel
) {
    val data by viewModel.analyticsDashboardData.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val allProjects by viewModel.allProjects.collectAsState()
    val allTopics by viewModel.allTopics.collectAsState()
    val allLogs by viewModel.allReviewLogs.collectAsState()
    val currentTimeframe by viewModel.analyticsTimeframe.collectAsState()
    val currentProject by viewModel.analyticsSelectedProject.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()

    var projectDropdownExpanded by remember { mutableStateOf(false) }
    var selectedHeatmapDateString by rememberSaveable { mutableStateOf<String?>(null) }
    var forecastTimeframeMode by rememberSaveable { mutableIntStateOf(7) }
    var showFullReviewLog by rememberSaveable { mutableStateOf(false) }

    val selectedHeatmapDay = remember(selectedHeatmapDateString, data.heatmapDays) {
        selectedHeatmapDateString?.let { key -> data.heatmapDays.find { it.dateString == key } }
    }

    val onReviewChallenging: (String) -> Unit = { topicId ->
        allTopics.find { it.id == topicId }?.let {
            haptic()
            viewModel.activeRatingTopic.value = it
        }
    }
    val onEditChallenging: (String) -> Unit = { topicId ->
        allTopics.find { it.id == topicId }?.let {
            haptic()
            viewModel.activeEditTopic.value = it
        }
    }

    val targetRetentionPct = (settings.requestRetention * 100).roundToInt()

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { projectDropdownExpanded = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = currentProject ?: stringResource(R.string.topics_all_projects),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = stringResource(R.string.analytics_select_project_scope),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        DropdownMenu(
                            expanded = projectDropdownExpanded,
                            onDismissRequest = { projectDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.topics_all_projects), fontWeight = if (currentProject == null) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    haptic()
                                    viewModel.setAnalyticsProject(null)
                                    projectDropdownExpanded = false
                                }
                            )
                            allProjects.forEach { proj ->
                                DropdownMenuItem(
                                    text = { Text(proj, fontWeight = if (currentProject == proj) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = {
                                        haptic()
                                        viewModel.setAnalyticsProject(proj)
                                        projectDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showFullReviewLog = true }) {
                        Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.analytics_recent_history))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val bottomPad = innerPadding.calculateBottomPadding() + 16.dp
        val useWideDashboardGrid = adaptive.useTwoPane

        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            when {
                adaptive.useTabletopSplit -> {
                    AdaptiveTabletopSplit(
                        adaptiveInfo = adaptive,
                        topPane = {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = adaptive.horizontalGutter, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                            ) {
                                item {
                                    TimeframeFilterRow(
                                        selectedTimeframe = currentTimeframe,
                                        onSelect = {
                                            haptic()
                                            viewModel.setAnalyticsTimeframe(it)
                                        }
                                    )
                                }
                                item {
                                    ActivityHeatmapCard(
                                        heatmapDays = data.heatmapDays,
                                        latestActivityDate = data.latestActivityDate,
                                        latestActivityLabel = data.latestActivityLabel,
                                        hasActivity = data.heatmapDays.any { it.reviewCount > 0 },
                                        onSelectDay = {
                                            haptic()
                                            selectedHeatmapDateString = it.dateString
                                        }
                                    )
                                }
                            }
                        },
                        bottomPane = {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = adaptive.horizontalGutter,
                                    end = adaptive.horizontalGutter,
                                    top = 8.dp,
                                    bottom = bottomPad
                                ),
                                verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                            ) {
                                selectedHeatmapDay?.let { day ->
                                    item {
                                        HeatmapDayDetailsCard(day = day, onDismiss = { selectedHeatmapDateString = null })
                                    }
                                }
                                item { OverviewMetricsGrid(data = data, targetRetentionPct = targetRetentionPct) }
                                item { PeriodWorkloadStrip(data = data) }
                                item { HistoricalTrendCard(trend = data.historicalTrend14Days) }
                                item { RatingDistributionCard(data = data) }
                                item { MasteryDistributionCard(data = data) }
                                item {
                                    WorkloadForecastCard(
                                        forecast7Days = data.forecast7Days,
                                        forecast30Days = data.forecast30Days,
                                        selectedDays = forecastTimeframeMode,
                                        onToggleMode = {
                                            haptic()
                                            forecastTimeframeMode = it
                                        }
                                    )
                                }
                                if (currentProject == null && data.projectBreakdowns.isNotEmpty()) {
                                    item { ProjectComparisonCard(projects = data.projectBreakdowns) }
                                }
                                item { HabitConsistencyCard(data = data) }
                                if (data.insights.isNotEmpty()) {
                                    item { StudyInsightsCard(insights = data.insights) }
                                }
                                if (data.leechTopics.isNotEmpty()) {
                                    item { LeechTopicsCard(leechTopics = data.leechTopics) }
                                }
                                item {
                                    ChallengingTopicsCard(
                                        items = data.challengingTopics,
                                        onReviewTopic = onReviewChallenging,
                                        onEditTopic = onEditChallenging
                                    )
                                }
                                item { IntervalDistributionCard(data = data.intervalDistribution) }
                                item { ForgettingCurveCard(data = data.forgettingCurve) }
                                item { TimeOfDayPerformanceCard(data = data.timeOfDayPerformance) }
                                item { OverdueBacklogCard(data = data.overdueBacklog) }
                                item { IntakeVsGraduationCard(data = data.intakeVsGraduation) }
                                item { StudySessionDepthCard(data = data.studySessionDepth) }
                            }
                        }
                    )
                }

                useWideDashboardGrid -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = adaptive.horizontalGutter, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.widthIn(max = adaptive.maxMultiPaneWidth).fillMaxWidth()) {
                                TimeframeFilterRow(
                                    selectedTimeframe = currentTimeframe,
                                    onSelect = {
                                        haptic()
                                        viewModel.setAnalyticsTimeframe(it)
                                    }
                                )
                            }
                        }

                        AdaptiveTwoPane(
                            adaptiveInfo = adaptive,
                            firstWeight = 0.50f,
                            secondWeight = 0.50f,
                            firstPane = {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        top = 6.dp,
                                        bottom = bottomPad
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                                ) {
                                    item { OverviewMetricsGrid(data = data, targetRetentionPct = targetRetentionPct, modifier = Modifier.tourTarget(TourStep.ANALYTICS)) }
                                    item { PeriodWorkloadStrip(data = data) }
                                    item {
                                        ActivityHeatmapCard(
                                            heatmapDays = data.heatmapDays,
                                            latestActivityDate = data.latestActivityDate,
                                            latestActivityLabel = data.latestActivityLabel,
                                            hasActivity = data.heatmapDays.any { it.reviewCount > 0 },
                                            onSelectDay = {
                                                haptic()
                                                selectedHeatmapDateString = it.dateString
                                            }
                                        )
                                    }
                                    selectedHeatmapDay?.let { day ->
                                        item {
                                            HeatmapDayDetailsCard(day = day, onDismiss = { selectedHeatmapDateString = null })
                                        }
                                    }
                                    item { HistoricalTrendCard(trend = data.historicalTrend14Days) }
                                    item { IntervalDistributionCard(data = data.intervalDistribution) }
                                    item { ForgettingCurveCard(data = data.forgettingCurve) }
                                    item { StudySessionDepthCard(data = data.studySessionDepth) }
                                    item { HabitConsistencyCard(data = data) }
                                }
                            },
                            secondPane = {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                        top = 6.dp,
                                        bottom = bottomPad
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                                ) {
                                    item { RatingDistributionCard(data = data) }
                                    item { MasteryDistributionCard(data = data) }
                                    item {
                                        WorkloadForecastCard(
                                            forecast7Days = data.forecast7Days,
                                            forecast30Days = data.forecast30Days,
                                            selectedDays = forecastTimeframeMode,
                                            onToggleMode = {
                                                haptic()
                                                forecastTimeframeMode = it
                                            }
                                        )
                                    }
                                    item { TimeOfDayPerformanceCard(data = data.timeOfDayPerformance) }
                                    item { OverdueBacklogCard(data = data.overdueBacklog) }
                                    item { IntakeVsGraduationCard(data = data.intakeVsGraduation) }
                                    item {
                                        ChallengingTopicsCard(
                                            items = data.challengingTopics,
                                            onReviewTopic = onReviewChallenging,
                                            onEditTopic = onEditChallenging
                                        )
                                    }
                                    if (currentProject == null && data.projectBreakdowns.isNotEmpty()) {
                                        item { ProjectComparisonCard(projects = data.projectBreakdowns) }
                                    }
                                    if (data.insights.isNotEmpty()) {
                                        item { StudyInsightsCard(insights = data.insights) }
                                    }
                                    if (data.leechTopics.isNotEmpty()) {
                                        item { LeechTopicsCard(leechTopics = data.leechTopics) }
                                    }
                                }
                            }
                        )
                    }
                }

                else -> {
                    AdaptiveCenteredColumnBox {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = adaptive.horizontalGutter,
                                end = adaptive.horizontalGutter,
                                top = 8.dp,
                                bottom = bottomPad
                            ),
                            verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                        ) {
                            item {
                                TimeframeFilterRow(
                                    selectedTimeframe = currentTimeframe,
                                    onSelect = {
                                        haptic()
                                        viewModel.setAnalyticsTimeframe(it)
                                    }
                                )
                            }
                            item { OverviewMetricsGrid(data = data, targetRetentionPct = targetRetentionPct, modifier = Modifier.tourTarget(TourStep.ANALYTICS)) }
                            item { PeriodWorkloadStrip(data = data) }
                            item {
                                ActivityHeatmapCard(
                                    heatmapDays = data.heatmapDays,
                                    latestActivityDate = data.latestActivityDate,
                                    latestActivityLabel = data.latestActivityLabel,
                                    hasActivity = data.heatmapDays.any { it.reviewCount > 0 },
                                    onSelectDay = {
                                        haptic()
                                        selectedHeatmapDateString = it.dateString
                                    }
                                )
                            }
                            selectedHeatmapDay?.let { day ->
                                item {
                                    HeatmapDayDetailsCard(day = day, onDismiss = { selectedHeatmapDateString = null })
                                }
                            }
                            item { HistoricalTrendCard(trend = data.historicalTrend14Days) }
                            item { RatingDistributionCard(data = data) }
                            item { MasteryDistributionCard(data = data) }
                            item {
                                WorkloadForecastCard(
                                    forecast7Days = data.forecast7Days,
                                    forecast30Days = data.forecast30Days,
                                    selectedDays = forecastTimeframeMode,
                                    onToggleMode = {
                                        haptic()
                                        forecastTimeframeMode = it
                                    }
                                )
                            }
                            if (currentProject == null && data.projectBreakdowns.isNotEmpty()) {
                                item { ProjectComparisonCard(projects = data.projectBreakdowns) }
                            }
                            item { HabitConsistencyCard(data = data) }
                            if (data.insights.isNotEmpty()) {
                                item { StudyInsightsCard(insights = data.insights) }
                            }
                            if (data.leechTopics.isNotEmpty()) {
                                item { LeechTopicsCard(leechTopics = data.leechTopics) }
                            }
                            item {
                                ChallengingTopicsCard(
                                    items = data.challengingTopics,
                                    onReviewTopic = onReviewChallenging,
                                    onEditTopic = onEditChallenging
                                )
                            }
                            item { IntervalDistributionCard(data = data.intervalDistribution) }
                            item { ForgettingCurveCard(data = data.forgettingCurve) }
                            item { TimeOfDayPerformanceCard(data = data.timeOfDayPerformance) }
                            item { OverdueBacklogCard(data = data.overdueBacklog) }
                            item { IntakeVsGraduationCard(data = data.intakeVsGraduation) }
                            item { StudySessionDepthCard(data = data.studySessionDepth) }
                        }
                    }
                }
            }
        }
    }

    if (showFullReviewLog) {
        ReviewHistoryModalSheet(
            logs = allLogs,
            topics = allTopics,
            onDismiss = { showFullReviewLog = false }
        )
    }
}

@Composable
fun TimeframeFilterRow(
    selectedTimeframe: AnalyticsTimeframe,
    onSelect: (AnalyticsTimeframe) -> Unit
) {
    val overscrollConsumer = rememberConsumeHorizontalOverscroll()
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .nestedScroll(overscrollConsumer)
    ) {
        items(AnalyticsTimeframe.entries.toTypedArray()) { tf ->
            val isSelected = selectedTimeframe == tf
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(tf) },
                label = {
                    Text(
                        stringResource(tf.labelResId),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = if (isSelected) null else FilterChipDefaults.filterChipBorder(enabled = true, selected = false)
            )
        }
    }
}

@Composable
fun OverviewMetricsGrid(
    data: AnalyticsDashboardData,
    targetRetentionPct: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current

    data class StatSpec(
        val title: String,
        val value: String,
        val subtitle: String,
        val icon: ImageVector,
        val accent: Color
    )

    val specs = listOf(
        StatSpec(
            title = stringResource(R.string.analytics_total_reviews),
            value = "${data.totalReviews}",
            subtitle = stringResource(R.string.analytics_active_days_fmt, data.totalActiveDays),
            icon = Icons.Rounded.DoneAll,
            accent = MaterialTheme.colorScheme.primary
        ),
        StatSpec(
            title = stringResource(R.string.analytics_current_streak),
            value = if (data.currentStreak == 1) {
                stringResource(R.string.analytics_streak_singular_fmt, data.currentStreak)
            } else {
                stringResource(R.string.analytics_streak_plural_fmt, data.currentStreak)
            },
            subtitle = stringResource(R.string.analytics_longest_fmt, data.longestStreak),
            icon = Icons.Rounded.LocalFireDepartment,
            accent = RatingHardColor
        ),
        StatSpec(
            title = stringResource(R.string.analytics_mastery_level),
            value = "${data.overallMasteryPercentage.toInt()}%",
            subtitle = stringResource(R.string.analytics_mastered_of_fmt, data.masteredCount, data.totalTopics),
            icon = Icons.Rounded.WorkspacePremium,
            accent = tokens.completedColor
        ),
        StatSpec(
            title = stringResource(R.string.analytics_retention_rate),
            value = if (data.totalReviews > 0) "${data.retentionRatePercentage.toInt()}%" else "—",
            subtitle = stringResource(R.string.analytics_target_acc_fmt, targetRetentionPct),
            icon = Icons.Rounded.Psychology,
            accent = MaterialTheme.colorScheme.secondary
        )
    )

    val cols = when {
        adaptive.windowWidthDp < 340.dp && adaptive.isExtremeFontScale -> 1
        adaptive.windowWidthDp >= 780.dp && !adaptive.isHighFontScale -> 4
        else -> 2
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        specs.chunked(cols).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { s ->
                    MetricStatCard(
                        modifier = Modifier.weight(1f),
                        title = s.title,
                        value = s.value,
                        subtitle = s.subtitle,
                        icon = s.icon,
                        accentColor = s.accent
                    )
                }
                repeat(cols - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeriodWorkloadStrip(data: AnalyticsDashboardData) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tokens.palette.border),
        shadowElevation = tokens.cardElevation
    ) {
        if (adaptive.isNarrowPhone && adaptive.isHighFontScale) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.cardPadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniPeriodStat(stringResource(R.string.tf_today), "${data.reviewsToday}", stringResource(R.string.analytics_total_reviews), MaterialTheme.colorScheme.primary)
                MiniPeriodStat(stringResource(R.string.tf_7d), "${data.reviewsThisWeek}", stringResource(R.string.analytics_total_reviews), MaterialTheme.colorScheme.secondary)
                MiniPeriodStat(stringResource(R.string.analytics_due_now), "${data.reviewsDueToday}", stringResource(R.string.nav_topics), tokens.dueColor)
                MiniPeriodStat(stringResource(R.string.analytics_overdue), "${data.overdueReviews}", stringResource(R.string.nav_topics), tokens.overdueColor)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.cardPadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniPeriodStat(stringResource(R.string.tf_today), "${data.reviewsToday}", stringResource(R.string.analytics_total_reviews), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MiniPeriodStat(stringResource(R.string.tf_7d), "${data.reviewsThisWeek}", stringResource(R.string.analytics_total_reviews), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                MiniPeriodStat(stringResource(R.string.analytics_due_now), "${data.reviewsDueToday}", stringResource(R.string.nav_topics), tokens.dueColor, Modifier.weight(1f))
                MiniPeriodStat(stringResource(R.string.analytics_overdue), "${data.overdueReviews}", stringResource(R.string.nav_topics), tokens.overdueColor, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniPeriodStat(
    label: String,
    count: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            textAlign = TextAlign.Center
        )
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = accent),
            textAlign = TextAlign.Center
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MetricStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color
) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityHeatmapCard(
    heatmapDays: List<DailyActivity>,
    latestActivityDate: LocalDate? = null,
    latestActivityLabel: String,
    hasActivity: Boolean,
    onSelectDay: (DailyActivity) -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val scrollState = rememberScrollState()
    val columns = remember(heatmapDays) { heatmapDays.chunked(7) }
    val consumeHorizontalOverscroll = rememberConsumeHorizontalOverscroll()

    val baseCellDp = when {
        adaptive.isLargeOrLarger -> 16.dp
        adaptive.isExpandedOrLarger -> 14.dp
        else -> 12.dp
    }
    val minLabelRowHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelSmall.fontSize.toDp() * 1.15f
    }
    val cellSize = max(baseCellDp, minLabelRowHeight)

    LaunchedEffect(columns.size) {
        if (columns.isNotEmpty()) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_heatmap_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        MeasurementTypeChip(label = stringResource(R.string.analytics_badge_recorded))
                    }
                    Text(
                        text = stringResource(R.string.analytics_heatmap_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Rounded.CalendarViewMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val lastActiveFormatted = if (latestActivityDate != null) {
                        val today = LocalDate.now(ZoneId.systemDefault())
                        val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
                        when (latestActivityDate) {
                            today -> stringResource(R.string.analytics_last_active_today_fmt, today.format(fmt))
                            today.minusDays(1) -> stringResource(R.string.analytics_last_active_yesterday_fmt, latestActivityDate.format(fmt))
                            else -> {
                                val daysAgo = ChronoUnit.DAYS.between(latestActivityDate, today)
                                stringResource(R.string.analytics_last_active_ago_fmt, latestActivityDate.format(fmt), daysAgo.toInt())
                            }
                        }
                    } else if (!hasActivity) {
                        stringResource(R.string.analytics_no_activity)
                    } else {
                        latestActivityLabel
                    }
                    Text(
                        text = stringResource(R.string.analytics_heatmap_last_active_fmt, lastActiveFormatted),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            if (!hasActivity) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_heatmap_empty_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.analytics_heatmap_empty_desc),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    listOf("M", "", "W", "", "F", "", "S").forEach { label ->
                        Box(
                            modifier = Modifier.height(cellSize).widthIn(min = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (label.isNotEmpty()) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(consumeHorizontalOverscroll)
                        .horizontalScroll(scrollState)
                ) {
                    val gapDp = 4.dp
                    val colCount = columns.size.coerceAtLeast(1)
                    val totalWidthDp = cellSize * colCount + gapDp * (colCount - 1).coerceAtLeast(0)
                    val totalHeightDp = cellSize * 7 + gapDp * 6
                    val futureBorderColor = tokens.palette.border.copy(alpha = 0.35f)
                    val heatmapColors = tokens.heatmapColors

                    Canvas(
                        modifier = Modifier
                            .width(totalWidthDp)
                            .height(totalHeightDp)
                            .pointerInput(columns, cellSize, gapDp) {
                                detectTapGestures { offset ->
                                    val cellPx = cellSize.toPx()
                                    val gapPx = gapDp.toPx()
                                    val stepPx = cellPx + gapPx
                                    val colIdx = (offset.x / stepPx).toInt()
                                    val rowIdx = (offset.y / stepPx).toInt()
                                    if (colIdx in columns.indices) {
                                        val colDays = columns[colIdx]
                                        if (rowIdx in colDays.indices) {
                                            val tappedDay = colDays[rowIdx]
                                            if (!tappedDay.isFuture) {
                                                onSelectDay(tappedDay)
                                            }
                                        }
                                    }
                                }
                            }
                            .semantics {
                                contentDescription = "Study Activity Heatmap across ${heatmapDays.size} days"
                            }
                    ) {
                        val cellPx = cellSize.toPx()
                        val gapPx = gapDp.toPx()
                        val cornerPx = 3.dp.toPx()
                        val borderStrokePx = 0.5.dp.toPx()
                        val stepPx = cellPx + gapPx

                        columns.forEachIndexed { colIdx, colDays ->
                            val x = colIdx * stepPx
                            colDays.forEachIndexed { rowIdx, day ->
                                val y = rowIdx * stepPx
                                if (day.isFuture) {
                                    drawRoundRect(
                                        color = futureBorderColor,
                                        topLeft = Offset(x, y),
                                        size = Size(cellPx, cellPx),
                                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                                        style = Stroke(width = borderStrokePx)
                                    )
                                } else {
                                    val cellColor = heatmapColors[day.intensity.coerceIn(0, 4)]
                                    drawRoundRect(
                                        color = cellColor,
                                        topLeft = Offset(x, y),
                                        size = Size(cellPx, cellPx),
                                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.analytics_less), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                Spacer(modifier = Modifier.width(6.dp))
                tokens.heatmapColors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                Text(stringResource(R.string.analytics_more), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
        }
    }
}

@Composable
fun HeatmapDayDetailsCard(
    day: DailyActivity,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = day.date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = if (day.reviewCount > 0) {
                        stringResource(R.string.analytics_day_reviews_fmt, day.reviewCount)
                    } else {
                        stringResource(R.string.analytics_day_empty)
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoricalTrendCard(trend: List<DailyTrendPoint>) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val maxReviews = (trend.maxOfOrNull { it.reviewCount } ?: 1).coerceAtLeast(1)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.analytics_trend_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                MeasurementTypeChip(label = stringResource(R.string.analytics_badge_recorded))
            }
            Text(
                text = stringResource(R.string.analytics_trend_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.analytics_trend_bars_legend), style = MaterialTheme.typography.labelSmall.copy(color = primaryColor, fontWeight = FontWeight.SemiBold))
                Text(stringResource(R.string.analytics_trend_line_legend), style = MaterialTheme.typography.labelSmall.copy(color = secondaryColor, fontWeight = FontWeight.SemiBold))
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (trend.none { it.reviewCount > 0 }) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = stringResource(R.string.analytics_trend_empty),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val chartHeight = if (adaptive.isCompactHeight) 110.dp else 140.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(bottom = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        trend.forEach { pt ->
                            val ratio = if (pt.reviewCount > 0) (pt.reviewCount.toFloat() / maxReviews).coerceIn(0.10f, 1f) else 0.04f
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                verticalArrangement = Arrangement.Bottom,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (pt.reviewCount > 0) {
                                    Text(
                                        text = "${pt.reviewCount}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = primaryColor),
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .fillMaxHeight(ratio * 0.72f)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(if (pt.reviewCount > 0) primaryColor.copy(alpha = 0.85f) else tokens.palette.border.copy(alpha = 0.5f))
                                )
                            }
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 26.dp, top = 16.dp)
                    ) {
                        val activePts = trend.mapIndexedNotNull { idx, pt ->
                            if (pt.reviewCount > 0) {
                                val x = (idx + 0.5f) * (size.width / trend.size.coerceAtLeast(1))
                                val y = size.height * (1f - (pt.retentionPercent.toFloat() / 100f).coerceIn(0f, 1f))
                                Offset(x, y)
                            } else null
                        }
                        if (activePts.size >= 2) {
                            val path = Path().apply {
                                moveTo(activePts.first().x, activePts.first().y)
                                activePts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(
                                path = path,
                                color = secondaryColor,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        activePts.forEach { offset ->
                            drawCircle(color = secondaryColor, radius = 3.5.dp.toPx(), center = offset)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(trend.firstOrNull()?.label ?: "", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        Text(stringResource(R.string.home_day_today), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
        }
    }
}

@Composable
private fun MeasurementTypeChip(label: String, isProjection: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isProjection) MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = if (isProjection) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RatingDistributionCard(data: AnalyticsDashboardData) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = stringResource(R.string.analytics_ratings_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.analytics_ratings_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (data.totalReviews > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                ) {
                    data.ratingDistribution.forEach { item ->
                        val color = when (item.ratingValue) {
                            1 -> RatingAgainColor
                            2 -> RatingHardColor
                            3 -> RatingGoodColor
                            else -> RatingEasyColor
                        }
                        if (item.count > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(item.count.toFloat())
                                    .fillMaxHeight()
                                    .background(color)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (adaptive.isNarrowPhone && adaptive.isHighFontScale) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    data.ratingDistribution.forEach { item ->
                        val color = when (item.ratingValue) {
                            1 -> RatingAgainColor
                            2 -> RatingHardColor
                            3 -> RatingGoodColor
                            else -> RatingEasyColor
                        }
                        RatingSummaryColumn(item = item, color = color)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    data.ratingDistribution.forEach { item ->
                        val color = when (item.ratingValue) {
                            1 -> RatingAgainColor
                            2 -> RatingHardColor
                            3 -> RatingGoodColor
                            else -> RatingEasyColor
                        }
                        RatingSummaryColumn(item = item, color = color, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingSummaryColumn(
    item: RatingBreakdown,
    color: Color,
    modifier: Modifier = Modifier
) {
    val localizedName = stringResource(Rating.fromValue(item.ratingValue).labelResId)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(modifier = Modifier.width(4.dp))
            Text(localizedName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
        Text("${item.count}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        Text("${item.percentage.toInt()}%", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
    }
}

@Composable
fun MasteryDistributionCard(data: AnalyticsDashboardData) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = stringResource(R.string.analytics_mastery_stages_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.analytics_mastery_stages_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (data.totalTopics > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                ) {
                    if (data.unseenCount > 0) Box(Modifier.weight(data.unseenCount.toFloat()).fillMaxHeight().background(MasteryUnseenColor))
                    if (data.learningCount > 0) Box(Modifier.weight(data.learningCount.toFloat()).fillMaxHeight().background(MasteryLearningColor))
                    if (data.developingCount > 0) Box(Modifier.weight(data.developingCount.toFloat()).fillMaxHeight().background(MasteryDevelopingColor))
                    if (data.masteredCount > 0) Box(Modifier.weight(data.masteredCount.toFloat()).fillMaxHeight().background(MasteryMasteredColor))
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MasteryStageRow(stringResource(R.string.mastery_mastered), stringResource(R.string.analytics_stage_mastered_desc), data.masteredCount, data.totalTopics, MasteryMasteredColor)
                MasteryStageRow(stringResource(R.string.mastery_developing), stringResource(R.string.analytics_stage_developing_desc), data.developingCount, data.totalTopics, MasteryDevelopingColor)
                MasteryStageRow(stringResource(R.string.mastery_learning), stringResource(R.string.analytics_stage_learning_desc), data.learningCount, data.totalTopics, MasteryLearningColor)
                MasteryStageRow(stringResource(R.string.mastery_unseen), stringResource(R.string.analytics_stage_unseen_desc), data.unseenCount, data.totalTopics, MasteryUnseenColor)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasteryStageRow(
    title: String,
    range: String,
    count: Int,
    total: Int,
    color: Color
) {
    val pct = if (total > 0) (count * 100) / total else 0
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            Text("($range)", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        }
        Text("$count  ($pct%)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkloadForecastCard(
    forecast7Days: List<ForecastDay>,
    forecast30Days: List<ForecastDay>,
    selectedDays: Int,
    onToggleMode: (Int) -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val activeList = if (selectedDays == 7) forecast7Days else forecast30Days
    val maxCount = (activeList.maxOfOrNull { it.scheduledCount } ?: 1).coerceAtLeast(1)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_forecast_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        MeasurementTypeChip(label = stringResource(R.string.analytics_badge_projected), isProjection = true)
                    }
                    Text(
                        text = stringResource(R.string.analytics_forecast_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedDays == 7,
                        onClick = { onToggleMode(7) },
                        label = { Text("7D", style = MaterialTheme.typography.labelMedium) }
                    )
                    FilterChip(
                        selected = selectedDays == 30,
                        onClick = { onToggleMode(30) },
                        label = { Text("30D", style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val barHeight = if (adaptive.isCompactHeight) 105.dp else 130.dp
            Box(modifier = Modifier.fillMaxWidth().height(barHeight)) {
                if (selectedDays == 7) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        activeList.forEach { item ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) {
                                Text(
                                    text = if (item.scheduledCount > 0) "${item.scheduledCount}" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    ),
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val heightRatio = (item.scheduledCount.toFloat() / maxCount).coerceIn(0.08f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.58f)
                                        .fillMaxHeight(heightRatio * 0.65f)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(if (item.scheduledCount > 0) MaterialTheme.colorScheme.primary else tokens.palette.border)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val localizedForecastDay = if (item.dayLabel == "Today") {
                                    stringResource(R.string.home_day_today)
                                } else {
                                    item.date.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault()))
                                }
                                Text(
                                    text = localizedForecastDay,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        activeList.forEach { item ->
                            val heightRatio = (item.scheduledCount.toFloat() / maxCount).coerceIn(0.06f, 1f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(heightRatio * 0.85f)
                                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                    .background(if (item.scheduledCount > 0) MaterialTheme.colorScheme.primary else tokens.palette.border)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectComparisonCard(projects: List<ProjectAnalytics>) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = stringResource(R.string.analytics_project_comp_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.analytics_project_comp_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                projects.forEach { proj ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(10.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (proj.projectName == "No Project") stringResource(R.string.project_none) else proj.projectName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = stringResource(R.string.analytics_project_mastered_pct_fmt, proj.masteryPercentage.toInt()),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.completedColor
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        ) {
                            if (proj.unseenTopics > 0) Box(Modifier.weight(proj.unseenTopics.toFloat()).fillMaxHeight().background(MasteryUnseenColor))
                            if (proj.learningTopics > 0) Box(Modifier.weight(proj.learningTopics.toFloat()).fillMaxHeight().background(MasteryLearningColor))
                            if (proj.developingTopics > 0) Box(Modifier.weight(proj.developingTopics.toFloat()).fillMaxHeight().background(MasteryDevelopingColor))
                            if (proj.masteredTopics > 0) Box(Modifier.weight(proj.masteredTopics.toFloat()).fillMaxHeight().background(MasteryMasteredColor))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.analytics_project_topics_reviews_fmt, proj.totalTopics, proj.totalReviews),
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            if (proj.dueTopics > 0) {
                                Text(
                                    text = stringResource(R.string.analytics_project_due_fmt, proj.dueTopics),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HabitConsistencyCard(data: AnalyticsDashboardData) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = stringResource(R.string.analytics_habit_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.analytics_habit_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val localizedBestDay = if (data.bestWeekday == "None" || data.bestWeekday == "N/A") {
                    stringResource(R.string.analytics_none)
                } else {
                    DayOfWeek.entries.firstOrNull { it.name.equals(data.bestWeekday, ignoreCase = true) }
                        ?.getDisplayName(TextStyle.FULL, Locale.getDefault())
                        ?: data.bestWeekday
                }
                HabitRow(stringResource(R.string.analytics_habit_consistency), stringResource(R.string.analytics_habit_consistency_fmt, data.consistencyPercentage.toInt()))
                HabitRow(stringResource(R.string.analytics_habit_avg_daily), stringResource(R.string.analytics_habit_avg_daily_fmt, data.averageDailyReviews))
                HabitRow(stringResource(R.string.analytics_habit_avg_weekly), stringResource(R.string.analytics_habit_avg_weekly_fmt, data.averageWeeklyReviews))
                HabitRow(stringResource(R.string.analytics_habit_best_weekday), localizedBestDay)
                HabitRow(stringResource(R.string.analytics_habit_longest_streak), stringResource(R.string.analytics_habit_longest_streak_fmt, data.longestStreak))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitRow(label: String, value: String) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
fun StudyInsightsCard(insights: List<StudyInsight>) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.analytics_insights_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = RatingHardColor)
            }
            Text(
                text = stringResource(R.string.analytics_insights_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                insights.forEach { insight ->
                    val (icon, tint, bgColor) = when (insight.category) {
                        InsightCategory.SUCCESS -> Triple(Icons.Rounded.CheckCircle, MasteryMasteredColor, MasteryMasteredColor.copy(alpha = 0.08f))
                        InsightCategory.WARNING -> Triple(Icons.Rounded.WarningAmber, RatingHardColor, RatingHardColor.copy(alpha = 0.08f))
                        InsightCategory.INFO -> Triple(Icons.Rounded.Info, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        InsightCategory.TREND -> Triple(Icons.AutoMirrored.Rounded.TrendingUp, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f))
                    }
                    val resolvedTitle = when (insight.type) {
                        StudyInsightType.STREAK -> stringResource(R.string.insight_streak_title_fmt, insight.countArg)
                        StudyInsightType.RETENTION_GOOD -> stringResource(R.string.insight_retention_good_title_fmt, insight.countArg)
                        StudyInsightType.RETENTION_LOW -> stringResource(R.string.insight_retention_low_title_fmt, insight.countArg)
                        StudyInsightType.LEECH -> stringResource(R.string.insight_leech_title_fmt, insight.countArg)
                        StudyInsightType.SPIKE -> stringResource(R.string.insight_spike_title_fmt, insight.primaryArg, insight.secondaryArg)
                        StudyInsightType.WEEKDAY -> {
                            val localizedDay = DayOfWeek.entries.firstOrNull { it.name.equals(insight.primaryArg, ignoreCase = true) }
                                ?.getDisplayName(TextStyle.FULL, Locale.getDefault()) ?: insight.primaryArg
                            stringResource(R.string.insight_weekday_title_fmt, localizedDay)
                        }
                        null -> insight.title
                    }
                    val resolvedDesc = when (insight.type) {
                        StudyInsightType.STREAK -> stringResource(R.string.insight_streak_desc)
                        StudyInsightType.RETENTION_GOOD -> stringResource(R.string.insight_retention_good_desc)
                        StudyInsightType.RETENTION_LOW -> stringResource(R.string.insight_retention_low_desc)
                        StudyInsightType.LEECH -> stringResource(R.string.insight_leech_desc_fmt, insight.primaryArg)
                        StudyInsightType.SPIKE -> stringResource(R.string.insight_spike_desc_fmt, insight.countArg)
                        StudyInsightType.WEEKDAY -> {
                            val localizedDay = DayOfWeek.entries.firstOrNull { it.name.equals(insight.primaryArg, ignoreCase = true) }
                                ?.getDisplayName(TextStyle.FULL, Locale.getDefault()) ?: insight.primaryArg
                            stringResource(R.string.insight_weekday_desc_fmt, localizedDay)
                        }
                        null -> insight.description
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(resolvedTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(resolvedDesc, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeechTopicsCard(leechTopics: List<Topic>) {
    val tokens = LocalSpacedRepTokens.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ReportProblem, contentDescription = null, tint = tokens.overdueColor, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.analytics_leech_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = stringResource(R.string.analytics_leech_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val noProjStr = stringResource(R.string.project_none)
                leechTopics.take(4).forEach { topic ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(topic.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = stringResource(R.string.analytics_leech_row_fmt, topic.project ?: noProjStr, topic.reviewCount, topic.stability),
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewHistoryModalSheet(
    logs: List<ReviewLogEntity>,
    topics: List<Topic>,
    onDismiss: () -> Unit
) {
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val topicNames = remember(topics) { topics.associate { it.id to it.name } }
    val formatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy • HH:mm") }
    val zoneId = ZoneId.systemDefault()
    val maxListHeight = (adaptive.windowHeightDp * 0.62f).coerceIn(160.dp, 520.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 680.dp,
        contentWindowInsets = { WindowInsets(0) },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .padding(horizontal = adaptive.horizontalGutter, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.analytics_history_modal_title_fmt, logs.size),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.analytics_history_modal_close))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (logs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.analytics_history_empty),
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = maxListHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(logs.take(100), key = { it.id }) { log ->
                        val rating = Rating.fromValue(log.rating)
                        val rColor = when (rating) {
                            Rating.AGAIN -> RatingAgainColor
                            Rating.HARD -> RatingHardColor
                            Rating.GOOD -> RatingGoodColor
                            Rating.EASY -> RatingEasyColor
                        }
                        val formattedTime = Instant.ofEpochMilli(log.reviewDate).atZone(zoneId).format(formatter)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = topicNames[log.taskId] ?: stringResource(R.string.analytics_archived_topic),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = rColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = stringResource(rating.labelResId),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = rColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "+${log.scheduledDays}d",
                                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
