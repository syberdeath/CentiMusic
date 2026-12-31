package com.centidial.ui.settings

import android.content.Context
import android.content.Intent
import android.telecom.TelecomManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.centidial.call.CallAlerts
import com.centidial.call.Telephony
import com.centidial.contacts.ExternalContacts
import com.centidial.data.AvatarStyle
import com.centidial.data.DialPrefs
import com.centidial.data.DialSettings
import com.centidial.data.IncomingStyle
import com.centidial.data.OrbitStyle
import com.centidial.data.StartTab
import com.centidial.ui.components.CallerOrb
import com.centi.kit.components.CardDivider
import com.centi.kit.components.ChoiceDialog
import com.centi.kit.components.CircleIcon
import com.centi.kit.components.GroupLabel
import com.centi.kit.components.LookSection
import com.centi.kit.look.LookStore
import com.centi.kit.look.rememberSharedLook
import com.centidial.ui.components.LocalPrefs
import com.centi.kit.components.NavigationRow
import com.centi.kit.components.NmDivider
import com.centi.kit.components.PillButton
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.ToggleRow
import com.centi.kit.components.TopBar
import com.centidial.ui.home.DialerActions
import com.centidial.ui.home.Screen
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import kotlin.math.PI
import kotlin.math.sin

private enum class SettingsDialog { Avatar, Orbit, Incoming, Replies, StartTab, ContactsApp, Privacy, About }

/** Phone settings that can hide an incoming call. */
private data class CallBlocks(val notificationsOn: Boolean, val popUpsOn: Boolean, val fullScreenOn: Boolean) {
    companion object {
        fun read(context: Context) = CallBlocks(
            CallAlerts.notificationsOn(context), CallAlerts.popUpsOn(context), CallAlerts.fullScreenOn(context),
        )
    }
}

