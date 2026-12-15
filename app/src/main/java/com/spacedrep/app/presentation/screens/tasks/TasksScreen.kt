package com.spacedrep.app.presentation.screens.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.algorithm.MasteryLevel
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.presentation.ProjectMasteryStats
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import com.spacedrep.app.presentation.localization.labelResId
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    onNavigateToCalendar: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val topics by viewModel.filteredTopics.collectAsState()
    val allProjects by viewModel.allProjects.collectAsState()
    val selectedProject by viewModel.selectedProjectFilter.collectAsState()
    val onlyDueFilter by viewModel.onlyDueTopicsFilter.collectAsState()
    val onlyUncategorized by viewModel.onlyUncategorizedFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isMultiSelect by viewModel.isMultiSelectMode.collectAsState()
    val selectedIds by viewModel.selectedTopicIds.collectAsState()
    val masteryStats by viewModel.currentProjectMasteryStats.collectAsState()
    val currentStatusFilter by viewModel.selectedStatusFilter.collectAsState()
    val currentSortMode by viewModel.selectedSortMode.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()
    val horizontalOverscrollConsumer = rememberConsumeHorizontalOverscroll()
    val todayLocal = remember { LocalDate.now(ZoneId.systemDefault()) }

    var isSearchVisible by rememberSaveable { mutableStateOf(false) }
    var isProjectMenuOpen by remember { mutableStateOf(false) }
    var showBatchMoveDialog by rememberSaveable { mutableStateOf(false) }
    var showBatchDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showRenameProjectDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteProjectDialog by rememberSaveable { mutableStateOf(false) }

    val isFilterActive = currentStatusFilter != null || currentSortMode != SortMode.DUE_DATE

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            if (isMultiSelect) {
                TopAppBar(
                    windowInsets = adaptiveTopBarInsets(),
                    title = {
                        Text(
                            text = stringResource(R.string.topics_selected_fmt, selectedIds.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear_selection))
                        }
                    },
                    actions = {
                        IconButton(onClick = { showBatchMoveDialog = true }) {
                            Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = stringResource(R.string.topics_move_to_project))
                        }
                        IconButton(onClick = { showBatchDeleteConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.topics_delete_selected), tint = MaterialTheme.colorScheme.error)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                )
            } else {
                TopAppBar(
                    windowInsets = adaptiveTopBarInsets(),
                    title = {
                        val headerTitle = when {
                            onlyUncategorized -> stringResource(R.string.widget_project_uncategorized)
                            selectedProject != null -> selectedProject!!
                            adaptive.useTwoPane -> stringResource(R.string.topics_projects_title)
                            else -> stringResource(R.string.topics_all_projects)
                        }
                        if (adaptive.useTwoPane) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Box {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isProjectMenuOpen = true }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .tourTarget(TourStep.CREATE_PROJECT)
                                ) {
                                    Text(
                                        text = headerTitle,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = stringResource(R.string.topics_select_project),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                DropdownMenu(
                                    expanded = isProjectMenuOpen,
                                    onDismissRequest = { isProjectMenuOpen = false }
                                ) {
                                    if (selectedProject != null) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.topics_rename_project)) },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                            onClick = {
                                                isProjectMenuOpen = false
                                                showRenameProjectDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.topics_delete_project), color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                isProjectMenuOpen = false
                                                showDeleteProjectDialog = true
                                            }
                                        )
                                        HorizontalDivider()
                                    }

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(R.string.topics_all_projects),
                                                fontWeight = if (selectedProject == null && !onlyUncategorized) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            viewModel.selectedProjectFilter.value = null
                                            viewModel.clearWidgetProjectFilters()
                                            isProjectMenuOpen = false
                                        }
                                    )
                                    allProjects.forEach { proj ->
                                        DropdownMenuItem(
                                            text = { Text(proj, fontWeight = if (selectedProject == proj) FontWeight.Bold else FontWeight.Normal) },
                                            onClick = {
                                                viewModel.selectedProjectFilter.value = proj
                                                viewModel.onlyUncategorizedFilter.value = false
                                                isProjectMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            isSearchVisible = !isSearchVisible
                            if (!isSearchVisible) viewModel.searchQuery.value = ""
                        }) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.topics_search_action))
                        }

                        BadgedBox(
                            badge = {
                                if (isFilterActive) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(8.dp)
                                    )
                                }
                            }
                        ) {
                            IconButton(onClick = { viewModel.isSortFilterSheetOpen.value = true }) {
                                Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.topics_sort_filter))
                            }
                        }

                        IconButton(onClick = onNavigateToCalendar) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = stringResource(R.string.cd_review_calendar))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        },
        floatingActionButton = {
            if (!isMultiSelect) {
                FloatingActionButton(
                    onClick = {
                        haptic()
                        viewModel.isAddTopicSheetOpen.value = true
                    },
                    modifier = Modifier.tourTarget(TourStep.ADD_TOPIC),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.sheet_add_topic))
                }
            }
        }
    ) { innerPadding ->
        val fabClearance = if (!isMultiSelect) 80.dp else 16.dp
        val bottomPad = innerPadding.calculateBottomPadding() + fabClearance

        @Composable
        fun SearchFieldBar(horizontalPad: androidx.compose.ui.unit.Dp) {
            AnimatedVisibility(visible = isSearchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.searchQuery.value = it },
                    placeholder = { Text(stringResource(R.string.topics_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.action_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        @Composable
        fun StatusFilterChipsBar(horizontalPad: androidx.compose.ui.unit.Dp) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(horizontalOverscrollConsumer)
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onlyDueFilter) {
                    item {
                        InputChip(
                            selected = true,
                            onClick = {
                                haptic()
                                viewModel.clearWidgetProjectFilters()
                            },
                            label = { Text(stringResource(R.string.topics_due_today_only)) },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.topics_show_all_topics), modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
                item {
                    FilterChip(
                        selected = currentStatusFilter == null,
                        onClick = {
                            haptic()
                            viewModel.selectedStatusFilter.value = null
                        },
                        label = { Text(stringResource(R.string.topics_filter_all_fmt, masteryStats.totalCount)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
                item {
                    val label = stringResource(R.string.mastery_unseen)
                    FilterChip(
                        selected = currentStatusFilter == MasteryLevel.UNSEEN,
                        onClick = {
                            haptic()
                            viewModel.selectedStatusFilter.value =
                                if (currentStatusFilter == MasteryLevel.UNSEEN) null else MasteryLevel.UNSEEN
                        },
                        label = { Text(stringResource(R.string.topics_filter_stage_fmt, label, masteryStats.unseenCount)) }
                    )
                }
                item {
                    val label = stringResource(R.string.mastery_learning)
                    FilterChip(
                        selected = currentStatusFilter == MasteryLevel.LEARNING,
                        onClick = {
                            haptic()
                            viewModel.selectedStatusFilter.value =
                                if (currentStatusFilter == MasteryLevel.LEARNING) null else MasteryLevel.LEARNING
                        },
                        label = { Text(stringResource(R.string.topics_filter_stage_fmt, label, masteryStats.learningCount)) }
                    )
                }
                item {
                    val label = stringResource(R.string.mastery_developing)
                    FilterChip(
                        selected = currentStatusFilter == MasteryLevel.DEVELOPING,
                        onClick = {
                            haptic()
                            viewModel.selectedStatusFilter.value =
                                if (currentStatusFilter == MasteryLevel.DEVELOPING) null else MasteryLevel.DEVELOPING
                        },
                        label = { Text(stringResource(R.string.topics_filter_stage_fmt, label, masteryStats.developingCount)) }
                    )
                }
                item {
                    val label = stringResource(R.string.mastery_mastered)
                    FilterChip(
                        selected = currentStatusFilter == MasteryLevel.MASTERED,
                        onClick = {
                            haptic()
                            viewModel.selectedStatusFilter.value =
                                if (currentStatusFilter == MasteryLevel.MASTERED) null else MasteryLevel.MASTERED
                        },
                        label = { Text(stringResource(R.string.topics_filter_stage_fmt, label, masteryStats.masteredCount)) }
                    )
                }
            }
        }

        @Composable
        fun EmptyTopicsState(horizontalPad: androidx.compose.ui.unit.Dp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier.size(60.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    val titleText = when {
                        searchQuery.isNotEmpty() -> stringResource(R.string.topics_empty_search_title)
                        currentStatusFilter != null || onlyDueFilter -> stringResource(R.string.topics_empty_filter_title)
                        selectedProject != null -> stringResource(R.string.topics_empty_project_title, selectedProject!!)
                        else -> stringResource(R.string.topics_empty_default_title)
                    }

                    val subtitleText = when {
                        searchQuery.isNotEmpty() -> stringResource(R.string.topics_empty_search_desc, searchQuery)
                        currentStatusFilter != null || onlyDueFilter -> stringResource(R.string.topics_empty_filter_desc)
                        selectedProject != null -> stringResource(R.string.topics_empty_project_desc)
                        else -> stringResource(R.string.topics_empty_default_desc)
                    }

                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    )

                    if (searchQuery.isNotEmpty() || currentStatusFilter != null || onlyDueFilter) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(
                            onClick = {
                                viewModel.searchQuery.value = ""
                                viewModel.selectedStatusFilter.value = null
                                viewModel.onlyDueTopicsFilter.value = false
                            }
                        ) {
                            Text(stringResource(R.string.action_clear_filters), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            if (adaptive.useTwoPane) {
                AdaptiveTwoPane(
                    adaptiveInfo = adaptive,
                    firstWeight = 0.36f,
                    secondWeight = 0.64f,
                    firstPane = {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                top = 8.dp,
                                bottom = bottomPad
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (masteryStats.totalCount > 0) {
                                item {
                                    ProjectMasteryProgressCard(
                                        selectedProject = selectedProject,
                                        masteryStats = masteryStats,
                                        borderColor = tokens.palette.border,
                                        cornerRadius = tokens.cardCornerRadius,
                                        elevation = tokens.cardElevation
                                    )
                                }
                            }

                            item {
                                Text(
                                    text = stringResource(R.string.topics_sidebar_projects),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier
                                        .padding(top = 4.dp, start = 4.dp)
                                        .tourTarget(TourStep.CREATE_PROJECT)
                                )
                            }

                            item {
                                ProjectSidebarItem(
                                    name = stringResource(R.string.topics_all_projects),
                                    selected = selectedProject == null && !onlyUncategorized,
                                    onClick = {
                                        haptic()
                                        viewModel.selectedProjectFilter.value = null
                                        viewModel.clearWidgetProjectFilters()
                                    }
                                )
                            }

                            items(allProjects, key = { it }) { proj ->
                                ProjectSidebarItem(
                                    name = proj,
                                    selected = selectedProject == proj,
                                    showActions = selectedProject == proj,
                                    onRename = { showRenameProjectDialog = true },
                                    onDelete = { showDeleteProjectDialog = true },
                                    onClick = {
                                        haptic()
                                        viewModel.selectedProjectFilter.value = proj
                                        viewModel.onlyUncategorizedFilter.value = false
                                    }
                                )
                            }
                        }
                    },
                    secondPane = {
                        val rightPad = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp
                        Column(modifier = Modifier.fillMaxSize()) {
                            SearchFieldBar(horizontalPad = rightPad)
                            StatusFilterChipsBar(horizontalPad = rightPad)

                            if (topics.isEmpty()) {
                                EmptyTopicsState(horizontalPad = rightPad)
                            } else if (adaptive.isLargeOrLarger && !adaptive.isHighFontScale) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 310.dp),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = rightPad,
                                        end = rightPad,
                                        top = 6.dp,
                                        bottom = bottomPad
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                                    verticalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                                ) {
                                    gridItems(topics, key = { it.id }, contentType = { "topic_card" }) { topic ->
                                        val isSelected = selectedIds.contains(topic.id)
                                        TopicItemCard(
                                            topic = topic,
                                            isSelected = isSelected,
                                            isMultiSelect = isMultiSelect,
                                            todayLocal = todayLocal,
                                            onCardClick = {
                                                if (isMultiSelect) {
                                                    viewModel.toggleTopicSelection(topic.id)
                                                } else {
                                                    haptic()
                                                    viewModel.activeRatingTopic.value = topic
                                                }
                                            },
                                            onLongClick = {
                                                haptic()
                                                if (isMultiSelect) {
                                                    viewModel.toggleTopicSelection(topic.id)
                                                } else {
                                                    viewModel.activeEditTopic.value = topic
                                                }
                                            },
                                            onEditClick = {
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
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = rightPad,
                                        end = rightPad,
                                        top = 6.dp,
                                        bottom = bottomPad
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                                ) {
                                    items(topics, key = { it.id }, contentType = { "topic_card" }) { topic ->
                                        val isSelected = selectedIds.contains(topic.id)
                                        TopicItemCard(
                                            topic = topic,
                                            isSelected = isSelected,
                                            isMultiSelect = isMultiSelect,
                                            todayLocal = todayLocal,
                                            onCardClick = {
                                                if (isMultiSelect) {
                                                    viewModel.toggleTopicSelection(topic.id)
                                                } else {
                                                    haptic()
                                                    viewModel.activeRatingTopic.value = topic
                                                }
                                            },
                                            onLongClick = {
                                                haptic()
                                                if (isMultiSelect) {
                                                    viewModel.toggleTopicSelection(topic.id)
                                                } else {
                                                    viewModel.activeEditTopic.value = topic
                                                }
                                            },
                                            onEditClick = {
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
                    }
                )
            } else {
                AdaptiveCenteredColumnBox {
                    Column(modifier = Modifier.fillMaxSize()) {
                        SearchFieldBar(horizontalPad = adaptive.horizontalGutter)

                        // In normal height, show pinned Project Mastery Card; in constrained height, scroll it inside LazyColumn
                        if (!adaptive.isCompactHeight && masteryStats.totalCount > 0) {
                            Box(
                                modifier = Modifier.padding(
                                    horizontal = adaptive.horizontalGutter,
                                    vertical = 4.dp
                                )
                            ) {
                                ProjectMasteryProgressCard(
                                    selectedProject = selectedProject,
                                    masteryStats = masteryStats,
                                    borderColor = tokens.palette.border,
                                    cornerRadius = tokens.cardCornerRadius,
                                    elevation = tokens.cardElevation
                                )
                            }
                        }

                        StatusFilterChipsBar(horizontalPad = adaptive.horizontalGutter)

                        if (topics.isEmpty()) {
                            EmptyTopicsState(horizontalPad = adaptive.horizontalGutter)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = adaptive.horizontalGutter,
                                    end = adaptive.horizontalGutter,
                                    top = 4.dp,
                                    bottom = bottomPad
                                ),
                                verticalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                            ) {
                                if (adaptive.isCompactHeight && masteryStats.totalCount > 0) {
                                    item {
                                        ProjectMasteryProgressCard(
                                            selectedProject = selectedProject,
                                            masteryStats = masteryStats,
                                            borderColor = tokens.palette.border,
                                            cornerRadius = tokens.cardCornerRadius,
                                            elevation = tokens.cardElevation
                                        )
                                    }
                                }
                                items(topics, key = { it.id }, contentType = { "topic_card" }) { topic ->
                                    val isSelected = selectedIds.contains(topic.id)
                                    TopicItemCard(
                                        topic = topic,
                                        isSelected = isSelected,
                                        isMultiSelect = isMultiSelect,
                                        todayLocal = todayLocal,
                                        onCardClick = {
                                            if (isMultiSelect) {
                                                viewModel.toggleTopicSelection(topic.id)
                                            } else {
                                                haptic()
                                                viewModel.activeRatingTopic.value = topic
                                            }
                                        },
                                        onLongClick = {
                                            haptic()
                                            if (isMultiSelect) {
                                                viewModel.toggleTopicSelection(topic.id)
                                            } else {
                                                viewModel.activeEditTopic.value = topic
                                            }
                                        },
                                        onEditClick = {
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
                }
            }
        }
    }

    // Rename Project Dialog
    if (showRenameProjectDialog && selectedProject != null) {
        var newProjectName by remember(selectedProject) { mutableStateOf(selectedProject!!) }
        AlertDialog(
            onDismissRequest = { showRenameProjectDialog = false },
            title = { Text(stringResource(R.string.topics_rename_project)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding()) {
                    Text(stringResource(R.string.topics_rename_prompt_fmt, selectedProject!!))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newProjectName,
                        onValueChange = { newProjectName = it },
                        placeholder = { Text(stringResource(R.string.topics_new_project_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRenameProjectDialog = false
                        if (newProjectName.isNotBlank()) {
                            viewModel.renameProject(selectedProject!!, newProjectName.trim(), appContext)
                        }
                    },
                    enabled = newProjectName.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_rename), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameProjectDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Delete Project Dialog
    if (showDeleteProjectDialog && selectedProject != null) {
        var alsoDeleteTopics by rememberSaveable { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDeleteProjectDialog = false },
            title = { Text(stringResource(R.string.topics_delete_project_confirm_fmt, selectedProject!!)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.topics_delete_project_warning))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { alsoDeleteTopics = !alsoDeleteTopics }
                    ) {
                        Checkbox(
                            checked = alsoDeleteTopics,
                            onCheckedChange = { alsoDeleteTopics = it },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.error)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.topics_also_delete_topics),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteProjectDialog = false
                        viewModel.deleteProject(selectedProject!!, alsoDeleteTopics, appContext)
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteProjectDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Batch Delete Dialog
    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text(stringResource(R.string.topics_delete_batch_title_fmt, selectedIds.size)) },
            text = { Text(stringResource(R.string.topics_cannot_undo)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatchDeleteConfirm = false
                        viewModel.deleteSelectedTopics(appContext)
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Batch Move Dialog
    if (showBatchMoveDialog) {
        var targetProject by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBatchMoveDialog = false },
            title = { Text(stringResource(R.string.topics_move_to_project)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding()) {
                    Text(stringResource(R.string.topics_move_prompt))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = targetProject,
                        onValueChange = { targetProject = it },
                        placeholder = { Text(stringResource(R.string.topics_move_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatchMoveDialog = false
                        viewModel.moveSelectedToProject(targetProject.ifBlank { null }, appContext)
                    }
                ) {
                    Text(stringResource(R.string.action_move), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchMoveDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectMasteryProgressCard(
    selectedProject: String?,
    masteryStats: ProjectMasteryStats,
    borderColor: Color,
    cornerRadius: androidx.compose.ui.unit.Dp,
    elevation: androidx.compose.ui.unit.Dp
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevation
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedProject ?: stringResource(R.string.topics_all_projects),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.topics_mastery_pct_fmt, (masteryStats.progressPercent * 100).toInt()),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (masteryStats.masteredCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(masteryStats.masteredCount.toFloat())
                            .fillMaxHeight()
                            .background(MasteryMasteredColor)
                    )
                }
                if (masteryStats.developingCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(masteryStats.developingCount.toFloat())
                            .fillMaxHeight()
                            .background(MasteryDevelopingColor)
                    )
                }
                if (masteryStats.learningCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(masteryStats.learningCount.toFloat())
                            .fillMaxHeight()
                            .background(MasteryLearningColor)
                    )
                }
                if (masteryStats.unseenCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(masteryStats.unseenCount.toFloat())
                            .fillMaxHeight()
                            .background(MasteryUnseenColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.topics_count_fmt, masteryStats.totalCount),
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.topics_mastered_short_fmt, masteryStats.masteredCount),
                        style = MaterialTheme.typography.labelSmall.copy(color = MasteryMasteredColor, fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = stringResource(R.string.topics_dev_short_fmt, masteryStats.developingCount),
                        style = MaterialTheme.typography.labelSmall.copy(color = MasteryDevelopingColor, fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = stringResource(R.string.topics_learn_short_fmt, masteryStats.learningCount),
                        style = MaterialTheme.typography.labelSmall.copy(color = MasteryLearningColor, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectSidebarItem(
    name: String,
    selected: Boolean,
    showActions: Boolean = false,
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {},
    onClick: () -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) tokens.selectedBackground else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) tokens.selectedBorder else tokens.palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showActions) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onRename, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.topics_rename_project), modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.topics_delete_project),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun TopicItemCard(
    topic: Topic,
    isSelected: Boolean,
    isMultiSelect: Boolean,
    onCardClick: () -> Unit,
    onLongClick: () -> Unit,
    onCheckDone: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    todayLocal: LocalDate = remember { LocalDate.now(ZoneId.systemDefault()) }
) {
    val tokens = LocalSpacedRepTokens.current
    val mastery = topic.masteryLevel
    val masteryColor = when (mastery) {
        MasteryLevel.UNSEEN -> MasteryUnseenColor
        MasteryLevel.LEARNING -> MasteryLearningColor
        MasteryLevel.DEVELOPING -> MasteryDevelopingColor
        MasteryLevel.MASTERED -> MasteryMasteredColor
    }

    val context = LocalContext.current
    val dueText = remember(topic.nextPracticeDate, todayLocal, tokens, context) {
        formatDueBadgeLocalized(topic.nextPracticeDate, context, tokens, todayLocal)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = if (isSelected) tokens.selectedBackground else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) tokens.selectedBorder else tokens.palette.border
        ),
        shadowElevation = tokens.cardElevation
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected && isMultiSelect,
                onCheckedChange = {
                    if (isMultiSelect) {
                        onCardClick()
                    } else {
                        onCheckDone()
                    }
                },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topic.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (topic.project != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                        ) {
                            Text(
                                text = topic.project,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = masteryColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(mastery.labelResId),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = masteryColor
                            )
                        )
                    }

                    Text(
                        text = dueText.text,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = dueText.color,
                            fontWeight = if (dueText.isUrgent) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }

            if (!isMultiSelect && onEditClick != null) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit_topic),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

data class DueBadgeInfo(val text: String, val color: Color, val isUrgent: Boolean)

fun formatDueBadgeLocalized(
    nextPracticeDate: Long,
    context: android.content.Context,
    tokens: SpacedRepDesignTokens? = null,
    todayLocal: LocalDate = LocalDate.now(ZoneId.systemDefault())
): DueBadgeInfo {
    val zoneId = ZoneId.systemDefault()
    val dueLocal = Instant.ofEpochMilli(nextPracticeDate).atZone(zoneId).toLocalDate()
    val diffDays = ChronoUnit.DAYS.between(todayLocal, dueLocal).toInt()

    val overdueCol = tokens?.overdueColor ?: RatingAgainColor
    val dueCol = tokens?.dueColor ?: RatingHardColor
    val completedCol = tokens?.completedColor ?: RatingGoodColor
    val upcomingCol = tokens?.upcomingColor ?: Color(0xFF64748B)

    return when {
        diffDays < -1 -> DueBadgeInfo(context.getString(R.string.topic_due_overdue_plural_fmt, -diffDays), overdueCol, true)
        diffDays == -1 -> DueBadgeInfo(context.getString(R.string.topic_due_overdue_singular), overdueCol, true)
        diffDays == 0 -> DueBadgeInfo(context.getString(R.string.topic_due_today), dueCol, true)
        diffDays == 1 -> DueBadgeInfo(context.getString(R.string.topic_due_tomorrow), completedCol, false)
        else -> DueBadgeInfo(context.getString(R.string.topic_due_in_days_fmt, diffDays), upcomingCol, false)
    }
}

fun formatDueBadge(
    nextPracticeDate: Long,
    tokens: SpacedRepDesignTokens? = null,
    todayLocal: LocalDate = LocalDate.now(ZoneId.systemDefault())
): DueBadgeInfo {
    val zoneId = ZoneId.systemDefault()
    val dueLocal = Instant.ofEpochMilli(nextPracticeDate).atZone(zoneId).toLocalDate()
    val diffDays = ChronoUnit.DAYS.between(todayLocal, dueLocal).toInt()

    val overdueCol = tokens?.overdueColor ?: RatingAgainColor
    val dueCol = tokens?.dueColor ?: RatingHardColor
    val completedCol = tokens?.completedColor ?: RatingGoodColor
    val upcomingCol = tokens?.upcomingColor ?: Color(0xFF64748B)

    return when {
        diffDays < -1 -> DueBadgeInfo("${-diffDays} days overdue", overdueCol, true)
        diffDays == -1 -> DueBadgeInfo("1 day overdue", overdueCol, true)
        diffDays == 0 -> DueBadgeInfo("Due today", dueCol, true)
        diffDays == 1 -> DueBadgeInfo("Tomorrow", completedCol, false)
        else -> DueBadgeInfo("In $diffDays days", upcomingCol, false)
    }
}
