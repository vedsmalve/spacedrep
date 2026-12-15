package com.spacedrep.app.presentation.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.domain.model.*
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import com.spacedrep.app.presentation.localization.descriptionResId
import com.spacedrep.app.presentation.localization.labelResId
import com.spacedrep.app.service.notification.NotificationChannelHelper
import com.spacedrep.app.service.notification.SoundPreviewPlayer
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    viewModel: TasksViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val notifSettings by viewModel.notificationSettings.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()

    val previewPlayer = remember { SoundPreviewPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }

    var pendingEnableCategory by remember { mutableStateOf<NotificationCategory?>(null) }
    var activeSoundPickerKey by rememberSaveable { mutableStateOf<String?>(null) }
    var activeTimePickerKey by rememberSaveable { mutableStateOf<String?>(null) }

    val activeSoundPickerCategory = remember(activeSoundPickerKey) {
        NotificationCategory.entries.find { it.key == activeSoundPickerKey }
    }
    val activeTimePickerCategory = remember(activeTimePickerKey) {
        NotificationCategory.entries.find { it.key == activeTimePickerKey }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val cat = pendingEnableCategory
        pendingEnableCategory = null
        if (isGranted && cat != null) {
            val currentCfg = notifSettings.configFor(cat)
            viewModel.updateNotificationCategory(context, cat, currentCfg.copy(enabled = true))
        }
    }

    fun toggleCategory(category: NotificationCategory, enabled: Boolean) {
        haptic()
        val currentCfg = notifSettings.configFor(category)
        if (!enabled) {
            viewModel.updateNotificationCategory(context, category, currentCfg.copy(enabled = false))
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.updateNotificationCategory(context, category, currentCfg.copy(enabled = true))
            } else {
                pendingEnableCategory = category
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.updateNotificationCategory(context, category, currentCfg.copy(enabled = true))
        }
    }

    @Composable
    fun ChannelBehaviorBanner() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier.padding(tokens.cardPadding),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.notif_channel_banner),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }

    @Composable
    fun CategoryCardFor(category: NotificationCategory) {
        val cfg = notifSettings.configFor(category)
        val channelBlocked = NotificationChannelHelper.isChannelBlockedOrSilenced(
            context, category, cfg.sound
        )
        NotificationCategoryCard(
            category = category,
            config = cfg,
            channelBlockedBySystem = channelBlocked,
            onToggle = { enabled -> toggleCategory(category, enabled) },
            onOpenSoundPicker = { activeSoundPickerKey = category.key },
            onOpenTimePicker = { activeTimePickerKey = category.key },
            onVibrationChanged = { vib ->
                haptic()
                viewModel.updateNotificationCategory(context, category, cfg.copy(vibrationEnabled = vib))
            },
            onImportanceChanged = { imp ->
                haptic()
                viewModel.updateNotificationCategory(context, category, cfg.copy(importance = imp))
            },
            onSendTest = {
                haptic()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.sendCategoryTestNotification(context, category)
                }
            },
            onOpenSystemSettings = {
                NotificationChannelHelper.openSystemChannelSettings(context, category, cfg)
            }
        )
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = { Text(stringResource(R.string.notif_screen_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val bottomPad = innerPadding.calculateBottomPadding() + 24.dp
        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            if (adaptive.useTwoPane) {
                AdaptiveTwoPane(
                    adaptiveInfo = adaptive,
                    firstWeight = 0.48f,
                    secondWeight = 0.52f,
                    firstPane = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    top = 10.dp,
                                    bottom = bottomPad
                                ),
                            verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                        ) {
                            ChannelBehaviorBanner()
                            CategoryCardFor(NotificationCategory.TOPIC)
                        }
                    },
                    secondPane = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    top = 10.dp,
                                    bottom = bottomPad
                                ),
                            verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                        ) {
                            CategoryCardFor(NotificationCategory.GENERAL)
                            CategoryCardFor(NotificationCategory.DAILY_SUMMARY)
                        }
                    }
                )
            } else {
                AdaptiveCenteredColumnBox {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = adaptive.horizontalGutter,
                                end = adaptive.horizontalGutter,
                                top = 10.dp,
                                bottom = bottomPad
                            ),
                        verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
                    ) {
                        ChannelBehaviorBanner()
                        NotificationCategory.entries.forEach { category ->
                            CategoryCardFor(category)
                        }
                    }
                }
            }
        }
    }

    // Sound Selector Modal Dialog with Audio Previews & scroll support for landscape/200% font scale
    activeSoundPickerCategory?.let { cat ->
        val cfg = notifSettings.configFor(cat)
        AlertDialog(
            onDismissRequest = {
                previewPlayer.stop()
                activeSoundPickerKey = null
            },
            title = { Text(stringResource(R.string.notif_sound_dialog_fmt, stringResource(cat.labelResId))) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.notif_tap_preview),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    NotificationSoundOption.entries.forEach { soundOpt ->
                        val isSelected = cfg.sound == soundOpt
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptic()
                                    viewModel.updateNotificationCategory(
                                        context,
                                        cat,
                                        cfg.copy(sound = soundOpt)
                                    )
                                    previewPlayer.stop()
                                    activeSoundPickerKey = null
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(soundOpt.labelResId),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }

                            if (soundOpt != NotificationSoundOption.SILENT) {
                                TextButton(
                                    onClick = { previewPlayer.playPreview(soundOpt) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(soundOpt.labelResId),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_preview), style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.notif_muted_label),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        previewPlayer.stop()
                        activeSoundPickerKey = null
                    }
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    // Height- and keyboard-adaptive Time Picker Dialog
    activeTimePickerCategory?.let { cat ->
        val cfg = notifSettings.configFor(cat)
        AdaptiveTimePickerDialog(
            title = stringResource(R.string.notif_set_time),
            initialHour = cfg.hour,
            initialMinute = cfg.minute,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { activeTimePickerKey = null },
            onConfirm = { h, m ->
                haptic()
                viewModel.updateNotificationCategory(
                    context,
                    cat,
                    cfg.copy(hour = h, minute = m)
                )
                activeTimePickerKey = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationCategoryCard(
    category: NotificationCategory,
    config: CategoryNotificationConfig,
    channelBlockedBySystem: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onOpenTimePicker: () -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
    onImportanceChanged: (NotificationImportanceLevel) -> Unit,
    onSendTest: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    var importanceExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tokens.palette.border),
        shadowElevation = tokens.cardElevation
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(category.labelResId),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = stringResource(category.descriptionResId),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggle
                )
            }

            if (config.enabled) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = tokens.palette.border)
                Spacer(modifier = Modifier.height(10.dp))

                if (channelBlockedBySystem) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = stringResource(R.string.notif_channel_blocked),
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenTimePicker() }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.notif_preferred_time), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatTime12Hr(config.hour, config.minute),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenSoundPicker() }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (config.sound == NotificationSoundOption.SILENT) Icons.Rounded.NotificationsOff else Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.notif_sound_label), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(config.sound.labelResId),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.notif_vibration), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    }
                    Switch(
                        checked = config.vibrationEnabled,
                        onCheckedChange = onVibrationChanged
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { importanceExpanded = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Rounded.PriorityHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(stringResource(R.string.notif_importance), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(config.importance.labelResId).substringBefore(" ("),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    DropdownMenu(
                        expanded = importanceExpanded,
                        onDismissRequest = { importanceExpanded = false }
                    ) {
                        NotificationImportanceLevel.entries.forEach { imp ->
                            DropdownMenuItem(
                                text = { Text(stringResource(imp.labelResId)) },
                                onClick = {
                                    importanceExpanded = false
                                    onImportanceChanged(imp)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (adaptive.isNarrowPhone && adaptive.isHighFontScale) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSendTest,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.palette.border)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.notif_test_alert), style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onOpenSystemSettings,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.palette.border)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.notif_system_channel), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSendTest,
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.palette.border)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.notif_test_alert), style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onOpenSystemSettings,
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.palette.border)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.notif_system_channel), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

fun formatTime12Hr(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val hr12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.US, "%02d:%02d %s", hr12, minute, amPm)
}
