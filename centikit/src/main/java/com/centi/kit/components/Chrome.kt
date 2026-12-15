package com.centi.kit.components

import androidx.compose.foundation.background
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
 * The header every Centi home screen uses: the app's name in dot-matrix type, a red dot with the
 * current section in gold under it, and the actions on the right.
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
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.screenTitle, color = colors.textPrimary, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                Spacer(Modifier.width(Spacing.s))
                Kicker(section, color = colors.gold)
            }
        }
        actions()
    }
}

/** The floating dock at the bottom of every Centi home screen. Put [DockItem]s inside. */
@Composable
fun Dock(modifier: Modifier = Modifier, maxWidth: Dp = 280.dp, content: @Composable RowScope.() -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Spacing.l, end = Spacing.l, top = 6.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .height(64.dp)
                .mechanicalBorder(RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(NmTheme.colors.surface),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * One dock button: icon, dot-matrix label and a red dot under the selected one. [badge] shows a
 * red LED with a count (unread texts, missed calls).
 */
@Composable
fun RowScope.DockItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    badge: Int = 0,
    icon: @Composable (tint: Color) -> Unit,
) {
    val colors = NmTheme.colors
    Column(
        Modifier
            .weight(1f)
            .height(64.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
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
        Box {
            icon(if (selected) colors.textPrimary else colors.textTertiary)
            if (badge > 0) {
                CountLed(badge, Modifier.align(Alignment.TopEnd).offset(x = 9.dp, y = (-5).dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label.uppercase(),
            style = NmTheme.type.dotCaption.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = if (selected) colors.textPrimary else colors.textTertiary,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) colors.accent else Color.Transparent))
    }
}

/** A small red LED with a number in it. */
@Composable
fun CountLed(count: Int, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    Box(
        modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(colors.accent),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 9) "9+" else count.toString(),
            style = NmTheme.type.dotCaption.copy(fontSize = 9.sp, lineHeight = 10.sp),
            color = colors.onAccent,
        )
    }
}

/**
 * A filter pill, as in CentiDial's Recents: the active one is filled (gold in Iron Man), the rest
 * outlined. [dot] adds a red LED (e.g. missed calls); [count] shows a number after the label.
 */
@Composable
fun FilterPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
    count: Int = 0,
) {
    val colors = NmTheme.colors
    Row(
        modifier
            .height(36.dp)
            .then(if (active) Modifier else Modifier.mechanicalBorder(RoundedCornerShape(50)))
            .clip(RoundedCornerShape(50))
            .background(if (active) colors.inverse else colors.surface)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            label.uppercase(),
            style = NmTheme.type.dotCaption.copy(fontSize = 11.sp, lineHeight = 13.sp),
            color = if (active) colors.onInverse else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            CountLed(count)
        }
    }
}

/** A row of [FilterPill]s that share the width equally. */
@Composable
fun <T> FilterPills(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    dot: (T) -> Boolean = { false },
    count: (T) -> Int = { 0 },
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        options.forEach { option ->
            FilterPill(
                label(option),
                option == selected,
                { onSelect(option) },
                Modifier.weight(1f),
                dot = dot(option),
                count = count(option),
            )
        }
    }
}

/** The capsule search field under the header. */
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
        textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focus),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .mechanicalBorder(RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(colors.surface)
                    .padding(start = Spacing.l, end = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DialIcons.Search, null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.m))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = NmTheme.type.title, color = colors.textTertiary, maxLines = 1)
                    inner()
                }
                if (value.isNotEmpty()) {
                    NmIconButton(DialIcons.Close, "Clear", { onChange("") }, tint = colors.textSecondary, iconSize = 18.dp)
                }
            }
        },
    )
}

/** Round call button used in lists: a surface circle with a handset, edged in gold in Iron Man. */
@Composable
fun CallButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, missed: Boolean = false) {
    val colors = NmTheme.colors
    Box(
        modifier
            .size(44.dp)
            .mechanicalBorder(CircleShape)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClickLabel = "Call", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            DialIcons.PhoneOutline, contentDescription,
            tint = if (missed) colors.accent else colors.textPrimary,
            modifier = Modifier.size(20.dp),
        )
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
