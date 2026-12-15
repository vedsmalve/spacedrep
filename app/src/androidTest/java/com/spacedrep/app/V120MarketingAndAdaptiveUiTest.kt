package com.spacedrep.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spacedrep.app.core.algorithm.FsrsEngine
import com.spacedrep.app.core.algorithm.Rating
import com.spacedrep.app.core.algorithm.State
import com.spacedrep.app.core.localization.SupportedLanguages
import com.spacedrep.app.core.theme.FoldingFeatureInfo
import com.spacedrep.app.core.theme.ProvideSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.SpacedRepTheme
import com.spacedrep.app.data.local.dao.CalendarDayCount
import com.spacedrep.app.data.local.entity.ReviewLogEntity
import com.spacedrep.app.data.preferences.LanguagePreferences
import com.spacedrep.app.data.preferences.LanguageRepository
import com.spacedrep.app.data.preferences.OnboardingTourPreferences
import com.spacedrep.app.data.preferences.OnboardingTourRepository
import com.spacedrep.app.domain.model.*
import com.spacedrep.app.domain.repository.*
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.ConfidenceRatingSheetContent
import com.spacedrep.app.presentation.screens.help.HelpGuideScreen
import com.spacedrep.app.presentation.screens.language.LanguagePickerScreen
import com.spacedrep.app.service.widget.WidgetDueCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class V120MarketingAndAdaptiveUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun savePng(filename: String, bitmap: Bitmap) {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SpacedRepV120")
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
        val dir = File(context.getExternalFilesDir(null), "v120_screenshots")
        if (!dir.exists()) dir.mkdirs()
        FileOutputStream(File(dir, filename)).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    private fun captureCompose(filename: String, preferLastRoot: Boolean = false) {
        val roots = composeRule.onAllNodes(isRoot())
        val node = if (preferLastRoot) roots.onLast() else roots.onFirst()
        savePng(filename, node.captureToImage().asAndroidBitmap())
    }

    @Test
    fun verifyNarrow360dpMultiLanguageFontScale130AndRtlMirroring() {
        val locales = listOf("en", "hi", "mr", "ta", "ml", "de", "ur")
        val vm = createRichDemoViewModel()
        var activeTag by mutableStateOf("en")

        composeRule.setContent {
            val baseCtx = LocalContext.current
            val registryOwner = LocalActivityResultRegistryOwner.current
            val config = android.content.res.Configuration(baseCtx.resources.configuration)
            val locale = Locale.forLanguageTag(activeTag)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            val locCtx = baseCtx.createConfigurationContext(config)
            val isRtl = SupportedLanguages.isRtl(activeTag)

            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides checkNotNull(registryOwner),
                LocalContext provides locCtx,
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                DeviceConfigurationOverride(
                    DeviceConfigurationOverride.ForcedSize(DpSize(360.dp, 720.dp)) then
                        DeviceConfigurationOverride.FontScale(1.3f) then
                        DeviceConfigurationOverride.DarkMode(false)
                ) {
                    SpacedRepAppRoot(viewModel = vm, initialCompletedOnboarding = true)
                }
            }
        }

        locales.forEach { tag ->
            composeRule.runOnIdle {
                vm.selectLanguage(tag, applyToAppCompat = false)
            }
            activeTag = tag
            composeRule.waitForIdle()
            val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
            assertTrue("Root width invalid for $tag", rootBounds.width > 0f)

            if (tag == "ur") {
                val navHomeBounds = composeRule.onNodeWithTag("nav_bar_home").fetchSemanticsNode().boundsInRoot
                val navSettingsBounds = composeRule.onNodeWithTag("nav_bar_settings").fetchSemanticsNode().boundsInRoot
                assertTrue(
                    "Urdu RTL should mirror Home (${navHomeBounds.left}) to the right of Settings (${navSettingsBounds.left})",
                    navHomeBounds.left > navSettingsBounds.left
                )
            }
        }
    }

    @Test
    fun captureWidgetPreview() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val now = today.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        val demoTopics = createRichDemoTopics(now, dayMs)
        val baseCtx = ApplicationProvider.getApplicationContext<Context>()
        val summary = WidgetDueCalculator.calculate(demoTopics)

        val inflated = LayoutInflater.from(baseCtx).inflate(R.layout.widget_due_reviews, null)
        inflated.findViewById<TextView>(R.id.widget_date_label).text =
            LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        inflated.findViewById<TextView>(R.id.widget_total_badge).text =
            baseCtx.getString(R.string.widget_total_due_fmt, summary.totalDueCount)

        val listHolder = LinearLayout(baseCtx).apply { orientation = LinearLayout.VERTICAL }
        summary.projectCounts.take(4).forEachIndexed { idx, proj ->
            val row = LayoutInflater.from(baseCtx).inflate(R.layout.widget_due_project_item, listHolder, false)
            row.findViewById<TextView>(R.id.widget_item_project).text = proj.displayName
            row.findViewById<TextView>(R.id.widget_item_count).text = proj.dueCount.toString()
            if (idx > 0) {
                (row.layoutParams as LinearLayout.LayoutParams).topMargin = 16
            }
            listHolder.addView(row)
        }
        val frame = inflated.findViewById<android.view.ViewGroup>(R.id.widget_root)
        val listView = inflated.findViewById<View>(R.id.widget_project_list)
        val listIdx = frame.indexOfChild(listView)
        frame.removeViewAt(listIdx)
        frame.addView(listHolder, listIdx, listView.layoutParams)

        val wSpec = View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(760, View.MeasureSpec.EXACTLY)
        inflated.measure(wSpec, hSpec)
        inflated.layout(0, 0, inflated.measuredWidth, inflated.measuredHeight)
        val widgetBmp = Bitmap.createBitmap(inflated.measuredWidth, inflated.measuredHeight, Bitmap.Config.ARGB_8888)
        inflated.draw(Canvas(widgetBmp))
        savePng("v120_widget_due_reviews.png", widgetBmp)
    }

    @Test
    fun capturePhoneMarketingScreenshots() {
        runDeviceCapture(prefix = "phone", size = DpSize(412.dp, 892.dp), folding = null)
    }

    @Test
    fun captureTabletMarketingScreenshots() {
        runDeviceCapture(prefix = "tablet", size = DpSize(1280.dp, 800.dp), folding = null)
    }

    @Test
    fun captureFoldableMarketingScreenshots() {
        runDeviceCapture(
            prefix = "foldable",
            size = DpSize(736.dp, 883.dp),
            folding = FoldingFeatureInfo(
                isHalfOpened = false,
                isHorizontal = false,
                isSeparating = true,
                boundsDp = DpRect(366.dp, 0.dp, 370.dp, 883.dp)
            )
        )
    }

    private fun runDeviceCapture(
        prefix: String,
        size: DpSize,
        folding: FoldingFeatureInfo?
    ) {
        val vm = createRichDemoViewModel(showTour = false)
        // scene: 0 = Main App, 1 = Help Guide, 2 = 32-Language Picker
        var scene by mutableIntStateOf(0)

        composeRule.setContent {
            when (scene) {
                0 -> DeviceConfigurationOverride(
                    DeviceConfigurationOverride.ForcedSize(size) then
                        DeviceConfigurationOverride.DarkMode(true)
                ) {
                    SpacedRepAppRoot(
                        viewModel = vm,
                        initialCompletedOnboarding = true,
                        forcedFoldingFeature = folding
                    )
                }
                1 -> DeviceConfigurationOverride(
                    DeviceConfigurationOverride.ForcedSize(size) then
                        DeviceConfigurationOverride.DarkMode(false)
                ) {
                    SpacedRepTheme {
                        ProvideSpacedRepAdaptiveInfo(forcedFoldingFeature = folding) {
                            HelpGuideScreen(onReplayTour = {}, onBack = {})
                        }
                    }
                }
                2 -> DeviceConfigurationOverride(
                    DeviceConfigurationOverride.ForcedSize(size) then
                        DeviceConfigurationOverride.DarkMode(false)
                ) {
                    SpacedRepTheme {
                        ProvideSpacedRepAdaptiveInfo(forcedFoldingFeature = folding) {
                            LanguagePickerScreen(
                                currentLanguageTag = "hi",
                                isFirstLaunch = true,
                                onSelectLanguage = {}
                            )
                        }
                    }
                }
                else -> DeviceConfigurationOverride(
                    DeviceConfigurationOverride.ForcedSize(size) then
                        DeviceConfigurationOverride.DarkMode(true)
                ) {
                    val zone = ZoneId.systemDefault()
                    val now = LocalDate.now(zone).atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
                    val sampleTopic = createRichDemoTopics(now, TimeUnit.DAYS.toMillis(1)).first()
                    Box(modifier = Modifier.fillMaxSize()) {
                        SpacedRepAppRoot(
                            viewModel = vm,
                            initialCompletedOnboarding = true,
                            forcedFoldingFeature = folding
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f))
                        )
                        SpacedRepTheme {
                            ProvideSpacedRepAdaptiveInfo(forcedFoldingFeature = folding) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .widthIn(max = 640.dp),
                                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 4.dp
                                ) {
                                    ConfidenceRatingSheetContent(
                                        topic = sampleTopic,
                                        targetRetention = 0.9,
                                        maxInterval = 365,
                                        fsrsEngine = FsrsEngine(),
                                        onRatingSelected = {},
                                        onDismiss = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 01: Home
        composeRule.waitForIdle()
        captureCompose("${prefix}_01_home.png")

        // 02: Rating Sheet rendered directly inside ForcedSize window
        scene = 3
        composeRule.waitForIdle()
        captureCompose("${prefix}_02_rating.png")

        // Back to Main App for Topics & Analytics tabs
        scene = 0
        composeRule.waitForIdle()

        // 03: Topics tab
        val topicsTag = if (size.width >= 600.dp) "nav_rail_topics" else "nav_bar_topics"
        composeRule.onNodeWithTag(topicsTag).performClick()
        composeRule.waitForIdle()
        captureCompose("${prefix}_03_topics.png")

        // 04: Analytics tab
        val analyticsTag = if (size.width >= 600.dp) "nav_rail_analytics" else "nav_bar_analytics"
        composeRule.onNodeWithTag(analyticsTag).performClick()
        composeRule.waitForIdle()
        captureCompose("${prefix}_04_analytics.png")

        // 05: Help & User Guide
        scene = 1
        composeRule.waitForIdle()
        captureCompose("${prefix}_05_help_guide.png")

        // 06: 32-Language Picker
        scene = 2
        composeRule.waitForIdle()
        captureCompose("${prefix}_06_languages.png")
    }

    private fun createRichDemoTopics(now: Long, dayMs: Long): List<Topic> = buildList {
        // Polity (5 due)
        add(Topic(id = "p1", name = "Fundamental Rights (Art. 12–35)", project = "Polity", notes = "Part III enforceable writs", stability = 12.4, difficulty = 4.1, scheduledDays = 12, state = State.REVIEW, reviewCount = 5, nextPracticeDate = now))
        add(Topic(id = "p2", name = "Emergency Provisions (Art. 352–360)", project = "Polity", notes = "National, President's Rule, Financial", stability = 2.1, difficulty = 7.8, scheduledDays = 2, state = State.RELEARNING, reviewCount = 4, nextPracticeDate = now - 2 * dayMs))
        add(Topic(id = "p3", name = "Directive Principles (DPSP)", project = "Polity", stability = 5.5, difficulty = 5.2, scheduledDays = 6, state = State.REVIEW, reviewCount = 3, nextPracticeDate = now - dayMs))
        add(Topic(id = "p4", name = "Parliamentary Committees", project = "Polity", stability = 1.0, difficulty = 6.2, scheduledDays = 1, state = State.LEARNING, reviewCount = 1, nextPracticeDate = now))
        add(Topic(id = "p5", name = "Constitutional Amendments", project = "Polity", stability = 0.0, difficulty = 5.0, scheduledDays = 0, state = State.NEW, reviewCount = 0, nextPracticeDate = now))

        // Science (9 due for strong realistic project grouping)
        for (i in 1..9) {
            add(
                Topic(
                    id = "s$i",
                    name = listOf(
                        "Photosynthesis & Calvin Cycle", "CRISPR-Cas9 Gene Editing", "Newtonian Fluid Mechanics",
                        "Thermodynamic Entropy", "mRNA Translation Machinery", "Mitochondrial ATP Synthase",
                        "Electromagnetic Induction", "Doppler Effect in Optics", "Quantum Tunneling Basics"
                    )[i - 1],
                    project = "Science",
                    stability = (i * 2.5),
                    difficulty = 3.5 + (i % 4),
                    scheduledDays = if (i % 3 == 0) 8 else 2,
                    state = if (i % 2 == 0) State.REVIEW else State.LEARNING,
                    reviewCount = i % 4 + 1,
                    nextPracticeDate = now - (i % 3) * dayMs
                )
            )
        }

        // Economy (3 due)
        add(Topic(id = "e1", name = "Monetary Policy Committee", project = "Economy", notes = "Repo, Reverse Repo & CPI", stability = 15.0, difficulty = 4.3, scheduledDays = 15, state = State.REVIEW, reviewCount = 4, nextPracticeDate = now - 5 * dayMs))
        add(Topic(id = "e2", name = "Fiscal Deficit & FRBM Act", project = "Economy", stability = 3.4, difficulty = 6.7, scheduledDays = 3, state = State.RELEARNING, reviewCount = 3, nextPracticeDate = now))
        add(Topic(id = "e3", name = "Balance of Payments", project = "Economy", stability = 9.2, difficulty = 4.9, scheduledDays = 9, state = State.REVIEW, reviewCount = 2, nextPracticeDate = now))

        // Mastered future topics (History & Ethics)
        add(Topic(id = "h1", name = "Indus Valley Town Planning", project = "History", stability = 42.0, difficulty = 2.8, scheduledDays = 35, state = State.REVIEW, reviewCount = 7, nextPracticeDate = now + 2 * dayMs, createdAt = now - 40 * dayMs))
        add(Topic(id = "h2", name = "Ashoka's Major Rock Edicts", project = "History", stability = 34.0, difficulty = 3.2, scheduledDays = 28, state = State.REVIEW, reviewCount = 6, nextPracticeDate = now + 4 * dayMs, createdAt = now - 35 * dayMs))
        add(Topic(id = "et1", name = "Aristotelian Virtue Ethics", project = "Ethics", stability = 28.0, difficulty = 3.0, scheduledDays = 24, state = State.REVIEW, reviewCount = 5, nextPracticeDate = now + 1 * dayMs, createdAt = now - 20 * dayMs))
    }

    private fun createRichDemoViewModel(showTour: Boolean = false): TasksViewModel {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val now = today.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()

        val topics = createRichDemoTopics(now, dayMs)

        val logs = buildList {
            for (d in 0..85) {
                val dayTime = today.minusDays(d.toLong()).atTime(8 + (d % 12), 15).atZone(zone).toInstant().toEpochMilli()
                val reviewsThisDay = if (d % 4 == 0) 2 else if (d % 7 != 0) 1 else 0
                for (r in 0 until reviewsThisDay) {
                    val target = topics[(d + r) % topics.size]
                    val rating = when {
                        d % 9 == 0 -> Rating.AGAIN.value
                        d % 5 == 0 -> Rating.HARD.value
                        d % 3 == 0 -> Rating.EASY.value
                        else -> Rating.GOOD.value
                    }
                    add(
                        ReviewLogEntity(
                            taskId = target.id,
                            project = target.project,
                            rating = rating,
                            stability = 8.0 + (d % 25),
                            difficulty = 4.5,
                            elapsedDays = when (d % 4) { 0 -> 2; 1 -> 6; 2 -> 18; else -> 34 },
                            scheduledDays = when (d % 4) { 0 -> 3; 1 -> 8; 2 -> 21; else -> 35 },
                            reviewDate = dayTime + r * 8 * 60_000L
                        )
                    )
                }
            }
        }

        val topicsFlow = MutableStateFlow(topics)
        val logsFlow = MutableStateFlow(logs)

        val topicRepo = object : TopicRepository {
            override fun getAllTopics() = topicsFlow
            override fun getDueTopics() = MutableStateFlow(topics.filter { it.nextPracticeDate <= now })
            override fun getAllReviewLogs() = logsFlow
            override fun getLogsForTopic(topicId: String) = MutableStateFlow(logs.filter { it.taskId == topicId })
            override fun getDistinctProjects() = MutableStateFlow(listOf("Polity", "Science", "Economy", "History", "Ethics"))
            override fun getCalendarDueCounts(): Flow<List<CalendarDayCount>> =
                MutableStateFlow(listOf(CalendarDayCount(today.toString(), 6)))
            override suspend fun getTopicById(id: String) = topics.find { it.id == id }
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
            override suspend fun getDueCount() = topics.count { it.nextPracticeDate <= now }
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

        val tourRepo = object : OnboardingTourRepository {
            val st = MutableStateFlow(OnboardingTourPreferences(hasCompletedOrSkippedTour = !showTour, initialized = true))
            override val tourPreferencesFlow = st
            override suspend fun getTourPreferences() = st.value
            override suspend fun markTourCompleted() { st.value = OnboardingTourPreferences(true, true) }
            override suspend fun markTourSkipped() { st.value = OnboardingTourPreferences(true, true) }
            override suspend fun initializeForExistingInstallIfNeeded(isExistingUser: Boolean) {}
        }

        val langRepo = object : LanguageRepository {
            val st = MutableStateFlow(LanguagePreferences("en", hasCompletedLanguageSelection = true))
            override val preferencesFlow = st
            override suspend fun getPreferences() = st.value
            override suspend fun selectLanguage(tag: String, applyToAppCompat: Boolean) {
                st.value = LanguagePreferences(tag, true)
            }
            override suspend fun markLanguageSelectionCompletedIfExistingUser(isExistingUser: Boolean, fallbackTag: String) {}
        }

        return TasksViewModel(
            topicRepository = topicRepo,
            settingsRepository = settingsRepo,
            appearanceRepository = appearanceRepo,
            languageRepository = langRepo,
            onboardingTourRepository = tourRepo
        )
    }
}
