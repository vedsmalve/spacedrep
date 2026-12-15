package com.spacedrep.app.service.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.spacedrep.app.MainActivity
import com.spacedrep.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class SpacedRepDueWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        SpacedRepWidgetUpdater.schedulePeriodicRefresh(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        SpacedRepWidgetUpdater.schedulePeriodicRefresh(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context.applicationContext, appWidgetManager, intArrayOf(appWidgetId))
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> {
                SpacedRepWidgetUpdater.refreshAllWidgets(context)
            }
        }
    }

    companion object {
        const val EXTRA_WIDGET_DESTINATION = "extra_widget_destination"
        const val EXTRA_WIDGET_PROJECT = "extra_widget_project"
        const val EXTRA_WIDGET_UNCATEGORIZED = "extra_widget_uncategorized"
        const val DEST_HOME = "home"
        const val DEST_PROJECT_DUE = "project_due"

        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val localizedContext = SpacedRepWidgetUpdater.createLocalizedContext(context)
            val summary = SpacedRepWidgetUpdater.loadCurrentSummaryBlocking(context, localizedContext)
            SpacedRepWidgetUpdater.recordRenderedDate(context, summary.dateIso)

            val locale = localizedContext.resources.configuration.locales[0] ?: Locale.getDefault()
            val formattedDate = LocalDate.parse(summary.dateIso)
                .format(DateTimeFormatter.ofPattern("EEE, MMM d", locale))

            for (appWidgetId in appWidgetIds) {
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                val isCompact = minWidth < 190 || minHeight < 105

                val views = if (isCompact) {
                    buildCompactRemoteViews(context, localizedContext, summary, appWidgetId)
                } else {
                    buildExpandedRemoteViews(context, localizedContext, summary, formattedDate, appWidgetId)
                }

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildHomePendingIntent(context: Context, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_WIDGET_DESTINATION, DEST_HOME)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildProjectPendingIntent(
            context: Context,
            requestCode: Int,
            projectKey: String?
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_WIDGET_DESTINATION, DEST_PROJECT_DUE)
                if (projectKey != null) {
                    putExtra(EXTRA_WIDGET_PROJECT, projectKey)
                } else {
                    putExtra(EXTRA_WIDGET_UNCATEGORIZED, true)
                }
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildCompactRemoteViews(
            context: Context,
            localizedContext: Context,
            summary: WidgetDueSummary,
            appWidgetId: Int
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_due_reviews_compact)
            views.setTextViewText(R.id.widget_title, localizedContext.getString(R.string.widget_todays_reviews))
            views.setTextViewText(R.id.widget_total_compact_count, summary.totalDueCount.toString())

            val homePi = buildHomePendingIntent(context, appWidgetId * 100 + 1)
            views.setOnClickPendingIntent(R.id.widget_header, homePi)

            if (summary.projectCounts.isEmpty()) {
                views.setViewVisibility(R.id.widget_compact_row_1, View.GONE)
                views.setViewVisibility(R.id.widget_compact_row_2, View.GONE)
                views.setViewVisibility(R.id.widget_compact_more, View.GONE)
                views.setViewVisibility(R.id.widget_compact_empty, View.VISIBLE)
                views.setTextViewText(R.id.widget_compact_empty, localizedContext.getString(R.string.widget_empty_subtitle))
                views.setOnClickPendingIntent(R.id.widget_compact_empty, homePi)
            } else {
                views.setViewVisibility(R.id.widget_compact_empty, View.GONE)
                val first = summary.projectCounts[0]
                views.setViewVisibility(R.id.widget_compact_row_1, View.VISIBLE)
                views.setTextViewText(R.id.widget_compact_name_1, first.displayName)
                views.setTextViewText(R.id.widget_compact_count_1, first.dueCount.toString())
                views.setOnClickPendingIntent(
                    R.id.widget_compact_row_1,
                    buildProjectPendingIntent(context, appWidgetId * 100 + 2, first.projectKey)
                )

                if (summary.projectCounts.size >= 2) {
                    val second = summary.projectCounts[1]
                    views.setViewVisibility(R.id.widget_compact_row_2, View.VISIBLE)
                    views.setTextViewText(R.id.widget_compact_name_2, second.displayName)
                    views.setTextViewText(R.id.widget_compact_count_2, second.dueCount.toString())
                    views.setOnClickPendingIntent(
                        R.id.widget_compact_row_2,
                        buildProjectPendingIntent(context, appWidgetId * 100 + 3, second.projectKey)
                    )
                } else {
                    views.setViewVisibility(R.id.widget_compact_row_2, View.GONE)
                }

                if (summary.projectCounts.size > 2) {
                    views.setViewVisibility(R.id.widget_compact_more, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_compact_more,
                        localizedContext.getString(R.string.widget_more_projects_fmt, summary.projectCounts.size - 2)
                    )
                    views.setOnClickPendingIntent(R.id.widget_compact_more, homePi)
                } else {
                    views.setViewVisibility(R.id.widget_compact_more, View.GONE)
                }
            }
            return views
        }

        private fun buildExpandedRemoteViews(
            context: Context,
            localizedContext: Context,
            summary: WidgetDueSummary,
            formattedDate: String,
            appWidgetId: Int
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_due_reviews)
            views.setTextViewText(R.id.widget_title, localizedContext.getString(R.string.widget_todays_reviews))
            views.setTextViewText(R.id.widget_date_label, formattedDate)
            views.setTextViewText(
                R.id.widget_total_badge,
                localizedContext.getString(R.string.widget_total_due_fmt, summary.totalDueCount)
            )

            val homePi = buildHomePendingIntent(context, appWidgetId * 100 + 1)
            views.setOnClickPendingIntent(R.id.widget_header, homePi)
            views.setOnClickPendingIntent(R.id.widget_empty_view, homePi)

            views.setTextViewText(R.id.widget_empty_title, localizedContext.getString(R.string.widget_empty_title))
            views.setTextViewText(R.id.widget_empty_subtitle, localizedContext.getString(R.string.widget_empty_subtitle))

            val serviceIntent = Intent(context, SpacedRepWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.widget_project_list, serviceIntent)
            views.setEmptyView(R.id.widget_project_list, R.id.widget_empty_view)

            val itemClickTemplate = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_WIDGET_DESTINATION, DEST_PROJECT_DUE)
            }
            val itemTemplatePendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 100 + 10,
                itemClickTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_project_list, itemTemplatePendingIntent)

            return views
        }
    }
}
