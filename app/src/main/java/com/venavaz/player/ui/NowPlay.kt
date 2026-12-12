package com.venavaz.player.ui

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.venavaz.player.AppContextHolder
import com.venavaz.player.playback.PlayerHolder

/**
 * Shared helper: ensure PlaybackService is connected, apply optional repeat/shuffle mode,
 * populate MediaMetadata titles for lock-screen/notification controls, and start playback.
 */
fun playQueueIf(
    state: PlayerUiState,
    items: List<QueueEntry>,
    startIndex: Int,
    repeatMode: Int? = null,
    onStarted: (() -> Unit)? = null
) {
    if (items.isEmpty()) return
    PlayerHolder.ensureServiceConnected(AppContextHolder.context)
    val start = startIndex.coerceIn(0, items.size - 1)
    state.setQueue(items, start)
    state.subtitleCues = emptyList()
    state.currentCue = null

    val player = PlayerHolder.player
    if (repeatMode != null) {
        state.repeatMode = repeatMode
        applyPlaybackRepeatMode(repeatMode)
    }

    val mediaItems = items.map {
        MediaItem.Builder()
            .setUri(it.uri)
            .setMediaId(it.id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(it.title)
                    .build()
            )
            .build()
    }
    player.setMediaItems(mediaItems, start, 0L)
    player.prepare()
    player.play()
    state.announce("در حال پخش ${items[start].title}")
    onStarted?.invoke()
}

fun applyPlaybackRepeatMode(mode: Int) {
    val p = PlayerHolder.player
    when (mode) {
        0 -> { p.repeatMode = Player.REPEAT_MODE_OFF; p.shuffleModeEnabled = false }
        1 -> { p.repeatMode = Player.REPEAT_MODE_ALL; p.shuffleModeEnabled = false }
        2 -> { p.repeatMode = Player.REPEAT_MODE_ONE; p.shuffleModeEnabled = false }
        3 -> { p.repeatMode = Player.REPEAT_MODE_ALL; p.shuffleModeEnabled = true }
    }
}
