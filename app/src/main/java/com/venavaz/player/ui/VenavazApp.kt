package com.venavaz.player.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.venavaz.player.data.DataStoreManager
import com.venavaz.player.data.SubtitleFontSize
import com.venavaz.player.playback.PlayerHolder
import com.venavaz.player.subtitle.SrtSubtitleEngine
import com.venavaz.player.ui.screens.MediaScreen
import com.venavaz.player.ui.screens.OnlineScreen
import com.venavaz.player.ui.screens.PlayerScreen
import com.venavaz.player.ui.screens.PlaylistScreen
import com.venavaz.player.ui.screens.RecentScreen
import com.venavaz.player.ui.theme.BlackBg
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.SurfaceBg
import com.venavaz.player.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

fun hasMediaPermissions(context: Context): Boolean {
    val perms = if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    return perms.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
}

private data class TabItem(val label: String, val fullLabel: String, val icon: ImageVector)

private val TAB_ITEMS = listOf(
    TabItem("پلیر", "صفحه پلیر", Icons.Default.PlayArrow),
    TabItem("اخیر", "فایل‌های اخیر", Icons.Default.History),
    TabItem("مدیا", "مدیا و فایل‌ها", Icons.Default.MusicNote),
    TabItem("پلی‌لیست", "پلی‌لیست‌ها", Icons.Default.PlaylistPlay),
    TabItem("آنلاین", "پخش آنلاین", Icons.Default.Cloud)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenavazApp(context: Context) {
    val appCtx = remember(context) { context.applicationContext }
    val state = remember { PlayerUi.ensure(appCtx) }
    val dataStoreManager = remember { DataStoreManager(appCtx) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    var granted by remember { mutableStateOf(hasMediaPermissions(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = hasMediaPermissions(context)
    }

    // Load persisted user preferences at startup (not only when SettingsDialog opens).
    LaunchedEffect(Unit) {
        state.pipEnabled = dataStoreManager.pictureInPictureEnabled.first()
        state.seekIncrement = dataStoreManager.seekIncrementSeconds.first()
        state.subtitleFontSp = when (dataStoreManager.subtitleFontSize.first()) {
            SubtitleFontSize.SMALL -> 16f
            SubtitleFontSize.EXTRA_LARGE -> 26f
            SubtitleFontSize.LARGE -> 20f
        }
    }

    // Keep player state, subtitle sync, sidecar loading (on IO), and auto-resume active across all tabs.
    LaunchedEffect(Unit) {
        val player = PlayerHolder.player
        var (resumeUri, resumeMs) = dataStoreManager.loadResume()

        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                if (idx in state.queue.indices) {
                    state.currentIndex = idx
                    val it = state.queue[idx]
                    state.currentTitle = it.title
                    state.isVideo = it.isVideo
                    if (it.uri == resumeUri && resumeMs > 0L) {
                        player.seekTo(resumeMs)
                        resumeMs = 0L
                    }
                    if (it.isVideo && state.showSubtitles) {
                        scope.launch {
                            val cues = withContext(Dispatchers.IO) {
                                val sidecar = findSidecarSubtitleFile(appCtx, it.uri)
                                sidecar?.let { f ->
                                    runCatching { SrtSubtitleEngine.loadAndParse(f.readBytes()) }.getOrNull()
                                }
                            }
                            if (cues != null && state.currentUri() == it.uri) {
                                state.subtitleCues = cues
                            }
                        }
                    }
                }
            }
        }
        player.addListener(listener)
        var tick = 0
        try {
            while (true) {
                state.positionMs = player.currentPosition.coerceAtLeast(0L)
                state.durationMs = player.duration.coerceAtLeast(0L)
                state.isPlaying = player.isPlaying && player.playbackState != Player.STATE_IDLE
                state.currentCue = if (state.showSubtitles) {
                    SrtSubtitleEngine.findCueAt(state.subtitleCues, state.positionMs)
                } else null
                tick++
                if (tick % 50 == 0 && state.isPlaying) {
                    val uri = state.currentUri()
                    if (uri != null) {
                        resumeUri = uri
                        scope.launch { dataStoreManager.saveResume(uri, state.positionMs) }
                    }
                }
                delay(250)
            }
        } finally {
            player.removeListener(listener)
        }
    }

    if (!granted) {
        PermissionPanel(onRequest = {
            val perms = if (Build.VERSION.SDK_INT >= 33) arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.POST_NOTIFICATIONS
            ) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            permissionLauncher.launch(perms)
        })
        return
    }

    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = BlackBg,
        topBar = {
            if (!state.fullscreen && !state.isInPip) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Venavaz",
                            color = Gold,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics {
                                heading()
                                contentDescription = "وِناواز"
                            }
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(48.dp)
                                .semantics { contentDescription = "تنظیمات" }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BlackBg)
                )
            }
        },
        bottomBar = {
            if (!state.fullscreen && !state.isInPip) {
                NavigationBar(containerColor = SurfaceBg) {
                    TAB_ITEMS.forEachIndexed { index, item ->
                        val selected = currentTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                focusManager.clearFocus(force = true)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentTab = index
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Gold,
                                selectedTextColor = Gold,
                                indicatorColor = Color(0xFF2C250B),
                                unselectedIconColor = White,
                                unselectedTextColor = White
                            ),
                            modifier = Modifier.semantics {
                                contentDescription = item.fullLabel
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Invisible polite live region for TalkBack status announcements
            if (state.statusAnnouncement.isNotEmpty()) {
                Box(
                    Modifier
                        .size(0.dp)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = state.statusAnnouncement
                        }
                )
            }

            when (currentTab) {
                0 -> PlayerScreen(context, state)
                1 -> RecentScreen(context, state, dataStoreManager, onNavigateToPlayer = { currentTab = 0 })
                2 -> MediaScreen(context, state, dataStoreManager, onNavigateToPlayer = { currentTab = 0 })
                3 -> PlaylistScreen(context, state, dataStoreManager, onNavigateToPlayer = { currentTab = 0 })
                4 -> OnlineScreen(context, state, dataStoreManager, onNavigateToPlayer = { currentTab = 0 })
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            state = state,
            dataStoreManager = dataStoreManager,
            onDismiss = { showSettings = false }
        )
    }
}

private fun findSidecarSubtitleFile(context: Context, uriString: String): File? {
    return runCatching {
        val uri = Uri.parse(uriString)
        val c = context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)
        val path = c?.use { if (it.moveToFirst()) it.getString(0) else null }
        if (path == null) null else SrtSubtitleEngine.findSidecarSubtitle(File(path))
    }.getOrNull()
}

@Composable
private fun PermissionPanel(onRequest: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = "برای دسترسی به موسیقی و ویدیوهای دستگاه، به مجوز رسانه نیاز داریم",
                color = White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Button(
                onClick = onRequest,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = BlackBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .semantics { contentDescription = "اعطای دسترسی به رسانه" }
            ) {
                Text(
                    text = "اعطای دسترسی",
                    color = BlackBg,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
