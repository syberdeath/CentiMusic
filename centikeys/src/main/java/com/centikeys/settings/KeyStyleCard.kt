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
import com.centikeys.ui.PillButton
import com.centikeys.ui.theme.NmIcons
import com.centikeys.keyboard.BorderStyle
import com.centikeys.keyboard.KeyShape
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.ui.KeyboardColors
import com.centikeys.keyboard.ui.drawSampleKey
import com.centikeys.ui.SettingsCard
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing

/**
 * The key shape of the theme in use, as sample keys in its colours. What's picked is kept for that
 * theme only; [onReset] puts back its own shape and borders.
 */
@Composable
internal fun KeyShapeCard(palette: KeyboardPalette, restyled: Boolean, onShape: (KeyShape) -> Unit, onReset: () -> Unit) {
    val colors = NmTheme.colors
    SettingsCard {
        Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) {
            SampleGrid(KeyShape.entries, palette.shape, { it.label }, palette, onShape) { it to palette.borders }
            if (restyled) {
                Row(Modifier.fillMaxWidth().padding(start = Spacing.xs, top = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    Text("Changed for this theme", style = NmTheme.type.caption, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    PillButton("Reset", onReset, icon = NmIcons.Refresh)
                }
            }
        }
    }
}

/** The key borders of the theme in use, kept for that theme only. */
@Composable
internal fun KeyBordersCard(palette: KeyboardPalette, onBorders: (BorderStyle) -> Unit) {
    SettingsCard {
        Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) {
            SampleGrid(BorderStyle.entries, palette.borders, { it.label }, palette, onBorders) { palette.shape to it }
        }
    }
}

/** Sample keys in even rows: four across on phones, more on wider screens. */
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
        // A count that fills its rows: 12 shapes as 3 x 4 and 8 borders as 2 x 4 on phones.
        val fits = (maxWidth / 66.dp).toInt().coerceAtLeast(1)
        val perRow = (minOf(fits, options.size) downTo 1).first { options.size % it == 0 }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            options.chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    row.forEach { option ->
                        val on = option == current
                        val ring by animateColorAsState(if (on) colors.accent else Color.Transparent, label = "sampleRing")
                        val (shape, borders) = style(option)
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.RadioButton) { onSelect(option) }
                                .semantics { this.selected = on }
                                .padding(bottom = Spacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(kb.background)
                                    .border(2.dp, ring, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.size(width = 36.dp, height = 42.dp)) {
                                    drawSampleKey(kb, kb.key, shape, borders, Offset.Zero, size, line = 1.dp.toPx())
                                }
                                Text("a", style = NmTheme.type.title, color = kb.text)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                label(option),
                                style = NmTheme.type.dotCaption.copy(fontSize = 12.sp, lineHeight = 16.sp),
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
