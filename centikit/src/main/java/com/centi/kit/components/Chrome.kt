package com.centi.kit.components

import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/**
 * The CentiSuite header: the app's red mark and name on the left ("CentiDial"), the actions on the
 * right. [section] is a small grey line under the name: "3 unread", "Recents".
 */
@Composable
fun AppHeader(
    title: String,
    section: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = NmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.xs, top = Spacing.m, bottom = Spacing.s)
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SuiteMark(LocalSuiteApp.current, Modifier.size(26.dp))
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.brand, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (section.isNotBlank()) {
                Text(section, style = NmTheme.type.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

/**
 * The CentiSuite bottom bar: full width, charcoal, a hairline on top. Put [DockItem]s inside; the
 * selected one lights up red with a glow and a bar above it. [maxWidth] is kept for older callers.
 */
@Composable
fun Dock(modifier: Modifier = Modifier, @Suppress("UNUSED_PARAMETER") maxWidth: Dp = 280.dp, content: @Composable RowScope.() -> Unit) {
    val colors = NmTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(colors.background.copy(alpha = 0.92f), colors.background))),
    ) {
        when (colors.scene) {
            com.centi.kit.theme.Scene.EMO -> Box(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, colors.accent.copy(alpha = 0.7f), Color.Transparent))),
            )
            com.centi.kit.theme.Scene.REGGAE -> Box(
                Modifier.fillMaxWidth().height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853)))),
            )
            com.centi.kit.theme.Scene.NEON -> Box(
                Modifier.fillMaxWidth().height(1.5.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF2BD6), Color(0xFF8A5CFF), Color(0xFF21E6FF)))),
            )
            com.centi.kit.theme.Scene.GALAXY -> Box(
                Modifier.fillMaxWidth().height(1.5.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFB65CFF), Color(0xFF5CC8FF), Color(0xFFFF7AC8)))),
            )
            com.centi.kit.theme.Scene.JAZZ -> Box(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFD4AF37), Color.Transparent))),
            )
            else -> Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** One bottom-bar button: icon and label, red with a glow when selected. [badge] adds a red count. */
@Composable
fun RowScope.DockItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    badge: Int = 0,
    icon: @Composable (tint: Color) -> Unit,
) {
    val colors = NmTheme.colors
    val lit by animateFloatAsState(if (selected) 1f else 0f, tween(260), label = "lit")
    val tint = lerp(colors.textSecondary, colors.accent, lit)
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp, color = colors.accent),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                contentDescription = if (badge > 0) "$label, $badge new" else label
                this.selected = selected
            }
            .drawBehind {
                if (lit > 0f) {
                    // A short red bar on the top edge, and a soft glow behind the icon.
                    val w = 28.dp.toPx() * lit
                    drawRoundRect(
                        colors.accent,
                        topLeft = Offset(center.x - w / 2, 0f),
                        size = Size(w, 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                    drawCircle(
                        Brush.radialGradient(
                            listOf(colors.accent.copy(alpha = 0.22f * lit), Color.Transparent),
                            center = Offset(center.x, size.height * 0.4f),
                            radius = 30.dp.toPx(),
                        ),
                        radius = 30.dp.toPx(),
                        center = Offset(center.x, size.height * 0.4f),
                    )
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            icon(tint)
            if (badge > 0) {
                CountLed(badge, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            style = NmTheme.type.caption.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
        )
    }
}

/** A small red badge with a number in it. */
@Composable
fun CountLed(count: Int, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    Box(
        modifier
            .defaultMinSize(minWidth = 18.dp)
            .height(18.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.accent)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            style = NmTheme.type.caption.copy(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold),
            color = colors.onAccent,
        )
    }
}

/**
 * A CentiSuite chip: the active one filled red, the rest charcoal with a hairline edge. [icon] sits
 * before the label; [dot] adds a red dot (missed calls); [count] a red badge after the label.
 */
@Composable
fun FilterPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
    count: Int = 0,
    icon: ImageVector? = null,
) {
    val colors = NmTheme.colors
    val bg by animateColorAsState(if (active) colors.inverse else colors.surface, tween(220), label = "chip")
    val fg = if (active) colors.onInverse else colors.textPrimary
    Row(
        modifier
            .height(36.dp)
            .then(if (active) Modifier.glow(colors.accent, 18.dp, 0.35f) else Modifier.border(1.dp, colors.divider, RoundedCornerShape(50)))
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if (active) colors.onAccent else colors.accent))
            Spacer(Modifier.width(6.dp))
        }
        if (icon != null) {
            Icon(icon, null, tint = if (active) fg else colors.textSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = NmTheme.type.bodySmall.copy(fontWeight = FontWeight.Medium), color = fg, maxLines = 1)
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            CountLed(count)
        }
    }
}

