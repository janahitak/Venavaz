package com.venavaz.player.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.venavaz.player.AppContextHolder
import com.venavaz.player.service.PlaybackService
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Process-wide singleton ExoPlayer shared by PlaybackService and the UI.
 * Also maintains a MediaController connection to PlaybackService so Android
 * promotes it to a foreground MediaSessionService with media notification.
 */
object PlayerHolder {
    private val serviceConnected = AtomicBoolean(false)

    val player: ExoPlayer by lazy {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        ExoPlayer.Builder(AppContextHolder.context)
            .build()
            .apply {
                setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
                setHandleAudioBecomingNoisy(true)
                setWakeMode(C.WAKE_MODE_LOCAL)
            }
    }

    fun ensureServiceConnected(context: Context) {
        if (!serviceConnected.compareAndSet(false, true)) return
        val appCtx = context.applicationContext
        runCatching {
            val token = SessionToken(appCtx, ComponentName(appCtx, PlaybackService::class.java))
            MediaController.Builder(appCtx, token).buildAsync()
        }.onFailure {
            serviceConnected.set(false)
        }
    }
}
