package com.spacedrep.app.service.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.spacedrep.app.core.localization.SupportedLanguages
import com.spacedrep.app.data.local.AppDatabase
import com.spacedrep.app.domain.model.Topic
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.TimeUnit

object SpacedRepWidgetUpdater {

    private const val PREF_WIDGET = "spacedrep_widget_meta"
    private const val KEY_LAST_DATE = "last_widget_date"
    private const val WORK_NAME = "SpacedRepWidgetRefreshWork"

    fun recordRenderedDate(context: Context, dateIso: String) {
        context.getSharedPreferences(PREF_WIDGET, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_DATE, dateIso)
            .apply()
    }

    fun getLastRenderedDate(context: Context): String? {
        return context.getSharedPreferences(PREF_WIDGET, Context.MODE_PRIVATE)
            .getString(KEY_LAST_DATE, null)
    }

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val component = ComponentName(appContext, SpacedRepDueWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        manager.notifyAppWidgetViewDataChanged(ids, com.spacedrep.app.R.id.widget_project_list)
        SpacedRepDueWidgetProvider.updateWidgets(appContext, manager, ids)
    }

    fun refreshIfDateRolledOver(context: Context): Boolean {
        val today = LocalDate.now(ZoneId.systemDefault())
        val last = getLastRenderedDate(context)
        if (WidgetDueCalculator.hasDateRolledOver(last, today)) {
            refreshAllWidgets(context)
            return true
        }
        return false
    }

    fun schedulePeriodicRefresh(context: Context) {
        val work = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(1, TimeUnit.HOURS).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            work
        )
    }

    fun loadCurrentSummaryBlocking(context: Context, localizedContext: Context): WidgetDueSummary {
        val dao = AppDatabase.getInstance(context.applicationContext).topicDao()
        val topics = runBlocking { dao.getAllTopicsList().map { Topic.fromEntity(it) } }
        val fallbackLabel = localizedContext.getString(com.spacedrep.app.R.string.widget_project_uncategorized)
        return WidgetDueCalculator.calculate(
            topics = topics,
            defaultProjectLabel = fallbackLabel,
            zoneId = ZoneId.systemDefault(),
            todayLocal = LocalDate.now(ZoneId.systemDefault())
        )
    }

    fun createLocalizedContext(base: Context): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        val rawTag = if (!locales.isEmpty) {
            locales.toLanguageTags().substringBefore(',')
        } else {
            return base
        }
        val normalized = SupportedLanguages.normalizeTag(rawTag)
        val locale = Locale.forLanguageTag(normalized)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
