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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.BuildConfig
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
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
    val isCheckingUpdates by viewModel.isCheckingForUpdates.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()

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
                Toast.makeText(context, "Backup file saved successfully.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to save backup: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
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
                Toast.makeText(context, "Unable to read file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }



    val activeNotifSummary = buildList {
        if (notifSettings.dailySummary.enabled) add("Daily")
        if (notifSettings.generalStudy.enabled) add("General")
        if (notifSettings.topicReminders.enabled) add("Topic")
    }.let { list ->
        if (list.isEmpty()) "All reminder categories muted"
        else "Active: ${list.joinToString(", ")}"
    }

    @Composable
    fun PrimarySettingsGroup() {
        SettingsGroupHeader(title = "Personalization & Reminders")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column {
                SettingsNavigationRow(
                    icon = Icons.Rounded.Palette,
                    title = "Appearance & Personalization",
                    subtitle = "${appearance.themePreset.displayName} • ${appearance.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} • ${appearance.fontSizeOption.label} text",
                    onClick = {
                        haptic()
                        onNavigateToAppearance()
                    }
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifications & Sounds",
                    subtitle = activeNotifSummary,
                    onClick = {
                        haptic()
                        onNavigateToNotifications()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = "Spaced Repetition & Guides")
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
                    title = "FSRS Algorithm Settings",
                    subtitle = "Target Retention ${(settings.requestRetention * 100).toInt()}% • Max ${settings.maximumInterval}d",
                    onClick = {
                        haptic()
                        onNavigateToFsrsSettings()
                    }
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "Study Guide & Tutorial",
                    subtitle = "Learn about the forgetting curve and optimal FSRS revision",
                    onClick = {
                        haptic()
                        onNavigateToOnboarding()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = "Backup & Data Mobility")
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
                            text = "Offline SQLite Storage & Backups",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Study data stays locally on your device. Export versioned JSON files to keep safe personal copies.",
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
                                viewModel.exportBackupJson { json ->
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
                            Text("Export (.json)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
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
                            Text("Restore File", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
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
                                viewModel.exportBackupJson { json ->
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
                            Text("Export (.json)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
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
                            Text("Restore File", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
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
                    Text("Or paste JSON backup text", style = MaterialTheme.typography.labelMedium)
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "Note: Exported JSON backups are unencrypted text files controlled by you so they remain portable. Keep backup files in a trusted location.",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }
        }
    }

    @Composable
    fun SecondarySettingsGroup() {
        SettingsGroupHeader(title = "Privacy & Legal")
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
                    title = "Privacy Policy",
                    subtitle = "Local storage practices, permissions & zero-tracking policy",
                    onClick = onNavigateToPrivacyPolicy
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.Gavel,
                    title = "Terms and Conditions",
                    subtitle = "App usage guidelines, backups & educational disclaimer",
                    onClick = onNavigateToTerms
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = "Data & Privacy Information",
                    subtitle = "How local SQLite, DataStore & file backups stay private",
                    onClick = onNavigateToDataPrivacy
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.Code,
                    title = "Open-Source Licenses",
                    subtitle = "Jetpack Compose, Room, DataStore & FSRS-6 acknowledgements",
                    onClick = onNavigateToLicenses
                )
                HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavigationRow(
                    icon = Icons.Rounded.VolunteerActivism,
                    title = "About & Support",
                    subtitle = "App information, developer links & voluntary creator support",
                    onClick = onNavigateToAboutSupport
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = "App Updates (Direct APK)")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.palette.border),
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                val lastCheckedLabel = remember(updatePrefs.lastCheckTimestamp) {
                    if (updatePrefs.lastCheckTimestamp <= 0L) "Never checked"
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
                            text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Last checked: $lastCheckedLabel",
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
                            Text("Check", fontWeight = FontWeight.Bold)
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
                        Text("Automatic Update Checks", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("Check GitHub Releases once every 24 hours", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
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
                        Text("Auto-Download Updates", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("Verify APK in background (install still requires approval)", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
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
                        Text("Wi-Fi Only Downloads", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("Avoid mobile data charges when downloading APKs", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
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

        SettingsGroupHeader(title = "About & Storage Management")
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
                    text = "100% free, offline-first spaced repetition study manager powered by the FSRS-6 algorithm. No ads, no subscriptions, and no paywalls.",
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
                    Text("Delete All Local Study Data", fontWeight = FontWeight.Bold)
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
                        text = "Settings",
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
            title = { Text("Delete All Local Study Data?") },
            text = {
                Text("This permanently erases all local topics, review logs, themes, and reminder preferences from this device. Export a JSON backup first if you wish to keep a copy.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDataConfirm = false
                        viewModel.clearAllUserData(context.applicationContext)
                    }
                ) {
                    Text("Delete Forever", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDataConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPasteRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showPasteRestoreDialog = false },
            title = { Text("Restore from JSON Text") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                ) {
                    Text("Paste exported JSON backup text below. Existing records remain safe if validation fails:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = importInputText,
                        onValueChange = {
                            importInputText = it
                            importErrorMessage = null
                        },
                        placeholder = { Text("Paste JSON backup...") },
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
                    Text("Restore Data", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteRestoreDialog = false }) {
                    Text("Cancel")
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
            Icons.Rounded.ChevronRight,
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
