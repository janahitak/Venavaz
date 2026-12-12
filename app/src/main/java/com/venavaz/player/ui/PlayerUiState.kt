package com.venavaz.player.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.venavaz.player.subtitle.SubtitleCue

data class QueueEntry(
    val id: String,
    val title: String,
    val uri: String,
    val isVideo: Boolean
)

object PlayerUi {
    lateinit var state: PlayerUiState
    fun isReady(): Boolean = ::state.isInitialized
    fun ensure(context: Context): PlayerUiState {
        // Store only applicationContext (never an Activity) to prevent memory leaks.
        if (!isReady()) state = PlayerUiState(context.applicationContext)
        return state
    }
}

class PlayerUiState(@Suppress("unused") private val appContext: Context) {

    // queue / current
    var queue by mutableStateOf<List<QueueEntry>>(emptyList())
    var currentIndex by mutableStateOf(-1)
    var currentTitle by mutableStateOf("")
    var isVideo by mutableStateOf(false)

    // playback mirrors
    var isPlaying by mutableStateOf(false)
    var positionMs by mutableStateOf(0L)
    var durationMs by mutableStateOf(0L)
    var volume by mutableStateOf(1f)
    var speed by mutableStateOf(1f)
    var repeatMode by mutableStateOf(0)   // 0 seq-stop, 1 all, 2 one, 3 shuffle
    var fullscreen by mutableStateOf(false)
    var isInPip by mutableStateOf(false)

    // subtitles
    var showSubtitles by mutableStateOf(true)
    var subtitleCues by mutableStateOf<List<SubtitleCue>>(emptyList())
    var currentCue by mutableStateOf<SubtitleCue?>(null)

    // settings
    var pipEnabled by mutableStateOf(false)
    var seekIncrement by mutableStateOf(10)
    var subtitleFontSp by mutableStateOf(20f)

    // TalkBack live-region announcement text
    var statusAnnouncement by mutableStateOf("")

    fun setQueue(items: List<QueueEntry>, startIndex: Int) {
        queue = items
        currentIndex = startIndex
        if (startIndex in items.indices) {
            val it = items[startIndex]
            currentTitle = it.title
            isVideo = it.isVideo
        }
    }

    fun announce(message: String) {
        statusAnnouncement = message
    }

    fun currentUri(): String? = queue.getOrNull(currentIndex)?.uri
}
