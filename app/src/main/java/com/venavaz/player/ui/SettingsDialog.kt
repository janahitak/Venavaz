package com.venavaz.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venavaz.player.data.DataStoreManager
import com.venavaz.player.data.SubtitleFontSize
import com.venavaz.player.ui.theme.BlackBg
import com.venavaz.player.ui.theme.CardBg
import com.venavaz.player.ui.theme.DimWhite
import com.venavaz.player.ui.theme.Gold
import com.venavaz.player.ui.theme.SurfaceBg
import com.venavaz.player.ui.theme.White
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val SEEK_OPTIONS = listOf(5, 10, 15, 30, 60)
val FONT_SIZE_OPTIONS = listOf("کوچک", "بزرگ", "خیلی بزرگ")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    state: PlayerUiState,
    dataStoreManager: DataStoreManager,
    onDismiss: () -> Unit
) {
    var pip by remember { mutableStateOf(state.pipEnabled) }
    var seek by remember { mutableIntStateOf(state.seekIncrement) }
    var fontIdx by remember { mutableIntStateOf(1) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        pip = dataStoreManager.pictureInPictureEnabled.first()
        seek = dataStoreManager.seekIncrementSeconds.first()
        val fs = dataStoreManager.subtitleFontSize.first()
        fontIdx = when (fs) {
            SubtitleFontSize.SMALL -> 0
            SubtitleFontSize.EXTRA_LARGE -> 2
            else -> 1
        }
        state.pipEnabled = pip
        state.seekIncrement = seek
        state.subtitleFontSp = when (fontIdx) { 0 -> 16f; 2 -> 26f; else -> 20f }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBg,
        title = {
            Text(
                text = "تنظیمات",
                color = Gold,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(
                            value = pip,
                            role = Role.Switch,
                            onValueChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pip = it
                                state.pipEnabled = it
                                scope.launch { dataStoreManager.setPictureInPictureEnabled(it) }
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("پاپ‌آپ (تصویر در تصویر)", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("پخش ویدیو در پنجره شناور", color = DimWhite, fontSize = 14.sp)
                    }
                    Switch(
                        checked = pip,
                        onCheckedChange = null
                    )
                }

                Text(
                    text = "پرش هنگام جلو/عقب",
                    color = White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SEEK_OPTIONS.forEach { s ->
                        FilterChip(
                            selected = seek == s,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                seek = s
                                state.seekIncrement = s
                                scope.launch { dataStoreManager.setSeekIncrement(s) }
                            },
                            label = { Text("$s ثانیه", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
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

                Text(
                    text = "اندازه قلم زیرنویس",
                    color = White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FONT_SIZE_OPTIONS.forEachIndexed { i, name ->
                        FilterChip(
                            selected = fontIdx == i,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                fontIdx = i
                                state.subtitleFontSp = when (i) { 0 -> 16f; 2 -> 26f; else -> 20f }
                                val size = when (i) {
                                    0 -> SubtitleFontSize.SMALL
                                    2 -> SubtitleFontSize.EXTRA_LARGE
                                    else -> SubtitleFontSize.LARGE
                                }
                                scope.launch { dataStoreManager.setSubtitleFontSize(size) }
                            },
                            label = { Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold) },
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

                Text(
                    text = "Venavaz — نسخه 0.6.3",
                    color = DimWhite,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .semantics { contentDescription = "وِناواز، نسخه 0.6.3" }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("تأیید", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = White, fontSize = 16.sp)
            }
        }
    )
}
