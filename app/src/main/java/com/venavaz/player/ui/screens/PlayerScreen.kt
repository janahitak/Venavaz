package com.venavaz.player.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.venavaz.player.playback.PlayerHolder
import com.venavaz.player.subtitle.SrtSubtitleEngine
import com.venavaz.player.ui.PlayerUiState
import com.venavaz.player.ui.applyPlaybackRepeatMode
import com.venavaz.player.ui.theme.BlackBg
import com.venavaz.player.ui.theme.CardBg
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.SubtitleBackdrop
import com.venavaz.player.ui.theme.SurfaceBg
import com.venavaz.player.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SPEED_PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(context: Context, state: PlayerUiState) {
    val activity = context as? Activity
    val player = PlayerHolder.player
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // popup state
    var subMenuOpen by remember { mutableStateOf(false) }
    var volMenuOpen by remember { mutableStateOf(false) }
    var speedMenuOpen by remember { mutableStateOf(false) }

    val srtPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val cues = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }.getOrNull()?.let { bytes ->
                        SrtSubtitleEngine.loadAndParse(bytes)
                    }
                }
                if (cues != null) {
                    state.subtitleCues = cues
                    state.showSubtitles = true
                    state.announce("فایل زیرنویس با ${cues.size} خط بارگذاری شد")
                }
            }
        }
    }

    // Picture-in-Picture mode: fill entire PiP window with video + subtitles only (no controls)
    if (state.isInPip) {
        Box(
            Modifier
                .fillMaxSize()
                .background(BlackBg)
        ) {
            VideoOrEmblemArea(state = state)
        }
        return
    }

    // True Fullscreen mode: fill entire screen with video + subtitles + exit button
    if (state.fullscreen) {
        Box(
            Modifier
                .fillMaxSize()
                .background(BlackBg)
        ) {
            VideoOrEmblemArea(state = state)

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    toggleFullscreen(activity, state)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(56.dp)
                    .background(SubtitleBackdrop, RoundedCornerShape(28.dp))
                    .semantics { contentDescription = "خروج از حالت تمام صفحه" }
            ) {
                Icon(
                    imageVector = Icons.Default.FullscreenExit,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {

        // ===== TOP 1/3: video surface or gold emblem =====
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(BlackBg)
        ) {
            VideoOrEmblemArea(state = state)

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    toggleFullscreen(activity, state)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(56.dp)
                    .background(SubtitleBackdrop, RoundedCornerShape(28.dp))
                    .semantics { contentDescription = "ورود به حالت تمام صفحه" }
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // ===== BOTTOM CONTROLS =====
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = state.currentTitle.ifEmpty { "هیچ فایلی انتخاب نشده" },
                color = White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            PlaybackProgressSection(state = state)

            // Transport row — ABSOLUTE RTL order (first child renders FAR RIGHT):
            // Far Right: Next | Inner Right: Forward | Center: Play/Pause
            // Inner Left: Backward | Far Left: Previous
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BigIconButton(
                    icon = Icons.Default.SkipNext,
                    desc = "آهنگ بعدی",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    player.seekToNextMediaItem()
                }
                BigIconButton(
                    icon = Icons.Default.FastForward,
                    desc = "جلو بردن ${state.seekIncrement} ثانیه",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    seekByDelta(state.seekIncrement * 1000L)
                }
                BigIconButton(
                    icon = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    desc = if (state.isPlaying) "توقف" else "پخش",
                    big = true,
                    modifier = Modifier.weight(1.25f)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (player.isPlaying) {
                        player.pause()
                        state.announce("پخش متوقف شد")
                    } else {
                        player.play()
                        state.announce("پخش ادامه یافت")
                    }
                }
                BigIconButton(
                    icon = Icons.Default.FastRewind,
                    desc = "عقب بردن ${state.seekIncrement} ثانیه",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    seekByDelta(-state.seekIncrement * 1000L)
                }
                BigIconButton(
                    icon = Icons.Default.SkipPrevious,
                    desc = "آهنگ قبلی",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    player.seekToPreviousMediaItem()
                }
            }

            // Action row — FlowRow prevents horizontal clipping on large font scales
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Subtitle icon
                Box {
                    val subStatus = when {
                        !state.showSubtitles -> "خاموش"
                        state.subtitleCues.isNotEmpty() -> "روشن و بارگذاری‌شده"
                        else -> "روشن، بدون فایل"
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            subMenuOpen = true
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .semantics {
                                contentDescription = "کنترل زیرنویس"
                                stateDescription = subStatus
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Subtitles,
                            contentDescription = null,
                            tint = if (state.showSubtitles && state.subtitleCues.isNotEmpty()) Gold else White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = subMenuOpen,
                        onDismissRequest = { subMenuOpen = false },
                        modifier = Modifier.background(SurfaceBg)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (state.showSubtitles) "زیرنویس: روشن" else "زیرنویس: خاموش",
                                    color = White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                state.showSubtitles = !state.showSubtitles
                                subMenuOpen = false
                                state.announce(if (state.showSubtitles) "زیرنویس روشن شد" else "زیرنویس خاموش شد")
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = "تغییر وضعیت زیرنویس" }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "انتخاب فایل SRT",
                                    color = Gold,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                subMenuOpen = false
                                srtPicker.launch(arrayOf("application/x-subrip", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = "انتخاب فایل زیرنویس SRT" }
                        )
                    }
                }

                // Volume icon
                Box {
                    val volPct = (state.volume * 100).toInt()
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            volMenuOpen = true
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .semantics {
                                contentDescription = "صدای داخلی پلیر"
                                stateDescription = "$volPct درصد"
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = volMenuOpen,
                        onDismissRequest = { volMenuOpen = false },
                        modifier = Modifier.background(SurfaceBg)
                    ) {
                        Column(
                            Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .width(240.dp)
                        ) {
                            Text(
                                text = "صدای داخلی پلیر: $volPct درصد",
                                color = White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = state.volume,
                                onValueChange = {
                                    state.volume = it
                                    player.volume = it
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        contentDescription = "تنظیم صدای داخلی پلیر"
                                        stateDescription = "$volPct درصد"
                                    }
                            )
                        }
                    }
                }

                // Speed icon
                Box {
                    val speedStr = String.format("%.2f", state.speed)
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            speedMenuOpen = true
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .semantics {
                                contentDescription = "سرعت پخش"
                                stateDescription = "$speedStr برابر"
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = if (state.speed != 1.0f) Gold else White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = speedMenuOpen,
                        onDismissRequest = { speedMenuOpen = false },
                        modifier = Modifier.background(SurfaceBg)
                    ) {
                        Text(
                            text = "سرعت پخش: ${speedStr}x",
                            color = Gold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        SPEED_PRESETS.forEach { s ->
                            val isSelected = state.speed == s
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isSelected) "✓ ${s}x" else "${s}x",
                                        color = if (isSelected) Gold else White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    setSpeed(state, s)
                                    speedMenuOpen = false
                                    state.announce("سرعت پخش به $s برابر تغییر یافت")
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        selected = isSelected
                                        contentDescription = "سرعت $s برابر"
                                    }
                            )
                        }
                    }
                }

                // Repeat mode button
                val repeatText = repeatLabel(state.repeatMode)
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cycleRepeat(state)
                        state.announce("حالت تکرار: ${repeatLabel(state.repeatMode)}")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clearAndSetSemantics {
                            contentDescription = "تغییر حالت تکرار"
                            stateDescription = repeatText
                        }
                ) {
                    Text(repeatText, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun VideoOrEmblemArea(state: PlayerUiState) {
    Box(Modifier.fillMaxSize()) {
        if (state.isVideo) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        isClickable = false
                        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setPlayer(PlayerHolder.player)
                    }
                },
                update = { view ->
                    if (view.player !== PlayerHolder.player) {
                        view.player = PlayerHolder.player
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(104.dp)
                    )
                    Text(
                        text = "Venavaz",
                        color = Gold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .semantics { contentDescription = "وِناواز" }
                    )
                }
            }
        }

        state.currentCue?.let { cue ->
            Text(
                text = SrtSubtitleEngine.formatCueForDisplay(cue),
                color = Color(0xFFFFFFFF),
                fontSize = state.subtitleFontSp.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
                    .background(SubtitleBackdrop, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun PlaybackProgressSection(state: PlayerUiState) {
    val player = PlayerHolder.player
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }

    val displayPosMs = if (isDraggingSlider) dragPositionMs.toLong() else state.positionMs
    val posLabel = formatTime(displayPosMs)
    val durLabel = formatTime(state.durationMs)
    Text(
        text = "زمان پخش: $posLabel از $durLabel",
        color = White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Slider(
            value = if (state.durationMs > 0) {
                displayPosMs.toFloat().coerceIn(0f, state.durationMs.toFloat())
            } else 0f,
            onValueChange = {
                isDraggingSlider = true
                dragPositionMs = it
            },
            onValueChangeFinished = {
                player.seekTo(dragPositionMs.toLong())
                isDraggingSlider = false
            },
            valueRange = 0f..state.durationMs.toFloat().coerceAtLeast(1f),
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "نوار پیشرفت زمان پخش"
                    stateDescription = "$posLabel از $durLabel"
                }
        )
    }
}

private fun seekByDelta(deltaMs: Long) {
    val player = PlayerHolder.player
    val dur = player.duration
    val target = player.currentPosition + deltaMs
    val clamped = if (dur != C.TIME_UNSET && dur > 0L) {
        val maxPos = if (deltaMs > 0L) (dur - 500L).coerceAtLeast(0L) else dur
        target.coerceIn(0L, maxPos)
    } else {
        target.coerceAtLeast(0L)
    }
    player.seekTo(clamped)
}

@Composable
private fun BigIconButton(
    icon: ImageVector,
    desc: String,
    big: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = if (big) 72.dp else 60.dp)
            .height(if (big) 76.dp else 64.dp)
            .semantics { contentDescription = desc }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = White,
            modifier = Modifier.size(if (big) 48.dp else 34.dp)
        )
    }
}

private fun toggleFullscreen(activity: Activity?, state: PlayerUiState) {
    if (activity == null) return
    state.fullscreen = !state.fullscreen
    val window = activity.window
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (state.fullscreen) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        state.announce("حالت تمام صفحه فعال شد")
    } else {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        controller.show(WindowInsetsCompat.Type.systemBars())
        state.announce("خروج از حالت تمام صفحه")
    }
}

private fun cycleRepeat(state: PlayerUiState) {
    val next = (state.repeatMode + 1) % 4
    state.repeatMode = next
    applyPlaybackRepeatMode(next)
}

private fun repeatLabel(mode: Int): String = when (mode) {
    0 -> "پخش ترتیبی و توقف"
    1 -> "چرخش کل لیست"
    2 -> "تکرار همین فایل"
    else -> "پخش تصادفی"
}

private fun setSpeed(state: PlayerUiState, s: Float) {
    state.speed = s
    PlayerHolder.player.playbackParameters = PlaybackParameters(s)
}

private fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
}
