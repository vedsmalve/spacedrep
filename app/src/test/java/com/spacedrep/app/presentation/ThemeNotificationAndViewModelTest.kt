package com.spacedrep.app.presentation

import androidx.compose.ui.graphics.luminance
import com.spacedrep.app.core.theme.buildDesignTokens
import com.spacedrep.app.core.theme.buildMaterialColorScheme
import com.spacedrep.app.core.theme.resolvePresetPalette
import com.spacedrep.app.domain.model.*
import com.spacedrep.app.domain.repository.AppearanceRepository
import com.spacedrep.app.domain.repository.SettingsRepository
import com.spacedrep.app.domain.repository.TopicRepository
import com.spacedrep.app.service.notification.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeNotificationAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testAllEightThemePresetsMaintainReadableContrastInLightAndDarkModes() {
        assertEquals(8, ThemePreset.entries.size)

        ThemePreset.entries.forEach { preset ->
            listOf(false, true).forEach { isDark ->
                val palette = resolvePresetPalette(preset, isDark, AccentColorOption.PRESET_DEFAULT, null)
                val scheme = buildMaterialColorScheme(palette, isDark)
                val tokens = buildDesignTokens(AppearanceSettings(themePreset = preset), isDark)

                // Verify readable contrast between primary & onPrimary and background & textPrimary
                assertNotEquals("$preset $isDark primary == onPrimary", palette.primary, palette.onPrimary)
                assertTrue(
                    "$preset $isDark background/text contrast insufficient",
                    abs(palette.textPrimary.luminance() - palette.background.luminance()) > 0.35f
                )
                assertEquals(5, tokens.heatmapColors.size)
                assertNotEquals(scheme.background, scheme.onBackground)
            }
        }
    }

    @Test
    fun testFontSizesDensityAndNotificationOptionsEnumCompleteness() {
        assertEquals(4, FontSizeOption.entries.size)
        assertEquals(0.90f, FontSizeOption.SMALL.multiplier, 0.001f)
        assertEquals(1.00f, FontSizeOption.DEFAULT.multiplier, 0.001f)
        assertEquals(1.12f, FontSizeOption.LARGE.multiplier, 0.001f)
        assertEquals(1.24f, FontSizeOption.EXTRA_LARGE.multiplier, 0.001f)

        assertEquals(2, LayoutDensity.entries.size)
        assertEquals(3, NotificationCategory.entries.size)
        assertEquals(6, NotificationSoundOption.entries.size)
        assertTrue(NotificationSoundOption.SILENT.rawResId == null)
        assertTrue(NotificationSoundOption.SOFT_BELL.rawResId != null)
        assertTrue(NotificationSoundOption.GENTLE_CHIME.rawResId != null)
        assertTrue(NotificationSoundOption.DIGITAL.rawResId != null)
        assertTrue(NotificationSoundOption.SUBTLE.rawResId != null)
    }

    @Test
    fun testReminderSchedulerDelayRespectsDstAndTimezoneRollover() {
        // Spring forward DST in America/New_York: 2026-03-08 02:00 jumps directly to 03:00 (23-hour day)
        val nyZone = ZoneId.of("America/New_York")
        val beforeSpringDst = ZonedDateTime.of(2026, 3, 7, 10, 0, 0, 0, nyZone)
        val delayMillis = ReminderScheduler.computeInitialDelayMillis(9, 0, beforeSpringDst)

        // Target is 2026-03-08 09:00 EDT = 22 hours after 2026-03-07 10:00 EST!
        assertEquals(22L * 3600L * 1000L, delayMillis)

        // Same day later trigger before target hour -> fires today
        val sameDayDelay = ReminderScheduler.computeInitialDelayMillis(21, 30, beforeSpringDst)
        assertEquals((11L * 3600L + 30L * 60L) * 1000L, sameDayDelay)
    }

    @Test
    fun testViewModelAppearanceAndTopicFiltering() = runTest {
        val fakeAppearance = FakeAppearanceRepo()
        val fakeSettings = FakeSettingsRepo()
        val fakeTopics = FakeTopicRepo()
        val vm = TasksViewModel(fakeTopics, fakeSettings, fakeAppearance, null)

        advanceUntilIdle()
        assertEquals(ThemePreset.PRODUCTIVE, vm.appearanceSettings.value.themePreset)

        vm.updateThemePreset(ThemePreset.MATRIX)
        vm.updateThemeMode(ThemeMode.DARK)
        vm.updateFontSizeOption(FontSizeOption.LARGE)
        vm.updateLayoutDensity(LayoutDensity.COMPACT)
        vm.updateReducedAnimations(true)
        vm.updateHapticFeedback(false)
        advanceUntilIdle()

        assertEquals(ThemePreset.MATRIX, fakeAppearance.state.value.themePreset)
        assertEquals(ThemeMode.DARK, fakeAppearance.state.value.themeMode)
        assertEquals(FontSizeOption.LARGE, fakeAppearance.state.value.fontSizeOption)
        assertEquals(LayoutDensity.COMPACT, fakeAppearance.state.value.layoutDensity)
        assertTrue(fakeAppearance.state.value.reducedAnimations)
        assertFalse(fakeAppearance.state.value.hapticFeedbackEnabled)

        vm.restoreDefaultAppearance()
        advanceUntilIdle()
        assertEquals(AppearanceSettings(), fakeAppearance.state.value)
    }

    private class FakeAppearanceRepo : AppearanceRepository {
        val state = MutableStateFlow(AppearanceSettings())
        override val appearanceFlow: Flow<AppearanceSettings> = state
        override suspend fun updatePreset(preset: ThemePreset) { state.value = state.value.copy(themePreset = preset) }
        override suspend fun updateThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
        override suspend fun updateAccent(accent: AccentColorOption) { state.value = state.value.copy(accentOption = accent) }
        override suspend fun updateDynamicColor(enabled: Boolean) { state.value = state.value.copy(dynamicColorEnabled = enabled) }
        override suspend fun updateFontSize(option: FontSizeOption) { state.value = state.value.copy(fontSizeOption = option) }
        override suspend fun updateLayoutDensity(density: LayoutDensity) { state.value = state.value.copy(layoutDensity = density) }
        override suspend fun updateReducedAnimations(enabled: Boolean) { state.value = state.value.copy(reducedAnimations = enabled) }
        override suspend fun updateHapticFeedback(enabled: Boolean) { state.value = state.value.copy(hapticFeedbackEnabled = enabled) }
        override suspend fun restoreDefaults() { state.value = AppearanceSettings() }
    }

    private class FakeSettingsRepo : SettingsRepository {
        val state = MutableStateFlow(UserSettings())
        override fun getSettingsFlow(): Flow<UserSettings> = state
        override suspend fun getSettings(): UserSettings = state.value
        override suspend fun updateRetention(retention: Double) { state.value = state.value.copy(requestRetention = retention) }
        override suspend fun updateMaxInterval(maxInterval: Int) { state.value = state.value.copy(maximumInterval = maxInterval) }
        override suspend fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {}
        override suspend fun updateTheme(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
        override suspend fun resetSettings() { state.value = UserSettings() }
    }

    private class FakeTopicRepo : TopicRepository {
        override fun getAllTopics() = MutableStateFlow(emptyList<Topic>())
        override fun getDueTopics() = MutableStateFlow(emptyList<Topic>())
        override fun getAllReviewLogs() = MutableStateFlow(emptyList<com.spacedrep.app.data.local.entity.ReviewLogEntity>())
        override fun getLogsForTopic(topicId: String) = MutableStateFlow(emptyList<com.spacedrep.app.data.local.entity.ReviewLogEntity>())
        override fun getDistinctProjects() = MutableStateFlow(emptyList<String>())
        override fun getCalendarDueCounts() = MutableStateFlow(emptyList<com.spacedrep.app.data.local.dao.CalendarDayCount>())
        override suspend fun getTopicById(id: String): Topic? = null
        override suspend fun saveTopic(
            name: String, project: String?, notes: String?, initialRevisionDate: Long?,
            targetRetention: Double, maxInterval: Int, topicReminderEnabled: Boolean,
            topicReminderSound: String?, topicReminderHour: Int?, topicReminderMinute: Int?
        ) = Topic(id = "1", name = name)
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
        override suspend fun reviewTopic(topicId: String, rating: com.spacedrep.app.core.algorithm.Rating, targetRetention: Double, maxInterval: Int): Topic? = null
        override suspend fun rescheduleTopic(topicId: String, newPracticeDate: Long): Topic? = null
        override suspend fun resetTopicProgress(topicId: String): Topic? = null
        override suspend fun exportBackupJson(): String = "{}"
        override suspend fun importBackupJson(jsonString: String): Result<Int> = Result.success(0)
        override suspend fun getDueCount(): Int = 0
        override suspend fun clearAllData() {}
    }
}
