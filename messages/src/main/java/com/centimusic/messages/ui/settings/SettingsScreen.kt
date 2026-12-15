package com.centimusic.messages.ui.settings

import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.Accent
import com.centimusic.messages.data.BubbleStyle
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.TextSize
import com.centimusic.messages.data.Thread
import com.centimusic.messages.data.ThemeMode
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.TopIcon
import com.centimusic.messages.ui.components.NmCard
import com.centimusic.messages.ui.components.RowDivider
import com.centimusic.messages.ui.components.SectionLabel
import com.centimusic.messages.ui.components.dotGrid
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Palette
import com.centimusic.messages.ui.theme.nmColors
import com.centimusic.messages.ui.theme.Spacing

@Composable
fun SettingsScreen(
    settings: Settings,
    unread: Int,
    onChange: ((Settings) -> Settings) -> Unit,
    onMarkAllRead: () -> Unit,
    onBack: (() -> Unit)? = null,
    blocked: List<Thread> = emptyList(),
    onUnblock: (address: String) -> Unit = {},
    bottomInset: Dp = 0.dp,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        if (onBack != null) {
            Row(Modifier.padding(horizontal = Spacing.xs, vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                TopIcon(NmIcons.Back, "Back", onBack)
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(if (onBack != null) Modifier.navigationBarsPadding() else Modifier)
                .padding(start = Spacing.l, end = Spacing.l, bottom = bottomInset + 40.dp),
        ) {
            Text(
                "Settings",
                style = t.display,
                color = c.textPrimary,
                modifier = Modifier.padding(start = Spacing.xs, top = if (onBack != null) Spacing.xs else Spacing.l + 6.dp),
            )

            SectionLabel("Theme")
            ThemePicker(settings.theme) { mode -> onChange { it.copy(theme = mode) } }
            Spacer(Modifier.height(Spacing.m))
            NmCard {
                Toggle(
                    "Follow system",
                    "Nothing Dark or Light to match your phone",
                    settings.theme == ThemeMode.SYSTEM,
                ) { on -> onChange { it.copy(theme = if (on) ThemeMode.SYSTEM else ThemeMode.NOTHING_DARK) } }
                RowDivider()
                Preview()
                RowDivider()
                AccentPicker(settings.accent) { a -> onChange { it.copy(accent = a) } }
                RowDivider()
                Toggle("Pure black", "True black background in dark themes, easy on OLED", settings.pureBlack, enabled = c.isDark) { v ->
                    onChange { it.copy(pureBlack = v) }
                }
                RowDivider()
                Choice(
                    "Your bubbles",
                    options = BubbleStyle.entries,
                    selected = settings.bubbles,
                    label = { it.label },
                    onSelect = { b -> onChange { it.copy(bubbles = b) } },
                )
                RowDivider()
                Choice(
                    "Text size",
                    options = TextSize.entries,
                    selected = settings.textSize,
                    label = { it.label },
                    onSelect = { size -> onChange { it.copy(textSize = size) } },
                )
            }

            SectionLabel("Inbox")
            NmCard {
                Toggle("Copy code chips", "Show “Copy 482913” under recent one-time codes", settings.codeChips) { v ->
                    onChange { it.copy(codeChips = v) }
                }
                RowDivider()
                Action(
                    "Mark all as read",
                    if (unread > 0) "$unread unread" else "Nothing unread",
                    enabled = unread > 0,
                    onClick = onMarkAllRead,
                )
            }

            if (blocked.isNotEmpty()) {
                SectionLabel("Blocked · ${blocked.size}")
                NmCard {
                    blocked.forEachIndexed { i, th ->
                        if (i > 0) RowDivider()
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.m),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(th.name, size = 40.dp, photoUri = th.photoUri)
                            Spacer(Modifier.width(Spacing.l))
                            Text(th.name, style = t.title, color = c.textPrimary, modifier = Modifier.weight(1f))
                            Text(
                                "Unblock",
                                style = t.body,
                                color = c.accent,
                                modifier = Modifier.clip(CircleShape).clickable { onUnblock(th.address) }.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            SectionLabel("Notifications")
            NmCard {
                Toggle("Notifications", "Alert me when a text arrives", settings.notifications) { v ->
                    onChange { it.copy(notifications = v) }
                }
                RowDivider()
                Toggle("Copy button for codes", "Adds “Copy 482913” to code alerts", settings.copyAction, settings.notifications) { v ->
                    onChange { it.copy(copyAction = v) }
                }
                RowDivider()
                Toggle("Clear codes after 10 min", "Codes expire, so do their alerts", settings.autoClearCodes, settings.notifications) { v ->
                    onChange { it.copy(autoClearCodes = v) }
                }
                RowDivider()
                Toggle("Hide on lock screen", "Show only the sender until you unlock", settings.hideOnLockScreen, settings.notifications) { v ->
                    onChange { it.copy(hideOnLockScreen = v) }
                }
                RowDivider()
                Action("Sound & vibration", "Android notification settings") {
                    context.startActivity(
                        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }
            }

            SectionLabel("About")
            NmCard {
                Column(Modifier.padding(Spacing.xl)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Reactor(size = 28.dp, spinning = false)
                        Spacer(Modifier.width(Spacing.m))
                        Text("OFFLINE BY DESIGN", style = t.monoStrong, color = c.textPrimary)
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        "CentiMessages has no internet access. Your texts stay on this phone; read, pinned, " +
                            "starred, muted and blocked states are kept only inside this app.",
                        style = t.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }
        }
    }
}

/** A live sample of the current theme: two bubbles on the chat dot grid. */
@Composable
private fun Preview() {
    val c = NmTheme.colors
    val t = NmTheme.type
    val solid = NmTheme.bubbleStyle == BubbleStyle.SOLID
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.background)
            .dotGrid(c.textTertiary.copy(alpha = 0.14f), step = 12.dp, radius = 0.8.dp)
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Box(
            Modifier
                .widthIn(max = 240.dp)
                .clip(shape)
                .background(c.surfaceHigh)
                .border(1.dp, c.divider, shape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your code is ", style = t.body, color = c.textPrimary)
                Text("482913", style = t.monoStrong.copy(fontSize = t.body.fontSize), color = c.textPrimary)
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Row(
                Modifier
                    .clip(shape)
                    .background(if (solid) c.accent else c.surface)
                    .border(1.3.dp, c.accent.copy(alpha = 0.85f), shape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text("Got it, thanks", style = t.body, color = if (solid) c.onAccent else c.textPrimary)
                Spacer(Modifier.width(Spacing.s))
                Icon(NmIcons.Check, null, tint = if (solid) c.onAccent else c.accent, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** Three theme cards, each a tiny picture of the app in that theme. */
@Composable
private fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            ThemeMode.IRON_MAN to Palette.IRON_MAN,
            ThemeMode.NOTHING_DARK to Palette.NOTHING_DARK,
            ThemeMode.NOTHING_LIGHT to Palette.NOTHING_LIGHT,
        ).forEach { (mode, palette) ->
            ThemeCard(mode, palette, mode == selected, Modifier.weight(1f)) { onSelect(mode) }
        }
    }
}

@Composable
private fun ThemeCard(mode: ThemeMode, palette: Palette, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = NmTheme.colors
    // Each card is drawn in its own palette, whatever the app is wearing now.
    val p = nmColors(palette, pureBlack = false, accent = Accent.RED)
    val shape = RoundedCornerShape(20.dp)
    val edge by animateColorAsState(if (on) c.accent else c.divider, label = "edge")
    Column(
        modifier
            .clip(shape)
            .background(c.surface)
            .border(if (on) 1.6.dp else 1.dp, edge, shape)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp)
            .semantics { contentDescription = "${mode.label} theme" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(p.background)
                .dotGrid(p.textTertiary.copy(alpha = 0.18f), step = 8.dp, radius = 0.6.dp)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(Modifier.width(34.dp).height(5.dp).clip(CircleShape).background(p.textPrimary))
            Box(Modifier.fillMaxWidth(0.75f).height(14.dp).clip(CircleShape).background(p.surfaceHigh))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.fillMaxWidth(0.6f).height(14.dp).clip(CircleShape).background(p.surface).border(1.dp, p.accent, CircleShape))
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(18.dp).height(1.5.dp).background(p.accent))
                Spacer(Modifier.width(4.dp))
                Box(Modifier.width(24.dp).height(1.5.dp).background(p.gold))
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(12.dp).clip(CircleShape).background(p.accent))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            mode.label,
            style = NmTheme.type.bodySmall,
            color = if (on) c.textPrimary else c.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun AccentPicker(selected: Accent, onSelect: (Accent) -> Unit) {
    val c = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.l)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Accent", style = NmTheme.type.title, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(selected.label.uppercase(), style = NmTheme.type.mono, color = c.textSecondary)
        }
        Spacer(Modifier.height(Spacing.m))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Accent.entries.forEach { a ->
                val swatch = if (a == Accent.MONO) c.inverse else Color(a.argb)
                val on = a == selected
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (on) c.textPrimary else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .selectable(on, role = Role.RadioButton) { onSelect(a) }
                        .semantics { contentDescription = "${a.label} accent" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (a == Accent.MONO) {
                        // Half black, half white: the "no colour" option.
                        Box(Modifier.fillMaxSize().padding(start = 16.dp).background(c.onInverse))
                    }
                }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, detail: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = if (enabled) c.textPrimary else c.textTertiary)
            Spacer(Modifier.height(2.dp))
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary)
        }
        Spacer(Modifier.width(Spacing.l))
        DotSwitch(checked && enabled)
    }
}

/** Nothing-style switch: a pill track and a single dot that lights up red. */
@Composable
private fun DotSwitch(on: Boolean) {
    val c = NmTheme.colors
    val track by animateColorAsState(if (on) c.accent.copy(alpha = 0.35f) else c.surfaceHigh, label = "track")
    val knob by animateColorAsState(if (on) c.accent else c.textTertiary, label = "knob")
    val x by animateDpAsState(if (on) 22.dp else 0.dp, label = "x")
    Box(Modifier.width(50.dp).height(28.dp).clip(CircleShape).background(track).padding(5.dp)) {
        Box(Modifier.offset(x = x).size(18.dp).background(knob, CircleShape))
    }
}

@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val c = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.l)) {
        Text(title, style = NmTheme.type.title, color = c.textPrimary)
        Spacer(Modifier.height(Spacing.m))
        Row(
            Modifier.fillMaxWidth().clip(CircleShape).background(c.surfaceHigh).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val on = option == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (on) c.accent else Color.Transparent)
                        .selectable(on, role = Role.RadioButton) { onSelect(option) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label(option).uppercase(), style = NmTheme.type.monoStrong, color = if (on) c.onAccent else c.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun Action(title: String, detail: String, enabled: Boolean = true, onClick: () -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = if (enabled) c.textPrimary else c.textTertiary)
            Spacer(Modifier.height(2.dp))
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary)
        }
        Icon(NmIcons.Back, null, tint = c.textTertiary, modifier = Modifier.size(18.dp).graphicsLayer(scaleX = -1f))
    }
}
