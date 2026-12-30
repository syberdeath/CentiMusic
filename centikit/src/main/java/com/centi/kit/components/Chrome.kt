package com.centi.kit.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/**
 * The CentiSuite header: the app's mark in a tinted tile, the app's name large, and under it a small
 * status line with an accent dot ("3 UNREAD", "RECENTS"). The actions sit on the right.
 */
@Composable
fun AppHeader(
    title: String,
    section: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = NmTheme.colors
    val wall = colors.scene == com.centi.kit.theme.Scene.WALLPAPER
    val tile = if (wall) CookieShape else RoundedCornerShape(14.dp)
    // The mark swings whenever a page comes in.
    val swing = remember { Animatable(0f) }
    val moving = LocalArcMotion.current
    LaunchedEffect(title, section.filter(Char::isLetter)) {
        if (!moving) return@LaunchedEffect
        swing.snapTo(-28f)
        swing.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 260f))
    }
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.s, bottom = Spacing.xs)
            .height(60.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .graphicsLayer { rotationZ = swing.value }
                .clip(tile)
                .background(colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f))
                .border(1.dp, colors.accent.copy(alpha = 0.3f), tile),
            contentAlignment = Alignment.Center,
        ) {
            SuiteMark(LocalSuiteApp.current, Modifier.size(22.dp))
        }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = NmTheme.type.brand.copy(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (section.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        section.uppercase(),
                        style = NmTheme.type.dotCaption.copy(fontSize = 10.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        actions()
    }
}

/**
 * The CentiSuite bottom bar: a floating pill over a soft fade, so lists slide under it cleanly.
 * Put [DockItem]s inside; the selected one sits in an accent capsule. The pill's edge takes the
 * theme's colours (red-gold-green on Reggae, neon on Neon...). [maxWidth] is kept for older callers.
 */
@Composable
fun Dock(modifier: Modifier = Modifier, @Suppress("UNUSED_PARAMETER") maxWidth: Dp = 280.dp, content: @Composable RowScope.() -> Unit) {
    val colors = NmTheme.colors
    val pill = RoundedCornerShape(32.dp)
    val edge: Brush = when (colors.scene) {
        com.centi.kit.theme.Scene.REGGAE -> Brush.horizontalGradient(listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853)))
        com.centi.kit.theme.Scene.NEON -> Brush.horizontalGradient(listOf(Color(0xFFFF2BD6), Color(0xFF8A5CFF), Color(0xFF21E6FF)))
        com.centi.kit.theme.Scene.GALAXY -> Brush.horizontalGradient(listOf(Color(0xFFB65CFF), Color(0xFF5CC8FF), Color(0xFFFF7AC8)))
        com.centi.kit.theme.Scene.JAZZ -> Brush.horizontalGradient(listOf(Color(0x66D4AF37), Color(0xFFD4AF37), Color(0x66D4AF37)))
        com.centi.kit.theme.Scene.EMO -> Brush.horizontalGradient(listOf(colors.cardBorder, colors.accent.copy(alpha = 0.7f), colors.cardBorder))
        else -> SolidColor(if (colors.cardBorder.alpha > 0.05f) colors.cardBorder else colors.divider)
    }
    Box(modifier.fillMaxWidth()) {
        // A fade behind the pill so rows passing under it don't clash with it.
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, colors.background.copy(alpha = 0.82f), colors.background.copy(alpha = 0.96f)))),
        )
        Row(
            Modifier
                .align(Alignment.Center)
                .navigationBarsPadding()
                .padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.m)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(16.dp, pill, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
                .clip(pill)
                .background(lerp(colors.surface, colors.surfaceHigh, 0.5f).copy(alpha = 0.97f))
                .border(1.dp, edge, pill)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** One bottom-bar button: icon over label; the selected one sits in an accent capsule. [badge] adds a count. */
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
    val wall = colors.scene == com.centi.kit.theme.Scene.WALLPAPER
    val tint = lerp(colors.textSecondary, if (wall) colors.textPrimary else colors.accent, lit)
    val iconTint = if (wall) lerp(colors.textSecondary, colors.onAccent, lit) else tint
    // The chosen icon hops up and settles.
    val hop by animateFloatAsState(if (selected) 1f else 0f, if (selected) spring(dampingRatio = 0.38f, stiffness = 380f) else tween(160), label = "hop")
    Column(
        Modifier
            .weight(1f + 0.35f * lit)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(colors.accent.copy(alpha = if (wall) 0f else (if (colors.isDark) 0.16f else 0.12f) * lit))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.accent),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                contentDescription = if (badge > 0) "$label, $badge new" else label
                this.selected = selected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    // Rests at its own size and place, so a badge stays inside the capsule.
                    val s = 0.9f + 0.1f * hop
                    scaleX = s; scaleY = s
                    translationY = 5.dp.toPx() * (1f - hop) * lit
                }
                .drawBehind {
                    // Wallpaper: a scalloped marker rolls in behind the icon.
                    if (wall && lit > 0f) drawPath(cookie(center, 16.dp.toPx() * hop.coerceAtLeast(0f), 8, hop * 1.4f, 0.1f), colors.accent, lit)
                },
        ) {
            icon(iconTint)
            if (badge > 0) {
                CountLed(badge, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            style = NmTheme.type.caption.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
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
    val scroll = rememberScrollState()
    // Where the selected chip is, so it's never left half hidden on a narrow screen.
    val start = remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    val end = remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 32.dp.roundToPx() }
    LaunchedEffect(start.intValue, end.intValue, scroll.viewportSize, scroll.maxValue) {
        if (start.intValue < 0 || scroll.viewportSize == 0 || scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
        val past = end.intValue + margin - scroll.viewportSize
        if (scroll.value < past) scroll.animateScrollTo(past.coerceAtMost(scroll.maxValue))
        else if (scroll.value > start.intValue - margin) scroll.animateScrollTo((start.intValue - margin).coerceAtLeast(0))
    }
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        options.forEach { option ->
            FilterPill(
                label(option),
                option == selected,
                { onSelect(option) },
                if (option == selected) {
                    Modifier.onPlaced {
                        start.intValue = it.positionInParent().x.toInt()
                        end.intValue = start.intValue + it.size.width
                    }
                } else {
                    Modifier
                },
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
                    .height(50.dp)
                    .border(1.dp, if (value.isNotEmpty()) colors.accent.copy(alpha = 0.5f) else colors.divider, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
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
