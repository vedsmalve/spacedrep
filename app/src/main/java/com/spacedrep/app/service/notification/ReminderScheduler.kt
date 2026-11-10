package com.spacedrep.app.service.notification

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.spacedrep.app.data.local.AppDatabase
import com.spacedrep.app.data.preferences.NotificationPreferencesRepository
import com.spacedrep.app.data.repository.TopicRepositoryImpl
import com.spacedrep.app.domain.model.NotificationCategory
import com.spacedrep.app.domain.model.NotificationSettings
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    const val WORK_DAILY_SUMMARY = "SpacedRep_DailySummaryWork"
    const val WORK_GENERAL_STUDY = "SpacedRep_GeneralStudyWork"
    const val WORK_TOPIC_PERIODIC = "SpacedRep_TopicRemindersWork"
    const val WORK_TOPIC_CUSTOM_PREFIX = "SpacedRep_TopicCustom_"

    /**
     * Computes timezone- and DST-aware delay in milliseconds until the next local HH:MM occurrence.
     */
    fun computeInitialDelayMillis(
        hour: Int,
        minute: Int,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        var target = now.withHour(safeHour).withMinute(safeMinute).withSecond(0).withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(1_000L)
    }

    suspend fun rescheduleAll(context: Context) {
        val appContext = context.applicationContext
        val notifRepo = NotificationPreferencesRepository(appContext)
        val settings = notifRepo.getSettings()
        applySettingsSchedule(appContext, settings)
        scheduleCustomTopicReminders(appContext, settings)
    }

    fun applySettingsSchedule(context: Context, settings: NotificationSettings) {
        val workManager = WorkManager.getInstance(context.applicationContext)

        // 1. Daily Study Summary
        if (settings.dailySummary.enabled) {
            val delay = computeInitialDelayMillis(settings.dailySummary.hour, settings.dailySummary.minute)
            val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder().build())
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_DAILY_SUMMARY,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(WORK_DAILY_SUMMARY)
        }

        // 2. General Study Reminder
        if (settings.generalStudy.enabled) {
            val delay = computeInitialDelayMillis(settings.generalStudy.hour, settings.generalStudy.minute)
            val request = PeriodicWorkRequestBuilder<GeneralStudyWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder().build())
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_GENERAL_STUDY,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(WORK_GENERAL_STUDY)
        }

        // 3. Topic-Specific Reminders (scheduled daily window + custom topic triggers)
        if (settings.topicReminders.enabled) {
            val delay = computeInitialDelayMillis(settings.topicReminders.hour, settings.topicReminders.minute)
            val request = PeriodicWorkRequestBuilder<TopicReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder().build())
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_TOPIC_PERIODIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(WORK_TOPIC_PERIODIC)
        }
    }

    suspend fun scheduleCustomTopicReminders(
        context: Context,
        settings: NotificationSettings? = null
    ) {
        val appContext = context.applicationContext
        val notifSettings = settings ?: NotificationPreferencesRepository(appContext).getSettings()
        val workManager = WorkManager.getInstance(appContext)
        val db = AppDatabase.getInstance(appContext)
        val repo = TopicRepositoryImpl(db.topicDao(), db.reviewLogDao())
        val allTopics = repo.getAllTopics().first()

        // Reschedule distinct custom HH:MM windows defined on due/enabled topics
        val customTimes = if (notifSettings.topicReminders.enabled) {
            allTopics.filter {
                it.topicReminderEnabled && it.topicReminderHour != null && it.topicReminderMinute != null
            }.map { Pair(it.topicReminderHour!!, it.topicReminderMinute!!) }.distinct()
        } else {
            emptyList()
        }

        // Cancel old custom tags first cleanly, then enqueue active windows
        workManager.cancelAllWorkByTag("spacedrep_custom_topic_time")
        customTimes.forEach { (h, m) ->
            val delay = computeInitialDelayMillis(h, m)
            val request = OneTimeWorkRequestBuilder<TopicReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .addTag("spacedrep_custom_topic_time")
                .build()
            workManager.enqueueUniqueWork(
                "${WORK_TOPIC_CUSTOM_PREFIX}${h}_$m",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun updateCategoryAndSchedule(
        context: Context,
        category: NotificationCategory,
        settings: NotificationSettings
    ) {
        applySettingsSchedule(context, settings)
    }
}
