package com.spacedrep.app.presentation.preview

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.spacedrep.app.SpacedRepAppRoot
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.core.theme.FoldingFeatureInfo
import com.spacedrep.app.core.theme.ProvideSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.SpacedRepTheme
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.domain.model.*
import com.spacedrep.app.domain.repository.*
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.screens.analytics.ActivityHeatmapCard
import com.spacedrep.app.presentation.screens.analytics.OverviewMetricsGrid
import com.spacedrep.app.presentation.screens.analytics.WorkloadForecastCard
import com.spacedrep.app.presentation.screens.home.HomeHeroCard
import com.spacedrep.app.presentation.screens.home.HomeWeeklyMiniForecast
import com.spacedrep.app.domain.analytics.AnalyticsCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

@Preview(name = "1. Narrow Phone 320dp (2.0x Font)", widthDp = 320, heightDp = 640, fontScale = 2.0f, showBackground = true)
@Preview(name = "2. Standard Phone 360dp Light", widthDp = 360, heightDp = 800, showBackground = true)
@Preview(name = "3. Landscape Phone 720x340", widthDp = 720, heightDp = 340, showBackground = true)
@Preview(name = "4. Medium Tablet 700x900", widthDp = 700, heightDp = 900, showBackground = true)
@Preview(name = "5. Expanded Tablet 1024dp Dark", widthDp = 1024, heightDp = 768, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
annotation class MultiDeviceResponsivePreviews

@Preview(name = "Home Narrow 320dp 2x Font", widthDp = 320, heightDp = 640, fontScale = 2.0f, showBackground = true)
@Preview(name = "Home Compact 360dp", widthDp = 360, heightDp = 800, showBackground = true)
@Preview(name = "Home Landscape 720x340", widthDp = 720, heightDp = 340, showBackground = true)
@Preview(name = "Home Expanded 960x720 Matrix", widthDp = 960, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun PreviewAppHomeAcrossSizes() {
    val vm = rememberPreviewViewModel(
        appearance = AppearanceSettings(
            themePreset = ThemePreset.PRODUCTIVE,
            themeMode = ThemeMode.SYSTEM
        )
    )
    SpacedRepAppRoot(viewModel = vm, initialCompletedOnboarding = true)
}

@Preview(name = "Foldable Book Posture 760x840", widthDp = 760, heightDp = 840, showBackground = true)
@Composable
fun PreviewFoldableBookPosture() {
    val vm = rememberPreviewViewModel(AppearanceSettings(themePreset = ThemePreset.OCEAN))
    val bookFold = remember {
        FoldingFeatureInfo(
            isHalfOpened = true,
            isHorizontal = false,
            isSeparating = true,
            boundsDp = DpRect(left = 370.dp, top = 0.dp, right = 390.dp, bottom = 840.dp)
        )
    }
    SpacedRepAppRoot(
        viewModel = vm,
        initialCompletedOnboarding = true,
        forcedFoldingFeature = bookFold
    )
}

@Preview(name = "Foldable Tabletop Posture 720x840", widthDp = 720, heightDp = 840, showBackground = true)
@Composable
fun PreviewFoldableTabletopPosture() {
    val vm = rememberPreviewViewModel(AppearanceSettings(themePreset = ThemePreset.FOREST))
    val tabletopFold = remember {
        FoldingFeatureInfo(
            isHalfOpened = true,
            isHorizontal = true,
            isSeparating = true,
            boundsDp = DpRect(left = 0.dp, top = 410.dp, right = 720.dp, bottom = 430.dp)
        )
    }
    SpacedRepAppRoot(
        viewModel = vm,
        initialCompletedOnboarding = true,
        forcedFoldingFeature = tabletopFold
    )
}

@MultiDeviceResponsivePreviews
@Composable
fun PreviewDashboardWidgetsAcrossSizesAndThemes() {
    val sampleData = remember { createPreviewAnalyticsData() }
    SpacedRepTheme(
        appearance = AppearanceSettings(
            themePreset = ThemePreset.SUNSET,
            themeMode = ThemeMode.SYSTEM
        )
    ) {
        ProvideSpacedRepAdaptiveInfo {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeHeroCard(dueCount = 4, overdueCount = 1, onStartSession = {})
                HomeWeeklyMiniForecast(forecast = sampleData.forecast7Days, onClick = {})
                OverviewMetricsGrid(data = sampleData, targetRetentionPct = 90)
                ActivityHeatmapCard(
                    heatmapDays = sampleData.heatmapDays,
                    latestActivityLabel = sampleData.latestActivityLabel,
                    hasActivity = true,
                    onSelectDay = {}
                )
                WorkloadForecastCard(
                    forecast7Days = sampleData.forecast7Days,
                    forecast30Days = sampleData.forecast30Days,
                    selectedDays = 7,
                    onToggleMode = {}
                )
            }
        }
    }
}

private fun createPreviewSampleTopics(): List<Topic> {
    val now = 1794300000000L
    val day = TimeUnit.DAYS.toMillis(1)
    return listOf(
        Topic(
            id = "p1", name = "Dijkstra's Shortest Path", project = "Algorithms",
            stability = 8.4, difficulty = 4.2, scheduledDays = 8, state = State.REVIEW,
            reviewCount = 3, nextPracticeDate = now - day
        ),
        Topic(
            id = "p2", name = "Brachial Plexus Branches", project = "Anatomy",
            stability = 3.2, difficulty = 5.1, scheduledDays = 3, state = State.REVIEW,
            reviewCount = 2, nextPracticeDate = now
        ),
        Topic(
            id = "p3", name = "Ultra Vires Doctrine & Memoranda", project = "Company Law",
            stability = 26.0, difficulty = 3.1, scheduledDays = 28, state = State.REVIEW,
            reviewCount = 6, nextPracticeDate = now + 12 * day
        )
    )
}

private fun createPreviewAnalyticsData() = AnalyticsCalculator.calculate(
    allTopics = createPreviewSampleTopics(),
    allLogs = listOf(
        ReviewLogEntity(taskId = "p1", project = "Algorithms", rating = 3, stability = 3.2, difficulty = 4.8, scheduledDays = 3, reviewDate = 1794210000000L),
        ReviewLogEntity(taskId = "p2", project = "Anatomy", rating = 4, stability = 5.4, difficulty = 3.9, scheduledDays = 6, reviewDate = 1794290000000L)
    ),
    zoneId = ZoneId.of("UTC"),
    nowMillis = 1794300000000L
)

@Composable
private fun rememberPreviewViewModel(appearance: AppearanceSettings): TasksViewModel {
    return remember(appearance) {
        val topicsFlow = MutableStateFlow(createPreviewSampleTopics())
        val topicRepo = object : TopicRepository {
            override fun getAllTopics() = topicsFlow
            override fun getDueTopics() = MutableStateFlow(topicsFlow.value.take(2))
            override fun getAllReviewLogs() = MutableStateFlow(emptyList<ReviewLogEntity>())
            override fun getLogsForTopic(topicId: String) = MutableStateFlow(emptyList<ReviewLogEntity>())
            override fun getDistinctProjects() = MutableStateFlow(listOf("Algorithms", "Anatomy", "Company Law"))
            override fun getCalendarDueCounts(): Flow<List<CalendarDayCount>> =
                MutableStateFlow(listOf(CalendarDayCount(LocalDate.now().toString(), 2)))
            override suspend fun getTopicById(id: String) = topicsFlow.value.find { it.id == id }
            override suspend fun saveTopic(
                name: String, project: String?, notes: String?, initialRevisionDate: Long?,
                targetRetention: Double, maxInterval: Int, topicReminderEnabled: Boolean,
                topicReminderSound: String?, topicReminderHour: Int?, topicReminderMinute: Int?
            ) = Topic(id = "new", name = name, project = project)
            override suspend fun updateTopic(topic: Topic) {}
            override suspend fun updateTopicDetails(
                topic: Topic, name: String, project: String?, notes: String?, initialRevisionDate: Long?,
                targetRetention: Double, maxInterval: Int, topicReminderEnabled: Boolean,
                topicReminderSound: String?, topicReminderHour: Int?, topicReminderMinute: Int?
            ) {}
            override suspend fun deleteTopic(id: String) {}
            override suspend fun deleteTopics(ids: List<String>) {}
            override suspend fun batchMoveToProject(ids: List<String>, newProject: String?) {}
            override suspend fun renameProject(oldProject: String, newProject: String) {}
            override suspend fun deleteProject(projectName: String, deleteTopics: Boolean) {}
            override suspend fun reviewTopic(topicId: String, rating: Rating, targetRetention: Double, maxInterval: Int): Topic? = null
            override suspend fun rescheduleTopic(topicId: String, newPracticeDate: Long): Topic? = null
            override suspend fun resetTopicProgress(topicId: String): Topic? = null
            override suspend fun exportBackupJson() = "{}"
            override suspend fun importBackupJson(jsonString: String) = Result.success(0)
            override suspend fun getDueCount() = 2
            override suspend fun clearAllData() {}
        }
        val settingsRepo = object : SettingsRepository {
            val s = MutableStateFlow(UserSettings())
            override fun getSettingsFlow() = s
            override suspend fun getSettings() = s.value
            override suspend fun updateRetention(retention: Double) {}
            override suspend fun updateMaxInterval(maxInterval: Int) {}
            override suspend fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {}
            override suspend fun updateTheme(mode: ThemeMode) {}
            override suspend fun resetSettings() {}
        }
        val appearanceRepo = object : AppearanceRepository {
            override val appearanceFlow = MutableStateFlow(appearance)
            override suspend fun updatePreset(preset: ThemePreset) {}
            override suspend fun updateThemeMode(mode: ThemeMode) {}
            override suspend fun updateAccent(accent: AccentColorOption) {}
            override suspend fun updateDynamicColor(enabled: Boolean) {}
            override suspend fun updateFontSize(option: FontSizeOption) {}
            override suspend fun updateLayoutDensity(density: LayoutDensity) {}
            override suspend fun updateReducedAnimations(enabled: Boolean) {}
            override suspend fun updateHapticFeedback(enabled: Boolean) {}
            override suspend fun restoreDefaults() {}
        }
        TasksViewModel(topicRepo, settingsRepo, appearanceRepo, null)
    }
}
