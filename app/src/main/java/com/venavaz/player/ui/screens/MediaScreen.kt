package com.venavaz.player.ui.screens

import android.content.Context
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venavaz.player.data.DataStoreManager
import com.venavaz.player.data.MediaItemType
import com.venavaz.player.data.PlaylistEntry
import com.venavaz.player.media.MediaScanner
import com.venavaz.player.ui.AddToPlaylistDialog
import com.venavaz.player.ui.PlayerUiState
import com.venavaz.player.ui.QueueEntry
import com.venavaz.player.ui.playQueueIf
import com.venavaz.player.ui.theme.BlackBg
import com.venavaz.player.ui.theme.CardBg
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.White

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaScreen(
    context: Context,
    state: PlayerUiState,
    dataStoreManager: DataStoreManager,
    onNavigateToPlayer: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var audioTab by remember { mutableStateOf(true) }
    var scanKey by remember { mutableIntStateOf(0) }
    var media by remember { mutableStateOf<List<com.venavaz.player.media.MediaItem>>(emptyList()) }
    var pendingAdd by remember { mutableStateOf<PlaylistEntry?>(null) }
    val haptic = LocalHapticFeedback.current

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = CardBg,
        labelColor = White,
        selectedContainerColor = Gold,
        selectedLabelColor = BlackBg
    )

    LaunchedEffect(scanKey) {
        media = MediaScanner.scanAll(context)
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val title = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            }.getOrNull() ?: uri.lastPathSegment ?: "فایل"
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            val isVideo = mime?.startsWith("video/") == true ||
                title.lowercase().let {
                    it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".webm") ||
                        it.endsWith(".avi") || it.endsWith(".mov") || it.endsWith(".3gp")
                }
            val entry = QueueEntry(uri.toString(), title, uri.toString(), isVideo)
            playQueueIf(state, listOf(entry), 0, onStarted = onNavigateToPlayer)
        }
    }

    val filtered = media.filter {
        val typeOk = if (audioTab) !it.isVideo else it.isVideo
        typeOk && (query.isBlank() || it.title.contains(query, ignoreCase = true))
    }

    Column(Modifier.fillMaxSize()) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scanKey++
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = "بروزرسانی لیست" },
                colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Gold)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Gold, modifier = Modifier.size(20.dp))
                Text(" بروزرسانی لیست", color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    filePicker.launch(arrayOf("audio/*", "video/*"))
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = "باز کردن فایل از حافظه" },
                colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Gold)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Gold, modifier = Modifier.size(20.dp))
                Text(" باز کردن فایل از حافظه", color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("جستجو در نام فایل...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = audioTab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioTab = true
                },
                label = { Text("صدا", fontWeight = FontWeight.Bold) },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = chipColors
            )
            FilterChip(
                selected = !audioTab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioTab = false
                },
                label = { Text("ویدیو", fontWeight = FontWeight.Bold) },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = chipColors
            )
        }

        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(filtered, key = { _, it -> it.id }) { idx, item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(onClickLabel = "پخش ${item.title}") {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            playQueueIf(
                                state = state,
                                items = filtered.map {
                                    QueueEntry(it.id.toString(), it.title, it.uri.toString(), it.isVideo)
                                },
                                startIndex = idx,
                                onStarted = onNavigateToPlayer
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pendingAdd = PlaylistEntry(
                                id = item.id.toString(),
                                title = item.title,
                                uri = item.uri.toString(),
                                type = if (item.isVideo) MediaItemType.LOCAL_VIDEO else MediaItemType.LOCAL_AUDIO
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "افزودن ${item.title} به پلی‌لیست" }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = White, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
    }

    AddToPlaylistDialog(dataStoreManager, pendingAdd) { pendingAdd = null }
}
