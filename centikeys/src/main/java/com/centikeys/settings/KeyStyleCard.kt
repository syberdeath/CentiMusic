package com.centikeys.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centikeys.keyboard.BorderStyle
import com.centikeys.keyboard.KeyShape
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.ui.KeyboardColors
import com.centikeys.keyboard.ui.drawSampleKey
import com.centikeys.ui.SettingsCard
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing

/**
 * Key shape and borders of one theme, side by side as small sample keys in that theme's colours.
 * What's picked here is kept for that theme only; [onReset] goes back to the theme's own design.
 */
@Composable
internal fun KeyStyleCard(
    palette: KeyboardPalette,
    restyled: Boolean,
    onShape: (KeyShape) -> Unit,
    onBorders: (BorderStyle) -> Unit,
    onReset: () -> Unit,
) {
    val colors = NmTheme.colors
    SettingsCard {
        Column(Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s)) {
            Label("Shape", palette.shape.label)
            SampleGrid(KeyShape.entries, palette.shape, { it.label }, palette, onShape) { it to palette.borders }
            Spacer(Modifier.height(Spacing.s))
            Label("Borders", palette.borders.label)
            SampleGrid(BorderStyle.entries, palette.borders, { it.label }, palette, onBorders) { palette.shape to it }
            Row(
                Modifier.fillMaxWidth().padding(start = Spacing.xs, top = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (restyled) "Changed for this theme only" else "This theme's own design",
                    style = NmTheme.type.caption,
                    color = colors.textTertiary,
                    modifier = Modifier.weight(1f),
                )
                if (restyled) {
                    Text(
                        "RESET",
                        style = NmTheme.type.dotCaption,
                        color = colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button, onClick = onReset)
                            .padding(horizontal = Spacing.m, vertical = Spacing.s),
                    )
                }
            }
        }
    }
}

@Composable
private fun Label(title: String, value: String) {
    val colors = NmTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs, vertical = Spacing.xs)) {
        Text(title, style = NmTheme.type.title.copy(fontSize = 14.sp), color = colors.textPrimary, modifier = Modifier.weight(1f))
        Text(value.uppercase(), style = NmTheme.type.dotCaption, color = colors.textSecondary)
    }
}

/** Sample keys in even rows: six across on small phones, more on wider screens. */
@Composable
private fun <T> SampleGrid(
    options: List<T>,
    current: T,
    label: (T) -> String,
    palette: KeyboardPalette,
    onSelect: (T) -> Unit,
    style: (T) -> Pair<KeyShape, BorderStyle>,
) {
    val colors = NmTheme.colors
    val kb = remember(palette) { KeyboardColors.from(palette) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // A count that fills its rows: 12 shapes as 2 x 6 and 8 borders as 2 x 4 on phones.
        val fits = (maxWidth / 54.dp).toInt().coerceAtLeast(1)
        val perRow = (minOf(fits, options.size) downTo 1).first { options.size % it == 0 }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            options.chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    row.forEach { option ->
                        val on = option == current
                        val ring by animateColorAsState(if (on) colors.accent else Color.Transparent, label = "sampleRing")
                        val (shape, borders) = style(option)
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.RadioButton) { onSelect(option) }
                                .semantics { this.selected = on }
                                .padding(bottom = Spacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(kb.background)
                                    .border(1.5.dp, ring, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.size(width = 28.dp, height = 32.dp)) {
                                    drawSampleKey(kb, kb.key, shape, borders, Offset.Zero, size, line = 1.dp.toPx())
                                }
                                Text("a", style = NmTheme.type.label.copy(fontSize = 12.sp), color = kb.text)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                label(option),
                                style = NmTheme.type.caption.copy(fontSize = 10.sp),
                                color = if (on) colors.textPrimary else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
