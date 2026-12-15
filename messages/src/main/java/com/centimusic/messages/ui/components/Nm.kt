package com.centimusic.messages.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

/** A grouped card: the main container of every screen. */
@Composable
fun NmCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Spacing.card))
            .background(NmTheme.colors.surface)
            .border(1.dp, NmTheme.colors.divider.copy(alpha = 0.6f), RoundedCornerShape(Spacing.card)),
        content = content,
    )
}

/** Small uppercase monospace label above a card. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = Spacing.s, end = Spacing.s, top = Spacing.xl, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text.uppercase(), style = NmTheme.type.mono, color = NmTheme.colors.textTertiary, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Hairline between rows of a card, inset past the avatar. */
@Composable
fun RowDivider(start: Dp = 0.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = start)
            .height(1.dp)
            .background(NmTheme.colors.divider),
    )
}

/** Round icon button. [filled] uses the strong inverse fill for the primary action. */
@Composable
fun IconCircle(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = 44.dp,
) {
    val c = NmTheme.colors
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) c.inverse else c.surface)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (filled) c.onInverse else c.textPrimary, modifier = Modifier.size(size * 0.46f))
    }
}

/** A small accent dot: Nothing's signal for "something new". */
@Composable
fun SignalDot(modifier: Modifier = Modifier, size: Dp = 6.dp, color: Color = NmTheme.colors.accent) {
    Box(modifier.size(size).background(color, CircleShape))
}

/** Pill button with optional leading icon. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    background: Color = NmTheme.colors.inverse,
    content: Color = NmTheme.colors.onInverse,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text.uppercase(), style = NmTheme.type.monoStrong, color = content)
    }
}

/** Faint dot grid, as on Nothing's widgets and glyph surfaces. */
fun Modifier.dotGrid(color: Color, step: Dp = 10.dp, radius: Dp = 1.dp): Modifier = drawBehind {
    val s = step.toPx()
    val r = radius.toPx()
    var y = s / 2
    while (y < size.height) {
        var x = s / 2
        while (x < size.width) {
            drawCircle(color, r, Offset(x, y))
            x += s
        }
        y += s
    }
}
