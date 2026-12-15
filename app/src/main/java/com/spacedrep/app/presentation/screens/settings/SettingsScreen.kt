package com.spacedrep.app.presentation.screens.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.BuildConfig
import com.spacedrep.app.R
import com.spacedrep.app.core.localization.SupportedLanguages
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import com.spacedrep.app.presentation.localization.labelResId
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: TasksViewModel,
    onNavigateToFsrsSettings: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToOnboarding: () -> Unit = {},
    onNavigateToHelpGuide: () -> Unit = {},
    onNavigateToLanguage: () -> Unit = {},
    onNavigateToPrivacyPolicy: () -> Unit = {},
    onNavigateToTerms: () -> Unit = {},
    onNavigateToDataPrivacy: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {},
    onNavigateToAboutSupport: () -> Unit = {}
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val appearance by viewModel.appearanceSettings.collectAsState()
    val notifSettings by viewModel.notificationSettings.collectAsState()
    val updatePrefs by viewModel.updatePreferences.collectAsState()
    val languagePrefs by viewModel.languagePreferences.collectAsState()
    val isCheckingUpdates by viewModel.isCheckingForUpdates.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()
    val currentLanguage = remember(languagePrefs.selectedLanguageTag) {
        SupportedLanguages.findByTag(languagePrefs.selectedLanguageTag)
    }

    var showDeleteDataConfirm by rememberSaveable { mutableStateOf(false) }
    var showPasteRestoreDialog by rememberSaveable { mutableStateOf(false) }
    var importInputText by rememberSaveable { mutableStateOf("") }
    var importErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, context.getString(R.string.toast_backup_saved), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_backup_save_failed_fmt, e.localizedMessage ?: ""),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                } ?: ""
                if (content.isNotBlank()) {
                    viewModel.importBackupJson(content, context.applicationContext) { success, msg ->
                        Toast.makeText(context, msg, if (success) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_backup_read_failed_fmt, e.localizedMessage ?: ""),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val dailyLabel = stringResource(R.string.settings_notif_short_daily)
    val generalLabel = stringResource(R.string.settings_notif_short_general)
    val topicLabel = stringResource(R.string.settings_notif_short_topic)
    val activeNotifSummary = buildList {
        if (notifSettings.dailySummary.enabled) add(dailyLabel)
        if (notifSettings.generalStudy.enabled) add(generalLabel)
        if (notifSettings.topicReminders.enabled) add(topicLabel)
    }.let { list ->
        if (list.isEmpty()) stringResource(R.string.settings_notif_muted)
        else stringResource(R.string.settings_notif_active_fmt, list.joinToString(", "))
    }

    @Composable
    fun PrimarySettingsGroup() {
        SettingsGroupHeader(title = stringResource(R.string.settings_group_personalization))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(TourStep.SETTINGS),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column {
                SettingsNavigationRow(
                    icon = Icons.Rounded.Translate,
                    title = stringResource(R.string.lang_settings_row_title),
                    subtitle = stringResource(R.string.lang_settings_row_subtitle, currentLanguage.nativeName),
                    onClick = {
                        haptic()
                        onNavigateToLanguage()
                    }
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_appearance_title),
                    subtitle = stringResource(
                        R.string.settings_appearance_sub_fmt,
                        stringResource(appearance.themePreset.labelResId),
                        stringResource(appearance.themeMode.labelResId),
                        stringResource(appearance.fontSizeOption.labelResId)
                    ),
                    onClick = {
                        haptic()
                        onNavigateToAppearance()
                    }
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = stringResource(R.string.settings_notifications_title),
                    subtitle = activeNotifSummary,
                    onClick = {
                        haptic()
                        onNavigateToNotifications()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = stringResource(R.string.settings_group_sr_guides))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column {
                SettingsNavigationRow(
                    icon = Icons.Rounded.Functions,
                    title = stringResource(R.string.settings_fsrs_title),
                    subtitle = stringResource(
                        R.string.settings_fsrs_sub_fmt,
                        (settings.requestRetention * 100).toInt(),
                        settings.maximumInterval
                    ),
                    onClick = {
                        haptic()
                        onNavigateToFsrsSettings()
                    }
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = stringResource(R.string.nav_help_guide),
                    subtitle = stringResource(R.string.settings_help_guide_sub),
                    onClick = {
                        haptic()
                        onNavigateToHelpGuide()
                    }
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = stringResource(R.string.settings_study_guide_title),
                    subtitle = stringResource(R.string.settings_study_guide_sub),
                    onClick = {
                        haptic()
                        onNavigateToOnboarding()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = stringResource(R.string.settings_group_backup))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_backup_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = stringResource(R.string.settings_backup_desc),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val stackBackupButtons = adaptive.isNarrowPhone && adaptive.isHighFontScale
                if (stackBackupButtons) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                haptic()
                                viewModel.exportBackupJson(context.applicationContext) { json ->
                                    pendingExportJson = json
                                    val dateStamp = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    exportDocumentLauncher.launch("SpacedRep_Backup_$dateStamp.json")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_export_btn), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                        }

                        OutlinedButton(
                            onClick = {
                                haptic()
                                importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.palette.border)
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_restore_btn), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                haptic()
                                viewModel.exportBackupJson(context.applicationContext) { json ->
                                    pendingExportJson = json
                                    val dateStamp = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    exportDocumentLauncher.launch("SpacedRep_Backup_$dateStamp.json")
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_export_btn), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        }

                        OutlinedButton(
                            onClick = {
                                haptic()
                                importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.palette.border)
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_restore_btn), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = {
                        importInputText = ""
                        importErrorMessage = null
                        showPasteRestoreDialog = true
                    },
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.settings_paste_json_btn), style = MaterialTheme.typography.labelMedium)
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_note),
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }
        }
    }

    @Composable
    fun SecondarySettingsGroup() {
        SettingsGroupHeader(title = stringResource(R.string.settings_group_privacy))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column {
                SettingsNavigationRow(
                    icon = Icons.Rounded.Policy,
                    title = stringResource(R.string.nav_privacy_policy),
                    subtitle = stringResource(R.string.settings_privacy_sub),
                    onClick = onNavigateToPrivacyPolicy
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.Gavel,
                    title = stringResource(R.string.nav_terms),
                    subtitle = stringResource(R.string.settings_terms_sub),
                    onClick = onNavigateToTerms
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.settings_data_privacy_title),
                    subtitle = stringResource(R.string.settings_data_privacy_sub),
                    onClick = onNavigateToDataPrivacy
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.Code,
                    title = stringResource(R.string.nav_open_source_licenses),
                    subtitle = stringResource(R.string.settings_licenses_sub),
                    onClick = onNavigateToLicenses
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.VolunteerActivism,
                    title = stringResource(R.string.nav_about_support),
                    subtitle = stringResource(R.string.settings_about_support_sub),
                    onClick = onNavigateToAboutSupport
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = stringResource(R.string.settings_group_updates))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                val neverChecked = stringResource(R.string.settings_last_checked_never)
                val lastCheckedLabel = remember(updatePrefs.lastCheckTimestamp, neverChecked) {
                    if (updatePrefs.lastCheckTimestamp <= 0L) neverChecked
                    else DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(updatePrefs.lastCheckTimestamp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.installed_version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = stringResource(R.string.settings_last_checked_fmt, lastCheckedLabel),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            haptic()
                            viewModel.checkForUpdates(context.applicationContext, manual = true)
                        },
                        enabled = !isCheckingUpdates,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(stringResource(R.string.action_check), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_auto_update_checks), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(stringResource(R.string.settings_auto_update_checks_sub), style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                    Switch(
                        checked = updatePrefs.autoCheckEnabled,
                        onCheckedChange = {
                            haptic()
                            viewModel.setAutoUpdateCheck(context.applicationContext, it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_auto_download), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(stringResource(R.string.settings_auto_download_sub), style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                    Switch(
                        checked = updatePrefs.autoDownloadEnabled,
                        onCheckedChange = {
                            haptic()
                            viewModel.setAutoUpdateDownload(it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_wifi_only), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(stringResource(R.string.settings_wifi_only_sub), style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                    Switch(
                        checked = updatePrefs.wifiOnlyDownload,
                        onCheckedChange = {
                            haptic()
                            viewModel.setWifiOnlyUpdateDownload(it)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = stringResource(R.string.settings_group_about_storage))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                Text(
                    text = "SpacedRep v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_free_summary),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = tokens.palette.border)
                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = { showDeleteDataConfirm = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_delete_all_btn), fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = {
                    Text(
                        text = stringResource(R.string.nav_settings),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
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
                    firstWeight = 0.5f,
                    secondWeight = 0.5f,
                    firstPane = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    top = 8.dp,
                                    bottom = bottomPad
                                )
                        ) {
                            PrimarySettingsGroup()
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
                                    top = 8.dp,
                                    bottom = bottomPad
                                )
                        ) {
                            SecondarySettingsGroup()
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
                                top = 8.dp,
                                bottom = bottomPad
                            )
                    ) {
                        PrimarySettingsGroup()
                        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))
                        SecondarySettingsGroup()
                    }
                }
            }
        }
    }

    if (showDeleteDataConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteDataConfirm = false },
            title = { Text(stringResource(R.string.dialog_delete_all_title)) },
            text = {
                Text(stringResource(R.string.dialog_delete_all_body))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDataConfirm = false
                        viewModel.clearAllUserData(context.applicationContext)
                    }
                ) {
                    Text(stringResource(R.string.action_delete_forever), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDataConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showPasteRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showPasteRestoreDialog = false },
            title = { Text(stringResource(R.string.dialog_paste_restore_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                ) {
                    Text(stringResource(R.string.dialog_paste_restore_desc))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = importInputText,
                        onValueChange = {
                            importInputText = it
                            importErrorMessage = null
                        },
                        placeholder = { Text(stringResource(R.string.dialog_paste_restore_hint)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp, max = 180.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                    if (importErrorMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = importErrorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (importInputText.isNotBlank()) {
                            viewModel.importBackupJson(importInputText.trim(), context.applicationContext) { success, msg ->
                                if (success) {
                                    showPasteRestoreDialog = false
                                } else {
                                    importErrorMessage = msg
                                }
                            }
                        }
                    },
                    enabled = importInputText.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_restore_data), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteRestoreDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
fun ThemeOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
