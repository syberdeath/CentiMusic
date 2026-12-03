package com.centimusic.messages.ui.settings

import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.TextSize
import com.centimusic.messages.data.ThemeMode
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
        Row(Modifier.padding(horizontal = Spacing.xs, vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(Spacing.touchTarget).clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(NmIcons.Back, "Back", tint = c.textPrimary) }
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = Spacing.xxl),
        ) {
            Text("SETTINGS", style = t.screenTitle, color = c.textPrimary, modifier = Modifier.padding(horizontal = Spacing.gutter))
            Spacer(Modifier.height(Spacing.l))

            Section("APPEARANCE")
            Choice(
                "Theme",
                options = ThemeMode.entries,
                selected = settings.theme,
                label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                onSelect = { mode -> onChange { it.copy(theme = mode) } },
            )
            Choice(
                "Text size",
                options = TextSize.entries,
                selected = settings.textSize,
                label = { it.label },
                onSelect = { size -> onChange { it.copy(textSize = size) } },
            )

            Section("INBOX")
            Toggle("Code chips", "Copy recent one-time codes straight from the inbox", settings.codeChips) { v ->
                onChange { it.copy(codeChips = v) }
            }
            Toggle("Bank amounts", "Show −₹2,500 / +₹1,000 beside bank alerts", settings.bankAmounts) { v ->
                onChange { it.copy(bankAmounts = v) }
            }
            Action(
                "Mark all as read",
                if (unread > 0) "$unread unread" else "Nothing unread",
                enabled = unread > 0,
                onClick = onMarkAllRead,
            )

            Section("NOTIFICATIONS")
            Toggle("Notifications", "Alert me when a text arrives", settings.notifications) { v ->
                onChange { it.copy(notifications = v) }
            }
            Toggle("Copy button for codes", "Adds “Copy 482913” to code notifications", settings.copyAction, settings.notifications) { v ->
                onChange { it.copy(copyAction = v) }
            }
            Toggle("Clear codes after 10 min", "Codes expire; so do their notifications", settings.autoClearCodes, settings.notifications) { v ->
                onChange { it.copy(autoClearCodes = v) }
            }
            Toggle("Hide on lock screen", "Show only the sender until you unlock", settings.hideOnLockScreen, settings.notifications) { v ->
                onChange { it.copy(hideOnLockScreen = v) }
            }
            Action("Sound & vibration", "Android notification settings") {
                context.startActivity(
                    Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }

            Section("ABOUT")
            Text(
                "CentiMessages has no internet access. Your texts stay on this phone; read and pinned " +
                    "states are kept only inside this app.",
                style = t.bodySmall,
                color = c.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s),
            )
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = NmTheme.type.dotCaption,
        color = NmTheme.colors.textTertiary,
        modifier = Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xxl, bottom = Spacing.s),
    )
}

@Composable
private fun Toggle(title: String, detail: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = Spacing.gutter, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = if (enabled) c.textPrimary else c.textTertiary)
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary)
        }
        Spacer(Modifier.width(Spacing.l))
        DotSwitch(checked && enabled)
    }
}

/** A pill switch whose knob is a single dot: red when on. */
@Composable
private fun DotSwitch(on: Boolean) {
    val c = NmTheme.colors
    val track by animateColorAsState(if (on) c.inverse else c.surfaceHigh, label = "track")
    val knob by animateColorAsState(if (on) c.accent else c.textTertiary, label = "knob")
    val x by animateDpAsState(if (on) 22.dp else 0.dp, label = "x")
    Box(Modifier.width(48.dp).height(26.dp).clip(CircleShape).background(track).padding(4.dp)) {
        Box(Modifier.offset(x = x).size(18.dp).background(knob, CircleShape))
    }
}

@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val c = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.m)) {
        Text(title, style = NmTheme.type.title, color = c.textPrimary)
        Spacer(Modifier.height(Spacing.s))
        Row(
            Modifier.fillMaxWidth().clip(CircleShape).background(c.surface).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val on = option == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (on) c.inverse else c.surface)
                        .clickable { onSelect(option) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label(option).uppercase(), style = NmTheme.type.dotCaption, color = if (on) c.onInverse else c.textSecondary)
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
            .padding(horizontal = Spacing.gutter, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = if (enabled) c.textPrimary else c.textTertiary)
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary)
        }
        Icon(NmIcons.Back, null, tint = c.textTertiary, modifier = Modifier.size(18.dp).graphicsLayer(scaleX = -1f))
    }
}