@Composable
fun SettingsScreen(actions: DialerActions) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val prefs = LocalPrefs.current
    val look = rememberSharedLook()
    val lookStore = remember { LookStore.get(context) }
    val update: ((DialPrefs) -> DialPrefs) -> Unit = { change -> DialSettings.update(context, change) }
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    var isDefault by remember { mutableStateOf(Telephony.isDefaultDialer(context)) }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = Telephony.isDefaultDialer(context)
    }
    var blocks by remember { mutableStateOf(CallBlocks.read(context)) }
    // Read again when coming back from the phone's settings.
    LifecycleResumeEffect(Unit) {
        isDefault = Telephony.isDefaultDialer(context)
        blocks = CallBlocks.read(context)
        onPauseOrDispose {}
    }
    val version = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    fun launch(intent: Intent?) {
        intent ?: return
        runCatching { context.startActivity(intent) }
    }
    val telecom = remember { context.getSystemService(TelecomManager::class.java) }
    val contactsApp = remember(prefs.contactsPackage) { ExternalContacts.resolve(context) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xxxl)) {
        item {
            TopBar(onBack = actions.back)
            Text(
                "Settings",
                style = NmTheme.type.screenTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = Spacing.gutter),
            )
            Spacer(Modifier.height(Spacing.xl))
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIcon(DialIcons.Phone, size = 56.dp, tint = if (isDefault) colors.textPrimary else colors.accent)
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text("Phone app", style = NmTheme.type.title, color = colors.textPrimary)
                    Text(
                        if (isDefault) "CentiDial answers and shows your calls" else "Set CentiDial as default to use its call screen",
                        style = NmTheme.type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (!isDefault) {
                    Spacer(Modifier.width(Spacing.s))
                    PillButton("Set", { Telephony.defaultDialerRequest(context)?.let { roleLauncher.launch(it) } }, accent = true)
                }
            }
            Spacer(Modifier.height(Spacing.m))
            NmDivider(Modifier.padding(horizontal = Spacing.gutter))
        }

        item {
            LookSection(look, onChange = { change -> lookStore.update(change) })
        }
        item {
            GroupLabel("Appearance")
            SettingsCard {
                NavigationRow(DialIcons.Person, "Contact pictures", { dialog = SettingsDialog.Avatar }, value = prefs.avatarStyle.label)
                CardDivider()
                NavigationRow(DialIcons.Clock, "Caller animation", { dialog = SettingsDialog.Orbit }, value = prefs.orbitStyle.label)
                CardDivider()
                NavigationRow(DialIcons.Star, "Open on", { dialog = SettingsDialog.StartTab }, value = prefs.startTab.label)
            }
        }
        item {
            GroupLabel("Contacts")
            SettingsCard {
                // Contact management lives in the separate Contacts app; this picks which one.
                NavigationRow(
                    DialIcons.Person,
                    "Contacts app",
                    { dialog = SettingsDialog.ContactsApp },
                    subtitle = "Opened by the Contacts button, Contact and Save",
                    value = contactsApp?.label ?: "Not found",
                )
            }
        }
        item {
            GroupLabel("Incoming calls")
            SettingsCard {
                NavigationRow(
                    DialIcons.Incoming, "While using the phone", { dialog = SettingsDialog.Incoming },
                    value = prefs.incomingStyle.label,
                )
                CardDivider()
                NavigationRow(
                    DialIcons.Message, "Quick replies", { dialog = SettingsDialog.Replies },
                    subtitle = prefs.quickReplies.firstOrNull() ?: "None",
                )
                // Only what needs fixing on this phone.
                if (!blocks.notificationsOn) {
                    CardDivider()
                    NavigationRow(
                        DialIcons.Info, "Turn on notifications", { CallAlerts.openNotificationSettings(context) },
                        subtitle = "Off now, so missed calls don't show", iconTint = colors.accent,
                    )
                } else if (!blocks.popUpsOn) {
                    CardDivider()
                    NavigationRow(
                        DialIcons.Info, "Turn on call pop-ups", { CallAlerts.openPopUpSettings(context) },
                        subtitle = "Set Incoming calls to pop on screen", iconTint = colors.accent,
                    )
                }
                if (!blocks.fullScreenOn) {
                    CardDivider()
                    NavigationRow(
                        DialIcons.Info, "Allow full screen calls", { CallAlerts.openFullScreenSettings(context) },
                        subtitle = "Off now, so a locked phone may not light up", iconTint = colors.accent,
                    )
                }
                if (CallAlerts.hasMakerSwitches()) {
                    CardDivider()
                    NavigationRow(
                        DialIcons.Shield, "Lock screen and pop-ups", { CallAlerts.openMakerSettings(context) },
                        subtitle = "If calls stay hidden, allow both here",
                    )
                }
            }
        }
        item {
            GroupLabel("Calls")
            SettingsCard {
                ToggleRow(DialIcons.Flip, "Flip to silence", "Turn the phone face down to stop the ringing", prefs.flipToSilence) { v ->
                    update { it.copy(flipToSilence = v) }
                }
                CardDivider()
                ToggleRow(DialIcons.Ear, "Screen off near ear", "Avoids accidental taps during calls", prefs.proximity) { v ->
                    update { it.copy(proximity = v) }
                }
                CardDivider()
                ToggleRow(DialIcons.Vibrate, "Vibrate when answered", null, prefs.vibrateOnConnect) { v ->
                    update { it.copy(vibrateOnConnect = v) }
                }
                CardDivider()
                ToggleRow(DialIcons.Vibrate, "Vibrate when a call ends", null, prefs.vibrateOnEnd) { v ->
                    update { it.copy(vibrateOnEnd = v) }
                }
                CardDivider()
                ToggleRow(DialIcons.Note, "Note after a call", "Offers to write something down", prefs.noteAfterCall) { v ->
                    update { it.copy(noteAfterCall = v) }
                }
            }
        }
        item {
            GroupLabel("Keypad")
            SettingsCard {
                NavigationRow(
                    DialIcons.Phone, "Speed dial", { actions.open(Screen.SpeedDialPage()) }, subtitle = "Hold a key to call someone",
                    value = prefs.speedDial.size.takeIf { it > 0 }?.toString(),
                )
                CardDivider()
                ToggleRow(DialIcons.Speaker, "Dial pad tones", "Also follows the system sound setting", prefs.keypadTones) { v ->
                    update { it.copy(keypadTones = v) }
                }
                CardDivider()
                ToggleRow(DialIcons.Vibrate, "Keypad vibration", null, prefs.keypadHaptics) { v ->
                    update { it.copy(keypadHaptics = v) }
                }
                CardDivider()
                ToggleRow(DialIcons.Search, "Smart search", "Find contacts by name as you dial (T9)", prefs.t9Search) { v ->
                    update { it.copy(t9Search = v) }
                }
            }
        }
        item {
            GroupLabel("Recents")
            SettingsCard {
                ToggleRow(DialIcons.Clock, "Group repeated calls", "Fold back-to-back calls from one number", prefs.groupRecents) { v ->
                    update { it.copy(groupRecents = v) }
                }
                CardDivider()
                ToggleRow(DialIcons.PhoneOutline, "Tap to call back", "Off: tapping a call shows its actions", prefs.tapRecentToCall) { v ->
                    update { it.copy(tapRecentToCall = v) }
                }
                CardDivider()
                NavigationRow(
                    DialIcons.Trash, "Clear call history", actions.clearHistory,
                    subtitle = "Delete every call in Recents", showChevron = false, iconTint = colors.accent,
                )
            }
        }
        item {
            GroupLabel("Phone")
            SettingsCard {
                NavigationRow(DialIcons.Blocked, "Blocked numbers", {
                    launch(runCatching { telecom?.createManageBlockedNumbersIntent() }.getOrNull())
                })
                CardDivider()
                NavigationRow(DialIcons.Sim, "Calling accounts", { launch(Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS)) }, subtitle = "SIMs and Wi-Fi calling")
                CardDivider()
                NavigationRow(DialIcons.Settings, "Carrier call settings", { launch(Intent(TelecomManager.ACTION_SHOW_CALL_SETTINGS)) }, subtitle = "Forwarding, waiting, caller ID")
                CardDivider()
                NavigationRow(DialIcons.Shield, "Permissions", actions.openAppSettings)
            }
        }
        item {
            GroupLabel("About")
            SettingsCard {
                NavigationRow(DialIcons.Shield, "Privacy", { dialog = SettingsDialog.Privacy })
                CardDivider()
                NavigationRow(DialIcons.Info, "About CentiDial", { dialog = SettingsDialog.About }, value = version)
            }
        }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.xxxl)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("CentiDial", style = NmTheme.type.brand, color = colors.textSecondary)
                Spacer(Modifier.height(Spacing.xs))
                Text("Calls, clearly.", style = NmTheme.type.caption, color = colors.textTertiary)
            }
        }
    }

    when (dialog) {
        SettingsDialog.Avatar -> ChoiceDialog(
            title = "Contact pictures",
            options = AvatarStyle.entries,
            selected = prefs.avatarStyle,
            label = { it.label },
            onSelect = { style -> update { it.copy(avatarStyle = style) }; dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Orbit -> OrbitPicker(
            selected = prefs.orbitStyle,
            onSelect = { style -> update { it.copy(orbitStyle = style) }; dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Incoming -> ChoiceDialog(
            title = "While using the phone",
            options = IncomingStyle.entries,
            selected = prefs.incomingStyle,
            label = { it.label },
            onSelect = { style -> update { it.copy(incomingStyle = style) }; dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Replies -> RepliesDialog(
            prefs.quickReplies, onSave = { list -> update { it.copy(quickReplies = list) }; dialog = null }, onDismiss = { dialog = null },
        )
        SettingsDialog.StartTab -> ChoiceDialog(
            title = "Open on",
            options = StartTab.entries,
            selected = prefs.startTab,
            label = { it.label },
            onSelect = { tab -> update { it.copy(startTab = tab) }; dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.ContactsApp -> ContactsAppPicker(
            selected = prefs.contactsPackage,
            onSelect = { pkg -> update { it.copy(contactsPackage = pkg) }; dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Privacy -> InfoDialog(
            "Privacy",
            "CentiDial has no internet permission. Your contacts, call history and settings stay on this " +
                "phone; nothing is collected, uploaded or shared. No accounts, analytics or ads.",
        ) { dialog = null }
        SettingsDialog.About -> AboutDialog(version) { dialog = null }
        null -> Unit
    }
}

/** The four texts offered when declining; an empty one is left out. */
@Composable
private fun RepliesDialog(replies: List<String>, onSave: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    var drafts by remember { mutableStateOf(List(4) { replies.getOrElse(it) { "" } }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Quick replies", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                drafts.forEachIndexed { i, text ->
                    androidx.compose.foundation.text.BasicTextField(
                        text, { v -> drafts = drafts.toMutableList().also { it[i] = v.take(150) } },
                        textStyle = NmTheme.type.body.copy(color = colors.textPrimary),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                        decorationBox = { inner ->
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surfaceHigh).heightIn(min = 48.dp).padding(Spacing.m),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (text.isEmpty()) Text("Reply ${i + 1}", style = NmTheme.type.body, color = colors.textSecondary)
                                inner()
                            }
                        },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(drafts.map { it.trim() }.filter { it.isNotEmpty() }) }) { Text("Save", color = colors.accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}

/** Every caller animation as a live tile, so you can see them before choosing. */
@Composable
private fun OrbitPicker(selected: OrbitStyle, onSelect: (OrbitStyle) -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Caller animation", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            // Plain rows (not a lazy grid): dialogs measure their content intrinsically.
            Column(
                Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                OrbitStyle.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        pair.forEach { style ->
                            val isSelected = style == selected
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surface)
                                    .border(
                                        if (isSelected) 1.5.dp else 0.dp,
                                        if (isSelected) colors.accent else Color.Transparent,
                                        RoundedCornerShape(20.dp),
                                    )
                                    .clickable { onSelect(style) }
                                    .padding(Spacing.m),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CallerOrb(photo = null, animate = true, size = 96.dp, style = style)
                                Spacer(Modifier.height(Spacing.s))
                                Text(style.label.uppercase(), style = NmTheme.type.label, color = colors.textPrimary, maxLines = 1)
                                Text(
                                    style.description,
                                    style = NmTheme.type.caption,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = colors.textSecondary) } },
    )
}

/**
 * Picks the separate Contacts app: apps that declare themselves contacts apps first, then (on
 * request) any other app, for a Contacts app that declares no contacts intents.
 */
@Composable
private fun ContactsAppPicker(selected: String?, onSelect: (String?) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val detected = remember { ExternalContacts.candidates(context) }
    var showAll by remember { mutableStateOf(false) }
    val others = remember(showAll) { if (showAll) ExternalContacts.otherApps(context) else emptyList() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Contacts app", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                AppChoice("Automatic", "Your installed Contacts app, else the phone's", selected == null) { onSelect(null) }
                detected.forEach { app ->
                    AppChoice(app.label, if (app.isSystem) "Built in" else app.packageName, selected == app.packageName) {
                        onSelect(app.packageName)
                    }
                }
                if (detected.isEmpty()) {
                    Text("No contacts app found on this phone.", style = NmTheme.type.body, color = colors.textSecondary, modifier = Modifier.padding(Spacing.s))
                }
                if (!showAll) {
                    TextButton(onClick = { showAll = true }) { Text("SHOW OTHER APPS", style = NmTheme.type.label, color = colors.gold) }
                } else {
                    others.forEach { app ->
                        AppChoice(app.label, app.packageName, selected == app.packageName) { onSelect(app.packageName) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}

@Composable
private fun AppChoice(title: String, subtitle: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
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
        Column {
            Text(title, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1)
            Text(subtitle, style = NmTheme.type.caption, color = colors.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun InfoDialog(title: String, text: String, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = { Text(text, style = NmTheme.type.body, color = colors.textSecondary) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = colors.accent) } },
    )
}

@Composable
private fun AboutDialog(version: String, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(Spacing.s))
                Box(
                    Modifier
                        .size(132.dp)
                        .border(1.5.dp, colors.divider, CircleShape)
                        .padding(5.dp),
                ) { HandsetMatrix(Modifier.fillMaxSize()) }
                Spacer(Modifier.height(Spacing.l))
                Text("CentiDial", style = NmTheme.type.screenTitle.copy(fontSize = 28.sp), color = colors.textPrimary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(Spacing.xs))
                Text("Version $version", style = NmTheme.type.dotCaption, color = colors.textTertiary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(Spacing.l))
                Text(
                    "Calls, clearly. Dots, black and white, and one red button.",
                    style = NmTheme.type.title,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.xl))
                NmDivider(Modifier.padding(horizontal = Spacing.xl))
                Spacer(Modifier.height(Spacing.l))
                Text("DEVELOPED BY", style = NmTheme.type.dotCaption, color = colors.textTertiary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(Spacing.xs))
                Text("John Vincent Capitulo", style = NmTheme.type.sectionTitle, color = colors.textPrimary, textAlign = TextAlign.Center)
            }
        },
        confirmButton = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onDismiss) { Text("Done", color = colors.accent) }
            }
        },
    )
}

/** The app mark as a live dot matrix: a handset with a shimmer and one red dot. */
@Composable
private fun HandsetMatrix(modifier: Modifier = Modifier) {
    val accent = NmTheme.colors.accent
    val phase by rememberInfiniteTransition(label = "mark").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "shimmer",
    )
    val rows = listOf(
        ".##........",
        "####.......",
        "#####......",
        ".###.......",
        ".###.......",
        ".###.......",
        "..###...#..",
        "..########.",
        "...########",
        ".....######",
        "........##.",
    )
    Canvas(modifier.clip(CircleShape).background(Color.Black)) {
        val grid = 17
        val step = size.minDimension / grid
        val dot = step * 0.36f
        val c = (grid - 1) / 2f
        for (y in 0 until grid) for (x in 0 until grid) {
            val dx = x - c
            val dy = y - c
            if (dx * dx + dy * dy > (grid / 2f - 0.3f) * (grid / 2f - 0.3f)) continue
            val gx = x - 3
            val gy = y - 3
            val lit = gy in rows.indices && gx in 0 until rows[gy].length && rows[gy][gx] == '#'
            val center = Offset(step * (x + 0.5f), step * (y + 0.5f))
            if (lit) {
                val wave = 0.5f + 0.5f * sin(2f * PI.toFloat() * (phase - (x + y) / (2f * grid)))
                drawCircle(Color.White, radius = dot, center = center, alpha = 0.6f + 0.4f * wave)
            } else {
                drawCircle(Color.White, radius = dot * 0.6f, center = center, alpha = 0.1f)
            }
        }
        drawCircle(accent, radius = dot * 1.2f, center = Offset(step * 11.5f, step * 5.5f))
    }
}
