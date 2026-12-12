package com.venavaz.player.ui.screens

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.venavaz.player.media.TimeFilter
import com.venavaz.player.ui.AddToPlaylistDialog
import com.venavaz.player.ui.PlayerUiState
import com.venavaz.player.ui.QueueEntry
import com.venavaz.player.ui.playQueueIf
import com.venavaz.player.ui.theme.BlackBg
import com.venavaz.player.ui.theme.CardBg
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.White

private val FILTERS = listOf(
    "همیشه" to TimeFilter.ALL,
    "۳۶۵ روز" to TimeFilter.DAYS_365,
    "۶۰ روز" to TimeFilter.DAYS_60,
    "۳۰ روز" to TimeFilter.DAYS_30,
    "۱۵ روز" to TimeFilter.DAYS_15
)

@Composable
fun RecentScreen(
    context: Context,
    state: PlayerUiState,
    dataStoreManager: DataStoreManager,
    onNavigateToPlayer: () -> Unit = {}
) {
    var filterIdx by remember { mutableIntStateOf(0) }
    var audioTab by remember { mutableStateOf(true) }
    var media by remember { mutableStateOf<List<com.venavaz.player.media.MediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var pendingAdd by remember { mutableStateOf<PlaylistEntry?>(null) }
    val haptic = LocalHapticFeedback.current

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = CardBg,
        labelColor = White,
        selectedContainerColor = Gold,
        selectedLabelColor = BlackBg
    )

    LaunchedEffect(filterIdx) {
        loading = true
        media = MediaScanner.scanAll(context, FILTERS[filterIdx].second)
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FILTERS.forEachIndexed { i, (label, _) ->
                FilterChip(
                    selected = filterIdx == i,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        filterIdx = i
                    },
                    label = { Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = chipColors
                )
            }
        }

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
                label = { Text("آهنگ‌ها", fontWeight = FontWeight.Bold) },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = chipColors
            )
            FilterChip(
                selected = !audioTab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioTab = false
                },
                label = { Text("ویدیوها", fontWeight = FontWeight.Bold) },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = chipColors
            )
        }

        if (loading) {
            Text("در حال اسکن...", color = White, fontSize = 16.sp, modifier = Modifier.padding(16.dp))
        }

        val filtered = media.filter { it.isVideo != audioTab }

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
