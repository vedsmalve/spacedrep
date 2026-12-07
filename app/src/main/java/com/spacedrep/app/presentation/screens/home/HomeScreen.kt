package com.spacedrep.app.presentation.screens.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import com.spacedrep.app.presentation.screens.tasks.TopicItemCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: TasksViewModel,
    onNavigateToCalendar: () -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToAboutSupport: () -> Unit = {}
) {
    val dueTopics by viewModel.dueTopics.collectAsState()
    val allTopics by viewModel.allTopics.collectAsState()
    val analyticsData by viewModel.analyticsDashboardData.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()
    val horizontalOverscrollConsumer = rememberConsumeHorizontalOverscroll()
    val zoneId = ZoneId.systemDefault()
    val todayLocal = remember(dueTopics) { LocalDate.now(zoneId) }
    val dir = LocalLayoutDirection.current

    val overdueTopics = remember(dueTopics, todayLocal) {
        dueTopics.filter {
            val dueLocal = Instant.ofEpochMilli(it.nextPracticeDate).atZone(zoneId).toLocalDate()
            dueLocal.isBefore(todayLocal)
        }
    }

    val todayTopics = remember(dueTopics, todayLocal) {
        dueTopics.filter {
            val dueLocal = Instant.ofEpochMilli(it.nextPracticeDate).atZone(zoneId).toLocalDate()
            !dueLocal.isBefore(todayLocal)
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = {
                    val compactBrand = adaptive.isNarrowPhone && adaptive.isExtremeFontScale
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(if (compactBrand) 28.dp else 32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(if (compactBrand) 16.dp else 18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(if (compactBrand) 6.dp else 10.dp))
                        Text(
                            text = "SpacedRep",
                            style = (if (compactBrand) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                .copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RatingHardColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptic()
                                onNavigateToAnalytics()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Current Study Streak ${analyticsData.currentStreak} days",
                                tint = RatingHardColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${analyticsData.currentStreak}d",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = RatingHardColor
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = {
                        haptic()
                        onNavigateToCalendar()
                    }) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Open Review Calendar")
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    HomeHeartButton(
                        reducedAnimations = tokens.reducedAnimations,
                        onClick = {
                            haptic()
                            onNavigateToAboutSupport()
                        }
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val bottomPad = innerPadding.calculateBottomPadding() + 16.dp

        @Composable
        fun DueQueueLazyList(
            modifier: Modifier = Modifier,
            horizontalPad: androidx.compose.ui.unit.Dp = 0.dp
        ) {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 8.dp,
                    bottom = bottomPad
                ),
                verticalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
            ) {
                if (overdueTopics.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(tokens.overdueColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Overdue (${overdueTopics.size})",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.overdueColor
                                )
                            )
                        }
                    }
                    items(overdueTopics, key = { it.id }, contentType = { "topic_card" }) { topic ->
                        TopicItemCard(
                            topic = topic,
                            isSelected = false,
                            isMultiSelect = false,
                            todayLocal = todayLocal,
                            onCardClick = {
                                haptic()
                                viewModel.activeRatingTopic.value = topic
                            },
                            onLongClick = {
                                haptic()
                                viewModel.activeEditTopic.value = topic
                            },
                            onCheckDone = {
                                haptic()
                                viewModel.activeRatingTopic.value = topic
                            }
                        )
                    }
                }

                if (todayTopics.isNotEmpty()) {
                    item {
                        Text(
                            text = "Due Today (${todayTopics.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    items(todayTopics, key = { it.id }, contentType = { "topic_card" }) { topic ->
                        TopicItemCard(
                            topic = topic,
                            isSelected = false,
                            isMultiSelect = false,
                            todayLocal = todayLocal,
                            onCardClick = {
                                haptic()
                                viewModel.activeRatingTopic.value = topic
                            },
                            onLongClick = {
                                haptic()
                                viewModel.activeEditTopic.value = topic
                            },
                            onCheckDone = {
                                haptic()
                                viewModel.activeRatingTopic.value = topic
                            }
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            when {
                adaptive.useTabletopSplit -> {
                    AdaptiveTabletopSplit(
                        adaptiveInfo = adaptive,
                        topPane = {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    horizontal = adaptive.horizontalGutter,
                                    vertical = 8.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                            ) {
                                item {
                                    HomeHeroCard(
                                        dueCount = dueTopics.size,
                                        overdueCount = overdueTopics.size,
                                        allTopicsCount = allTopics.size,
                                        onStartSession = {
                                            if (dueTopics.isNotEmpty()) {
                                                haptic()
                                                viewModel.startReviewSession()
                                            }
                                        },
                                        onAddTopic = { viewModel.isAddTopicSheetOpen.value = true }
                                    )
                                }
                                if (analyticsData.forecast7Days.isNotEmpty()) {
                                    item {
                                        HomeWeeklyMiniForecast(
                                            forecast = analyticsData.forecast7Days,
                                            onClick = {
                                                haptic()
                                                onNavigateToCalendar()
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        bottomPane = {
                            DueQueueLazyList(horizontalPad = adaptive.horizontalGutter)
                        }
                    )
                }

                adaptive.useTwoPane -> {
                    AdaptiveTwoPane(
                        adaptiveInfo = adaptive,
                        firstWeight = 0.44f,
                        secondWeight = 0.56f,
                        firstPane = {
                            val startSideInset = innerPadding.calculateStartPadding(dir)
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else startSideInset,
                                    end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    top = 8.dp,
                                    bottom = bottomPad
                                ),
                                verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                            ) {
                                item {
                                    HomeHeroCard(
                                        dueCount = dueTopics.size,
                                        overdueCount = overdueTopics.size,
                                        allTopicsCount = allTopics.size,
                                        onStartSession = {
                                            if (dueTopics.isNotEmpty()) {
                                                haptic()
                                                viewModel.startReviewSession()
                                            }
                                        },
                                        onAddTopic = { viewModel.isAddTopicSheetOpen.value = true }
                                    )
                                }
                                if (analyticsData.forecast7Days.isNotEmpty()) {
                                    item {
                                        HomeWeeklyMiniForecast(
                                            forecast = analyticsData.forecast7Days,
                                            onClick = {
                                                haptic()
                                                onNavigateToCalendar()
                                            }
                                        )
                                    }
                                }
                                if (analyticsData.projectBreakdowns.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Projects Overview",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    items(analyticsData.projectBreakdowns) { proj ->
                                        HomeProjectCard(
                                            projectName = proj.projectName,
                                            totalTopics = proj.totalTopics,
                                            masteryPercentage = proj.masteryPercentage,
                                            completedColor = tokens.completedColor,
                                            borderColor = tokens.palette.border,
                                            cornerRadius = tokens.cardCornerRadius,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        },
                        secondPane = {
                            DueQueueLazyList(
                                horizontalPad = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp
                            )
                        }
                    )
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
                                HomeHeroCard(
                                    dueCount = dueTopics.size,
                                    overdueCount = overdueTopics.size,
                                    allTopicsCount = allTopics.size,
                                    onStartSession = {
                                        if (dueTopics.isNotEmpty()) {
                                            haptic()
                                            viewModel.startReviewSession()
                                        }
                                    },
                                    onAddTopic = { viewModel.isAddTopicSheetOpen.value = true }
                                )
                            }

                            if (analyticsData.forecast7Days.isNotEmpty()) {
                                item {
                                    HomeWeeklyMiniForecast(
                                        forecast = analyticsData.forecast7Days,
                                        onClick = {
                                            haptic()
                                            onNavigateToCalendar()
                                        }
                                    )
                                }
                            }

                            if (overdueTopics.isNotEmpty()) {
                                item {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(tokens.overdueColor)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Overdue (${overdueTopics.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.overdueColor
                                            )
                                        )
                                    }
                                }
                                items(overdueTopics, key = { it.id }, contentType = { "topic_card" }) { topic ->
                                    TopicItemCard(
                                        topic = topic,
                                        isSelected = false,
                                        isMultiSelect = false,
                                        onCardClick = {
                                            haptic()
                                            viewModel.activeRatingTopic.value = topic
                                        },
                                        onLongClick = {
                                            haptic()
                                            viewModel.activeEditTopic.value = topic
                                        },
                                        onCheckDone = {
                                            haptic()
                                            viewModel.activeRatingTopic.value = topic
                                        }
                                    )
                                }
                            }

                            if (todayTopics.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Due Today (${todayTopics.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                items(todayTopics, key = { it.id }, contentType = { "topic_card" }) { topic ->
                                    TopicItemCard(
                                        topic = topic,
                                        isSelected = false,
                                        isMultiSelect = false,
                                        onCardClick = {
                                            haptic()
                                            viewModel.activeRatingTopic.value = topic
                                        },
                                        onLongClick = {
                                            haptic()
                                            viewModel.activeEditTopic.value = topic
                                        },
                                        onCheckDone = {
                                            haptic()
                                            viewModel.activeRatingTopic.value = topic
                                        }
                                    )
                                }
                            }



                            if (analyticsData.projectBreakdowns.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Projects Overview",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                item {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .nestedScroll(horizontalOverscrollConsumer)
                                    ) {
                                        items(analyticsData.projectBreakdowns) { proj ->
                                            HomeProjectCard(
                                                projectName = proj.projectName,
                                                totalTopics = proj.totalTopics,
                                                masteryPercentage = proj.masteryPercentage,
                                                completedColor = tokens.completedColor,
                                                borderColor = tokens.palette.border,
                                                cornerRadius = tokens.cardCornerRadius,
                                                modifier = Modifier.widthIn(min = 160.dp, max = 210.dp)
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
    }
}

@Composable
private fun HomeProjectCard(
    projectName: String,
    totalTopics: Int,
    masteryPercentage: Double,
    completedColor: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = projectName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$totalTopics topics • ${masteryPercentage.toInt()}%",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (masteryPercentage / 100.0).toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = completedColor,
                trackColor = borderColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeHeroCard(
    dueCount: Int,
    overdueCount: Int,
    allTopicsCount: Int = 0,
    onStartSession: () -> Unit,
    onAddTopic: () -> Unit = {}
) {
    val tokens = LocalSpacedRepTokens.current
    val activeContainer = MaterialTheme.colorScheme.primary
    val activeContent = MaterialTheme.colorScheme.onPrimary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius + 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dueCount > 0) activeContainer else MaterialTheme.colorScheme.surface
        ),
        border = if (dueCount > 0) null else BorderStroke(1.dp, tokens.palette.border)
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding + 4.dp)) {
            if (dueCount > 0) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = "Today's Study Load",
                            color = activeContent.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$dueCount ${if (dueCount == 1) "Review" else "Reviews"} Due",
                            color = activeContent,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    if (overdueCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RatingAgainColor
                        ) {
                            Text(
                                text = "$overdueCount Overdue",
                                color = androidx.compose.ui.graphics.Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onStartSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeContent,
                        contentColor = activeContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start Review Session",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else if (allTopicsCount == 0) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Welcome to SpacedRep",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "You haven't added any study topics yet. Add your first topic to start FSRS scheduling.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onAddTopic,
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add First Topic", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tokens.completedColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = tokens.completedColor)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Caught Up!",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "No reviews scheduled for today. Keep up the steady momentum!",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeWeeklyMiniForecast(
    forecast: List<com.spacedrep.app.domain.analytics.ForecastDay>,
    onClick: () -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cardCornerRadius))
            .clickable { onClick() },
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
                    text = "7-Day Scheduled Workload",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "Open Calendar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            val days = remember(forecast) { forecast.take(7) }
            val approxCardWidth = (adaptive.windowWidthDp - adaptive.horizontalGutter * 2 - tokens.cardPadding * 2).coerceAtLeast(240.dp)
            val perColWidth = approxCardWidth / days.size.coerceAtLeast(1)
            val useSingleChar = (perColWidth < 36.dp && adaptive.effectiveFontScale >= 1.25f) ||
                adaptive.effectiveFontScale >= 1.6f
            val useShortToday = perColWidth < 46.dp || adaptive.isHighFontScale

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                days.forEach { item ->
                    val compactLabel = when {
                        item.dayLabel.equals("Today", ignoreCase = true) -> when {
                            useSingleChar -> "T"
                            useShortToday -> "Tod"
                            else -> item.dayLabel
                        }
                        useSingleChar -> item.dayLabel.take(1)
                        else -> item.dayLabel
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = compactLabel,
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 30.dp, minHeight = 30.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    if (item.scheduledCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${item.scheduledCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (item.scheduledCount > 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (item.scheduledCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeartButton(
    reducedAnimations: Boolean,
    onClick: () -> Unit
) {
    val heartColor = Color(0xFFFF4081)
    val scaleState: State<Float> = if (reducedAnimations) {
        remember { mutableFloatStateOf(1f) }
    } else {
        val infiniteHeartTransition = rememberInfiniteTransition(label = "HomeHeartPulse")
        infiniteHeartTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heartPulse"
        )
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = "About & Support SpacedRep",
            tint = heartColor,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    val s = scaleState.value
                    scaleX = s
                    scaleY = s
                }
        )
    }
}
