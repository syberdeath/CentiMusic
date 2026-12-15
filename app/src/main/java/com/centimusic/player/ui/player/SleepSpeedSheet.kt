package com.centimusic.player.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.centimusic.player.playback.SleepTimer
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlinx.coroutines.delay

private val SLEEP_MINUTES = listOf(5, 15, 30, 45, 60, 90)
private val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/** "1.25×", "2×". */
fun speedLabel(speed: Float): String =
    (if (speed % 1f == 0f) speed.toInt().toString() else "%.2f".format(speed).trimEnd('0').trimEnd('.')) + "×"

/** What a running sleep timer shows: "SLEEP · 12:04" or "SLEEP · END OF SONG". Null when off. */
@Composable
fun sleepCaption(timer: SleepTimer?): String? {
    if (timer == null) return null
    if (timer.endOfSong) return "SLEEP · END OF SONG"
    val end = timer.endsAtMs ?: return null
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(end) {
        while (true) { now = System.currentTimeMillis(); delay(1_000) }
    }
    val left = ((end - now) / 1000).coerceAtLeast(0)
    return "SLEEP · %d:%02d".format(left / 60, left % 60)
}

/** Sleep timer and playback speed, in one sheet opened from Now Playing's ⋮ menu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepSpeedSheet(
    timer: SleepTimer?,
    speed: Float,
    onSleepMinutes: (Int) -> Unit,
    onSleepEndOfSong: () -> Unit,
    onSleepOff: () -> Unit,
    onSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NmTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = Spacing.m, bottom = Spacing.s)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.divider),
            )
        },
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = Spacing.xl)) {
            Text("Sleep timer", style = NmTheme.type.sectionTitle, color = colors.textPrimary, modifier = Modifier.padding(horizontal = Spacing.gutter))
            Text(
                sleepCaption(timer)?.let { "Running: ${it.removePrefix("SLEEP · ").lowercase()}" }
                    ?: "Music fades out and pauses",
                style = NmTheme.type.bodySmall,
                color = if (timer != null) colors.accent else colors.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.gutter),
            )
            Spacer(Modifier.height(Spacing.m))
            ChipRow {
                Chip("Off", selected = timer == null, onClick = onSleepOff)
                SLEEP_MINUTES.forEach { m -> Chip("$m min", selected = false, onClick = { onSleepMinutes(m) }) }
                Chip("End of song", selected = timer?.endOfSong == true, onClick = onSleepEndOfSong)
            }

            Spacer(Modifier.height(Spacing.xl))
            Text("Playback speed", style = NmTheme.type.sectionTitle, color = colors.textPrimary, modifier = Modifier.padding(horizontal = Spacing.gutter))
            Text(
                "Pitch stays the same",
                style = NmTheme.type.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.gutter),
            )
            Spacer(Modifier.height(Spacing.m))
            ChipRow {
                SPEEDS.forEach { s -> Chip(speedLabel(s), selected = kotlin.math.abs(s - speed) < 0.01f, onClick = { onSpeed(s) }) }
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.gutter),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) { content() }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) colors.accent else colors.background)
            .border(1.dp, if (selected) colors.accent else colors.divider, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label, style = NmTheme.type.body, color = if (selected) colors.onAccent else colors.textPrimary)
    }
}
