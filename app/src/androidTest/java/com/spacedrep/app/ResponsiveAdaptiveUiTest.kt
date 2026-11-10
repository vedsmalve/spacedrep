package com.spacedrep.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.DisplayCutoutCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.core.theme.FoldingFeatureInfo
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.domain.model.*
import com.spacedrep.app.domain.repository.*
import com.spacedrep.app.presentation.TasksViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class ResponsiveAdaptiveUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun saveCapturedScreenshot(filename: String, preferLastRoot: Boolean = false) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roots = composeRule.onAllNodes(isRoot())
        val targetRoot = if (preferLastRoot) roots.onLast() else roots.onFirst()
        val bitmap = targetRoot.captureToImage().asAndroidBitmap()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            runCatching {
                resolver.delete(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(filename)
                )
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SpacedRepResponsive")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return
            }
        }
        val dir = File(context.getExternalFilesDir(null), "responsive_screenshots")
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, filename)
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    @Test
    fun testNarrowPhone320dpPortraitAnd200PercentFontScaleNoCalendarOverflow() {
        val vm = createSeededViewModel()
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 640.dp)) then
                    DeviceConfigurationOverride.FontScale(2.0f) then
                    DeviceConfigurationOverride.DarkMode(false)
            ) {
                SpacedRepAppRoot(viewModel = vm, initialCompletedOnboarding = true)
            }
        }
        composeRule.waitForIdle()

        // Compact phone portrait shows Home & Calendar action cleanly without overflowing 320dp
        composeRule.onNodeWithContentDescription("Open Review Calendar").assertIsDisplayed()
        saveCapturedScreenshot("01_narrow_320dp_200font_home.png")

        // Open Calendar & assert day cells stay cleanly within 320dp width
        composeRule.onNodeWithContentDescription("Open Review Calendar").performClick()
        composeRule.waitForIdle()

        val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val day15Node = composeRule.onNodeWithText("15").fetchSemanticsNode()
        val day28Node = composeRule.onNodeWithText("28").fetchSemanticsNode()
        assertTrue(
            "Day 15 right (${day15Node.boundsInRoot.right}) exceeded root width (${rootBounds.right})",
            day15Node.boundsInRoot.right <= rootBounds.right + 1f
        )
        assertTrue(
            "Day 28 right (${day28Node.boundsInRoot.right}) exceeded root width (${rootBounds.right})",
            day28Node.boundsInRoot.right <= rootBounds.right + 1f
        )
        saveCapturedScreenshot("02_narrow_320dp_200font_calendar.png")
    }

    @Test
    fun testLandscapeCompactPhone720x340UsesNavigationRailAndCompactTimeInput() {
        val vm = createSeededViewModel()
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(720.dp, 340.dp)) then
                    DeviceConfigurationOverride.DarkMode(false)
            ) {
                SpacedRepAppRoot(viewModel = vm, initialCompletedOnboarding = true)
            }
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        // NavigationRail stays on start side (left quarter) instead of eating bottom height
        val homeRailBounds = composeRule.onNodeWithTag("nav_rail_home").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "NavigationRail Home item should be on left edge in 720x340 landscape (${homeRailBounds.left}, ${homeRailBounds.right})",
            homeRailBounds.right < rootBounds.width * 0.25f
        )
        saveCapturedScreenshot("03_landscape_720x340_home_rail.png")

        // Navigate to Settings -> Notifications & open time picker -> verify compact TimeInput mode + Save visible
        composeRule.onNodeWithTag("nav_rail_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Notifications & Sounds").onFirst().performScrollTo().performClick()
        composeRule.waitForIdle()

        // Tap Preferred Time inside expanded Topic-Specific Reminders card
        composeRule.onNodeWithText("Preferred Time").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Switch to clock dial").assertIsDisplayed()
        val saveNode = composeRule.onNodeWithText("Save").assertIsDisplayed().fetchSemanticsNode()
        var dialogRoot = saveNode
        while (dialogRoot.parent != null) {
            dialogRoot = dialogRoot.parent!!
        }
        val dialogHeightDp = dialogRoot.boundsInRoot.height / saveNode.layoutInfo.density.density
        assertTrue(
            "TimeInput Dialog height ($dialogHeightDp dp) must fit within 340dp landscape window",
            dialogHeightDp <= 340f
        )
        assertTrue(
            "TimePicker Save button (${saveNode.boundsInRoot.bottom}) must stay inside dialog root (${dialogRoot.boundsInRoot.bottom})",
            saveNode.boundsInRoot.bottom <= dialogRoot.boundsInRoot.bottom + 2f
        )
        saveCapturedScreenshot("04_landscape_720x340_compact_timepicker.png", preferLastRoot = true)
    }

    @Test
    fun testMediumTabletAndExpandedTwoPaneCalendarAnalyticsAndAppearance() {
        val vm = createSeededViewModel()
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(980.dp, 740.dp)) then
                    DeviceConfigurationOverride.DarkMode(true)
            ) {
                SpacedRepAppRoot(viewModel = vm, initialCompletedOnboarding = true)
            }
        }
        composeRule.waitForIdle()
        saveCapturedScreenshot("05_expanded_980x740_dark_home.png")

        // 1. Open Calendar -> verify Month Grid (left) and Scheduled List (right) are side-by-side
        composeRule.onNodeWithContentDescription("Open Review Calendar").performClick()
        composeRule.waitForIdle()
        val prevMonthBounds = composeRule.onNodeWithContentDescription("Previous Month").fetchSemanticsNode().boundsInRoot
        val scheduledBounds = composeRule.onNode(hasText("Scheduled for", substring = true)).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Two-pane Calendar should place Scheduled header (${scheduledBounds.left}) to the right of Previous Month (${prevMonthBounds.right})",
            scheduledBounds.left > prevMonthBounds.right
        )
        saveCapturedScreenshot("06_expanded_980x740_calendar_twopane.png")

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()

        // 2. Navigate to Analytics -> verify Heatmap (left) & Rating Distribution (right) sit side-by-side
        composeRule.onNode(hasText("Analytics") and hasClickAction()).performClick()
        composeRule.waitForIdle()
        val heatmapBounds = composeRule.onNodeWithText("Study Activity Heatmap").fetchSemanticsNode().boundsInRoot
        val ratingsBounds = composeRule.onNodeWithText("Recall Confidence Ratings").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expanded Analytics should place Rating card (${ratingsBounds.left}) beside Heatmap (${heatmapBounds.left})",
            ratingsBounds.left > heatmapBounds.left
        )
        saveCapturedScreenshot("07_expanded_980x740_analytics_twopane.png")

        // 3. Navigate to Settings -> Appearance -> verify Sticky Preview beside Theme Presets
        composeRule.onNode(hasText("Settings") and hasClickAction()).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Appearance & Personalization").onFirst().performClick()
        composeRule.waitForIdle()
        val previewBounds = composeRule.onNodeWithText("Productive Preview").fetchSemanticsNode().boundsInRoot
        val presetsBounds = composeRule.onNodeWithText("Theme Presets").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expanded Appearance should place Presets (${presetsBounds.left}) beside Live Preview (${previewBounds.right})",
            presetsBounds.left > previewBounds.right
        )
        saveCapturedScreenshot("08_expanded_980x740_appearance_twopane.png")
    }

    @Test
    fun testFoldableBookAndTabletopPosturesRespectHingeGap() {
        val vm = createSeededViewModel()
        val bookFold = FoldingFeatureInfo(
            isHalfOpened = true,
            isHorizontal = false,
            isSeparating = true,
            boundsDp = DpRect(left = 370.dp, top = 0.dp, right = 390.dp, bottom = 840.dp)
        )
        lateinit var contentDensity: Density
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(760.dp, 840.dp))
            ) {
                contentDensity = LocalDensity.current
                SpacedRepAppRoot(
                    viewModel = vm,
                    initialCompletedOnboarding = true,
                    forcedFoldingFeature = bookFold
                )
            }
        }
        composeRule.waitForIdle()

        val hingeLeftPx = with(contentDensity) { 370.dp.toPx() }
        val hingeRightPx = with(contentDensity) { 390.dp.toPx() }

        val firstPaneBounds = composeRule.onNodeWithTag("twopane_first").fetchSemanticsNode().boundsInRoot
        val secondPaneBounds = composeRule.onNodeWithTag("twopane_second").fetchSemanticsNode().boundsInRoot
        val heroCardBounds = composeRule.onNodeWithText("Today's Study Load").fetchSemanticsNode().boundsInRoot
        val dueTodayHeaderBounds = composeRule.onNode(hasText("Due Today (", substring = true)).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Book posture left pane (${firstPaneBounds.right} / card ${heroCardBounds.right}) must stay left of hinge ($hingeLeftPx)",
            firstPaneBounds.right <= hingeLeftPx + 2f && heroCardBounds.right <= hingeLeftPx + 2f
        )
        assertTrue(
            "Book posture right pane (${secondPaneBounds.left} / header ${dueTodayHeaderBounds.left}) must stay right of hinge ($hingeRightPx)",
            secondPaneBounds.left >= hingeRightPx - 2f && dueTodayHeaderBounds.left >= hingeRightPx - 2f
        )
        saveCapturedScreenshot("09_foldable_book_760x840_home.png")
    }

    @Test
    fun testFoldableTabletopPostureSplitsAboveAndBelowHorizontalHinge() {
        val vm = createSeededViewModel()
        val tabletopFold = FoldingFeatureInfo(
            isHalfOpened = true,
            isHorizontal = true,
            isSeparating = true,
            boundsDp = DpRect(left = 0.dp, top = 400.dp, right = 720.dp, bottom = 424.dp)
        )
        lateinit var contentDensity: Density
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(720.dp, 840.dp))
            ) {
                contentDensity = LocalDensity.current
                SpacedRepAppRoot(
                    viewModel = vm,
                    initialCompletedOnboarding = true,
                    forcedFoldingFeature = tabletopFold
                )
            }
        }
        composeRule.waitForIdle()

        val hingeTopPx = with(contentDensity) { 400.dp.toPx() }
        val hingeBottomPx = with(contentDensity) { 424.dp.toPx() }

        val topPaneBounds = composeRule.onNodeWithTag("tabletop_top_pane").fetchSemanticsNode().boundsInRoot
        val bottomPaneBounds = composeRule.onNodeWithTag("tabletop_bottom_pane").fetchSemanticsNode().boundsInRoot
        val heroCardBounds = composeRule.onNodeWithText("Today's Study Load").fetchSemanticsNode().boundsInRoot
        val startBtnBounds = composeRule.onNodeWithText("Start Review Session").fetchSemanticsNode().boundsInRoot
        val dueTodayHeaderBounds = composeRule.onNode(hasText("Due Today (", substring = true)).fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Tabletop top pane (${topPaneBounds.bottom} / button ${startBtnBounds.bottom}) must stay above horizontal hinge ($hingeTopPx)",
            topPaneBounds.bottom <= hingeTopPx + 2f && startBtnBounds.bottom <= hingeTopPx + 2f && heroCardBounds.top >= 0f
        )
        assertTrue(
            "Tabletop bottom pane (${bottomPaneBounds.top} / header ${dueTodayHeaderBounds.top}) must stay below horizontal hinge ($hingeBottomPx)",
            bottomPaneBounds.top >= hingeBottomPx - 2f && dueTodayHeaderBounds.top >= hingeBottomPx - 2f
        )
        saveCapturedScreenshot("10_foldable_tabletop_720x840_home.png")
    }

    @Test
    fun testCameraCutoutWindowInsetsKeepNavigationAndActionsClear() {
        val vm = createSeededViewModel()
        val cutoutPxLeft = 140
        val cutoutPxTop = 90
        val customInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, cutoutPxTop, 0, 0))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(cutoutPxLeft, cutoutPxTop, 0, 0))
            .setDisplayCutout(
                DisplayCutoutCompat(
                    AndroidRect(cutoutPxLeft, cutoutPxTop, 0, 0),
                    listOf(AndroidRect(0, 0, cutoutPxLeft, 300))
                )
            )
            .build()

        lateinit var capturedLocalView: View
        composeRule.setContent {
            val localView = LocalView.current
            capturedLocalView = localView
            DisposableEffect(localView) {
                val parent = localView.parent as? View
                if (parent != null) {
                    ViewCompat.setOnApplyWindowInsetsListener(parent) { _, _ ->
                        ViewCompat.dispatchApplyWindowInsets(localView, customInsets)
                        customInsets
                    }
                }
                onDispose {
                    if (parent != null) {
                        ViewCompat.setOnApplyWindowInsetsListener(parent, null)
                    }
                }
            }
            LaunchedEffect(localView) {
                ViewCompat.dispatchApplyWindowInsets(localView, customInsets)
            }
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(760.dp, 380.dp))
            ) {
                SpacedRepAppRoot(viewModel = vm, initialCompletedOnboarding = true)
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            ViewCompat.dispatchApplyWindowInsets(capturedLocalView, customInsets)
        }
        composeRule.waitForIdle()

        val homeRailBounds = composeRule.onNodeWithTag("nav_rail_home").fetchSemanticsNode().boundsInRoot
        val calendarBtnBounds = composeRule.onNodeWithContentDescription("Open Review Calendar").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Start NavigationRail item (${homeRailBounds.left}) must clear left camera cutout ($cutoutPxLeft)",
            homeRailBounds.left >= cutoutPxLeft - 2f
        )
        assertTrue(
            "TopAppBar Calendar action (${calendarBtnBounds.top}) must clear top status/cutout ($cutoutPxTop)",
            calendarBtnBounds.top >= cutoutPxTop - 2f
        )
        saveCapturedScreenshot("11_cutout_landscape_rail_clear.png")
    }

    private fun createSeededViewModel(): TasksViewModel {
        val now = System.currentTimeMillis()
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val topicsFlow = MutableStateFlow(
            listOf(
                Topic(
                    id = "t1", name = "Dijkstra's Shortest Path", project = "Algorithms",
                    stability = 8.4, difficulty = 4.2, scheduledDays = 8, state = State.REVIEW,
                    reviewCount = 3, nextPracticeDate = now - 2 * dayMs
                ),
                Topic(
                    id = "t2", name = "Brachial Plexus Branches", project = "Anatomy",
                    stability = 3.2, difficulty = 5.1, scheduledDays = 3, state = State.REVIEW,
                    reviewCount = 2, nextPracticeDate = now
                ),
                Topic(
                    id = "t3", name = "Ultra Vires Doctrine", project = "Company Law",
                    stability = 26.0, difficulty = 3.1, scheduledDays = 28, state = State.REVIEW,
                    reviewCount = 6, nextPracticeDate = now + 10 * dayMs
                )
            )
        )
        val logsFlow = MutableStateFlow(
            listOf(
                ReviewLogEntity(taskId = "t1", project = "Algorithms", rating = 3, stability = 3.2, difficulty = 4.8, scheduledDays = 3, reviewDate = now - 4 * dayMs),
                ReviewLogEntity(taskId = "t2", project = "Anatomy", rating = 4, stability = 5.4, difficulty = 3.9, scheduledDays = 6, reviewDate = now - dayMs),
                ReviewLogEntity(taskId = "t3", project = "Company Law", rating = 3, stability = 26.0, difficulty = 3.1, scheduledDays = 28, reviewDate = now - 2 * 60 * 60 * 1000L)
            )
        )
        val notifFlow = MutableStateFlow(
            NotificationSettings(
                topicReminders = CategoryNotificationConfig(
                    enabled = true,
                    sound = NotificationSoundOption.SOFT_BELL,
                    vibrationEnabled = true,
                    importance = NotificationImportanceLevel.HIGH,
                    hour = 8,
                    minute = 30
                )
            )
        )

        val topicRepo = object : TopicRepository {
            override fun getAllTopics() = topicsFlow
            override fun getDueTopics() = MutableStateFlow(topicsFlow.value.take(2))
            override fun getAllReviewLogs() = logsFlow
            override fun getLogsForTopic(topicId: String) = MutableStateFlow(logsFlow.value.filter { it.taskId == topicId })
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
            val a = MutableStateFlow(AppearanceSettings())
            override val appearanceFlow = a
            override suspend fun updatePreset(preset: ThemePreset) { a.value = a.value.copy(themePreset = preset) }
            override suspend fun updateThemeMode(mode: ThemeMode) { a.value = a.value.copy(themeMode = mode) }
            override suspend fun updateAccent(accent: AccentColorOption) {}
            override suspend fun updateDynamicColor(enabled: Boolean) {}
            override suspend fun updateFontSize(option: FontSizeOption) {}
            override suspend fun updateLayoutDensity(density: LayoutDensity) {}
            override suspend fun updateReducedAnimations(enabled: Boolean) {}
            override suspend fun updateHapticFeedback(enabled: Boolean) {}
            override suspend fun restoreDefaults() {}
        }

        val notifRepo = object : NotificationSettingsRepository {
            override val settingsFlow = notifFlow
            override suspend fun getSettings() = notifFlow.value
            override suspend fun updateCategoryConfig(category: NotificationCategory, config: CategoryNotificationConfig) {}
            override suspend fun clearAll() {}
        }

        return TasksViewModel(topicRepo, settingsRepo, appearanceRepo, notifRepo)
    }
}
