package com.spacedrep.app.presentation

import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.preferences.LanguagePreferences
import com.spacedrep.app.data.preferences.LanguageRepository
import com.spacedrep.app.data.preferences.OnboardingTourPreferences
import com.spacedrep.app.data.preferences.OnboardingTourRepository
import com.spacedrep.app.domain.model.ThemeMode
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.domain.model.UserSettings
import com.spacedrep.app.domain.repository.SettingsRepository
import com.spacedrep.app.domain.repository.TopicRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingTourAndMigrationTest {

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
    fun testFreshInstallStartsUncompletedAndPersistsCompletion() = runTest {
        val fakeTourRepo = FakeTourRepo(initial = OnboardingTourPreferences(hasCompletedOrSkippedTour = false, initialized = false))
        val fakeLangRepo = FakeLanguageRepo()
        val vm = TasksViewModel(
            topicRepository = EmptyTopicRepo(),
            settingsRepository = FakeSettingsRepo(),
            languageRepository = fakeLangRepo,
            onboardingTourRepository = fakeTourRepo
        )

        fakeTourRepo.initializeForExistingInstallIfNeeded(isExistingUser = false)
        advanceUntilIdle()

        assertTrue(fakeTourRepo.state.value.initialized)
        assertFalse(fakeTourRepo.state.value.hasCompletedOrSkippedTour)

        vm.completeTour()
        advanceUntilIdle()

        assertTrue(fakeTourRepo.state.value.hasCompletedOrSkippedTour)
        assertEquals(1, fakeTourRepo.completedCalls)
    }

    @Test
    fun testSkipTourPersistsStateWithoutTriggeringReopen() = runTest {
        val fakeTourRepo = FakeTourRepo(initial = OnboardingTourPreferences(hasCompletedOrSkippedTour = false, initialized = true))
        val vm = TasksViewModel(
            topicRepository = EmptyTopicRepo(),
            settingsRepository = FakeSettingsRepo(),
            onboardingTourRepository = fakeTourRepo
        )
        advanceUntilIdle()

        vm.skipTour()
        advanceUntilIdle()

        assertTrue(fakeTourRepo.state.value.hasCompletedOrSkippedTour)
        assertEquals(1, fakeTourRepo.skippedCalls)
    }

    @Test
    fun testExistingV110UserUpgradeIsMarkedInitializedAndSkippedAutomatically() = runTest {
        val fakeTourRepo = FakeTourRepo(initial = OnboardingTourPreferences(hasCompletedOrSkippedTour = false, initialized = false))
        val fakeLangRepo = FakeLanguageRepo()

        // Existing user upgrading from v1.1.0 (has topics/logs/settings)
        fakeTourRepo.initializeForExistingInstallIfNeeded(isExistingUser = true)
        fakeLangRepo.markLanguageSelectionCompletedIfExistingUser(isExistingUser = true)
        advanceUntilIdle()

        assertTrue(fakeTourRepo.state.value.initialized)
        assertTrue(fakeTourRepo.state.value.hasCompletedOrSkippedTour)
        assertTrue(fakeLangRepo.state.value.hasCompletedLanguageSelection)
        assertEquals("en", fakeLangRepo.state.value.selectedLanguageTag)
    }

    @Test
    fun testManualReplayDoesNotMutatePersistentTourOrTopicData() = runTest {
        val fakeTourRepo = FakeTourRepo(initial = OnboardingTourPreferences(hasCompletedOrSkippedTour = true, initialized = true))
        val vm = TasksViewModel(
            topicRepository = EmptyTopicRepo(),
            settingsRepository = FakeSettingsRepo(),
            onboardingTourRepository = fakeTourRepo
        )
        advanceUntilIdle()

        assertFalse(vm.isTourReplayActive.value)
        vm.startTourReplay()
        assertTrue(vm.isTourReplayActive.value)

        vm.completeTour()
        advanceUntilIdle()

        assertFalse(vm.isTourReplayActive.value)
        // Replay dismissal must NOT rewrite persistent tour preference
        assertEquals(0, fakeTourRepo.completedCalls)
        assertEquals(0, fakeTourRepo.skippedCalls)
    }

    @Test
    fun testWidgetProjectSelectionDeepLinkFilters() = runTest {
        val vm = TasksViewModel(EmptyTopicRepo(), FakeSettingsRepo())
        advanceUntilIdle()

        vm.selectProjectFromWidget("Polity", isUncategorized = false)
        assertEquals("Polity", vm.selectedProjectFilter.value)
        assertTrue(vm.onlyDueTopicsFilter.value)
        assertFalse(vm.onlyUncategorizedFilter.value)

        vm.selectProjectFromWidget(null, isUncategorized = true)
        assertEquals(null, vm.selectedProjectFilter.value)
        assertTrue(vm.onlyDueTopicsFilter.value)
        assertTrue(vm.onlyUncategorizedFilter.value)

        vm.clearWidgetProjectFilters()
        assertFalse(vm.onlyDueTopicsFilter.value)
        assertFalse(vm.onlyUncategorizedFilter.value)
    }

    private class FakeTourRepo(initial: OnboardingTourPreferences) : OnboardingTourRepository {
        val state = MutableStateFlow(initial)
        var completedCalls = 0
        var skippedCalls = 0

        override val tourPreferencesFlow: Flow<OnboardingTourPreferences> = state
        override suspend fun getTourPreferences(): OnboardingTourPreferences = state.value

        override suspend fun markTourCompleted() {
            completedCalls++
            state.value = OnboardingTourPreferences(hasCompletedOrSkippedTour = true, initialized = true)
        }

        override suspend fun markTourSkipped() {
            skippedCalls++
            state.value = OnboardingTourPreferences(hasCompletedOrSkippedTour = true, initialized = true)
        }

        override suspend fun initializeForExistingInstallIfNeeded(isExistingUser: Boolean) {
            if (!state.value.initialized) {
                state.value = OnboardingTourPreferences(
                    hasCompletedOrSkippedTour = isExistingUser,
                    initialized = true
                )
            }
        }
    }

    private class FakeLanguageRepo : LanguageRepository {
        val state = MutableStateFlow(LanguagePreferences())
        override val preferencesFlow: Flow<LanguagePreferences> = state
        override suspend fun getPreferences(): LanguagePreferences = state.value

        override suspend fun selectLanguage(tag: String, applyToAppCompat: Boolean) {
            state.value = LanguagePreferences(selectedLanguageTag = tag, hasCompletedLanguageSelection = true)
        }

        override suspend fun markLanguageSelectionCompletedIfExistingUser(isExistingUser: Boolean, fallbackTag: String) {
            if (!state.value.hasCompletedLanguageSelection && isExistingUser) {
                state.value = LanguagePreferences(selectedLanguageTag = fallbackTag, hasCompletedLanguageSelection = true)
            }
        }
    }

    private class FakeSettingsRepo : SettingsRepository {
        val state = MutableStateFlow(UserSettings())
        override fun getSettingsFlow(): Flow<UserSettings> = state
        override suspend fun getSettings(): UserSettings = state.value
        override suspend fun updateRetention(retention: Double) {}
        override suspend fun updateMaxInterval(maxInterval: Int) {}
        override suspend fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {}
        override suspend fun updateTheme(mode: ThemeMode) {}
        override suspend fun resetSettings() {}
    }

    private class EmptyTopicRepo : TopicRepository {
        override fun getAllTopics() = MutableStateFlow(emptyList<Topic>())
        override fun getDueTopics() = MutableStateFlow(emptyList<Topic>())
        override fun getAllReviewLogs() = MutableStateFlow(emptyList<ReviewLogEntity>())
        override fun getLogsForTopic(topicId: String) = MutableStateFlow(emptyList<ReviewLogEntity>())
        override fun getDistinctProjects() = MutableStateFlow(emptyList<String>())
        override fun getCalendarDueCounts() = MutableStateFlow(emptyList<CalendarDayCount>())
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
        override suspend fun reviewTopic(topicId: String, rating: Rating, targetRetention: Double, maxInterval: Int): Topic? = null
        override suspend fun rescheduleTopic(topicId: String, newPracticeDate: Long): Topic? = null
        override suspend fun resetTopicProgress(topicId: String): Topic? = null
        override suspend fun exportBackupJson(): String = "{}"
        override suspend fun importBackupJson(jsonString: String): Result<Int> = Result.success(0)
        override suspend fun getDueCount(): Int = 0
        override suspend fun clearAllData() {}
    }
}
