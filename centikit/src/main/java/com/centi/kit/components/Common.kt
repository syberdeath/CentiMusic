package com.centi.kit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.DotGlyphs
import com.centi.kit.theme.DotIcon
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** 48dp touch target around a 24dp icon. */
@Composable
fun NmIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NmTheme.colors.textPrimary,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(Spacing.touchTarget)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = if (enabled) tint else tint.copy(alpha = 0.3f), modifier = Modifier.size(iconSize))
    }
}

/** Icon on a soft circular surface, for list and settings rows. */
@Composable
fun CircleIcon(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 48.dp, tint: Color = NmTheme.colors.textPrimary) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(NmTheme.colors.surfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

/** Compact pill for secondary actions; [filled] makes it the strong inverse colour. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = false,
    accent: Boolean = false,
) {
    val colors = NmTheme.colors
    val bg = when {
        accent -> colors.accent
        filled -> colors.inverse
        else -> colors.surfaceHigh
    }
    val content = when {
        accent -> colors.onAccent
        filled -> colors.onInverse
        else -> colors.textPrimary
    }
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text.uppercase(), style = NmTheme.type.label, color = content, maxLines = 1)
    }
}

/** Nothing OS-style dotted rule. */
@Composable
fun NmDivider(modifier: Modifier = Modifier) {
    val color = NmTheme.colors.textPrimary
    Canvas(
        modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val step = 5.dp.toPx()
        val r = 0.7.dp.toPx()
        var x = r
        while (x < size.width) {
            drawCircle(color, radius = r, center = Offset(x, size.height / 2), alpha = 0.22f)
            x += step
        }
    }
}

/** Small uppercase dot-matrix label: "FAVOURITES". */
@Composable
fun Kicker(text: String, modifier: Modifier = Modifier, color: Color = NmTheme.colors.textSecondary) {
    Text(text.uppercase(), style = NmTheme.type.dotCaption, color = color, modifier = modifier)
}

/** Large dot-matrix screen title with trailing actions. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = NmTheme.type.screenTitle, color = NmTheme.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

/** Back arrow + optional small title + actions, for detail screens. */
@Composable
fun TopBar(onBack: () -> Unit, modifier: Modifier = Modifier, title: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NmIconButton(DialIcons.Back, "Back", onBack)
        Text(
            title.orEmpty(),
            style = NmTheme.type.title,
            color = NmTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** Row with a circular icon, title, subtitle, value and chevron. */
@Composable
fun NavigationRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    iconSize: Dp = 40.dp,
    showChevron: Boolean = true,
    iconTint: Color = NmTheme.colors.accent,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(icon, size = iconSize, tint = iconTint)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = NmTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(subtitle, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Text(value, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary)
            Spacer(Modifier.width(Spacing.xs))
        }
        if (showChevron) {
            Icon(DialIcons.ChevronRight, contentDescription = null, tint = NmTheme.colors.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

/** A settings row with a dot switch. */
@Composable
fun ToggleRow(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .semantics { stateDescription = if (checked) "On" else "Off" }
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(icon, size = 40.dp, tint = colors.accent)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = colors.textPrimary)
            if (subtitle != null) Text(subtitle, style = NmTheme.type.caption, color = colors.textSecondary)
        }
        Spacer(Modifier.width(Spacing.m))
        DotSwitch(checked)
    }
}

/** Minimal pill switch: hollow when off, red with a white dot when on. */
@Composable
fun DotSwitch(checked: Boolean) {
    val colors = NmTheme.colors
    val track by animateColorAsState(if (checked) colors.accent else colors.surfaceHigh, label = "track")
    val thumbColor by animateColorAsState(if (checked) colors.onAccent else colors.textSecondary, label = "thumb")
    val offset by animateDpAsState(if (checked) 18.dp else 0.dp, label = "offset")
    Box(
        Modifier
            .size(width = 42.dp, height = 24.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(16.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

/** CentiSuite's hairline edge on cards and controls; none in the Nothing themes. */
@Composable
fun Modifier.mechanicalBorder(shape: androidx.compose.ui.graphics.Shape): Modifier {
    val border = NmTheme.colors.cardBorder
    return if (border.alpha < 0.01f) this else this.border(1.dp, border, shape)
}

/** A faint lattice of dots behind content, like a dot display at rest. */
@Composable
fun Modifier.dotField(spacing: Dp = 22.dp, alpha: Float = 0.05f): Modifier {
    val color = NmTheme.colors.textPrimary
    return this.drawBehind {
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
    }
}

/** A grouped card: dark metal, a faint sheen at the top, a hairline edge. */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = NmTheme.colors
    Column(
        modifier
            .padding(horizontal = Spacing.l)
            .fillMaxWidth()
            .mechanicalBorder(RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(colors.surfaceHigh, colors.surface)))
            .padding(vertical = Spacing.xs),
        content = content,
    )
}

@Composable
fun CardDivider() = NmDivider(Modifier.padding(start = 76.dp, end = Spacing.l))

@Composable
fun GroupLabel(text: String) {
    // An accent dot, then the label: the same section mark as CentiKeys.
    Row(
        Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xxl, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(NmTheme.colors.accent))
        Spacer(Modifier.width(Spacing.s))
        Kicker(text)
    }
}

/** Centered message with an optional action, for empty and permission states. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    art: @Composable () -> Unit = { DotIcon(DotGlyphs.ArcReactor, NmTheme.colors.textTertiary, size = 88.dp, showGrid = false) },
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xxxl, vertical = Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        art()
        Spacer(Modifier.height(Spacing.xl))
        Text(title, style = NmTheme.type.sectionTitle, color = NmTheme.colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.s))
        Text(message, style = NmTheme.type.body, color = NmTheme.colors.textSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            PillButton(actionLabel, onAction, filled = true)
        }
    }
}

/** A choice list in a dialog, such as the theme picker. */
@Composable
fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(option) }
                            .padding(horizontal = Spacing.s, vertical = Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) colors.accent else colors.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) Box(Modifier.size(6.dp).clip(CircleShape).background(colors.onAccent))
                        }
                        Spacer(Modifier.width(Spacing.m))
                        Text(label(option), style = NmTheme.type.title, color = colors.textPrimary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = { Text(message, style = NmTheme.type.body, color = colors.textSecondary) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = colors.accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}
