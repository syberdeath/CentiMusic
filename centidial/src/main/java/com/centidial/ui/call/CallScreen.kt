package com.centidial.ui.call

import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.components.glow
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.centidial.ui.components.CallerOrb
import com.centidial.ui.components.Keypad
import com.centi.kit.components.Kicker
import com.centi.kit.components.NmDivider
import com.centi.kit.components.PillButton
import com.centi.kit.components.mechanicalBorder
import com.centidial.ui.components.rememberContactPhoto
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.DotGlyph
import com.centi.kit.theme.DotGlyphs
import com.centi.kit.theme.DotIcon
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import com.centi.kit.theme.Spacing
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import java.time.ZonedDateTime
import com.centidial.call.CallBackTime
import com.centidial.call.CallBacks
import com.centidial.data.CallNotes
import com.centidial.ui.components.LocalPrefs

@Composable
fun CallScreen(onFinished: () -> Unit) {
    val state by CallManager.state.collectAsStateWithLifecycle()
    val audio by CallManager.audio.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // CallManager forgets an ended call after a moment; a note may still be being written.
    var last by remember { mutableStateOf<CallInfo?>(null) }
    LaunchedEffect(state.primary, state.ended) { (state.primary ?: state.ended)?.let { last = it } }
    val call = state.primary ?: state.ended ?: last?.copy(phase = CallPhase.Ended)
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    var draftNumber by rememberSaveable { mutableStateOf("") }
    val offerNote = LocalPrefs.current.noteAfterCall && call != null && call.connectedAt > 0 && call.number.isNotBlank()
    val saveDraft = {
        CallNotes.add(context, draftNumber, draft.orEmpty())
        draft = null
    }
    // Another call comes in while writing: keep what is there.
    LaunchedEffect(state.primary != null) { if (state.primary != null && draft != null) saveDraft() }

    // Nothing left to show: close after the "Call ended" moment.
    LaunchedEffect(state.primary == null, draft == null, offerNote) {
        if (state.primary == null && draft == null) {
            delay(if (offerNote) 5000 else if (call != null) 1400 else 300)
            onFinished()
        }
    }
    BackHandler(enabled = state.primary?.phase == CallPhase.Ringing) { /* answer or decline */ }

    Box(Modifier.fillMaxSize()) {
        SuiteBackdrop(intensity = 0.5f)
        if (call != null) {
            CallContent(call, state.secondary, audio) {
                if (offerNote) {
                    AfterCall(draft, { draftNumber = call.number; draft = it }, onSave = { saveDraft(); onFinished() }, onClose = onFinished)
                } else {
                    Spacer(Modifier.height(120.dp))
                }
            }
        }
    }
}

