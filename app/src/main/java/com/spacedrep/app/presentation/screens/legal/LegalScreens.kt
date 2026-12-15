package com.spacedrep.app.presentation.screens.legal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spacedrep.app.BuildConfig
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.presentation.components.*

data class LegalSection(
    val heading: String,
    val body: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
    title: String,
    subtitle: String,
    sections: List<LegalSection>,
    onBack: () -> Unit
) {
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val useTwoColumnCards = adaptive.isExpandedOrLarger && !adaptive.isVerticalSeparatingHinge && !adaptive.isHighFontScale

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val bottomPad = innerPadding.calculateBottomPadding() + 24.dp
        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false)) {
            AdaptiveCenteredColumnBox(
                maxWidth = if (useTwoColumnCards) adaptive.maxMultiPaneWidth else adaptive.maxSingleColumnWidth
            ) {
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
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(tokens.cardCornerRadius),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = subtitle,
                            modifier = Modifier.padding(tokens.cardPadding),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    if (useTwoColumnCards) {
                        sections.chunked(2).forEach { rowSections ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(adaptive.paneGap)
                            ) {
                                rowSections.forEach { section ->
                                    LegalSectionCard(
                                        section = section,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                                if (rowSections.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        sections.forEach { section ->
                            LegalSectionCard(
                                section = section,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalSectionCard(
    section: LegalSection,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSpacedRepTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tokens.palette.border),
        shadowElevation = tokens.cardElevation
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Text(
                text = section.heading,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = section.body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    LegalDocumentScreen(
        title = stringResource(R.string.nav_privacy_policy),
        subtitle = "Effective Date: November 10, 2026 • Application: SpacedRep (v${BuildConfig.VERSION_NAME}) • Developer: Ved (vedsmalve@yahoo.com)",
        sections = listOf(
            LegalSection(
                heading = "1. Overview & Developer Identity",
                body = "SpacedRep is an independent, free, and non-monetized Android spaced-repetition and study-management application developed by Ved (contact: vedsmalve@yahoo.com). There are no advertisements, subscriptions, in-app purchases, or third-party behavioral tracking SDKs in SpacedRep."
            ),
            LegalSection(
                heading = "2. Information Stored Locally on Your Device",
                body = "All study content you create—including project names, topic titles, notes, historical revision dates, FSRS scheduling parameters (stability, difficulty, intervals), review logs, appearance customizations, and notification preferences—is stored locally on your device inside app-private SQLite (`spacedrep.db`), Jetpack DataStore files, and app-private SharedPreferences."
            ),
            LegalSection(
                heading = "3. Data Collection, Servers & Third-Party Sharing",
                body = "SpacedRep does not operate proprietary remote servers, user accounts, or cloud analytics endpoints. We do not collect, transmit, sell, or share your personal data or study topics with advertisers, data brokers, or third parties. Android OS-level services (such as Google Play system diagnostics or Android Auto Backup if enabled in your Android device settings) operate under Google/device manufacturer policies rather than SpacedRep servers."
            ),
            LegalSection(
                heading = "4. Device Permissions",
                body = "• Notifications (`POST_NOTIFICATIONS` on Android 13+): Requested only if you enable study reminders, used strictly on-device to deliver scheduled notifications.\n• Boot & Timezone Broadcasts (`RECEIVE_BOOT_COMPLETED`): Used locally by WorkManager and SpacedRep to reschedule active study reminders after device restart, app updates, or timezone changes."
            ),
            LegalSection(
                heading = "5. Backups, Exports & Security",
                body = "• App-private storage relies on Android application sandboxing and device encryption (File-Based Encryption).\n• Android Auto Backup (if enabled on your device) is configured via `backup_rules.xml` and `data_extraction_rules.xml` to include only `spacedrep.db`, `spacedrep_prefs.xml`, and DataStore preference files while excluding temporary/cache paths.\n• Manual JSON Exports: When you export a `.json` backup via Android Storage Access Framework, the generated file is an unencrypted portable JSON file saved to the location you select. You are responsible for safeguarding exported backup files."
            ),
            LegalSection(
                heading = "6. Retention & Deletion Rights",
                body = "Your study data remains on your device for as long as you keep the application or until you remove it. You can erase individual topics/projects at any time, delete all local app data via Settings -> Delete All Local Study Data, or uninstall SpacedRep to remove app-private storage. If you previously exported JSON backups or enabled Android OS cloud backups, delete those copies via your file manager or Android Google Backup settings."
            ),
            LegalSection(
                heading = "7. Intended Audience & Children's Privacy",
                body = "SpacedRep is a general study-management utility designed for students, examination candidates, and lifelong learners. Because SpacedRep does not require accounts or knowingly collect personal data onto developer servers, no personal information from children is collected by the developer."
            ),
            LegalSection(
                heading = "8. Policy Updates & Contact",
                body = "This policy may be updated alongside new app versions. Material changes will be reflected in the updated Effective Date inside the app and on the public policy page. For privacy questions or assistance, contact Ved at vedsmalve@yahoo.com."
            )
        ),
        onBack = onBack
    )
}

@Composable
fun TermsConditionsScreen(onBack: () -> Unit) {
    LegalDocumentScreen(
        title = stringResource(R.string.nav_terms),
        subtitle = "Effective Date: November 10, 2026 • Application: SpacedRep • Contact: vedsmalve@yahoo.com",
        sections = listOf(
            LegalSection(
                heading = "1. Acceptance & Permitted Use",
                body = "By installing or using SpacedRep, you agree to use the application for lawful personal, academic, or educational study purposes. SpacedRep is provided free of charge with zero paywalls or paid subscriptions."
            ),
            LegalSection(
                heading = "2. User Ownership of Study Content & Backups",
                body = "You retain full ownership and responsibility for all study topics, notes, and backups you create or import into SpacedRep. Because SpacedRep operates offline without developer-hosted cloud storage, you are responsible for creating and safeguarding periodic backups of important study material."
            ),
            LegalSection(
                heading = "3. Educational Purpose Disclaimer",
                body = "SpacedRep implements spaced-repetition scheduling (FSRS) as a study aid to help organize revisions. The app does not guarantee academic scores, examination results, or specific learning outcomes. Always adjust review schedules according to your educational needs."
            ),
            LegalSection(
                heading = "4. Intellectual Property",
                body = "The SpacedRep name, original code, vector graphics, bundled audio files, and theme designs are developed by Ved. Open-source components incorporated in SpacedRep remain licensed under their respective permissive open-source licenses (listed under Settings -> Privacy & Legal -> Open-Source Licenses)."
            ),
            LegalSection(
                heading = "5. App Availability & No Warranty",
                body = "SpacedRep is provided on an \"as is\" and \"as available\" basis. To the fullest extent permitted by applicable law, the developer disclaims implied warranties of merchantability, fitness for a particular purpose, or uninterrupted notification delivery across device manufacturers' battery optimizations."
            ),
            LegalSection(
                heading = "6. Limitation of Liability",
                body = "To the extent permitted by law, the developer shall not be liable for indirect, incidental, or consequential damages, or for accidental data loss resulting from device failure, unbacked uninstalls, or corrupted external backup files."
            ),
            LegalSection(
                heading = "7. Changes & Contact",
                body = "Features and these terms may be updated over time to maintain compatibility, security, and reliability. Questions regarding these terms can be sent to vedsmalve@yahoo.com."
            )
        ),
        onBack = onBack
    )
}

@Composable
fun DataPrivacyInfoScreen(onBack: () -> Unit) {
    LegalDocumentScreen(
        title = stringResource(R.string.legal_data_privacy_overview),
        subtitle = stringResource(R.string.legal_data_privacy_sub),
        sections = listOf(
            LegalSection(
                heading = "Local App-Private Database (SQLite + DataStore)",
                body = "• Topics, FSRS metrics, and Review Logs: Stored in Android's app-private sandbox (`spacedrep.db`), protected by OS sandboxing and File-Based Encryption on supported Android devices.\n• Themes & Notification Preferences: Stored in app-private Jetpack DataStore files."
            ),
            LegalSection(
                heading = "User-Exported JSON Backups",
                body = "• When you tap 'Export Backup File (.json)', you explicitly choose a destination via Android's document picker.\n• Exported `.json` files are plain structured text (not password-encrypted) so they remain inspectable and recoverable. Store them in trusted folders or encrypted drives."
            ),
            LegalSection(
                heading = "Zero Trackers, Zero Ads, Zero Network Transmission",
                body = "• Manifest cleartext HTTP traffic is strictly disabled (`usesCleartextTraffic=false`).\n• No advertising SDKs, no payment gateways, no third-party crash loggers collecting study notes, and no hidden analytics telemetry."
            ),
            LegalSection(
                heading = "Full Local Data Control",
                body = "You may delete all local topics, review logs, themes, and notification configurations at any time inside Settings -> Delete All Local Study Data."
            )
        ),
        onBack = onBack
    )
}

@Composable
fun OpenSourceLicensesScreen(onBack: () -> Unit) {
    LegalDocumentScreen(
        title = stringResource(R.string.nav_open_source_licenses),
        subtitle = stringResource(R.string.legal_licenses_sub),
        sections = listOf(
            LegalSection(
                heading = "Kotlin Standard Library & Coroutines",
                body = "Copyright JetBrains s.r.o. and contributors.\nLicensed under the Apache License, Version 2.0."
            ),
            LegalSection(
                heading = "AndroidX Core, Lifecycle, Activity & Navigation Compose",
                body = "Copyright The Android Open Source Project.\nLicensed under the Apache License, Version 2.0."
            ),
            LegalSection(
                heading = "Jetpack Compose & Material 3 (Compose BOM 2024.12.01)",
                body = "Copyright The Android Open Source Project.\nLicensed under the Apache License, Version 2.0."
            ),
            LegalSection(
                heading = "AndroidX Room Persistence Library (2.6.1)",
                body = "Copyright The Android Open Source Project.\nLicensed under the Apache License, Version 2.0."
            ),
            LegalSection(
                heading = "AndroidX DataStore Preferences (1.1.1) & WorkManager (2.10.0)",
                body = "Copyright The Android Open Source Project.\nLicensed under the Apache License, Version 2.0."
            ),
            LegalSection(
                heading = "AndroidX Window & Material 3 Adaptive",
                body = "Copyright The Android Open Source Project.\nLicensed under the Apache License, Version 2.0."
            ),
            LegalSection(
                heading = "FSRS-6 Mathematical Specification",
                body = "Algorithm model based on the Free Spaced Repetition Scheduler (FSRS-6) open research specification (MIT / open-spaced-repetition)."
            )
        ),
        onBack = onBack
    )
}
