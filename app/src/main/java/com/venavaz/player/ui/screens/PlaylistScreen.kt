package com.venavaz.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venavaz.player.data.DataStoreManager
import com.venavaz.player.data.MediaItemType
import com.venavaz.player.data.Playlist
import com.venavaz.player.ui.PlayerUiState
import com.venavaz.player.ui.QueueEntry
import com.venavaz.player.ui.playQueueIf
import com.venavaz.player.ui.theme.BlackBg
import com.venavaz.player.ui.theme.CardBg
import com.venavaz.player.ui.theme.DangerRed
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.SurfaceBg
import com.venavaz.player.ui.theme.White
import kotlinx.coroutines.launch
import java.util.UUID

private val MODE_LABELS = listOf("پخش ترتیبی و توقف", "چرخش کل لیست", "تکرار یک فایل", "پخش درهم")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaylistScreen(
    context: android.content.Context,
    state: PlayerUiState,
    dataStoreManager: DataStoreManager,
    onNavigateToPlayer: () -> Unit = {}
) {
    val playlists by dataStoreManager.playlists.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var newName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Playlist?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(12.dp)) {
        item {
            Text(
                text = "ساخت پلی‌لیست جدید",
                color = White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("نام") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                dataStoreManager.savePlaylist(
                                    Playlist(id = UUID.randomUUID().toString(), name = newName.trim(), entries = emptyList())
                                )
                            }
                            newName = ""
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Gold)
                ) {
                    Text("ساخت", color = Gold, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(playlists, key = { it.id }) { pl ->
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pl.name,
                        color = Gold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .semantics { heading() }
                    )
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val items = pl.entries.map {
                                QueueEntry(
                                    id = it.id,
                                    title = it.title,
                                    uri = it.uri,
                                    isVideo = it.type == MediaItemType.LOCAL_VIDEO ||
                                        (it.type == MediaItemType.ONLINE_URL && !isAudioStreamUrl(it.uri))
                                )
                            }
                            playQueueIf(
                                state = state,
                                items = items,
                                startIndex = 0,
                                repeatMode = pl.repeatMode,
                                onStarted = onNavigateToPlayer
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "پخش پلی‌لیست ${pl.name}" }
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Gold, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            pendingDelete = pl
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "حذف پلی‌لیست ${pl.name}" }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = White, modifier = Modifier.size(22.dp))
                    }
                }

                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MODE_LABELS.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = pl.repeatMode == idx,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    dataStoreManager.updatePlaylistMode(pl.id, idx, idx == 3)
                                }
                            },
                            label = { Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardBg,
                                labelColor = White,
                                selectedContainerColor = Gold,
                                selectedLabelColor = BlackBg
                            )
                        )
                    }
                }

                pl.entries.forEach { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(start = 12.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.title,
                            color = White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    dataStoreManager.savePlaylist(
                                        pl.copy(entries = pl.entries.filter { it.id != entry.id })
                                    )
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .semantics { contentDescription = "حذف ${entry.title}" }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { pl ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = SurfaceBg,
            title = { Text("حذف پلی‌لیست", color = Gold, fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف پلی‌لیست «${pl.name}» مطمئن هستید؟", color = White, fontSize = 16.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { dataStoreManager.deletePlaylist(pl.id) }
                        pendingDelete = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("حذف", color = DangerRed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = White, fontSize = 16.sp)
                }
            }
        )
    }
}
