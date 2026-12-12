package com.venavaz.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.venavaz.player.data.PlaylistEntry
import com.venavaz.player.ui.AddToPlaylistDialog
import com.venavaz.player.ui.PlayerUiState
import com.venavaz.player.ui.QueueEntry
import com.venavaz.player.ui.playQueueIf
import com.venavaz.player.ui.theme.CardBg
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.White
import kotlinx.coroutines.launch
import java.util.UUID

internal fun isAudioStreamUrl(url: String): Boolean {
    val clean = url.substringBefore('?').lowercase()
    return clean.endsWith(".mp3") || clean.endsWith(".aac") || clean.endsWith(".ogg") ||
        clean.endsWith(".m4a") || clean.endsWith(".flac") || clean.endsWith(".wav") ||
        clean.endsWith(".opus")
}

@Composable
fun OnlineScreen(
    context: android.content.Context,
    state: PlayerUiState,
    dataStoreManager: DataStoreManager,
    onNavigateToPlayer: () -> Unit = {}
) {
    val savedStreams by dataStoreManager.savedStreams.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var pendingAdd by remember { mutableStateOf<PlaylistEntry?>(null) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text(
            text = "پخش آنلاین",
            color = White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("نام دلخواه") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("لینک مستقیم (URL)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val entry = PlaylistEntry(
                            id = UUID.randomUUID().toString(),
                            title = name.ifBlank { url },
                            uri = url.trim(),
                            type = MediaItemType.ONLINE_URL
                        )
                        scope.launch { dataStoreManager.addSavedStream(entry) }
                        playQueueIf(state, listOf(entry.toQueueEntry()), 0, onStarted = onNavigateToPlayer)
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Gold)
            ) {
                Text("پخش و ذخیره", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val entry = PlaylistEntry(
                            id = UUID.randomUUID().toString(),
                            title = name.ifBlank { url },
                            uri = url.trim(),
                            type = MediaItemType.ONLINE_URL
                        )
                        playQueueIf(state, listOf(entry.toQueueEntry()), 0, onStarted = onNavigateToPlayer)
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Gold)
            ) {
                Text("پخش فوری", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = "استریم‌های ذخیره‌شده",
            color = White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp).semantics { heading() }
        )

        LazyColumn(Modifier.fillMaxSize()) {
            items(savedStreams, key = { it.id }) { entry ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.title,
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
                            pendingAdd = entry
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "افزودن ${entry.title} به پلی‌لیست" }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = White, modifier = Modifier.size(24.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            playQueueIf(state, listOf(entry.toQueueEntry()), 0, onStarted = onNavigateToPlayer)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "پخش ${entry.title}" }
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Gold, modifier = Modifier.size(26.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { dataStoreManager.removeSavedStream(entry.id) }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "حذف ${entry.title}" }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = White, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }

    AddToPlaylistDialog(dataStoreManager, pendingAdd) { pendingAdd = null }
}

private fun PlaylistEntry.toQueueEntry(): QueueEntry =
    QueueEntry(
        id = id,
        title = title,
        uri = uri,
        isVideo = type == MediaItemType.LOCAL_VIDEO || (type == MediaItemType.ONLINE_URL && !isAudioStreamUrl(uri))
    )
