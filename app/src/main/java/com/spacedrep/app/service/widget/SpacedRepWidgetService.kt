package com.spacedrep.app.service.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.spacedrep.app.R

class SpacedRepWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return DueProjectRemoteViewsFactory(applicationContext)
    }
}

private class DueProjectRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<ProjectDueCount> = emptyList()

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val localizedContext = SpacedRepWidgetUpdater.createLocalizedContext(context)
        val summary = SpacedRepWidgetUpdater.loadCurrentSummaryBlocking(context, localizedContext)
        SpacedRepWidgetUpdater.recordRenderedDate(context, summary.dateIso)
        items = summary.projectCounts
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews? {
        if (position !in items.indices) return null
        val item = items[position]
        val row = RemoteViews(context.packageName, R.layout.widget_due_project_item)
        row.setTextViewText(R.id.widget_item_project, item.displayName)
        row.setTextViewText(R.id.widget_item_count, item.dueCount.toString())

        val fillIn = Intent().apply {
            if (item.projectKey != null) {
                putExtra(SpacedRepDueWidgetProvider.EXTRA_WIDGET_PROJECT, item.projectKey)
            } else {
                putExtra(SpacedRepDueWidgetProvider.EXTRA_WIDGET_UNCATEGORIZED, true)
            }
        }
        row.setOnClickFillInIntent(R.id.widget_item_root, fillIn)
        return row
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
