package com.centimusic.player.ui.pulse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.font.FontWeight
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.theme.LocalThemeMode
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.centimusic.player.data.media.Song
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.ui.components.Artwork
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing

/**
 * Bottom sheet on Now Playing: "Follow theme" plus every visualizer, grouped by the theme family it
 * was designed for, each previewed live with the song that is playing. Any style works on any theme.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulsePickerSheet(
    current: PulseStyle?,
    song: Song,
    pulse: ArtworkPulse,
    timeSec: () -> Float,
    onSelect: (PulseStyle?) -> Unit,
    onMoreSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NmTheme.colors
    val theme = LocalThemeMode.current
    // Each theme has its own pulses; the others appear once you switch theme.
    val families = listOf(theme)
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
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pulse", style = NmTheme.type.screenTitle, color = colors.textPrimary)
                    Text("${theme.label} visualizers, driven by the music that is playing", style = NmTheme.type.bodySmall, color = colors.textSecondary)
                }
                Text(
                    "Settings",
                    style = NmTheme.type.label,
                    color = colors.accent,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onMoreSettings).border(1.dp, colors.accent, RoundedCornerShape(50)).padding(horizontal = Spacing.m, vertical = Spacing.s),
                )
            }
            Spacer(Modifier.height(Spacing.l))
            LazyVerticalGrid(
                columns = if (com.centimusic.player.ui.theme.isWideScreen) GridCells.Adaptive(170.dp) else GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = Spacing.gutter),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                modifier = Modifier.heightIn(max = 600.dp),
            ) {
                item(key = "follow", span = { GridItemSpan(maxLineSpan) }) {
                    val selected = current == null
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) colors.accent.copy(alpha = 0.10f) else colors.background.copy(alpha = 0.4f))
                            .border(if (selected) 1.5.dp else 1.dp, if (selected) colors.accent else colors.divider, RoundedCornerShape(18.dp))
                            .clickable { onSelect(null) }
                            .padding(Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PulsePreview(PulseStyle.defaultFor(theme), pulse, Modifier.size(56.dp), artworkFraction = 0.55f)
                        Spacer(Modifier.width(Spacing.m))
                        Column(Modifier.weight(1f)) {
                            Text("Follow theme", style = NmTheme.type.label, color = if (selected) colors.accent else colors.textPrimary)
                            Text("Use ${PulseStyle.defaultFor(theme).label}, the ${theme.label} default", style = NmTheme.type.caption, color = colors.textSecondary)
                        }
                    }
                }
                families.forEach { family ->
                    item(key = "h-$family", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            family.label.uppercase() + " PULSE",
                            style = NmTheme.type.dotCaption,
                            color = if (family == theme) colors.accent else colors.textTertiary,
                            modifier = Modifier.padding(top = Spacing.s),
                        )
                    }
                    items(PulseStyle.forTheme(family), key = { it.name }) { style ->
                        val selected = style == current
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) colors.accent.copy(alpha = 0.08f) else colors.background.copy(alpha = 0.4f))
                                .border(if (selected) 1.5.dp else 1.dp, if (selected) colors.accent else colors.divider, RoundedCornerShape(18.dp))
                                .clickable { onSelect(style) }
                                .padding(Spacing.m),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PulsePreview(style, pulse, Modifier.size(112.dp), artworkFraction = 0.6f) {
                                Artwork(song, Modifier.size(112.dp * 0.6f).clip(CircleShape), corner = 40.dp, sizeHint = 96.dp)
                            }
                            Spacer(Modifier.height(Spacing.s))
                            Text(style.label, style = NmTheme.type.label.copy(fontWeight = FontWeight.Bold), color = if (selected) colors.accent else colors.textPrimary, maxLines = 1)
                            Text(
                                style.description,
                                style = NmTheme.type.caption,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }
    }
}
