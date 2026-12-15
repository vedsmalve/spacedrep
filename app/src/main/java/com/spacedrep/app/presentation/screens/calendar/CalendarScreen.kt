package com.spacedrep.app.presentation.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import com.spacedrep.app.presentation.screens.tasks.TopicItemCard
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: TasksViewModel,
    onBack: (() -> Unit)? = null
) {
    val allTopics by viewModel.allTopics.collectAsState()
    val selectedProject by viewModel.selectedProjectFilter.collectAsState()
    val dueCounts by viewModel.calendarDueCounts.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()
    val zoneId = ZoneId.systemDefault()

    var currentMonthString by rememberSaveable { mutableStateOf(YearMonth.now(zoneId).toString()) }
    var selectedDateString by rememberSaveable { mutableStateOf(LocalDate.now(zoneId).toString()) }

    val currentMonth = remember(currentMonthString) { YearMonth.parse(currentMonthString) }
    val selectedDate = remember(selectedDateString) { LocalDate.parse(selectedDateString) }

    val locale = Locale.getDefault()
    val monthYearFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    val countsMap = remember(dueCounts) {
        dueCounts.associate { it.dueDate to it.count }
    }

    val topicsForSelectedDate = remember(allTopics, selectedDate, selectedProject) {
        allTopics.filter { topic ->
            val matchesProject = selectedProject == null || topic.project == selectedProject
            val topicDueDate = Instant.ofEpochMilli(topic.nextPracticeDate).atZone(zoneId).toLocalDate()
            matchesProject && topicDueDate == selectedDate
        }
    }

    val today = remember { LocalDate.now(zoneId) }
    val friendlyDateLabel = when (selectedDate) {
        today -> stringResource(R.string.cal_today_fmt, selectedDate.format(DateTimeFormatter.ofPattern("MMM d", locale)))
        today.plusDays(1) -> stringResource(R.string.cal_tomorrow_fmt, selectedDate.format(DateTimeFormatter.ofPattern("MMM d", locale)))
        else -> selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", locale))
    }

    @Composable
    fun CalendarMonthPanel(
        modifier: Modifier = Modifier,
        scrollable: Boolean = false
    ) {
        Column(
            modifier = modifier.let { if (scrollable) it.verticalScroll(rememberScrollState()) else it }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = adaptive.horizontalGutter, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    haptic()
                    currentMonthString = currentMonth.minusMonths(1).toString()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.cd_previous_month))
                }

                Text(
                    text = currentMonth.format(monthYearFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                IconButton(onClick = {
                    haptic()
                    currentMonthString = currentMonth.plusMonths(1).toString()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.cd_next_month))
                }
            }

            // Weekday headers using balanced flex weights so 320dp never overflows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = adaptive.horizontalGutter)
            ) {
                listOf(
                    stringResource(R.string.cal_day_su),
                    stringResource(R.string.cal_day_mo),
                    stringResource(R.string.cal_day_tu),
                    stringResource(R.string.cal_day_we),
                    stringResource(R.string.cal_day_th),
                    stringResource(R.string.cal_day_fr),
                    stringResource(R.string.cal_day_sa)
                ).forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            MonthCalendarGrid(
                yearMonth = currentMonth,
                selectedDate = selectedDate,
                today = today,
                countsMap = countsMap,
                isoFormatter = isoFormatter,
                compactHeight = adaptive.isCompactHeight,
                horizontalPadding = adaptive.horizontalGutter,
                onDateSelected = {
                    haptic()
                    selectedDateString = it.toString()
                }
            )
        }
    }

    @Composable
    fun SelectedDayTopicsPane(
        modifier: Modifier = Modifier,
        bottomInset: androidx.compose.ui.unit.Dp,
        horizontalPad: androidx.compose.ui.unit.Dp
    ) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomInset + 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.cal_scheduled_for_fmt, friendlyDateLabel),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = horizontalPad)
                )
            }
            if (topicsForSelectedDate.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.cal_empty_day),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            } else {
                items(topicsForSelectedDate, key = { it.id }) { topic ->
                    Box(modifier = Modifier.padding(horizontal = horizontalPad)) {
                        TopicItemCard(
                            topic = topic,
                            isSelected = false,
                            isMultiSelect = false,
                            onCardClick = { viewModel.activeEditTopic.value = topic },
                            onLongClick = {},
                            onCheckDone = { viewModel.activeRatingTopic.value = topic }
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = { Text(stringResource(R.string.nav_calendar), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            when {
                adaptive.useTabletopSplit -> {
                    AdaptiveTabletopSplit(
                        adaptiveInfo = adaptive,
                        topPane = {
                            CalendarMonthPanel(scrollable = true)
                        },
                        bottomPane = {
                            SelectedDayTopicsPane(
                                bottomInset = innerPadding.calculateBottomPadding(),
                                horizontalPad = adaptive.horizontalGutter
                            )
                        }
                    )
                }

                adaptive.useTwoPane -> {
                    AdaptiveTwoPane(
                        adaptiveInfo = adaptive,
                        firstWeight = 0.52f,
                        secondWeight = 0.48f,
                        firstPane = {
                            CalendarMonthPanel(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = innerPadding.calculateBottomPadding()),
                                scrollable = true
                            )
                        },
                        secondPane = {
                            SelectedDayTopicsPane(
                                bottomInset = innerPadding.calculateBottomPadding(),
                                horizontalPad = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 4.dp
                            )
                        }
                    )
                }

                else -> {
                    AdaptiveCenteredColumnBox {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 16.dp)
                        ) {
                            item {
                                CalendarMonthPanel(scrollable = false)

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = adaptive.horizontalGutter),
                                    color = tokens.palette.border
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = stringResource(R.string.cal_scheduled_for_fmt, friendlyDateLabel),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = adaptive.horizontalGutter)
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            if (topicsForSelectedDate.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = adaptive.horizontalGutter, vertical = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.cal_empty_day),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            } else {
                                items(topicsForSelectedDate, key = { it.id }) { topic ->
                                    Box(modifier = Modifier.padding(horizontal = adaptive.horizontalGutter, vertical = 4.dp)) {
                                        TopicItemCard(
                                            topic = topic,
                                            isSelected = false,
                                            isMultiSelect = false,
                                            onCardClick = { viewModel.activeEditTopic.value = topic },
                                            onLongClick = {},
                                            onCheckDone = { viewModel.activeRatingTopic.value = topic }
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

@Composable
fun MonthCalendarGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    countsMap: Map<String, Int>,
    isoFormatter: DateTimeFormatter,
    compactHeight: Boolean = false,
    horizontalPadding: androidx.compose.ui.unit.Dp = 12.dp,
    onDateSelected: (LocalDate) -> Unit
) {
    val firstOfMonth = remember(yearMonth) { yearMonth.atDay(1) }
    val daysInMonth = remember(yearMonth) { yearMonth.lengthOfMonth() }
    val firstDayOffset = remember(firstOfMonth) { firstOfMonth.dayOfWeek.value % 7 }
    val minCellHeight = if (compactHeight) 36.dp else 44.dp

    Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
        var dayCounter = 1
        val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7

        for (row in 0 until totalCells / 7) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    if (cellIndex < firstDayOffset || dayCounter > daysInMonth) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = minCellHeight)
                        )
                    } else {
                        val cellDate = yearMonth.atDay(dayCounter)
                        val dateKey = cellDate.format(isoFormatter)
                        val isSelected = (cellDate == selectedDate)
                        val isToday = (cellDate == today)
                        val reviewCount = countsMap[dateKey] ?: 0

                        val cellA11yLabel = stringResource(R.string.cal_day_accessibility_fmt, dateKey, reviewCount)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = minCellHeight, max = 56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = minCellHeight, minHeight = minCellHeight)
                                    .sizeIn(maxWidth = 48.dp, maxHeight = 48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onDateSelected(cellDate) }
                                    .semantics {
                                        contentDescription = cellA11yLabel
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayCounter",
                                        maxLines = 1,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                isToday -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    )
                                    if (reviewCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                                )
                                        )
                                    }
                                }
                            }
                        }
                        dayCounter++
                    }
                }
            }
        }
    }
}