@Composable
internal fun CallContent(call: CallInfo, secondary: CallInfo?, audio: AudioInfo, afterCall: @Composable () -> Unit = { Spacer(Modifier.height(120.dp)) }) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val formatter = remember { NumberFormatter(context) }
    val photo = rememberContactPhoto(call.photoUri)
    var keypadOpen by rememberSaveable { mutableStateOf(false) }
    var dtmf by rememberSaveable { mutableStateOf("") }
    // What was written down last time, unless the phone is locked and someone else may be looking.
    val note = remember(call.number, call.phase == CallPhase.Ringing) {
        val locked = context.getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked == true
        if (call.phase == CallPhase.Ringing && !locked) CallNotes.latest(context, call.number)?.text else null
    }
    val ringingOrDialing = call.phase in setOf(CallPhase.Connecting, CallPhase.Dialing, CallPhase.Ringing)

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StateBar(call)
        NmDivider(Modifier.padding(horizontal = Spacing.gutter))

        // Everything above the controls is sized to the space that's actually left, so the picture,
        // name and status never run into the control card.
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val textBlock = when {
                keypadOpen -> 84.dp
                call.name != null && call.number.isNotBlank() -> 182.dp
                else -> 156.dp
            } + (if (secondary != null && !keypadOpen) 52.dp else 0.dp) + if (note != null) 28.dp else 0.dp
            // An incoming call shows who it is as large as the phone allows.
            val orbSize = if (call.phase == CallPhase.Ringing) minOf(maxWidth * 0.96f, maxHeight - textBlock, 400.dp) else minOf(maxWidth * 0.8f, maxHeight - textBlock, 300.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (orbSize >= 88.dp) {
                    CallerOrb(photo = photo, animate = ringingOrDialing, size = orbSize)
                    Spacer(Modifier.height(Spacing.l))
                }
                val title = call.name ?: formatter.format(call.number).ifBlank { "Unknown" }
                val nameSize = when {
                    keypadOpen -> 26.sp
                    title.length > 16 -> 28.sp
                    title.length > 10 -> 34.sp
                    else -> 42.sp
                }
                Text(
                    title,
                    style = NmTheme.type.callerName.copy(fontSize = nameSize, lineHeight = nameSize * 1.15f),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Spacing.gutter),
                )
                if (call.name != null && call.number.isNotBlank() && !keypadOpen) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        formatter.format(call.number),
                        style = NmTheme.type.label.copy(fontSize = 15.sp, lineHeight = 18.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
                if (note != null) {
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        "“$note”", style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = Spacing.xxxl),
                    )
                }
                Spacer(Modifier.height(Spacing.m))
                if (keypadOpen && dtmf.isNotEmpty()) {
                    Text(dtmf.takeLast(18), style = NmTheme.type.number.copy(fontSize = 22.sp, lineHeight = 26.sp), color = colors.textPrimary, maxLines = 1)
                } else {
                    StatusPill(call)
                }
                if (secondary != null && !keypadOpen) {
                    Spacer(Modifier.height(Spacing.m))
                    HeldCallChip(secondary)
                }
            }
        }

        when (call.phase) {
            CallPhase.Ringing -> IncomingControls(call)
            CallPhase.SelectAccount -> AccountPicker()
            CallPhase.Ended -> afterCall()
            else -> {
                ControlCard {
                    AnimatedContent(
                        targetState = keypadOpen,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "controls",
                    ) { open ->
                        if (open) {
                            InCallKeypad(
                                onDigit = { d ->
                                    dtmf += d
                                    CallManager.playDtmf(d)
                                },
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
                }
                Spacer(Modifier.height(Spacing.xl))
                HangUpButton(onClick = { CallManager.hangUp() })
            }
        }
        Spacer(Modifier.height(Spacing.xl))
    }
}

/** "● CALLING" on the left, the call type on the right. */
@Composable
private fun StateBar(call: CallInfo) {
    val colors = NmTheme.colors
    val blink by rememberInfiniteTransition(label = "blink").animateFloat(
        initialValue = 1f, targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "blink",
    )
    val (word, live) = when (call.phase) {
        CallPhase.Connecting, CallPhase.Dialing -> "Calling" to true
        CallPhase.Ringing -> "Incoming call" to true
        CallPhase.Active -> "On call" to false
        CallPhase.Holding -> "On hold" to false
        CallPhase.SelectAccount -> "Choose SIM" to false
        CallPhase.Ended -> "Call ended" to false
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.gutter, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .alpha(if (live) blink else 1f)
                .clip(CircleShape)
                .background(if (call.phase == CallPhase.Active) colors.textPrimary else colors.accent),
        )
        Spacer(Modifier.width(Spacing.s))
        Kicker(word, color = colors.textPrimary)
        Spacer(Modifier.weight(1f))
        if (call.isConference) {
            Kicker("Conference", color = colors.textTertiary)
            Spacer(Modifier.width(Spacing.m))
        }
        HudClock(colors.textTertiary)
    }
}

@Composable
private fun StatusPill(call: CallInfo) {
    when (call.phase) {
        CallPhase.Connecting, CallPhase.Dialing -> HudLoader(if (NmTheme.colors.scene == Scene.SUITE) "Establishing link" else "Connecting")
        CallPhase.Ringing -> HudLoader("Incoming call")
        CallPhase.Holding -> HudReadout("ON HOLD", live = false)
        CallPhase.SelectAccount -> HudReadout("PICK A SIM", live = false)
        CallPhase.Ended -> HudReadout((call.endedReason ?: "Call ended").uppercase(), live = false, alert = true)
        CallPhase.Active -> {
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(call.connectedAt) {
                while (true) {
                    now = System.currentTimeMillis()
                    delay(1000 - now % 1000)
                }
            }
            HudReadout(
                if (call.connectedAt > 0) PhoneText.duration((now - call.connectedAt) / 1000) else "CONNECTED",
                live = true,
            )
        }
    }
}

