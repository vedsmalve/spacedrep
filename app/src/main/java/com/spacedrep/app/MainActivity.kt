package com.spacedrep.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.*
import com.spacedrep.app.core.localization.SupportedLanguages
import com.spacedrep.app.core.theme.FoldingFeatureInfo
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.ProvideSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.SpacedRepTheme
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.AddEditTopicSheet
import com.spacedrep.app.presentation.components.ConfidenceRatingSheet
import com.spacedrep.app.presentation.components.LocalTourRegistry
import com.spacedrep.app.presentation.components.SortFilterSheet
import com.spacedrep.app.presentation.components.SortMode
import com.spacedrep.app.presentation.components.SpotlightTourOverlay
import com.spacedrep.app.presentation.components.TourStep
import com.spacedrep.app.presentation.components.TourTargetRegistry
import com.spacedrep.app.presentation.components.UpdateAvailableDialog
import com.spacedrep.app.presentation.screens.about.AboutSupportScreen
import com.spacedrep.app.presentation.screens.analytics.AnalyticsScreen
import com.spacedrep.app.presentation.screens.calendar.CalendarScreen
import com.spacedrep.app.presentation.screens.help.HelpGuideScreen
import com.spacedrep.app.presentation.screens.home.HomeScreen
import com.spacedrep.app.presentation.screens.language.LanguagePickerScreen
import com.spacedrep.app.presentation.screens.legal.DataPrivacyInfoScreen
import com.spacedrep.app.presentation.screens.legal.OpenSourceLicensesScreen
import com.spacedrep.app.presentation.screens.legal.PrivacyPolicyScreen
import com.spacedrep.app.presentation.screens.legal.TermsConditionsScreen
import com.spacedrep.app.presentation.screens.onboarding.OnboardingScreen
import com.spacedrep.app.presentation.screens.settings.AppearanceSettingsScreen
import com.spacedrep.app.presentation.screens.settings.FsrsSettingsScreen
import com.spacedrep.app.presentation.screens.settings.NotificationSettingsScreen
import com.spacedrep.app.presentation.screens.settings.SettingsScreen
import com.spacedrep.app.presentation.screens.tasks.TasksScreen
import com.spacedrep.app.service.update.UpdateCheckResult
import com.spacedrep.app.service.widget.SpacedRepDueWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String) {
    data object Home : Screen("home", "Home")
    data object Tasks : Screen("tasks", "Topics")
    data object Calendar : Screen("calendar", "Calendar")
    data object Analytics : Screen("analytics", "Analytics")
    data object Settings : Screen("settings", "Settings")
    data object FsrsSettings : Screen("fsrs_settings", "Algorithm")
    data object AppearanceSettings : Screen("appearance_settings", "Appearance")
    data object NotificationSettings : Screen("notification_settings", "Notifications")
    data object PrivacyPolicy : Screen("privacy_policy", "Privacy Policy")
    data object Terms : Screen("terms_conditions", "Terms and Conditions")
    data object DataPrivacyInfo : Screen("data_privacy_info", "Data & Privacy")
    data object OpenSourceLicenses : Screen("open_source_licenses", "Open-Source Licenses")
    data object AboutSupport : Screen("about_support", "About & Support")
    data object Onboarding : Screen("onboarding", "Onboarding")
    data object HelpGuide : Screen("help_guide", "Help & User Guide")
    data object LanguageSettings : Screen("language_settings", "Language")
}

data class WidgetLaunchCommand(
    val id: Long,
    val openHome: Boolean,
    val projectKey: String? = null,
    val uncategorized: Boolean = false
)

class MainActivity : AppCompatActivity() {

    private val app by lazy { application as SpacedRepApplication }
    private val viewModel: TasksViewModel by viewModels {
        TasksViewModel.Factory(
            topicRepository = app.topicRepository,
            settingsRepository = app.settingsRepository,
            appearanceRepository = app.appearanceRepository,
            notificationSettingsRepository = app.notificationSettingsRepository,
            updatePreferencesRepository = app.updatePreferencesRepository,
            languageRepository = app.languageRepository,
            onboardingTourRepository = app.onboardingTourRepository
        )
    }

