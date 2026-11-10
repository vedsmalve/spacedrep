package com.spacedrep.app.service.notification

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import com.spacedrep.app.domain.model.NotificationSoundOption

class SoundPreviewPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null

    fun playPreview(option: NotificationSoundOption) {
        stop()

        when (option) {
            NotificationSoundOption.SILENT -> {
                // Silent option plays no sound by design
                return
            }
            NotificationSoundOption.DEFAULT -> {
                try {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (uri != null) {
                        val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
                        activeRingtone = ringtone
                        ringtone?.play()
                    }
                } catch (_: Exception) {
                    // Fail gracefully if device has no default ringtone provider
                }
            }
            else -> {
                val resId = option.rawResId ?: return
                try {
                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        val uri = Uri.parse("android.resource://${context.packageName}/$resId")
                        setDataSource(context.applicationContext, uri)
                        setOnCompletionListener { mp ->
                            mp.release()
                            if (mediaPlayer === mp) {
                                mediaPlayer = null
                            }
                        }
                        prepare()
                        start()
                    }
                    mediaPlayer = player
                } catch (_: Exception) {
                    stop()
                }
            }
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }

        try {
            activeRingtone?.stop()
        } catch (_: Exception) {
        } finally {
            activeRingtone = null
        }
    }
}
