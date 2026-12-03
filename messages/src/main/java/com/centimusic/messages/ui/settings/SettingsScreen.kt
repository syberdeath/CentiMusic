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
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.Accent
import com.centimusic.messages.data.BubbleStyle
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.TextSize
import com.centimusic.messages.data.ThemeMode
import com.centimusic.messages.ui.components.IconCircle
import com.centimusic.messages.ui.components.NmCard
import com.centimusic.messages.ui.components.RowDivider
import com.centimusic.messages.ui.components.SectionLabel
import com.centimusic.messages.ui.components.SignalDot
import com.centimusic.messages.ui.components.dotGrid
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

@Composable
fun SettingsScreen(
    settings: Settings,
    unread: Int,
    onChange: ((Settings) -> Settings) -> Unit,
    onMarkAllRead: () -> Unit,
    onBack: () -> Unit,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            IconCircle(NmIcons.Back, "Back", onBack)
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = 40.dp),
        ) {
            Text("Settings", style = t.display, color = c.textPrimary, modifier = Modifier.padding(start = Spacing.s, top = Spacing.s))

            SectionLabel("Theme")
            NmCard {
                Preview()
                RowDivider()
                Choice(
                    "Mode",
                    options = ThemeMode.entries,
                    selected = settings.theme,
                    label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                    onSelect = { mode -> onChange { it.copy(theme = mode) } },
                )
                RowDivider()
                AccentPicker(settings.accent) { a -> onChange { it.copy(accent = a) } }
                RowDivider()
                Toggle("Pure black", "True black background in dark mode, easy on OLED", settings.pureBlack, enabled = c.isDark) { v ->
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
                Toggle("Code card & chips", "Show recent one-time codes with a copy button", settings.codeChips) { v ->
                    onChange { it.copy(codeChips = v) }
                }
                RowDivider()
                Toggle("Bank amounts", "Show − ₹2,500 / + ₹1,000 on bank alerts", settings.bankAmounts) { v ->
                    onChange { it.copy(bankAmounts = v) }
                }
                RowDivider()
                Action(
                    "Mark all as read",
                    if (unread > 0) "$unread unread" else "Nothing unread",
                    enabled = unread > 0,
                    onClick = onMarkAllRead,
                )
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
                        SignalDot()
                        Spacer(Modifier.width(Spacing.s))
                        Text("OFFLINE BY DESIGN", style = t.monoStrong, color = c.textPrimary)
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        "CentiMessages has no internet access. Your texts stay on this phone; read and pinned " +
                            "states are kept only inside this app.",
                        style = t.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }
        }
    }
}

/** A live sample of the current theme: two bubbles and a code on a dot grid. */
@Composable
private fun Preview() {
    val c = NmTheme.colors
    val t = NmTheme.type
    val outline = NmTheme.bubbleStyle == BubbleStyle.OUTLINE
    val mineShape = RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .dotGrid(c.textTertiary.copy(alpha = 0.16f), step = 9.dp, radius = 0.9.dp)
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Box(
            Modifier
                .widthIn(max = 230.dp)
                .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
                .background(c.surfaceHigh)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your code is ", style = t.bodySmall, color = c.textPrimary)
                Text("482913", style = t.headline, color = c.textPrimary)
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Box(
                Modifier
                    .clip(mineShape)
                    .background(if (outline) Color.Transparent else c.inverse)
                    .then(if (outline) Modifier.border(1.2.dp, c.textSecondary, mineShape) else Modifier)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) { Text("Got it, thanks", style = t.bodySmall, color = if (outline) c.textPrimary else c.onInverse) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SignalDot()
            Spacer(Modifier.width(Spacing.s))
            Text("ACCENT", style = t.mono, color = c.accent)
        }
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
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (on) c.textPrimary else Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .selectable(on, role = Role.RadioButton) { onSelect(a) }
                        .semantics { contentDescription = "${a.label} accent" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (a == Accent.MONO) {
                        // Half black, half white: the "no colour" option.
                        Box(Modifier.fillMaxSize().padding(start = 17.dp).background(c.onInverse))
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

/** Nothing-style switch: a pill track and a single dot that lights up in the accent. */
@Composable
private fun DotSwitch(on: Boolean) {
    val c = NmTheme.colors
    val track by animateColorAsState(if (on) c.inverse else c.surfaceHigh, label = "track")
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
                        .background(if (on) c.inverse else Color.Transparent)
                        .selectable(on, role = Role.RadioButton) { onSelect(option) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label(option).uppercase(), style = NmTheme.type.monoStrong, color = if (on) c.onInverse else c.textSecondary)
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
