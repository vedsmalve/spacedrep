package com.spacedrep.app.service.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spacedrep.app.MainActivity
import com.spacedrep.app.R
import com.spacedrep.app.data.local.AppDatabase
import com.spacedrep.app.data.preferences.NotificationPreferencesRepository
import com.spacedrep.app.data.repository.TopicRepositoryImpl
import com.spacedrep.app.domain.model.CategoryNotificationConfig
import com.spacedrep.app.domain.model.NotificationCategory
import com.spacedrep.app.domain.model.NotificationSoundOption
import com.spacedrep.app.domain.model.Topic
import com.spacedrep.app.presentation.localization.labelResId
import com.spacedrep.app.service.widget.SpacedRepWidgetUpdater
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

private object NotificationDeduplicator {
    private const val PREF_NAME = "spacedrep_notif_dedup"

    fun shouldSendToday(context: Context, key: String): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val todayStr = LocalDate.now().toString()
        val lastSent = prefs.getString(key, null)
        return lastSent != todayStr
    }

    fun markSentToday(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(key, LocalDate.now().toString()).apply()
    }
}

private fun buildLaunchIntent(context: Context, requestCode: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal fun dispatchCategoryNotification(
    context: Context,
    notificationId: Int,
    category: NotificationCategory,
    config: CategoryNotificationConfig,
    title: String,
    body: String,
    soundOverride: NotificationSoundOption = config.sound
) {
    val channelId = NotificationChannelHelper.ensureChannel(
        context = context,
        category = category,
        config = config,
        soundOverride = soundOverride
    )

    val builder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_stat_spacedrep)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationChannelHelper.toCompatPriority(config.importance))
        .setContentIntent(buildLaunchIntent(context, notificationId))
        .setAutoCancel(true)

    if (soundOverride == NotificationSoundOption.SILENT) {
        builder.setSilent(true)
    }
    if (!config.vibrationEnabled) {
        builder.setVibrate(longArrayOf(0L))
    }

    try {
        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    } catch (_: SecurityException) {
        // Notification permission denied or revoked on Android 13+
    }
}

/**
 * Daily Study Summary worker (morning digest).
 */
class DailyReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val DAILY_SUMMARY_NOTIF_ID = 1001
        const val GENERAL_STUDY_NOTIF_ID = 1002
        const val TOPIC_DEFAULT_NOTIF_ID = 1003

        fun scheduleDailyReminder(context: Context, hour: Int = 9, minute: Int = 0) {
            val defaults = com.spacedrep.app.domain.model.NotificationSettings()
            ReminderScheduler.applySettingsSchedule(
                context,
                defaults.copy(
                    dailySummary = defaults.dailySummary.copy(
                        enabled = true,
                        hour = hour,
                        minute = minute
                    )
                )
            )
        }

        fun cancelDailyReminder(context: Context) {
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork(ReminderScheduler.WORK_DAILY_SUMMARY)
        }

        fun sendTestNotification(
            context: Context,
            category: NotificationCategory,
            config: CategoryNotificationConfig,
            customSoundOverride: NotificationSoundOption = config.sound
        ) {
            val locCtx = SpacedRepWidgetUpdater.createLocalizedContext(context)
            val soundName = locCtx.getString(customSoundOverride.labelResId)
            val (notifId, title, body) = when (category) {
                NotificationCategory.DAILY_SUMMARY -> Triple(
                    DAILY_SUMMARY_NOTIF_ID,
                    locCtx.getString(R.string.notif_test_daily_title),
                    locCtx.getString(R.string.notif_test_daily_body)
                )
                NotificationCategory.GENERAL -> Triple(
                    GENERAL_STUDY_NOTIF_ID,
                    locCtx.getString(R.string.notif_test_general_title),
                    locCtx.getString(R.string.notif_test_general_body)
                )
                NotificationCategory.TOPIC -> Triple(
                    TOPIC_DEFAULT_NOTIF_ID,
                    locCtx.getString(R.string.notif_test_topic_title),
                    locCtx.getString(R.string.notif_test_topic_body_fmt, soundName)
                )
            }
            dispatchCategoryNotification(
                context = locCtx,
                notificationId = notifId,
                category = category,
                config = config,
                title = title,
                body = body,
                soundOverride = customSoundOverride
            )
        }
    }

    override suspend fun doWork(): Result {
        val prefsRepo = NotificationPreferencesRepository(context)
        val settings = prefsRepo.getSettings()
        if (!settings.dailySummary.enabled) return Result.success()

        if (!NotificationDeduplicator.shouldSendToday(context, "daily_summary")) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(context)
        val dueTopics = TopicRepositoryImpl(db.topicDao(), db.reviewLogDao()).getDueTopics().first()
        if (dueTopics.isEmpty()) return Result.success()

        val locCtx = SpacedRepWidgetUpdater.createLocalizedContext(context)
        val startOfToday = LocalDate.now(ZoneId.systemDefault())
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val overdueCount = dueTopics.count { it.nextPracticeDate < startOfToday }

        val message = when {
            overdueCount > 0 && dueTopics.size > overdueCount ->
                locCtx.getString(R.string.notif_daily_due_overdue_fmt, dueTopics.size, overdueCount)
            overdueCount == 1 ->
                locCtx.getString(R.string.notif_daily_overdue_one)
            overdueCount > 1 ->
                locCtx.getString(R.string.notif_daily_overdue_many_fmt, overdueCount)
            dueTopics.size == 1 ->
                locCtx.getString(R.string.notif_daily_due_one)
            else ->
                locCtx.getString(R.string.notif_daily_due_many_fmt, dueTopics.size)
        }

        dispatchCategoryNotification(
            context = locCtx,
            notificationId = DAILY_SUMMARY_NOTIF_ID,
            category = NotificationCategory.DAILY_SUMMARY,
            config = settings.dailySummary,
            title = locCtx.getString(R.string.notif_daily_title),
            body = message
        )
        NotificationDeduplicator.markSentToday(context, "daily_summary")
        return Result.success()
    }
}

