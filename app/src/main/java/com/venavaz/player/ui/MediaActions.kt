package com.venavaz.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venavaz.player.data.DataStoreManager
import com.venavaz.player.data.Playlist
import com.venavaz.player.data.PlaylistEntry
import com.venavaz.player.ui.theme.BlackBg
import com.venavaz.player.ui.theme.CardBg
import com.venavaz.player.ui.theme.DimWhite
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.SurfaceBg
import com.venavaz.player.ui.theme.White
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AddToPlaylistDialog(
    dataStoreManager: DataStoreManager,
    entry: PlaylistEntry?,
    onDismiss: () -> Unit
) {
    if (entry == null) return
    val playlists by dataStoreManager.playlists.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBg,
        title = {
            Text(
                text = "افزودن به پلی‌لیست",
                color = Gold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (playlists.isEmpty()) {
                    Text("هنوز پلی‌لیستی نساخته‌اید.", color = White, fontSize = 16.sp)
                }
                playlists.forEach { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClickLabel = "افزودن به پلی‌لیست ${pl.name}") {
                                val updated = pl.copy(entries = pl.entries + entry)
                                scope.launch { dataStoreManager.savePlaylist(updated) }
                                onDismiss()
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pl.name,
                            color = White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text("افزودن", color = Gold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("نام پلی‌لیست جدید") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            val pl = Playlist(
                                id = UUID.randomUUID().toString(),
                                name = newName.trim(),
                                entries = listOf(entry)
                            )
                            scope.launch { dataStoreManager.savePlaylist(pl) }
                            onDismiss()
                        }
                    },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold,
                        contentColor = BlackBg,
                        disabledContainerColor = CardBg,
                        disabledContentColor = DimWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = "ساخت پلی‌لیست جدید و افزودن فایل" }
                ) {
                    Text("ساخت و افزودن", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = Gold, fontWeight = FontWeight.Bold)
            }
        }
    )
}