/** A scrolling row of [FilterPill]s, left-aligned. */
@Composable
fun <T> FilterPills(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    dot: (T) -> Boolean = { false },
    count: (T) -> Int = { 0 },
    icon: (T) -> ImageVector? = { null },
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        options.forEach { option ->
            FilterPill(
                label(option),
                option == selected,
                { onSelect(option) },
                dot = dot(option),
                count = count(option),
                icon = icon(option),
            )
        }
    }
}

/** The capsule search field: charcoal, a hairline edge, a red cursor. */
@Composable
fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search names & numbers",
    autoFocus: Boolean = true,
) {
    val colors = NmTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autoFocus) runCatching { focus.requestFocus() } }
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = NmTheme.type.body.copy(color = colors.textPrimary, fontSize = 15.sp),
        cursorBrush = SolidColor(colors.accent),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focus),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, colors.divider, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(colors.surface)
                    .padding(start = Spacing.l, end = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DialIcons.Search, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.m))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = NmTheme.type.body.copy(fontSize = 15.sp), color = colors.textSecondary, maxLines = 1)
                    inner()
                }
                if (value.isNotEmpty()) {
                    NmIconButton(DialIcons.Close, "Clear", { onChange("") }, tint = colors.textSecondary, iconSize = 18.dp)
                }
            }
        },
    )
}

/** Round call button for list rows: charcoal with a hairline edge and a red handset. */
@Composable
fun CallButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, missed: Boolean = false) {
    val colors = NmTheme.colors
    Box(
        modifier
            .size(42.dp)
            .border(1.dp, if (missed) colors.accent.copy(alpha = 0.6f) else colors.divider, CircleShape)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClickLabel = "Call", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(DialIcons.PhoneOutline, contentDescription, tint = colors.accent, modifier = Modifier.size(19.dp))
    }
}

/**
 * A list section heading as in CentiDial's Recents: the label in gold dot type, a dotted rule, and an
 * optional count ("TODAY ··········", "A ··········· 02"). A single [letter] uses the large dot type.
 */
@Composable
fun SectionRule(label: String, modifier: Modifier = Modifier, count: Int? = null, letter: Boolean = false) {
    val colors = NmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.l, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (letter) Text(label, style = NmTheme.type.sectionTitle, color = colors.textPrimary)
        else Kicker(label, color = colors.gold)
        Spacer(Modifier.width(Spacing.m))
        NmDivider(Modifier.weight(1f))
        if (count != null) {
            Spacer(Modifier.width(Spacing.m))
            Kicker(count.toString().padStart(2, '0'), color = colors.gold)
        }
    }
}

/** "Today", "Yesterday", "This week" or "Earlier": CentiDial's Recents groups. */
fun dayGroup(date: Long, now: Long = System.currentTimeMillis()): String {
    val zone = java.time.ZoneId.systemDefault()
    val day = java.time.Instant.ofEpochMilli(date).atZone(zone).toLocalDate()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return when (java.time.temporal.ChronoUnit.DAYS.between(day, today)) {
        0L -> "Today"
        1L -> "Yesterday"
        in 2L..6L -> "This week"
        else -> "Earlier"
    }
}
