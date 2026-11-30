package com.centidial.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centidial.MainActivity
import com.centidial.call.AudioInfo
import com.centidial.call.CallInfo
import com.centidial.call.CallManager
import com.centidial.call.CallPhase
import com.centidial.call.Telephony
import com.centidial.data.NumberFormatter
import com.centidial.data.PhoneText
import com.centidial.ui.theme.Dial
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.DialType
import kotlinx.coroutines.delay

@Composable
fun CallScreen(onFinished: () -> Unit) {
    val state by CallManager.state.collectAsStateWithLifecycle()
    val audio by CallManager.audio.collectAsStateWithLifecycle()
    val call = state.primary ?: state.ended

    // Nothing left to show: close after the "Call ended" moment.
    LaunchedEffect(state.primary == null) {
        if (state.primary == null) {
            delay(if (state.ended != null) 1400 else 300)
            onFinished()
        }
    }
    BackHandler(enabled = state.primary?.phase == CallPhase.Ringing) { /* answer or decline */ }

    Box(
        Modifier
            .fillMaxSize()
            .background(Dial.Background),
    ) {
        if (call != null) CallContent(call, state.secondary, audio)
    }
}

@Composable
private fun CallContent(call: CallInfo, secondary: CallInfo?, audio: AudioInfo) {
    val context = LocalContext.current
    val formatter = remember { NumberFormatter(context) }
    val photo = rememberContactPhoto(call.photoUri)
    var keypadOpen by rememberSaveable { mutableStateOf(false) }
    var dtmf by rememberSaveable { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(if (keypadOpen) 0.3f else 1f))

        CallerOrb(
            photo = photo,
            animate = call.phase in setOf(CallPhase.Connecting, CallPhase.Dialing, CallPhase.Ringing),
            size = if (keypadOpen) 150.dp else 300.dp,
        )

        Spacer(Modifier.height(if (keypadOpen) 16.dp else 36.dp))

        val title = call.name ?: formatter.format(call.number).ifBlank { "Unknown" }
        val nameStyle = when {
            keypadOpen -> DialType.callerName.copy(fontSize = 32.sp, lineHeight = 36.sp)
            title.length > 14 -> DialType.callerName.copy(fontSize = 34.sp, lineHeight = 38.sp)
            title.length > 9 -> DialType.callerName.copy(fontSize = 42.sp, lineHeight = 46.sp)
            else -> DialType.callerName
        }
        Txt(title, nameStyle, align = TextAlign.Center, maxLines = 2)
        Spacer(Modifier.height(12.dp))

        if (keypadOpen && dtmf.isNotEmpty()) {
            Txt(dtmf, DialType.status.copy(fontSize = 24.sp), maxLines = 1)
        } else {
            CallStatus(call)
        }
        if (call.name != null && call.number.isNotBlank() && !keypadOpen) {
            Spacer(Modifier.height(6.dp))
            Txt(formatter.format(call.number), DialType.caption)
        }

        if (secondary != null && !keypadOpen) {
            Spacer(Modifier.height(18.dp))
            HeldCallChip(secondary)
        }

        Spacer(Modifier.weight(1f))

        when (call.phase) {
            CallPhase.Ringing -> IncomingControls()
            CallPhase.SelectAccount -> AccountPicker()
            CallPhase.Ended -> Spacer(Modifier.height(1.dp))
            else -> {
                AnimatedContent(
                    targetState = keypadOpen,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "controls",
                ) { open ->
                    if (open) {
                        InCallKeypad(
                            onDigit = { d -> dtmf += d; CallManager.playDtmf(d) },
                            onHide = { keypadOpen = false },
                        )
                    } else {
                        CallButtons(
                            call = call,
                            hasSecondary = secondary != null,
                            audio = audio,
                            onKeypad = { keypadOpen = true },
                            onAddCall = {
                                context.startActivity(
                                    Intent(context, MainActivity::class.java)
                                        .putExtra(MainActivity.EXTRA_OPEN_KEYPAD, true)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            },
                        )
                    }
                }
                Spacer(Modifier.height(36.dp))
                EndButton(onClick = { CallManager.hangUp() })
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun CallStatus(call: CallInfo) {
    val text = when (call.phase) {
        CallPhase.Connecting, CallPhase.Dialing -> "Calling…"
        CallPhase.Ringing -> "Incoming call"
        CallPhase.Holding -> "On hold"
        CallPhase.SelectAccount -> "Choose a SIM"
        CallPhase.Ended -> call.endedReason ?: "Call ended"
        CallPhase.Active -> {
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(call.connectedAt) {
                while (true) {
                    now = System.currentTimeMillis()
                    delay(1000 - now % 1000)
                }
            }
            if (call.connectedAt > 0) PhoneText.duration((now - call.connectedAt) / 1000) else "Connected"
        }
    }
    val dim = call.phase == CallPhase.Holding || call.phase == CallPhase.Ended
    Txt(text, DialType.status, color = if (call.phase == CallPhase.Ended) Dial.Red else if (dim) Dial.TextSecondary else Dial.Text)
}

@Composable
private fun HeldCallChip(call: CallInfo) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, Dial.Divider, RoundedCornerShape(50))
            .clickable { CallManager.swap() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(DialIcons.Pause, null, tint = Dial.TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Txt(
            if (call.phase == CallPhase.Holding) "${call.title} · on hold" else call.title,
            DialType.body,
        )
        Spacer(Modifier.width(10.dp))
        Txt("Swap", DialType.dotLabel)
    }
}

@Composable
private fun CallButtons(
    call: CallInfo,
    hasSecondary: Boolean,
    audio: AudioInfo,
    onKeypad: () -> Unit,
    onAddCall: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(26.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            RoundButton(DialIcons.MicOff, "Mute", active = audio.muted, onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                CallManager.setMuted(!audio.muted)
            })
            RoundButton(DialIcons.Dialpad, "Keypad", onClick = onKeypad)
            RoundButton(
                icon = if (audio.bluetoothOn) DialIcons.Bluetooth else DialIcons.Speaker,
                label = if (audio.bluetoothOn) "Bluetooth" else "Speaker",
                active = audio.speakerOn || audio.bluetoothOn,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    CallManager.cycleAudioRoute()
                },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            RoundButton(
                DialIcons.PersonAdd, "Add call",
                enabled = call.phase == CallPhase.Active && !hasSecondary,
                onClick = onAddCall,
            )
            // Video calling needs carrier IMS video support this app doesn't drive; shown, dimmed.
            RoundButton(DialIcons.Video, "Video call", enabled = false, onClick = {})
            MoreButton(call, hasSecondary)
        }
    }
}

@Composable
private fun MoreButton(call: CallInfo, hasSecondary: Boolean) {
    var open by remember { mutableStateOf(false) }
    Box {
        RoundButton(
            DialIcons.More, "More",
            active = call.phase == CallPhase.Holding,
            onClick = { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(if (call.phase == CallPhase.Holding) "Resume" else "Hold") },
                leadingIcon = { Icon(DialIcons.Pause, null, modifier = Modifier.size(20.dp)) },
                enabled = call.canHold || call.phase == CallPhase.Holding,
                onClick = { open = false; CallManager.toggleHold() },
            )
            if (hasSecondary) {
                DropdownMenuItem(
                    text = { Text("Swap calls") },
                    leadingIcon = { Icon(DialIcons.Swap, null, modifier = Modifier.size(20.dp)) },
                    onClick = { open = false; CallManager.swap() },
                )
            }
            if (call.canMerge) {
                DropdownMenuItem(
                    text = { Text("Merge calls") },
                    leadingIcon = { Icon(DialIcons.Merge, null, modifier = Modifier.size(20.dp)) },
                    onClick = { open = false; CallManager.merge() },
                )
            }
        }
    }
}

