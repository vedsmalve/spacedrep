package com.spacedrep.app.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.spacedrep.app.R
import com.spacedrep.app.core.algorithm.MasteryLevel
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.preferences.LanguagePreferences
import com.spacedrep.app.data.preferences.LanguageRepository
import com.spacedrep.app.data.preferences.OnboardingTourPreferences
import com.spacedrep.app.data.preferences.OnboardingTourRepository
import com.spacedrep.app.domain.analytics.AnalyticsCalculator
import com.spacedrep.app.presentation.localization.labelResId
import com.spacedrep.app.domain.analytics.AnalyticsDashboardData
import com.spacedrep.app.domain.analytics.AnalyticsTimeframe
import com.spacedrep.app.domain.model.AccentColorOption
import com.spacedrep.app.domain.model.AppearanceSettings
import com.spacedrep.app.domain.model.CategoryNotificationConfig
import com.spacedrep.app.domain.model.FontSizeOption
import com.spacedrep.app.domain.model.LayoutDensity
import com.spacedrep.app.domain.model.NotificationCategory
import com.spacedrep.app.domain.model.NotificationSettings
import com.spacedrep.app.domain.model.NotificationSoundOption
import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.model.ThemePreset
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.domain.model.UserSettings
import com.spacedrep.app.domain.repository.AppearanceRepository
import com.spacedrep.app.domain.repository.NotificationSettingsRepository
import com.spacedrep.app.domain.repository.SettingsRepository
import com.spacedrep.app.domain.repository.TopicRepository
import com.spacedrep.app.presentation.components.SortMode
import com.spacedrep.app.service.notification.DailyReminderWorker
import com.spacedrep.app.service.notification.ReminderScheduler
import com.spacedrep.app.service.update.ApkDownloaderAndVerifier
import com.spacedrep.app.service.update.DownloadState
import com.spacedrep.app.service.update.UpdateCheckResult
import com.spacedrep.app.service.update.UpdateCheckWorker
import com.spacedrep.app.service.update.UpdateChecker
import com.spacedrep.app.service.update.UpdateMetadata
import com.spacedrep.app.service.update.UpdatePreferences
import com.spacedrep.app.service.update.UpdatePreferencesRepository
import com.spacedrep.app.service.widget.SpacedRepWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ProjectMasteryStats(
    val totalCount: Int = 0,
    val unseenCount: Int = 0,
    val learningCount: Int = 0,
    val developingCount: Int = 0,
    val masteredCount: Int = 0
) {
    val progressPercent: Float
        get() = if (totalCount == 0) 0f else (masteredCount * 1.0f + developingCount * 0.6f + learningCount * 0.3f) / totalCount
}