@Composable
private fun HeldCallChip(call: CallInfo) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.surface)
            .clickable { CallManager.swap() }
            .padding(start = Spacing.l, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotIcon(DotGlyphs.Hold, colors.textSecondary, size = 16.dp, showGrid = false)
        Spacer(Modifier.width(Spacing.s))
        Text(
            if (call.phase == CallPhase.Holding) "${call.title} · on hold" else call.title,
            style = NmTheme.type.bodySmall,
            color = colors.textPrimary,
            maxLines = 1,
        )
        Spacer(Modifier.width(Spacing.m))
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.inverse)
                .padding(horizontal = Spacing.m, vertical = Spacing.xs),
        ) { Text("SWAP", style = NmTheme.type.dotCaption, color = colors.onInverse) }
    }
}

/** The rounded control surface the buttons sit on. */
/** Holds the controls (or the in-call keypad) with even side margins. */
@Composable
private fun ControlCard(content: @Composable () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = Spacing.l)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * A call control as a rounded tile: clean line icon above a small dot-font label. Selected tiles
 * fill with the theme's strong colour (gold in Iron Man, white / black in the Nothing themes).
 */
@Composable
private fun ControlTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = NmTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        when {
            active -> colors.inverse
            pressed -> colors.divider
            else -> colors.surfaceHigh
        },
        label = "bg",
    )
    val tint by animateColorAsState(if (active) colors.onInverse else colors.textPrimary, label = "tint")
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .height(84.dp)
            .alpha(if (enabled) 1f else 0.32f)
            .then(if (active) Modifier else Modifier.mechanicalBorder(shape))
            .clip(shape)
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(Spacing.s))
        Text(
            label.uppercase(),
            style = NmTheme.type.dotCaption.copy(fontSize = 11.sp, lineHeight = 13.sp),
            color = if (active) colors.onInverse else colors.textSecondary,
            maxLines = 1,
        )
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
    val gap = Spacing.s + Spacing.xxs
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            ControlTile(DialIcons.MicOff, if (audio.muted) "Muted" else "Mute", Modifier.weight(1f), active = audio.muted, onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                CallManager.setMuted(!audio.muted)
            })
            ControlTile(DialIcons.Dialpad, "Keypad", Modifier.weight(1f), onClick = onKeypad)
            ControlTile(
                icon = if (audio.bluetoothOn) DialIcons.Bluetooth else DialIcons.Speaker,
                label = if (audio.bluetoothOn) "Bluetooth" else "Speaker",
                modifier = Modifier.weight(1f),
                active = audio.speakerOn || audio.bluetoothOn,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    CallManager.cycleAudioRoute()
                },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            when {
                // With two calls the first slot merges them (when the network allows) or swaps.
                hasSecondary && call.canMerge -> ControlTile(DialIcons.Merge, "Merge", Modifier.weight(1f), onClick = { CallManager.merge() })
                hasSecondary -> ControlTile(DialIcons.Swap, "Swap", Modifier.weight(1f), onClick = { CallManager.swap() })
                else -> ControlTile(
                    DialIcons.PersonAdd, "Add call", Modifier.weight(1f),
                    enabled = call.phase == CallPhase.Active,
                    onClick = onAddCall,
                )
            }
            // Video calling needs carrier video (IMS) and camera surfaces CentiDial doesn't provide
            // yet, so the tile is shown but disabled.
            ControlTile(DialIcons.Video, "Video", Modifier.weight(1f), enabled = false, onClick = {})
            ControlTile(
                DialIcons.Pause,
                if (call.phase == CallPhase.Holding) "Resume" else "Hold",
                Modifier.weight(1f),
                active = call.phase == CallPhase.Holding,
                enabled = call.canHold || call.phase == CallPhase.Holding,
                onClick = { CallManager.toggleHold() },
            )
        }
    }
}

/** Red and green in every theme, so the two are never mixed up in a hurry. */
private val CALL_RED = Color(0xFFDC1F2B)
private val CALL_GREEN = Color(0xFF16924A)

@Composable
private fun HangUpButton(onClick: () -> Unit, size: Dp = 76.dp, label: String? = null) {
    val colors = NmTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size + 20.dp), contentAlignment = Alignment.Center) {
            HudHangRing(size + 20.dp, CALL_RED)
            Box(
                Modifier
                    .size(size)
                    .glow(CALL_RED, 24.dp, 0.55f)
                    .clip(CircleShape)
                    .background(CALL_RED)
                    .clickable(role = Role.Button, onClickLabel = label ?: "Hang up", onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                DotIcon(DotGlyphs.HangUp, Color.White, size = size * 0.4f, showGrid = false)
            }
        }
        if (label != null) {
            Spacer(Modifier.height(Spacing.s))
            Text(label.uppercase(), style = NmTheme.type.dotCaption, color = colors.textSecondary)
        }
    }
}

