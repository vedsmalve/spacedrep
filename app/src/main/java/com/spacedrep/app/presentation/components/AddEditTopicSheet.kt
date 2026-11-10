package com.spacedrep.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.theme.*
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.domain.model.NotificationSoundOption
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.presentation.screens.settings.formatTime12Hr
import com.spacedrep.app.service.notification.SoundPreviewPlayer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTopicSheet(
    existingTopic: Topic? = null,
    availableProjects: List<String> = emptyList(),
    reviewLogs: List<ReviewLogEntity> = emptyList(),
    onSave: (
        name: String,
        project: String?,
        notes: String?,
        initialRevisionDate: Long?,
        topicReminderEnabled: Boolean,
        topicReminderSound: String?,
        topicReminderHour: Int?,
        topicReminderMinute: Int?
    ) -> Unit,
    onDelete: ((Topic) -> Unit)? = null,
    onReschedule: ((Topic, Long) -> Unit)? = null,
    onResetProgress: ((Topic) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()
    val previewPlayer = remember { SoundPreviewPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }

    val topicKey = existingTopic?.id ?: "new"
    var name by rememberSaveable(topicKey) { mutableStateOf(existingTopic?.name ?: "") }
    var project by rememberSaveable(topicKey) { mutableStateOf(existingTopic?.project ?: "") }
    var notes by rememberSaveable(topicKey) { mutableStateOf(existingTopic?.notes ?: "") }
    var showDeleteConfirm by rememberSaveable(topicKey) { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable(topicKey) { mutableStateOf(false) }

    // Anchor UI-selected calendar dates at local noon (12:00) to avoid DST midnight crossover shifts
    val todayNoonMillis = remember {
        LocalDate.now(ZoneId.systemDefault()).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    var selectedRevisionDate by rememberSaveable(topicKey) {
        mutableStateOf<Long?>(
            if (existingTopic != null) existingTopic.initialRevisionDate else todayNoonMillis
        )
    }
    var showDatePicker by rememberSaveable(topicKey) { mutableStateOf(false) }

    // Per-topic notification preferences
    var reminderEnabled by rememberSaveable(topicKey) {
        mutableStateOf(existingTopic?.topicReminderEnabled ?: true)
    }
    var reminderSoundKey by rememberSaveable(topicKey) {
        mutableStateOf<String?>(existingTopic?.topicReminderSound)
    }
    var reminderHour by rememberSaveable(topicKey) {
        mutableStateOf<Int?>(existingTopic?.topicReminderHour)
    }
    var reminderMinute by rememberSaveable(topicKey) {
        mutableStateOf<Int?>(existingTopic?.topicReminderMinute)
    }
    var showSoundMenu by remember { mutableStateOf(false) }
    var showTopicTimePicker by rememberSaveable(topicKey) { mutableStateOf(false) }
    var showReviewHistory by rememberSaveable(topicKey) { mutableStateOf(false) }

    // Historical date is editable on creation OR if no subsequent reviews have occurred
    val canEditRevisionDate = existingTopic == null ||
        (existingTopic.reviewCount <= (if (existingTopic.initialRevisionDate != null) 1 else 0))

    val useWideForm = adaptive.windowWidthDp >= 560.dp && !adaptive.isHighFontScale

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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptive.horizontalGutter, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTopic == null) "Add Topic" else "Edit Topic",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (existingTopic != null && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete Topic",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (useWideForm) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Topic name") },
                        placeholder = { Text("What do you need to study?") },
                        modifier = Modifier.weight(1.2f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = project,
                        onValueChange = { project = it },
                        label = { Text("Project") },
                        placeholder = { Text("Search or create project") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            } else {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Topic name") },
                    placeholder = { Text("What do you need to study?") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = project,
                    onValueChange = { project = it },
                    label = { Text("Project") },
                    placeholder = { Text("Search or create a new project") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (availableProjects.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(availableProjects) { proj ->
                        SuggestionChip(
                            onClick = { project = proj },
                            label = { Text(proj, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Notes Input
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Add extra study details or prompts (optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (adaptive.isCompactHeight) 72.dp else 90.dp, max = 160.dp),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Date Last Revised section
            Text(
                text = "Date Last Revised",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                val dateFieldDisplay = selectedRevisionDate?.let { formatRevisionDate(it) }
                    ?: "Not revised yet (Due today — Unseen)"
                OutlinedTextField(
                    value = dateFieldDisplay,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date last revised") },
                    supportingText = {
                        Text(
                            text = if (canEditRevisionDate) {
                                "Choose when you last studied this topic, or mark 'Not revised yet'."
                            } else {
                                "Initial revision date is locked because subsequent reviews have been logged."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Revision Date",
                            tint = if (canEditRevisionDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = if (canEditRevisionDate) {
                        {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = "Pick historical date",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else null,
                    enabled = canEditRevisionDate,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (canEditRevisionDate) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }
            }

            if (canEditRevisionDate) {
                Spacer(modifier = Modifier.height(6.dp))
                val yesterdayNoonMillis = remember {
                    LocalDate.now(ZoneId.systemDefault()).minusDays(1).atTime(12, 0)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                val oneWeekAgoNoonMillis = remember {
                    LocalDate.now(ZoneId.systemDefault()).minusWeeks(1).atTime(12, 0)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AssistChip(
                        onClick = { selectedRevisionDate = todayNoonMillis },
                        label = { Text("Today") },
                        shape = RoundedCornerShape(8.dp),
                        colors = if (selectedRevisionDate != null && isSameDay(selectedRevisionDate!!, todayNoonMillis)) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                labelColor = MaterialTheme.colorScheme.primary
                            )
                        } else AssistChipDefaults.assistChipColors()
                    )
                    AssistChip(
                        onClick = { selectedRevisionDate = yesterdayNoonMillis },
                        label = { Text("Yesterday") },
                        shape = RoundedCornerShape(8.dp),
                        colors = if (selectedRevisionDate != null && isSameDay(selectedRevisionDate!!, yesterdayNoonMillis)) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                labelColor = MaterialTheme.colorScheme.primary
                            )
                        } else AssistChipDefaults.assistChipColors()
                    )
                    AssistChip(
                        onClick = { selectedRevisionDate = oneWeekAgoNoonMillis },
                        label = { Text("1 Week Ago") },
                        shape = RoundedCornerShape(8.dp),
                        colors = if (selectedRevisionDate != null && isSameDay(selectedRevisionDate!!, oneWeekAgoNoonMillis)) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                labelColor = MaterialTheme.colorScheme.primary
                            )
                        } else AssistChipDefaults.assistChipColors()
                    )
                    if (existingTopic == null || existingTopic.reviewCount == 0) {
                        AssistChip(
                            onClick = { selectedRevisionDate = null },
                            label = { Text("Not revised yet") },
                            shape = RoundedCornerShape(8.dp),
                            colors = if (selectedRevisionDate == null) {
                                AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    labelColor = MaterialTheme.colorScheme.primary
                                )
                            } else AssistChipDefaults.assistChipColors()
                        )
                    }
                }
            }

            // Per-Topic Reminder Customization
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, tokens.palette.border)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Topic Reminder",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (reminderEnabled) "Notify when due" else "Muted for this topic",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it }
                        )
                    }

                    if (reminderEnabled) {
                        HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(vertical = 8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showTopicTimePicker = true }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reminder Time",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (reminderHour != null && reminderMinute != null) {
                                        formatTime12Hr(reminderHour!!, reminderMinute!!)
                                    } else {
                                        "Category Default"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                                if (reminderHour != null) {
                                    IconButton(
                                        onClick = {
                                            reminderHour = null
                                            reminderMinute = null
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Reset to default time", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            val selectedSoundDisplay = reminderSoundKey?.let {
                                NotificationSoundOption.fromKey(it).displayName
                            } ?: "Category Default"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showSoundMenu = true }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Alert Sound Override",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = selectedSoundDisplay,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            DropdownMenu(
                                expanded = showSoundMenu,
                                onDismissRequest = { showSoundMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Inherit Topic Category Default") },
                                    onClick = {
                                        reminderSoundKey = null
                                        showSoundMenu = false
                                    }
                                )
                                NotificationSoundOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.displayName) },
                                        trailingIcon = if (opt != NotificationSoundOption.SILENT) {
                                            {
                                                IconButton(
                                                    onClick = { previewPlayer.playPreview(opt) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Preview", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        } else null,
                                        onClick = {
                                            reminderSoundKey = opt.key
                                            showSoundMenu = false
                                            previewPlayer.stop()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Existing Topic: FSRS Memory Stats, Review History & Reschedule Controls
            if (existingTopic != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Memory Statistics (FSRS)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Mastery: ${existingTopic.masteryLevel.label}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "${existingTopic.reviewCount} reviews",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Stability: ${String.format(Locale.US, "%.1f", existingTopic.stability)} days",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = "Difficulty: ${String.format(Locale.US, "%.1f", existingTopic.difficulty)} / 10",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }

                        if (reviewLogs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = { showReviewHistory = !showReviewHistory },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    imageVector = if (showReviewHistory) Icons.Rounded.ExpandLess else Icons.Rounded.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showReviewHistory) "Hide Review History (${reviewLogs.size})" else "View Review History (${reviewLogs.size})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            if (showReviewHistory) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    reviewLogs.take(10).forEach { log ->
                                        val rating = Rating.fromValue(log.rating)
                                        val ratingColor = when (rating) {
                                            Rating.AGAIN -> RatingAgainColor
                                            Rating.HARD -> RatingHardColor
                                            Rating.GOOD -> RatingGoodColor
                                            Rating.EASY -> RatingEasyColor
                                        }
                                        val logDate = Instant.ofEpochMilli(log.reviewDate)
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDate()
                                            .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "$logDate • ${rating.label}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = ratingColor,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "+${log.scheduledDays}d (S=${String.format(Locale.US, "%.1f", log.stability)})",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Reschedule Review",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val now = System.currentTimeMillis()
                    val dayMs = 24 * 60 * 60 * 1000L
                    AssistChip(
                        onClick = { onReschedule?.invoke(existingTopic, now); onDismiss() },
                        label = { Text("Today") },
                        shape = RoundedCornerShape(8.dp)
                    )
                    AssistChip(
                        onClick = { onReschedule?.invoke(existingTopic, now + dayMs); onDismiss() },
                        label = { Text("Tomorrow") },
                        shape = RoundedCornerShape(8.dp)
                    )
                    AssistChip(
                        onClick = { onReschedule?.invoke(existingTopic, now + 3 * dayMs); onDismiss() },
                        label = { Text("3 Days") },
                        shape = RoundedCornerShape(8.dp)
                    )
                    AssistChip(
                        onClick = { onReschedule?.invoke(existingTopic, now + 7 * dayMs); onDismiss() },
                        label = { Text("1 Week") },
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Reset Progress to Unseen", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        haptic()
                        onSave(
                            name.trim(),
                            project.trim().ifEmpty { null },
                            notes.trim().ifEmpty { null },
                            selectedRevisionDate,
                            reminderEnabled,
                            reminderSoundKey,
                            reminderHour,
                            reminderMinute
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (existingTopic == null) "Create Topic" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker && canEditRevisionDate) {
        val currentLocal = Instant.ofEpochMilli(selectedRevisionDate ?: todayNoonMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val utcMidnight = currentLocal.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = utcMidnight,
            selectableDates = remember {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val dateInLocal = Instant.ofEpochMilli(utcTimeMillis)
                            .atZone(ZoneId.of("UTC"))
                            .toLocalDate()
                        val today = LocalDate.now(ZoneId.systemDefault())
                        return !dateInLocal.isAfter(today)
                    }
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val pickedLocalDate = Instant.ofEpochMilli(utcMillis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            selectedRevisionDate = pickedLocalDate
                                .atTime(12, 0)
                                .atZone(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(state = datePickerState)
            }
        }
    }

    if (showTopicTimePicker) {
        AdaptiveTimePickerDialog(
            title = "Topic Reminder Time",
            initialHour = reminderHour ?: 8,
            initialMinute = reminderMinute ?: 30,
            confirmLabel = "Set Time",
            onDismiss = { showTopicTimePicker = false },
            onConfirm = { h, m ->
                reminderHour = h
                reminderMinute = m
                showTopicTimePicker = false
            }
        )
    }

    if (showResetConfirm && existingTopic != null && onResetProgress != null) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Topic Progress?") },
            text = { Text("This will reset this topic's memory stability and review count back to Unseen as if you just added it.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress(existingTopic)
                        onDismiss()
                    }
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirm && existingTopic != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Topic?") },
            text = { Text("This action permanently deletes the topic and its review history.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingTopic)
                        onDismiss()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun formatRevisionDate(epochMillis: Long): String {
    val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now(ZoneId.systemDefault())
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
    return when {
        date == today -> "Today (${date.format(formatter)})"
        date == today.minusDays(1) -> "Yesterday (${date.format(formatter)})"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()))
    }
}

private fun isSameDay(millis1: Long, millis2: Long): Boolean {
    val d1 = Instant.ofEpochMilli(millis1).atZone(ZoneId.systemDefault()).toLocalDate()
    val d2 = Instant.ofEpochMilli(millis2).atZone(ZoneId.systemDefault()).toLocalDate()
    return d1 == d2
}
