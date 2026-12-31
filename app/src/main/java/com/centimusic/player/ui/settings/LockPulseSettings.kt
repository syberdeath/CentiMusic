package com.centimusic.player.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.preferences.LockPulsePosition
import com.centimusic.player.lockscreen.LockPulse
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlinx.coroutines.launch

/** The switch and place for the pulse on the lock screen. */
@Composable
internal fun LockPulseSettings(
    position: LockPulsePosition, onPosition: (LockPulsePosition) -> Unit,
    hidesSystem: Boolean = false, onHidesSystem: (Boolean) -> Unit = {},
) {
    val on by LockPulse.on.collectAsStateWithLifecycle()
    val canHide by LockPulse.canHide.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var rootFailed by remember { mutableStateOf(false) }

    GroupLabel("Lock screen")
    SettingsCard {
        ToggleRow(NmIcons.Shield, "Show on lock screen", "A player in your theme, with its pulse, buttons and bars", on) {
            if (on) LockPulse.turnOff() else { failed = false; asking = true }
        }
        // With Android's player in view there is one place it fits: below it.
        val hides = hidesSystem && canHide
        if (on && hides) PositionRow(position, onPosition)
        if (on && android.os.Build.VERSION.SDK_INT >= 33) ToggleRow(
            NmIcons.Disc, "Hide Android's player",
            if (rootFailed) "Root was refused. Allow CentiMusic in your root app and try again" else "Only while CentiMusic has a song. Needs root",
            hides,
        ) { hide ->
            scope.launch {
                rootFailed = hide && !canHide && !LockPulse.allowHiding(context)
                if (!rootFailed) onHidesSystem(hide)
            }
        }
    }
    if (asking) LockPulseDialog(
        busy = busy,
        failed = failed,
        onRoot = {
            busy = true
            scope.launch {
                val ok = LockPulse.turnOnWithRoot(context)
                busy = false
                if (ok) asking = false else failed = true
            }
        },
        onSettings = {
            asking = false
            runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        },
        onDismiss = { asking = false },
    )
}

@Composable
internal fun PositionRow(position: LockPulsePosition, onPosition: (LockPulsePosition) -> Unit) {
    val colors = NmTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        LockPulsePosition.entries.forEach { p ->
            val chosen = p == position
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (chosen) colors.accent else colors.surfaceHigh)
                    .selectable(chosen, role = Role.RadioButton) { onPosition(p) },
                contentAlignment = Alignment.Center,
            ) { Text(p.label, style = NmTheme.type.label, color = if (chosen) colors.onAccent else colors.textPrimary, maxLines = 1) }
        }
    }
}

/** Says what is being turned on, then offers root or Android's own settings page. */
@Composable
internal fun LockPulseDialog(busy: Boolean, failed: Boolean, onRoot: () -> Unit, onSettings: () -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    val body = NmTheme.type.body
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Player on the lock screen", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text("Android only lets an accessibility service draw over the lock screen, so CentiMusic needs that access.", style = body, color = colors.textPrimary)
                Text("It only draws the player. It can't read your screen or typing, and only its three buttons take touches.", style = body, color = colors.textSecondary)
                if (failed) Text(
                    "It didn't turn on. Allow CentiMusic in your root app (such as Magisk or KernelSU) and try again, or turn on “CentiMusic lock screen pulse” in Accessibility settings.",
                    style = body, color = colors.accent,
                )
            }
        },
        confirmButton = { TextButton(onClick = onRoot, enabled = !busy) { Text(if (busy) "Turning on…" else "Use root", color = colors.accent) } },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
                TextButton(onClick = onSettings, enabled = !busy) { Text("Open settings", color = colors.textSecondary) }
            }
        },
    )
}