@Composable
private fun IncomingControls(call: CallInfo) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val pulse by rememberInfiniteTransition(label = "answer").animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse",
    )
    var panel by rememberSaveable(call.id) { mutableStateOf(RingPanel.BUTTONS) }
    if (panel != RingPanel.BUTTONS) {
        RingOptions(call, panel) { panel = RingPanel.BUTTONS }
        return
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HangUpButton(onClick = { CallManager.decline() }, size = 92.dp, label = "Decline")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Same footprint as Decline (button + ring) so the two line up.
                Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                    HudHangRing(112.dp, CALL_GREEN)
                    Box(
                        Modifier
                            .scale(pulse)
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(CALL_GREEN)
                            .clickable(role = Role.Button, onClickLabel = "Answer") { CallManager.answer() },
                        contentAlignment = Alignment.Center,
                    ) {
                        DotIcon(DotGlyphs.Phone, Color.White, size = 37.dp, showGrid = false)
                    }
                }
                Spacer(Modifier.height(Spacing.s))
                Text("ANSWER", style = NmTheme.type.dotCaption, color = colors.textSecondary)
            }
        }
        if (call.number.isNotBlank()) {
            Spacer(Modifier.height(Spacing.xl))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                PillButton("Reply", { panel = RingPanel.REPLY }, icon = DialIcons.Message)
                PillButton("Remind me", { panel = RingPanel.REMIND }, icon = DialIcons.Clock)
            }
        }
        Spacer(Modifier.height(Spacing.s))
    }
}

internal enum class RingPanel { BUTTONS, REPLY, REMIND }

/** In place of the answer buttons: texts to decline with, or when to be reminded. The phone keeps ringing until one is tapped. */
@Composable
internal fun RingOptions(call: CallInfo, panel: RingPanel, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val replies = LocalPrefs.current.quickReplies
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Kicker(if (panel == RingPanel.REPLY) "Decline and text" else "Decline and remind me", Modifier.padding(horizontal = Spacing.m))
        val option: @Composable (String, () -> Unit) -> Unit = { text, onClick ->
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surfaceHigh)
                    .clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = Spacing.l, vertical = Spacing.s),
                contentAlignment = Alignment.CenterStart,
            ) { Text(text, style = NmTheme.type.body, color = colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        if (panel == RingPanel.REPLY) {
            replies.forEach { text -> option(text) { CallManager.declineWith(text) } }
            option("Write a message…") {
                CallManager.decline()
                Telephony.message(context, call.number)
            }
        } else {
            CallBackTime.offered().forEach { time ->
                option(time.label) {
                    CallBacks.add(context, call.number, call.name, time.from(ZonedDateTime.now()).toInstant().toEpochMilli())
                    CallManager.decline()
                }
            }
        }
        PillButton("Back", onBack, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun AccountPicker() {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val accounts = remember { Telephony.callAccounts(context) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ControlCard {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Kicker("Call with", Modifier.padding(horizontal = Spacing.m))
                if (accounts.isEmpty()) {
                    Text(
                        "Allow phone access in CentiDial to pick a SIM.",
                        style = NmTheme.type.body, color = colors.textSecondary,
                        modifier = Modifier.padding(Spacing.m),
                    )
                }
                accounts.forEachIndexed { i, account ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.surfaceHigh)
                            .clickable { CallManager.selectAccount(account.handle) }
                            .padding(horizontal = Spacing.l, vertical = Spacing.l),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.inverse),
                            contentAlignment = Alignment.Center,
                        ) { Text("${i + 1}", style = NmTheme.type.label, color = colors.onInverse) }
                        Spacer(Modifier.width(Spacing.m))
                        Text(account.label, style = NmTheme.type.title, color = colors.textPrimary)
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.xl))
        HangUpButton(onClick = { CallManager.hangUp() })
    }
}

@Composable
private fun InCallKeypad(onDigit: (Char) -> Unit, onHide: () -> Unit) {
    // The DTMF tone itself goes down the line (and plays in the earpiece), so no local tones here.
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Keypad(onDigit = onDigit, keySize = 60.dp, rowGap = 10.dp)
        Spacer(Modifier.height(Spacing.m))
        PillButton("Hide keypad", onClick = onHide)
    }
}