/**
 * General Study Reminder worker (habit & momentum nudge).
 */
class GeneralStudyWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val settings = NotificationPreferencesRepository(context).getSettings()
        if (!settings.generalStudy.enabled) return Result.success()

        if (!NotificationDeduplicator.shouldSendToday(context, "general_study")) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(context)
        val repo = TopicRepositoryImpl(db.topicDao(), db.reviewLogDao())
        val dueCount = repo.getDueCount()
        if (dueCount <= 0) return Result.success()

        val locCtx = SpacedRepWidgetUpdater.createLocalizedContext(context)
        val body = if (dueCount == 1) {
            locCtx.getString(R.string.notif_general_one)
        } else {
            locCtx.getString(R.string.notif_general_many_fmt, dueCount)
        }

        dispatchCategoryNotification(
            context = locCtx,
            notificationId = DailyReminderWorker.GENERAL_STUDY_NOTIF_ID,
            category = NotificationCategory.GENERAL,
            config = settings.generalStudy,
            title = locCtx.getString(R.string.notif_general_title),
            body = body
        )
        NotificationDeduplicator.markSentToday(context, "general_study")
        return Result.success()
    }
}

/**
 * Topic-Specific Reminders worker honoring per-topic toggles, custom times, and custom sound overrides.
 */
class TopicReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val settings = NotificationPreferencesRepository(context).getSettings()
        val categoryConfig = settings.topicReminders
        if (!categoryConfig.enabled) return Result.success()

        val db = AppDatabase.getInstance(context)
        val repo = TopicRepositoryImpl(db.topicDao(), db.reviewLogDao())
        val dueTopics: List<Topic> = repo.getDueTopics().first()
            .filter { it.topicReminderEnabled }

        if (dueTopics.isEmpty()) return Result.success()

        val locCtx = SpacedRepWidgetUpdater.createLocalizedContext(context)
        val nowTime = LocalTime.now()
        val nowMinutes = nowTime.hour * 60 + nowTime.minute

        // Group topics either by custom sound override or standard bucket so Android channels play reliably
        val readyTopics = dueTopics.filter { topic ->
            val dedupKey = "topic_${topic.id}"
            if (!NotificationDeduplicator.shouldSendToday(context, dedupKey)) {
                false
            } else if (topic.topicReminderHour != null && topic.topicReminderMinute != null) {
                val targetMinutes = topic.topicReminderHour * 60 + topic.topicReminderMinute
                // Fire if we are within or past the topic's scheduled minute today
                nowMinutes >= targetMinutes
            } else {
                true
            }
        }

        if (readyTopics.isEmpty()) return Result.success()

        // Topics with explicit per-topic sound overrides get individual channel-accurate alerts (capped at 4)
        val withCustomSound = readyTopics.filter { !it.topicReminderSound.isNullOrBlank() }
        val withDefaultSound = readyTopics.filter { it.topicReminderSound.isNullOrBlank() }

        withCustomSound.take(4).forEach { topic ->
            val soundOpt = NotificationSoundOption.fromKey(topic.topicReminderSound)
            val notifId = 2000 + (topic.id.hashCode() and 0x7FFF) % 5000
            dispatchCategoryNotification(
                context = locCtx,
                notificationId = notifId,
                category = NotificationCategory.TOPIC,
                config = categoryConfig,
                title = locCtx.getString(R.string.notif_topic_due_title_fmt, topic.name),
                body = topic.project?.let { locCtx.getString(R.string.notif_topic_body_proj_fmt, it) }
                    ?: locCtx.getString(R.string.notif_topic_body_default),
                soundOverride = soundOpt
            )
            NotificationDeduplicator.markSentToday(context, "topic_${topic.id}")
        }

        if (withDefaultSound.isNotEmpty()) {
            val firstTopic = withDefaultSound.first()
            val body = when {
                withDefaultSound.size == 1 -> {
                    firstTopic.project?.let {
                        locCtx.getString(R.string.notif_topic_time_proj_fmt, it, firstTopic.name)
                    } ?: locCtx.getString(R.string.notif_topic_time_default_fmt, firstTopic.name)
                }
                withDefaultSound.size == 2 -> {
                    locCtx.getString(R.string.notif_topic_other_one_fmt, firstTopic.name)
                }
                else -> {
                    locCtx.getString(R.string.notif_topic_other_many_fmt, firstTopic.name, withDefaultSound.size - 1)
                }
            }
            dispatchCategoryNotification(
                context = locCtx,
                notificationId = DailyReminderWorker.TOPIC_DEFAULT_NOTIF_ID,
                category = NotificationCategory.TOPIC,
                config = categoryConfig,
                title = if (withDefaultSound.size == 1) {
                    locCtx.getString(R.string.notif_topic_due_title_fmt, firstTopic.name)
                } else {
                    locCtx.getString(R.string.notif_topic_due_multi_title_fmt, withDefaultSound.size)
                },
                body = body,
                soundOverride = categoryConfig.sound
            )
            withDefaultSound.forEach { topic ->
                NotificationDeduplicator.markSentToday(context, "topic_${topic.id}")
            }
        }

        return Result.success()
    }
}