@Composable
private fun EndButton(onClick: () -> Unit) {
    RoundButton(
        icon = DialIcons.HangUp,
        label = null,
        onClick = onClick,
        size = 92.dp,
        background = Dial.Red,
        iconTint = Dial.White,
        iconSize = 36.dp,
    )
}

@Composable
private fun IncomingControls() {
    val pulse by rememberInfiniteTransition(label = "answer").animateFloat(
        initialValue = 1f, targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        RoundButton(
            icon = DialIcons.HangUp, label = "Decline", onClick = { CallManager.decline() },
            size = 84.dp, background = Dial.Red, iconTint = Dial.White, iconSize = 34.dp,
        )
        RoundButton(
            icon = DialIcons.Phone, label = "Answer", onClick = { CallManager.answer() },
            modifier = Modifier.scale(pulse),
            size = 84.dp, background = Dial.White, iconTint = Dial.Black, iconSize = 32.dp,
        )
    }
}

@Composable
private fun AccountPicker() {
    val context = LocalContext.current
    val accounts = remember { Telephony.callAccounts(context) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (accounts.isEmpty()) {
            Txt("Allow phone access in CentiDial to pick a SIM.", DialType.body, align = TextAlign.Center, maxLines = 3, modifier = Modifier.fillMaxWidth())
        }
        accounts.forEachIndexed { i, account ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Dial.Button)
                    .clickable { CallManager.selectAccount(account.handle) }
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Dial.White),
                    contentAlignment = Alignment.Center,
                ) { Txt("${i + 1}", DialType.dotLabel, color = Dial.Black) }
                Spacer(Modifier.width(14.dp))
                Txt(account.label, DialType.title)
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            EndButton(onClick = { CallManager.hangUp() })
        }
    }
}

@Composable
private fun InCallKeypad(onDigit: (Char) -> Unit, onHide: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Keypad(onDigit = onDigit, keySize = 68.dp, rowGap = 12.dp)
        Spacer(Modifier.height(14.dp))
        Txt(
            "Hide",
            DialType.dotLabel,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onHide)
                .padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}