class TasksViewModel(
    private val topicRepository: TopicRepository,
    private val settingsRepository: SettingsRepository,
    private val appearanceRepository: AppearanceRepository? = null,
    private val notificationSettingsRepository: NotificationSettingsRepository? = null,
    private val updatePreferencesRepository: UpdatePreferencesRepository? = null,
    private val languageRepository: LanguageRepository? = null,
    private val onboardingTourRepository: OnboardingTourRepository? = null
) : ViewModel() {

    // Filter states
    val searchQuery = MutableStateFlow("")
    val selectedProjectFilter = MutableStateFlow<String?>(null)
    val onlyDueTopicsFilter = MutableStateFlow(false)
    val onlyUncategorizedFilter = MutableStateFlow(false)
    val selectedStatusFilter = MutableStateFlow<MasteryLevel?>(null)
    val selectedSortMode = MutableStateFlow(SortMode.DUE_DATE)

    // Localization & Guided Tour state
    private val fallbackLanguagePrefs = MutableStateFlow(LanguagePreferences(hasCompletedLanguageSelection = true))
    val languagePreferences: StateFlow<LanguagePreferences> = (languageRepository?.preferencesFlow ?: fallbackLanguagePrefs)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), fallbackLanguagePrefs.value)

    private val fallbackTourPrefs = MutableStateFlow(OnboardingTourPreferences(hasCompletedOrSkippedTour = true, initialized = true))
    val tourPreferences: StateFlow<OnboardingTourPreferences> = (onboardingTourRepository?.tourPreferencesFlow ?: fallbackTourPrefs)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), fallbackTourPrefs.value)

    val isTourReplayActive = MutableStateFlow(false)

    // Selection mode for batch operations
    val selectedTopicIds = MutableStateFlow<Set<String>>(emptySet())
    val isMultiSelectMode = selectedTopicIds.map { it.isNotEmpty() }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    // Dialog & sheet triggers
    val activeRatingTopic = MutableStateFlow<Topic?>(null)
    val activeEditTopic = MutableStateFlow<Topic?>(null)
    val isAddTopicSheetOpen = MutableStateFlow(false)
    val isSortFilterSheetOpen = MutableStateFlow(false)
    val isInReviewSession = MutableStateFlow(false)
    val isBusy = MutableStateFlow(false)
    val userMessages = MutableSharedFlow<String>(extraBufferCapacity = 2)

    // Data streams
    val allTopics: StateFlow<List<Topic>> = topicRepository.getAllTopics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProjects: StateFlow<List<String>> = topicRepository.getDistinctProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = settingsRepository.getSettingsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val fallbackAppearance = MutableStateFlow(AppearanceSettings())
    val appearanceSettings: StateFlow<AppearanceSettings> = (appearanceRepository?.appearanceFlow ?: fallbackAppearance)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppearanceSettings())

    private val fallbackNotifications = MutableStateFlow(NotificationSettings())
    val notificationSettings: StateFlow<NotificationSettings> = (notificationSettingsRepository?.settingsFlow ?: fallbackNotifications)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationSettings())

    private val fallbackUpdatePrefs = MutableStateFlow(UpdatePreferences())
    val updatePreferences: StateFlow<UpdatePreferences> = (updatePreferencesRepository?.preferencesFlow ?: fallbackUpdatePrefs)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UpdatePreferences())

    private val _updateCheckResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateCheckResult: StateFlow<UpdateCheckResult?> = _updateCheckResult.asStateFlow()

    val isCheckingForUpdates = MutableStateFlow(false)
    val downloadState: StateFlow<DownloadState> = ApkDownloaderAndVerifier.downloadState

    fun checkForUpdates(appContext: Context, manual: Boolean) {
        val repo = updatePreferencesRepository ?: return
        if (isCheckingForUpdates.value) return
        viewModelScope.launch {
            val prefs = repo.getPreferences()
            if (!manual && !prefs.autoCheckEnabled) return@launch
            isCheckingForUpdates.value = true
            try {
                val result = UpdateChecker.checkForUpdates(
                    context = appContext,
                    prefsRepo = repo,
                    forceNetwork = manual
                )
                _updateCheckResult.value = result
                if (manual) {
                    when (result) {
                        is UpdateCheckResult.UpToDate -> userMessages.tryEmit(appContext.getString(R.string.msg_latest_version))
                        is UpdateCheckResult.NoReleasePublished -> userMessages.tryEmit(appContext.getString(R.string.msg_no_release))
                        is UpdateCheckResult.RateLimited -> userMessages.tryEmit(result.message)
                        is UpdateCheckResult.NetworkError -> userMessages.tryEmit(result.message)
                        is UpdateCheckResult.InvalidMetadata -> userMessages.tryEmit(result.message)
                        is UpdateCheckResult.UpdateAvailable -> {
                            // Dialog will appear automatically
                        }
                    }
                } else if (result is UpdateCheckResult.UpdateAvailable && prefs.autoDownloadEnabled) {
                    ApkDownloaderAndVerifier.downloadAndVerify(
                        context = appContext,
                        metadata = result.metadata,
                        wifiOnly = prefs.wifiOnlyDownload
                    )
                }
            } finally {
                isCheckingForUpdates.value = false
            }
        }
    }

    fun startUpdateDownload(appContext: Context, metadata: UpdateMetadata) {
        viewModelScope.launch {
            val wifiOnly = updatePreferences.value.wifiOnlyDownload
            ApkDownloaderAndVerifier.downloadAndVerify(appContext, metadata, wifiOnly)
        }
    }

    fun resetUpdateDownloadError() {
        ApkDownloaderAndVerifier.resetState()
    }

    fun dismissUpdateDialog(versionCode: Int) {
        viewModelScope.launch {
            updatePreferencesRepository?.setDismissedVersionCode(versionCode)
            _updateCheckResult.value = null
        }
    }

    fun setAutoUpdateCheck(appContext: Context, enabled: Boolean) {
        viewModelScope.launch {
            updatePreferencesRepository?.setAutoCheckEnabled(enabled)
            UpdateCheckWorker.schedulePeriodicCheck(appContext, enabled)
        }
    }

    fun setAutoUpdateDownload(enabled: Boolean) {
        viewModelScope.launch {
            updatePreferencesRepository?.setAutoDownloadEnabled(enabled)
        }
    }

    fun setWifiOnlyUpdateDownload(wifiOnly: Boolean) {
        viewModelScope.launch {
            updatePreferencesRepository?.setWifiOnlyDownload(wifiOnly)
        }
    }

    val calendarDueCounts: StateFlow<List<CalendarDayCount>> = topicRepository.getCalendarDueCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReviewLogs: StateFlow<List<ReviewLogEntity>> = topicRepository.getAllReviewLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val analyticsTimeframe = MutableStateFlow(AnalyticsTimeframe.LAST_30_DAYS)
    val analyticsSelectedProject = MutableStateFlow<String?>(null)

    val analyticsDashboardData: StateFlow<AnalyticsDashboardData> = combine(
        allTopics,
        allReviewLogs,
        analyticsTimeframe,
        analyticsSelectedProject
    ) { topics, logs, timeframe, project ->
        AnalyticsCalculator.calculate(topics, logs, timeframe, project)
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsDashboardData())

    fun getLogsForTopic(topicId: String): Flow<List<ReviewLogEntity>> {
        return topicRepository.getLogsForTopic(topicId)
    }

    fun setAnalyticsTimeframe(timeframe: AnalyticsTimeframe) {
        analyticsTimeframe.value = timeframe
    }

    fun setAnalyticsProject(project: String?) {
        analyticsSelectedProject.value = project
    }

    // Project Mastery statistics for active project context
    val currentProjectMasteryStats: StateFlow<ProjectMasteryStats> = combine(
        allTopics,
        selectedProjectFilter
    ) { topics, project ->
        val scopedTopics = if (project != null) topics.filter { it.project == project } else topics
        ProjectMasteryStats(
            totalCount = scopedTopics.size,
            unseenCount = scopedTopics.count { it.masteryLevel == MasteryLevel.UNSEEN },
            learningCount = scopedTopics.count { it.masteryLevel == MasteryLevel.LEARNING },
            developingCount = scopedTopics.count { it.masteryLevel == MasteryLevel.DEVELOPING },
            masteredCount = scopedTopics.count { it.masteryLevel == MasteryLevel.MASTERED }
        )
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProjectMasteryStats())

    // All topics filtered and sorted
    val filteredTopics: StateFlow<List<Topic>> = combine(
        allTopics,
        searchQuery,
        selectedProjectFilter,
        selectedStatusFilter,
        selectedSortMode,
        onlyDueTopicsFilter,
        onlyUncategorizedFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val topics = values[0] as List<Topic>
        val query = values[1] as String
        val project = values[2] as String?
        val status = values[3] as MasteryLevel?
        val sort = values[4] as SortMode
        val onlyDue = values[5] as Boolean
        val onlyUncategorized = values[6] as Boolean

        var list = topics

        if (onlyUncategorized) {
            list = list.filter { it.project.isNullOrBlank() }
        } else if (project != null) {
            list = list.filter { it.project == project }
        }

        if (onlyDue) {
            val zone = ZoneId.systemDefault()
            val todayLocal = LocalDate.now(zone)
            list = list.filter { topic ->
                val dueLocal = Instant.ofEpochMilli(topic.nextPracticeDate).atZone(zone).toLocalDate()
                !dueLocal.isAfter(todayLocal)
            }
        }

        if (status != null) {
            list = list.filter { it.masteryLevel == status }
        }

        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter {
                it.name.lowercase().contains(q) || (it.notes?.lowercase()?.contains(q) == true)
            }
        }

        when (sort) {
            SortMode.A_TO_Z -> list.sortedBy { it.name.lowercase() }
            SortMode.DUE_DATE -> list.sortedBy { it.nextPracticeDate }
            SortMode.CREATED_DATE -> list.sortedByDescending { it.createdAt }
        }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Due queue (due today or overdue)
    val dueTopics: StateFlow<List<Topic>> = combine(
        topicRepository.getDueTopics(),
        selectedProjectFilter
    ) { topics, project ->
        if (project != null) {
            topics.filter { it.project == project }
        } else {
            topics
        }
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Localization & Guided Tour actions
    fun selectLanguage(tag: String, applyToAppCompat: Boolean = true) {
        viewModelScope.launch {
            languageRepository?.selectLanguage(tag, applyToAppCompat = applyToAppCompat)
                ?: run {
                    fallbackLanguagePrefs.value = LanguagePreferences(
                        selectedLanguageTag = tag,
                        hasCompletedLanguageSelection = true
                    )
                }
        }
    }

    fun startTourReplay() {
        isTourReplayActive.value = true
    }

    fun completeTour() {
        val wasReplay = isTourReplayActive.value
        isTourReplayActive.value = false
        if (!wasReplay) {
            viewModelScope.launch {
                onboardingTourRepository?.markTourCompleted()
                    ?: run { fallbackTourPrefs.value = OnboardingTourPreferences(hasCompletedOrSkippedTour = true, initialized = true) }
            }
        }
    }

    fun skipTour() {
        val wasReplay = isTourReplayActive.value
        isTourReplayActive.value = false
        if (!wasReplay) {
            viewModelScope.launch {
                onboardingTourRepository?.markTourSkipped()
                    ?: run { fallbackTourPrefs.value = OnboardingTourPreferences(hasCompletedOrSkippedTour = true, initialized = true) }
            }
        }
    }

    fun selectProjectFromWidget(projectKey: String?, isUncategorized: Boolean) {
        if (isUncategorized) {
            selectedProjectFilter.value = null
            onlyUncategorizedFilter.value = true
        } else {
            selectedProjectFilter.value = projectKey
            onlyUncategorizedFilter.value = false
        }
        onlyDueTopicsFilter.value = true
    }

    fun clearWidgetProjectFilters() {
        onlyDueTopicsFilter.value = false
        onlyUncategorizedFilter.value = false
    }

    // Topic CRUD Actions
    fun createTopic(
        name: String,
        project: String?,
        notes: String?,
        initialRevisionDate: Long? = null,
        topicReminderEnabled: Boolean = true,
        topicReminderSound: String? = null,
        topicReminderHour: Int? = null,
        topicReminderMinute: Int? = null,
        appContext: Context? = null
    ) {
        viewModelScope.launch {
            val userSettings = settings.value
            topicRepository.saveTopic(
                name = name,
                project = project,
                notes = notes,
                initialRevisionDate = initialRevisionDate,
                targetRetention = userSettings.requestRetention,
                maxInterval = userSettings.maximumInterval,
                topicReminderEnabled = topicReminderEnabled,
                topicReminderSound = topicReminderSound,
                topicReminderHour = topicReminderHour,
                topicReminderMinute = topicReminderMinute
            )
            appContext?.let {
                ReminderScheduler.scheduleCustomTopicReminders(it)
                SpacedRepWidgetUpdater.refreshAllWidgets(it)
            }
            userMessages.tryEmit(appContext?.getString(R.string.msg_topic_created_fmt, name) ?: "Topic \"$name\" created.")
        }
    }

    fun updateTopic(topic: Topic, appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.updateTopic(topic)
            appContext?.let { SpacedRepWidgetUpdater.refreshAllWidgets(it) }
        }
    }

    fun updateTopicDetails(
        topic: Topic,
        name: String,
        project: String?,
        notes: String?,
        initialRevisionDate: Long?,
        topicReminderEnabled: Boolean = topic.topicReminderEnabled,
        topicReminderSound: String? = topic.topicReminderSound,
        topicReminderHour: Int? = topic.topicReminderHour,
        topicReminderMinute: Int? = topic.topicReminderMinute,
        appContext: Context? = null
    ) {
        viewModelScope.launch {
            val userSettings = settings.value
            topicRepository.updateTopicDetails(
                topic = topic,
                name = name,
                project = project,
                notes = notes,
                initialRevisionDate = initialRevisionDate,
                targetRetention = userSettings.requestRetention,
                maxInterval = userSettings.maximumInterval,
                topicReminderEnabled = topicReminderEnabled,
                topicReminderSound = topicReminderSound,
                topicReminderHour = topicReminderHour,
                topicReminderMinute = topicReminderMinute
            )
            appContext?.let {
                ReminderScheduler.scheduleCustomTopicReminders(it)
                SpacedRepWidgetUpdater.refreshAllWidgets(it)
            }
            userMessages.tryEmit(appContext?.getString(R.string.msg_topic_updated) ?: "Topic updated.")
        }
    }

    fun deleteTopic(topic: Topic, appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.deleteTopic(topic.id)
            appContext?.let {
                ReminderScheduler.scheduleCustomTopicReminders(it)
                SpacedRepWidgetUpdater.refreshAllWidgets(it)
            }
            userMessages.tryEmit(appContext?.getString(R.string.msg_topic_deleted) ?: "Topic deleted.")
        }
    }

    fun startReviewSession() {
        val next = dueTopics.value.firstOrNull()
        if (next != null) {
            isInReviewSession.value = true
            activeRatingTopic.value = next
        }
    }

    fun submitRating(topic: Topic, rating: Rating, appContext: Context? = null) {
        viewModelScope.launch {
            val currentSettings = settings.value
            topicRepository.reviewTopic(
                topicId = topic.id,
                rating = rating,
                targetRetention = currentSettings.requestRetention,
                maxInterval = currentSettings.maximumInterval
            )
            appContext?.let { SpacedRepWidgetUpdater.refreshAllWidgets(it) }
            if (isInReviewSession.value) {
                val remaining = dueTopics.value.filter { it.id != topic.id }
                if (remaining.isNotEmpty()) {
                    activeRatingTopic.value = remaining.first()
                } else {
                    isInReviewSession.value = false
                    activeRatingTopic.value = null
                    userMessages.tryEmit(
                        appContext?.getString(R.string.msg_session_complete)
                            ?: "Review session complete! Great job keeping your memory fresh."
                    )
                }
            } else {
                activeRatingTopic.value = null
            }
        }
    }

    fun rescheduleTopic(topicId: String, newPracticeDate: Long, appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.rescheduleTopic(topicId, newPracticeDate)
            appContext?.let {
                ReminderScheduler.scheduleCustomTopicReminders(it)
                SpacedRepWidgetUpdater.refreshAllWidgets(it)
            }
            userMessages.tryEmit(appContext?.getString(R.string.msg_topic_rescheduled) ?: "Topic rescheduled.")
        }
    }

    fun resetTopicProgress(topicId: String, appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.resetTopicProgress(topicId)
            appContext?.let { SpacedRepWidgetUpdater.refreshAllWidgets(it) }
            userMessages.tryEmit(appContext?.getString(R.string.msg_topic_reset) ?: "Topic progress reset to Unseen.")
        }
    }

    fun exportBackupJson(appContext: Context? = null, onResult: (String) -> Unit) {
        viewModelScope.launch {
            isBusy.value = true
            try {
                val json = topicRepository.exportBackupJson()
                onResult(json)
                userMessages.tryEmit(appContext?.getString(R.string.msg_backup_generated) ?: "Backup generated successfully.")
            } catch (e: Exception) {
                val err = e.message ?: "Unknown error"
                userMessages.tryEmit(appContext?.getString(R.string.msg_export_failed_fmt, err) ?: "Export failed: $err")
            } finally {
                isBusy.value = false
            }
        }
    }

    fun importBackupJson(jsonString: String, appContext: Context? = null, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            isBusy.value = true
            try {
                val result = topicRepository.importBackupJson(jsonString)
                result.onSuccess { count ->
                    appContext?.let {
                        ReminderScheduler.scheduleCustomTopicReminders(it)
                        SpacedRepWidgetUpdater.refreshAllWidgets(it)
                    }
                    val okMsg = appContext?.getString(R.string.msg_restored_fmt, count) ?: "Successfully restored $count topics."
                    userMessages.tryEmit(okMsg)
                    onResult(true, okMsg)
                }.onFailure { err ->
                    val errorMsg = err.message ?: (appContext?.getString(R.string.msg_invalid_backup_format) ?: "Invalid backup format")
                    userMessages.tryEmit(appContext?.getString(R.string.msg_restore_failed_fmt, errorMsg) ?: "Restore failed: $errorMsg")
                    onResult(false, errorMsg)
                }
            } finally {
                isBusy.value = false
            }
        }
    }

    fun toggleTopicSelection(topicId: String) {
        val current = selectedTopicIds.value.toMutableSet()
        if (current.contains(topicId)) {
            current.remove(topicId)
        } else {
            current.add(topicId)
        }
        selectedTopicIds.value = current
    }

    fun clearSelection() {
        selectedTopicIds.value = emptySet()
    }

    fun deleteSelectedTopics(appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.deleteTopics(selectedTopicIds.value.toList())
            clearSelection()
            appContext?.let {
                ReminderScheduler.scheduleCustomTopicReminders(it)
                SpacedRepWidgetUpdater.refreshAllWidgets(it)
            }
        }
    }

    fun moveSelectedToProject(newProject: String?, appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.batchMoveToProject(selectedTopicIds.value.toList(), newProject)
            clearSelection()
            appContext?.let { SpacedRepWidgetUpdater.refreshAllWidgets(it) }
        }
    }

    fun renameProject(oldName: String, newName: String, appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.renameProject(oldName, newName)
            if (selectedProjectFilter.value == oldName) {
                selectedProjectFilter.value = newName.trim()
            }
            appContext?.let { SpacedRepWidgetUpdater.refreshAllWidgets(it) }
        }
    }

    fun deleteProject(projectName: String, deleteTopics: Boolean, appContext: Context? = null) {
        viewModelScope.launch {
            topicRepository.deleteProject(projectName, deleteTopics)
            if (selectedProjectFilter.value == projectName) {
                selectedProjectFilter.value = null
            }
            appContext?.let {
                ReminderScheduler.scheduleCustomTopicReminders(it)
                SpacedRepWidgetUpdater.refreshAllWidgets(it)
            }
        }
    }

    // FSRS Settings
    fun updateTargetRetention(retention: Double) {
        viewModelScope.launch {
            settingsRepository.updateRetention(retention)
        }
    }

    fun updateMaxInterval(maxInterval: Int) {
        viewModelScope.launch {
            settingsRepository.updateMaxInterval(maxInterval)
        }
    }

    // Appearance & Personalization Controls
    fun updateThemePreset(preset: ThemePreset) {
        viewModelScope.launch {
            appearanceRepository?.updatePreset(preset)
                ?: fallbackAppearance.update { it.copy(themePreset = preset) }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            appearanceRepository?.updateThemeMode(mode)
                ?: fallbackAppearance.update { it.copy(themeMode = mode) }
            settingsRepository.updateTheme(mode)
        }
    }

    fun updateAccentOption(accent: AccentColorOption) {
        viewModelScope.launch {
            appearanceRepository?.updateAccent(accent)
                ?: fallbackAppearance.update { it.copy(accentOption = accent) }
        }
    }

    fun updateDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            appearanceRepository?.updateDynamicColor(enabled)
                ?: fallbackAppearance.update { it.copy(dynamicColorEnabled = enabled) }
        }
    }

    fun updateFontSizeOption(option: FontSizeOption) {
        viewModelScope.launch {
            appearanceRepository?.updateFontSize(option)
                ?: fallbackAppearance.update { it.copy(fontSizeOption = option) }
        }
    }

    fun updateLayoutDensity(density: LayoutDensity) {
        viewModelScope.launch {
            appearanceRepository?.updateLayoutDensity(density)
                ?: fallbackAppearance.update { it.copy(layoutDensity = density) }
        }
    }

    fun updateReducedAnimations(enabled: Boolean) {
        viewModelScope.launch {
            appearanceRepository?.updateReducedAnimations(enabled)
                ?: fallbackAppearance.update { it.copy(reducedAnimations = enabled) }
        }
    }

    fun updateHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            appearanceRepository?.updateHapticFeedback(enabled)
                ?: fallbackAppearance.update { it.copy(hapticFeedbackEnabled = enabled) }
        }
    }

    fun restoreDefaultAppearance() {
        viewModelScope.launch {
            appearanceRepository?.restoreDefaults()
                ?: run { fallbackAppearance.value = AppearanceSettings() }
            settingsRepository.updateTheme(ThemeMode.SYSTEM)
            userMessages.tryEmit("Appearance restored to default.")
        }
    }

    // Notification Category Controls
    fun updateNotificationCategory(
        context: Context,
        category: NotificationCategory,
        config: CategoryNotificationConfig
    ) {
        viewModelScope.launch {
            notificationSettingsRepository?.updateCategoryConfig(category, config)
                ?: fallbackNotifications.update { cur ->
                    when (category) {
                        NotificationCategory.DAILY_SUMMARY -> cur.copy(dailySummary = config)
                        NotificationCategory.GENERAL -> cur.copy(generalStudy = config)
                        NotificationCategory.TOPIC -> cur.copy(topicReminders = config)
                    }
                }
            if (category == NotificationCategory.DAILY_SUMMARY) {
                settingsRepository.updateReminder(config.enabled, config.hour, config.minute)
            }
            val latest = notificationSettingsRepository?.getSettings() ?: fallbackNotifications.value
            ReminderScheduler.applySettingsSchedule(context, latest)
            if (category == NotificationCategory.TOPIC) {
                ReminderScheduler.scheduleCustomTopicReminders(context, latest)
            }
        }
    }

    fun sendCategoryTestNotification(
        context: Context,
        category: NotificationCategory,
        soundOverride: NotificationSoundOption? = null
    ) {
        val cfg = notificationSettings.value.configFor(category)
        DailyReminderWorker.sendTestNotification(
            context = context,
            category = category,
            config = cfg,
            customSoundOverride = soundOverride ?: cfg.sound
        )
        userMessages.tryEmit(context.getString(R.string.msg_test_notif_sent_fmt, context.getString(category.labelResId)))
    }

    fun clearAllUserData(context: Context? = null) {
        viewModelScope.launch {
            topicRepository.clearAllData()
            settingsRepository.resetSettings()
            appearanceRepository?.restoreDefaults()
            notificationSettingsRepository?.clearAll()
            context?.let {
                ReminderScheduler.applySettingsSchedule(it, NotificationSettings())
                SpacedRepWidgetUpdater.refreshAllWidgets(it)
            }
            userMessages.tryEmit(context?.getString(R.string.msg_all_data_erased) ?: "All local study data erased.")
        }
    }

    class Factory(
        private val topicRepository: TopicRepository,
        private val settingsRepository: SettingsRepository,
        private val appearanceRepository: AppearanceRepository? = null,
        private val notificationSettingsRepository: NotificationSettingsRepository? = null,
        private val updatePreferencesRepository: UpdatePreferencesRepository? = null,
        private val languageRepository: LanguageRepository? = null,
        private val onboardingTourRepository: OnboardingTourRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasksViewModel(
                topicRepository = topicRepository,
                settingsRepository = settingsRepository,
                appearanceRepository = appearanceRepository,
                notificationSettingsRepository = notificationSettingsRepository,
                updatePreferencesRepository = updatePreferencesRepository,
                languageRepository = languageRepository,
                onboardingTourRepository = onboardingTourRepository
            ) as T
        }
    }
}
