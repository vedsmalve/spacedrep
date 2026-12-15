package com.spacedrep.app.service.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class WidgetRefreshWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            SpacedRepWidgetUpdater.refreshAllWidgets(context.applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
