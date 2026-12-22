package com.centikeys.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing

/** Shows a short message at the bottom of the screen. */
val LocalMessenger = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Icon on a soft circular surface, for settings rows. */
@Composable
fun CircleIcon(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 40.dp, tint: Color = NmTheme.colors.textPrimary) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(NmTheme.colors.surfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Compact pill for secondary actions. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val colors = NmTheme.colors
    Row(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.surfaceHigh)
            .border(1.dp, colors.divider, RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = NmTheme.type.label, color = colors.textPrimary)
    }
}

/** Nothing OS-style dotted rule. */
@Composable
fun NmDivider(modifier: Modifier = Modifier) {
    val color = NmTheme.colors.textPrimary
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(2.dp)) {
        val step = 5.dp.toPx()
        val r = 0.7.dp.toPx()
        var x = r
        while (x < size.width) {
            drawCircle(color, radius = r, center = Offset(x, size.height / 2), alpha = 0.22f)
            x += step
        }
    }
}

/** Faint dot lattice drawn behind content, like Nothing OS wallpapers and widgets. */
fun Modifier.dotGrid(color: Color, spacing: Dp = 18.dp, alpha: Float = 0.07f): Modifier =
    this.then(
        Modifier.drawBehind {
            val step = spacing.toPx()
            val r = 0.9.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) {
                    drawCircle(color, radius = r, center = Offset(x, y), alpha = alpha)
                    x += step
                }
                y += step
            }
        },
    )

/** Small uppercase dot-matrix section label. */
@Composable
fun GroupLabel(text: String) {
    Text(
        text.uppercase(),
        style = NmTheme.type.dotCaption,
        color = NmTheme.colors.textSecondary,
        modifier = Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xxl, bottom = Spacing.s),
    )
}

/** Nothing OS-style grouped card for settings rows. */
@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .padding(horizontal = Spacing.gutter)
            .fillMaxWidth()
            .clip(shape)
            .background(NmTheme.colors.surface)
            .border(1.dp, NmTheme.colors.divider.copy(alpha = 0.6f), shape)
            .padding(vertical = Spacing.s),
        content = content,
    )
}

@Composable
fun SettingsDivider(start: Dp = 72.dp) = Box(
    Modifier
        .padding(start = start, end = Spacing.gutter)
        .fillMaxWidth()
        .height(1.dp)
        .background(NmTheme.colors.divider),
)

@Composable
fun ToggleRow(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .semantics { stateDescription = if (checked) "On" else "Off" }
            .padding(horizontal = Spacing.gutter, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(28.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = colors.textPrimary)
            if (subtitle != null) Text(subtitle, modifier = Modifier.padding(top = Spacing.xxs), style = NmTheme.type.caption, color = colors.textSecondary)
        }
        Spacer(Modifier.width(Spacing.m))
        DotSwitch(checked)
    }
}

/** Minimal pill switch: hollow when off, accent with a white dot when on. */
@Composable
fun DotSwitch(checked: Boolean) {
    val colors = NmTheme.colors
    val track by animateColorAsState(if (checked) colors.accent else colors.surfaceHigh, label = "track")
    val thumbColor by animateColorAsState(if (checked) colors.onAccent else colors.textSecondary, label = "thumb")
    val offset by animateDpAsState(
        if (checked) 20.dp else 0.dp,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "offset",
    )
    Box(
        Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .border(1.dp, if (checked) Color.Transparent else colors.divider, RoundedCornerShape(50))
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}
