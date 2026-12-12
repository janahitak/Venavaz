package com.venavaz.player.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.venavaz.player.MainActivity
import com.venavaz.player.playback.PlayerHolder

/**
 * PlaybackService — MediaSessionService so BOTH audio and video keep playing
 * continuously even when the screen is fully off. Uses the shared PlayerHolder
 * ExoPlayer so the UI and service control the exact same player.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureAccessibleNotificationChannel()
        mediaSession = MediaSession.Builder(this, PlayerHolder.player)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()
    }

    private fun ensureAccessibleNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                "default_channel_id",
                "پخش رسانه وِناواز",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "کنترل پخش صوت و ویدیو در وِناواز"
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}