    private val pendingWidgetCommand = MutableStateFlow<WidgetLaunchCommand?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !app.startupReady.value }
        enableEdgeToEdge()
        handleWidgetIntent(intent)

        setContent {
            val prefs = remember { getSharedPreferences("spacedrep_prefs", Context.MODE_PRIVATE) }
            val initialCompleted = remember { prefs.getBoolean("completed_onboarding", false) }
            val widgetCmd by pendingWidgetCommand.collectAsState()
            SpacedRepAppRoot(
                viewModel = viewModel,
                initialCompletedOnboarding = initialCompleted,
                onCompleteOnboarding = {
                    prefs.edit().putBoolean("completed_onboarding", true).apply()
                },
                widgetCommand = widgetCmd,
                onConsumeWidgetCommand = { pendingWidgetCommand.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val dest = intent?.getStringExtra(SpacedRepDueWidgetProvider.EXTRA_WIDGET_DESTINATION) ?: return
        when (dest) {
            SpacedRepDueWidgetProvider.DEST_PROJECT_DUE -> {
                val proj = intent.getStringExtra(SpacedRepDueWidgetProvider.EXTRA_WIDGET_PROJECT)
                val uncategorized = intent.getBooleanExtra(SpacedRepDueWidgetProvider.EXTRA_WIDGET_UNCATEGORIZED, false)
                pendingWidgetCommand.value = WidgetLaunchCommand(
                    id = System.nanoTime(),
                    openHome = false,
                    projectKey = proj,
                    uncategorized = uncategorized
                )
            }
            SpacedRepDueWidgetProvider.DEST_HOME -> {
                pendingWidgetCommand.value = WidgetLaunchCommand(
                    id = System.nanoTime(),
                    openHome = true
                )
            }
        }
    }
}

@Composable
fun SpacedRepAppRoot(
    viewModel: TasksViewModel,
    initialCompletedOnboarding: Boolean = true,
    onCompleteOnboarding: () -> Unit = {},
    forcedFoldingFeature: FoldingFeatureInfo? = null,
    widgetCommand: WidgetLaunchCommand? = null,
    onConsumeWidgetCommand: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val settings by viewModel.settings.collectAsState()
    val appearance by viewModel.appearanceSettings.collectAsState()
    val dueTopics by viewModel.dueTopics.collectAsState()
    val languagePrefs by viewModel.languagePreferences.collectAsState()
    val tourPrefs by viewModel.tourPreferences.collectAsState()
    val isTourReplay by viewModel.isTourReplayActive.collectAsState()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // 4-page HorizontalPager for top-level primary destinations:
    // 0: Home | 1: Topics | 2: Analytics | 3: Settings
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

    LaunchedEffect(Unit) {
        viewModel.checkForUpdates(appContext, manual = false)
        viewModel.userMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(widgetCommand?.id) {
        val cmd = widgetCommand ?: return@LaunchedEffect
        navController.popBackStack(Screen.Home.route, inclusive = false)
        if (cmd.openHome) {
            viewModel.clearWidgetProjectFilters()
            pagerState.scrollToPage(0)
        } else {
            viewModel.selectProjectFromWidget(cmd.projectKey, cmd.uncategorized)
            pagerState.scrollToPage(1)
        }
        onConsumeWidgetCommand()
    }

    var hasCompletedOnboarding by remember { mutableStateOf(initialCompletedOnboarding) }
    val showFirstLaunchLanguagePicker = !initialCompletedOnboarding && !languagePrefs.hasCompletedLanguageSelection

    val isTourActive = !showFirstLaunchLanguagePicker &&
        (isTourReplay || (!initialCompletedOnboarding && tourPrefs.initialized && !tourPrefs.hasCompletedOrSkippedTour))
    var tourStepIndex by rememberSaveable(isTourActive) { mutableIntStateOf(0) }
    val tourRegistry = remember { TourTargetRegistry() }

    LaunchedEffect(isTourActive, tourStepIndex) {
        if (isTourActive) {
            val steps = TourStep.entries
            val targetPage = steps[tourStepIndex.coerceIn(0, steps.lastIndex)].requiredPagerPage
            if (pagerState.currentPage != targetPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    val systemDir = LocalLayoutDirection.current
    val resolvedLayoutDirection = if (SupportedLanguages.isRtl(languagePrefs.selectedLanguageTag)) {
        LayoutDirection.Rtl
    } else {
        systemDir
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides resolvedLayoutDirection,
        LocalTourRegistry provides tourRegistry
    ) {
        SpacedRepTheme(appearance = appearance) {
            ProvideSpacedRepAdaptiveInfo(
                appFontScaleMultiplier = appearance.fontSizeOption.multiplier,
                forcedFoldingFeature = forcedFoldingFeature
            ) {
                if (showFirstLaunchLanguagePicker) {
                    LanguagePickerScreen(
                        currentLanguageTag = languagePrefs.selectedLanguageTag,
                        isFirstLaunch = true,
                        onSelectLanguage = { tag ->
                            viewModel.selectLanguage(tag, applyToAppCompat = true)
                        }
                    )
                    return@ProvideSpacedRepAdaptiveInfo
                }

                val tokens = LocalSpacedRepTokens.current
                val adaptive = LocalSpacedRepAdaptiveInfo.current
                val haptic = rememberHapticTrigger()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val isPrimaryDestination = currentRoute == Screen.Home.route || currentRoute == null
                val showNavChrome = isPrimaryDestination

            fun navigatePagerTab(pageIndex: Int) {
                haptic()
                coroutineScope.launch {
                    if (tokens.reducedAnimations) {
                        pagerState.scrollToPage(pageIndex)
                    } else {
                        pagerState.animateScrollToPage(pageIndex)
                    }
                }
            }

            // Dismiss active interactive spotlight tour on system back press
            BackHandler(enabled = isTourActive && isPrimaryDestination) {
                onCompleteOnboarding()
                hasCompletedOnboarding = true
                viewModel.skipTour()
            }

            // BackHandler on top-level tabs: return to Home (page 0) before exiting
            BackHandler(enabled = !isTourActive && isPrimaryDestination && pagerState.currentPage != 0) {
                navigatePagerTab(0)
            }

            @Composable
            fun AppNavigationContent(contentModifier: Modifier) {
                Box(modifier = contentModifier) {
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Home.route,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(Screen.Onboarding.route) {
                            OnboardingScreen(
                                onFinish = { preset ->
                                    onCompleteOnboarding()
                                    hasCompletedOnboarding = true

                                    if (preset != null) {
                                        viewModel.createTopic(
                                            name = preset.first,
                                            project = preset.second,
                                            notes = null,
                                            appContext = appContext
                                        )
                                    }

                                    navController.navigate(Screen.Home.route) {
                                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // Primary HorizontalPager host
                        composable(Screen.Home.route) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 3,
                                key = { it },
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                when (page) {
                                    0 -> HomeScreen(
                                        viewModel = viewModel,
                                        onNavigateToCalendar = { navController.navigate(Screen.Calendar.route) },
                                        onNavigateToAnalytics = { navigatePagerTab(2) },
                                        onNavigateToAboutSupport = { navController.navigate(Screen.AboutSupport.route) }
                                    )
                                    1 -> TasksScreen(
                                        viewModel = viewModel,
                                        onNavigateToCalendar = { navController.navigate(Screen.Calendar.route) }
                                    )
                                    2 -> AnalyticsScreen(
                                        viewModel = viewModel
                                    )
                                    3 -> SettingsScreen(
                                        viewModel = viewModel,
                                        onNavigateToFsrsSettings = { navController.navigate(Screen.FsrsSettings.route) },
                                        onNavigateToAppearance = { navController.navigate(Screen.AppearanceSettings.route) },
                                        onNavigateToNotifications = { navController.navigate(Screen.NotificationSettings.route) },
                                        onNavigateToOnboarding = { navController.navigate(Screen.Onboarding.route) },
                                        onNavigateToHelpGuide = { navController.navigate(Screen.HelpGuide.route) },
                                        onNavigateToLanguage = { navController.navigate(Screen.LanguageSettings.route) },
                                        onNavigateToPrivacyPolicy = { navController.navigate(Screen.PrivacyPolicy.route) },
                                        onNavigateToTerms = { navController.navigate(Screen.Terms.route) },
                                        onNavigateToDataPrivacy = { navController.navigate(Screen.DataPrivacyInfo.route) },
                                        onNavigateToLicenses = { navController.navigate(Screen.OpenSourceLicenses.route) },
                                        onNavigateToAboutSupport = { navController.navigate(Screen.AboutSupport.route) }
                                    )
                                }
                            }
                        }

                        // Secondary full-screen destinations
                        composable(Screen.Calendar.route) {
                            CalendarScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.FsrsSettings.route) {
                            FsrsSettingsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.AppearanceSettings.route) {
                            AppearanceSettingsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.NotificationSettings.route) {
                            NotificationSettingsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.PrivacyPolicy.route) {
                            PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Screen.Terms.route) {
                            TermsConditionsScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Screen.DataPrivacyInfo.route) {
                            DataPrivacyInfoScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Screen.OpenSourceLicenses.route) {
                            OpenSourceLicensesScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Screen.AboutSupport.route) {
                            AboutSupportScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.HelpGuide.route) {
                            HelpGuideScreen(
                                onReplayTour = {
                                    navController.popBackStack(Screen.Home.route, inclusive = false)
                                    coroutineScope.launch { pagerState.scrollToPage(0) }
                                    viewModel.startTourReplay()
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.LanguageSettings.route) {
                            LanguagePickerScreen(
                                currentLanguageTag = languagePrefs.selectedLanguageTag,
                                isFirstLaunch = false,
                                onSelectLanguage = { tag ->
                                    viewModel.selectLanguage(tag, applyToAppCompat = true)
                                    navController.popBackStack()
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .let { mod ->
                                if (adaptive.useNavigationRail || !showNavChrome) {
                                    mod.navigationBarsPadding()
                                } else mod
                            }
                            .imePadding()
                            .padding(12.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        tourRegistry.rootOriginWindowPx = coords.positionInWindow()
                    }
            ) {
                if (adaptive.useNavigationRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        if (showNavChrome) {
                            SpacedRepNavigationRail(
                                currentPageProvider = { pagerState.currentPage },
                                dueCount = dueTopics.size,
                                isCompactHeight = adaptive.isCompactHeight,
                                onSelectPage = ::navigatePagerTab
                            )
                        }

                        // Consume Start inset only when NavigationRail already handled Start cutout/bars
                        val paneModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .let { mod ->
                                if (showNavChrome) {
                                    mod.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                                } else mod
                            }
                        AppNavigationContent(paneModifier)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        // Consume Bottom navigation bar inset only when bottom NavigationBar is active
                        val paneModifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .let { mod ->
                                if (showNavChrome) {
                                    mod.consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                                } else mod
                            }
                        AppNavigationContent(paneModifier)

                        AnimatedVisibility(
                            visible = showNavChrome,
                            enter = if (tokens.reducedAnimations) EnterTransition.None else expandVertically(),
                            exit = if (tokens.reducedAnimations) ExitTransition.None else shrinkVertically()
                        ) {
                            SpacedRepBottomNavigationBar(
                                currentPageProvider = { pagerState.currentPage },
                                dueCount = dueTopics.size,
                                onSelectPage = ::navigatePagerTab
                            )
                        }
                    }
                }
            }

            // Active Confidence Rating Sheet
            val activeRating by viewModel.activeRatingTopic.collectAsState()
            activeRating?.let { topic ->
                ConfidenceRatingSheet(
                    topic = topic,
                    targetRetention = settings.requestRetention,
                    maxInterval = settings.maximumInterval,
                    onRatingSelected = { rating ->
                        viewModel.submitRating(topic, rating, appContext)
                    },
                    onDismiss = {
                        viewModel.activeRatingTopic.value = null
                        viewModel.isInReviewSession.value = false
                    }
                )
            }

            // Add Topic Sheet
            val isAddOpen by viewModel.isAddTopicSheetOpen.collectAsState()
            val allProjects by viewModel.allProjects.collectAsState()
            if (isAddOpen) {
                AddEditTopicSheet(
                    existingTopic = null,
                    availableProjects = allProjects,
                    onSave = { name, proj, notes, initialDate, remEnabled, remSound, remH, remM ->
                        viewModel.createTopic(
                            name = name,
                            project = proj,
                            notes = notes,
                            initialRevisionDate = initialDate,
                            topicReminderEnabled = remEnabled,
                            topicReminderSound = remSound,
                            topicReminderHour = remH,
                            topicReminderMinute = remM,
                            appContext = appContext
                        )
                    },
                    onDismiss = {
                        viewModel.isAddTopicSheetOpen.value = false
                    }
                )
            }

            // Edit Topic Sheet (with topic review logs)
            val activeEdit by viewModel.activeEditTopic.collectAsState()
            activeEdit?.let { topic ->
                val topicLogs by viewModel.getLogsForTopic(topic.id).collectAsState(initial = emptyList())
                AddEditTopicSheet(
                    existingTopic = topic,
                    availableProjects = allProjects,
                    reviewLogs = topicLogs,
                    onSave = { name, proj, notes, initialDate, remEnabled, remSound, remH, remM ->
                        viewModel.updateTopicDetails(
                            topic = topic,
                            name = name,
                            project = proj,
                            notes = notes,
                            initialRevisionDate = initialDate,
                            topicReminderEnabled = remEnabled,
                            topicReminderSound = remSound,
                            topicReminderHour = remH,
                            topicReminderMinute = remM,
                            appContext = appContext
                        )
                    },
                    onDelete = {
                        viewModel.deleteTopic(topic, appContext)
                    },
                    onReschedule = { t, date ->
                        viewModel.rescheduleTopic(t.id, date, appContext)
                    },
                    onResetProgress = { t ->
                        viewModel.resetTopicProgress(t.id, appContext)
                    },
                    onDismiss = {
                        viewModel.activeEditTopic.value = null
                    }
                )
            }

            // Sort & Filter Sheet
            val isSortOpen by viewModel.isSortFilterSheetOpen.collectAsState()
            val currentSort by viewModel.selectedSortMode.collectAsState()
            val currentStatusFilter by viewModel.selectedStatusFilter.collectAsState()
            if (isSortOpen) {
                SortFilterSheet(
                    currentSort = currentSort,
                    currentStatusFilter = currentStatusFilter,
                    onSortSelected = { sort ->
                        viewModel.selectedSortMode.value = sort
                    },
                    onStatusSelected = { status ->
                        viewModel.selectedStatusFilter.value = status
                    },
                    onClearFilters = {
                        viewModel.selectedStatusFilter.value = null
                        viewModel.selectedSortMode.value = SortMode.DUE_DATE
                    },
                    onDismiss = {
                        viewModel.isSortFilterSheetOpen.value = false
                    }
                )
            }

            // In-App Update Notification Dialog
            val updateResult by viewModel.updateCheckResult.collectAsState()
            val updatePrefs by viewModel.updatePreferences.collectAsState()
            val downloadState by viewModel.downloadState.collectAsState()
            val availableUpdate = (updateResult as? UpdateCheckResult.UpdateAvailable)?.metadata
            if (availableUpdate != null && availableUpdate.versionCode != updatePrefs.dismissedVersionCode) {
                UpdateAvailableDialog(
                    metadata = availableUpdate,
                    downloadState = downloadState,
                    onStartDownload = { viewModel.startUpdateDownload(appContext, availableUpdate) },
                    onDismiss = { viewModel.dismissUpdateDialog(availableUpdate.versionCode) },
                    onResetDownloadError = { viewModel.resetUpdateDownloadError() }
                )
            }
            if (isTourActive && isPrimaryDestination) {
                SpotlightTourOverlay(
                    stepIndex = tourStepIndex,
                    registry = tourRegistry,
                    onNext = {
                        if (tourStepIndex >= TourStep.entries.lastIndex) {
                            onCompleteOnboarding()
                            hasCompletedOnboarding = true
                            viewModel.completeTour()
                        } else {
                            tourStepIndex++
                        }
                    },
                    onSkip = {
                        onCompleteOnboarding()
                        hasCompletedOnboarding = true
                        viewModel.skipTour()
                    }
                )
            }
        }
    }
    }
}

@Composable
private fun SpacedRepBottomNavigationBar(
    currentPageProvider: () -> Int,
    dueCount: Int,
    onSelectPage: (Int) -> Unit
) {
    val currentPage = currentPageProvider()
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    )

    NavigationBar(
        modifier = Modifier.testTag("nav_bar"),
        containerColor = MaterialTheme.colorScheme.surface,
        windowInsets = NavigationBarDefaults.windowInsets.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
        )
    ) {
        NavigationBarItem(
            selected = currentPage == 0,
            onClick = { onSelectPage(0) },
            modifier = Modifier.testTag("nav_bar_home"),
            icon = {
                DueCountNavIcon(
                    dueCount = dueCount,
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.nav_home)
                )
            },
            label = { Text(stringResource(R.string.nav_home), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )
        NavigationBarItem(
            selected = currentPage == 1,
            onClick = { onSelectPage(1) },
            modifier = Modifier.testTag("nav_bar_topics"),
            icon = { Icon(Icons.AutoMirrored.Rounded.ViewList, contentDescription = stringResource(R.string.nav_topics)) },
            label = { Text(stringResource(R.string.nav_topics), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )
        NavigationBarItem(
            selected = currentPage == 2,
            onClick = { onSelectPage(2) },
            modifier = Modifier.testTag("nav_bar_analytics"),
            icon = { Icon(Icons.Rounded.Insights, contentDescription = stringResource(R.string.nav_analytics)) },
            label = { Text(stringResource(R.string.nav_analytics), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )
        NavigationBarItem(
            selected = currentPage == 3,
            onClick = { onSelectPage(3) },
            modifier = Modifier.testTag("nav_bar_settings"),
            icon = { Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.nav_settings)) },
            label = { Text(stringResource(R.string.nav_settings), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )
    }
}

@Composable
private fun SpacedRepNavigationRail(
    currentPageProvider: () -> Int,
    dueCount: Int,
    isCompactHeight: Boolean,
    onSelectPage: (Int) -> Unit
) {
    val currentPage = currentPageProvider()
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    )

    NavigationRail(
        modifier = Modifier.testTag("nav_rail"),
        containerColor = MaterialTheme.colorScheme.surface,
        windowInsets = NavigationRailDefaults.windowInsets.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = if (isCompactHeight) 4.dp else 12.dp),
            verticalArrangement = if (isCompactHeight) Arrangement.spacedBy(4.dp) else Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NavigationRailItem(
                selected = currentPage == 0,
                onClick = { onSelectPage(0) },
                modifier = Modifier.testTag("nav_rail_home"),
                icon = {
                    DueCountNavIcon(
                        dueCount = dueCount,
                        icon = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.nav_home)
                    )
                },
                label = { Text(stringResource(R.string.nav_home), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                alwaysShowLabel = !isCompactHeight,
                colors = itemColors
            )
            NavigationRailItem(
                selected = currentPage == 1,
                onClick = { onSelectPage(1) },
                modifier = Modifier.testTag("nav_rail_topics"),
                icon = { Icon(Icons.AutoMirrored.Rounded.ViewList, contentDescription = stringResource(R.string.nav_topics)) },
                label = { Text(stringResource(R.string.nav_topics), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                alwaysShowLabel = !isCompactHeight,
                colors = itemColors
            )
            NavigationRailItem(
                selected = currentPage == 2,
                onClick = { onSelectPage(2) },
                modifier = Modifier.testTag("nav_rail_analytics"),
                icon = { Icon(Icons.Rounded.Insights, contentDescription = stringResource(R.string.nav_analytics)) },
                label = { Text(stringResource(R.string.nav_analytics), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                alwaysShowLabel = !isCompactHeight,
                colors = itemColors
            )
            NavigationRailItem(
                selected = currentPage == 3,
                onClick = { onSelectPage(3) },
                modifier = Modifier.testTag("nav_rail_settings"),
                icon = { Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.nav_settings)) },
                label = { Text(stringResource(R.string.nav_settings), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                alwaysShowLabel = !isCompactHeight,
                colors = itemColors
            )
        }
    }
}

@Composable
private fun DueCountNavIcon(
    dueCount: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String
) {
    BadgedBox(
        badge = {
            if (dueCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text("$dueCount")
                }
            }
        }
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}
