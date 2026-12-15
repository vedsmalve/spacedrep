package com.spacedrep.app.service.notification

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.spacedrep.app.R
import com.spacedrep.app.domain.model.CategoryNotificationConfig
import com.spacedrep.app.domain.model.NotificationCategory
import com.spacedrep.app.domain.model.NotificationImportanceLevel
import com.spacedrep.app.domain.model.NotificationSoundOption
import com.spacedrep.app.presentation.localization.descriptionResId
import com.spacedrep.app.presentation.localization.labelResId

object NotificationChannelHelper {

    private const val GROUP_ID = "spacedrep_study_notifications"

    /**
     * Deterministic channel ID per (category, sound profile).
     * Note: On Android 8+ (minSdk 26), a notification channel's sound and importance cannot be
     * programmatically changed once created without deleting the channel. Mapping each sound option
     * to a dedicated channel avoids deleting/recreating existing channels (which would wipe user
     * system overrides) while ensuring selected in-app sounds take effect accurately.
     */
    fun channelIdFor(category: NotificationCategory, sound: NotificationSoundOption): String {
        return "spacedrep_${category.key}_${sound.key}"
    }

    fun resolveSoundUri(context: Context, sound: NotificationSoundOption): Uri? {
        return when (sound) {
            NotificationSoundOption.SILENT -> null
            NotificationSoundOption.DEFAULT -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> sound.rawResId?.let { resId ->
                Uri.parse("android.resource://${context.packageName}/$resId")
            }
        }
    }

    fun toAndroidImportance(
        level: NotificationImportanceLevel,
        sound: NotificationSoundOption
    ): Int {
        if (sound == NotificationSoundOption.SILENT && level == NotificationImportanceLevel.HIGH) {
            // Avoid interrupting user with high heads-up alert if explicitly muted
            return NotificationManager.IMPORTANCE_LOW
        }
        return when (level) {
            NotificationImportanceLevel.LOW -> NotificationManager.IMPORTANCE_LOW
            NotificationImportanceLevel.DEFAULT -> NotificationManager.IMPORTANCE_DEFAULT
            NotificationImportanceLevel.HIGH -> NotificationManager.IMPORTANCE_HIGH
        }
    }

    fun toCompatPriority(level: NotificationImportanceLevel): Int = when (level) {
        NotificationImportanceLevel.LOW -> NotificationCompat.PRIORITY_LOW
        NotificationImportanceLevel.DEFAULT -> NotificationCompat.PRIORITY_DEFAULT
        NotificationImportanceLevel.HIGH -> NotificationCompat.PRIORITY_HIGH
    }

    fun ensureChannel(
        context: Context,
        category: NotificationCategory,
        config: CategoryNotificationConfig,
        soundOverride: NotificationSoundOption = config.sound
    ): String {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = channelIdFor(category, soundOverride)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val group = NotificationChannelGroup(GROUP_ID, context.getString(R.string.notif_group_name))
            manager.createNotificationChannelGroup(group)

            // Only create if not already present — never delete & recreate existing user-configured channels
            if (manager.getNotificationChannel(channelId) == null) {
                val importance = toAndroidImportance(config.importance, soundOverride)
                val catTitle = context.getString(category.labelResId)
                val soundTitle = context.getString(soundOverride.labelResId)
                val channel = NotificationChannel(
                    channelId,
                    context.getString(R.string.notif_channel_title_fmt, catTitle, soundTitle),
                    importance
                ).apply {
                    description = context.getString(category.descriptionResId)
                    setGroup(GROUP_ID)
                    enableVibration(soundOverride != NotificationSoundOption.SILENT && config.vibrationEnabled)
                    if (soundOverride == NotificationSoundOption.SILENT) {
                        setSound(null, null)
                    } else {
                        val soundUri = resolveSoundUri(context, soundOverride)
                        val attrs = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        setSound(soundUri, attrs)
                    }
                }
                manager.createNotificationChannel(channel)
            }
        }
        return channelId
    }

    fun isChannelBlockedOrSilenced(
        context: Context,
        category: NotificationCategory,
        sound: NotificationSoundOption
    ): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = manager.getNotificationChannel(channelIdFor(category, sound)) ?: return false
            return existing.importance == NotificationManager.IMPORTANCE_NONE
        }
        return false
    }

    fun openSystemChannelSettings(
        context: Context,
        category: NotificationCategory,
        config: CategoryNotificationConfig
    ) {
        val channelId = ensureChannel(context, category, config)
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
