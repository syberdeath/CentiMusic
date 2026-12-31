package com.centimusic.messages.ui.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.BubbleStyle
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.TextSize
import com.centimusic.messages.data.Thread
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.dotGrid
import com.centimusic.messages.ui.theme.NmIcons
import com.centi.kit.components.AppHeader
import com.centi.kit.components.CardDivider
import com.centi.kit.components.CircleIcon
import com.centi.kit.components.DotSwitch
import com.centi.kit.components.GroupLabel
import com.centi.kit.components.Kicker
import com.centi.kit.components.NmDivider
import com.centi.kit.components.LookSection
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.TopBar
import com.centi.kit.look.LookStore
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.DialIcons
import com.centi.kit.time.Alarms
import com.centimusic.messages.ui.chat.SavedRepliesDialog
import com.centi.kit.theme.NmTheme
import com.centimusic.messages.ui.theme.bubbleStyle
import com.centi.kit.theme.Spacing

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
    smsApp: Boolean = false,
    smsAppRefused: Boolean = false,
    onSmsApp: () -> Unit = {},
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current

    val look = rememberSharedLook()
    val lookStore = remember { LookStore.get(context) }

    var editingReplies by remember { mutableStateOf(false) }
    if (editingReplies) SavedRepliesDialog(
        settings.savedReplies,
        onSave = { list -> onChange { it.copy(savedReplies = list) }; editingReplies = false },
        onDismiss = { editingReplies = false },
    )

    Column(Modifier.fillMaxSize().background(c.background)) {
        if (onBack != null) {
            TopBar(onBack)
        } else {
            AppHeader("CentiMessage", "Settings")
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(if (onBack != null) Modifier.navigationBarsPadding() else Modifier)
                .padding(bottom = bottomInset + 40.dp),
        ) {
            if (onBack != null) {
                Text(
                    "Settings",
                    style = t.screenTitle,
                    color = c.textPrimary,
                    modifier = Modifier.padding(horizontal = Spacing.gutter),
                )
            }

            GroupLabel(if (smsApp) "SMS app" else "Missing codes?")
            SettingsCard {
                Action(
                    NmIcons.Chat,
                    if (smsApp) "CentiMessage is your SMS app" else "Get every code",
                    when {
                        smsApp -> "All codes arrive right away. Tap to change"
                        smsAppRefused -> "Not switched. If Android blocked it, open App info, tap ⋮, then Allow restricted settings, and try again"
                        else -> "Android hides some codes, such as BOTIM's, until CentiMessage is your SMS app"
                    },
                    onClick = onSmsApp,
                )
            }

            LookSection(look, onChange = { change -> lookStore.update(change) }) {
                Preview()
                NmDivider(Modifier.padding(horizontal = Spacing.l))
                Choice(
                    "Your bubbles",
                    options = BubbleStyle.entries,
                    selected = settings.bubbles,
                    label = { it.label },
                    onSelect = { b -> onChange { it.copy(bubbles = b) } },
                )
                NmDivider(Modifier.padding(horizontal = Spacing.l))
                Choice(
                    "Text size",
                    options = TextSize.entries,
                    selected = settings.textSize,
                    label = { it.label },
                    onSelect = { size -> onChange { it.copy(textSize = size) } },
                )
            }

            GroupLabel("Sending")
            SettingsCard {
                Toggle(DialIcons.Back, "Undo send", "Wait 5 seconds, so you can take a text back", settings.undoSend) { v ->
                    onChange { it.copy(undoSend = v) }
                }
                CardDivider()
                Action(DialIcons.Note, "Saved replies", settings.savedReplies.firstOrNull() ?: "None yet") { editingReplies = true }
                // Android may hold a text back some minutes while the phone sleeps, unless this is allowed.
                if (!Alarms.canBeExact(context)) {
                    CardDivider()
                    Action(DialIcons.Clock, "Send on the minute", "Scheduled texts can be a few minutes late until you allow alarms") {
                        runCatching {
                            context.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null)))
                        }
                    }
                }
            }

            GroupLabel("Inbox")
            SettingsCard {
                Toggle(NmIcons.Copy, "Copy code chips", "Show “Copy 482913” under recent one-time codes", settings.codeChips) { v ->
                    onChange { it.copy(codeChips = v) }
                }
                CardDivider()
                Action(
                    NmIcons.DoubleCheck,
                    "Mark all as read",
                    if (unread > 0) "$unread unread" else "Nothing unread",
                    enabled = unread > 0,
                    onClick = onMarkAllRead,
                )
            }

            if (blocked.isNotEmpty()) {
                GroupLabel("Blocked · ${blocked.size}")
                SettingsCard {
                    blocked.forEachIndexed { i, th ->
                        if (i > 0) CardDivider()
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

            GroupLabel("Notifications")
            SettingsCard {
                Toggle(NmIcons.Bell, "Notifications", "Alert me when a text arrives", settings.notifications) { v ->
                    onChange { it.copy(notifications = v) }
                }
                CardDivider()
                Toggle(NmIcons.Copy, "Copy button for codes", "Adds “Copy 482913” to code alerts", settings.copyAction, settings.notifications) { v ->
                    onChange { it.copy(copyAction = v) }
                }
                CardDivider()
                Toggle(DialIcons.Clock, "Clear codes after 10 min", "Codes expire, so do their alerts", settings.autoClearCodes, settings.notifications) { v ->
                    onChange { it.copy(autoClearCodes = v) }
                }
                CardDivider()
                Toggle(DialIcons.Shield, "Hide on lock screen", "Show only the sender until you unlock", settings.hideOnLockScreen, settings.notifications) { v ->
                    onChange { it.copy(hideOnLockScreen = v) }
                }
                CardDivider()
                Action(DialIcons.Vibrate, "Sound & vibration", "Android notification settings") {
                    context.startActivity(
                        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }
            }

            GroupLabel("About")
            SettingsCard {
                Column(Modifier.padding(Spacing.xl)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Reactor(size = 28.dp, spinning = false)
                        Spacer(Modifier.width(Spacing.m))
                        Kicker("Offline by design", color = c.textPrimary)
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        "CentiMessage has no internet access. Your texts stay on this phone; read, pinned, " +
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

@Composable
private fun Toggle(icon: ImageVector, title: String, detail: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(icon, size = 40.dp, tint = if (enabled) c.textPrimary else c.textTertiary)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f).padding(vertical = Spacing.xs)) {
            Text(title, style = NmTheme.type.title, color = if (enabled) c.textPrimary else c.textTertiary)
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary)
        }
        Spacer(Modifier.width(Spacing.m))
        DotSwitch(checked && enabled)
    }
}

@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val c = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.l)) {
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
private fun Action(icon: ImageVector, title: String, detail: String, enabled: Boolean = true, onClick: () -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(icon, size = 40.dp, tint = if (enabled) c.textPrimary else c.textTertiary)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f).padding(vertical = Spacing.xs)) {
            Text(title, style = NmTheme.type.title, color = if (enabled) c.textPrimary else c.textTertiary)
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary)
        }
        Icon(DialIcons.ChevronRight, null, tint = c.textTertiary, modifier = Modifier.size(20.dp))
    }
}
