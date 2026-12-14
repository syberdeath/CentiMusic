package com.centimusic.messages.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.BubbleStyle
import com.centimusic.messages.data.Sender
import com.centimusic.messages.data.Sms
import com.centimusic.messages.data.Status
import com.centimusic.messages.sms.copyToClipboard
import com.centimusic.messages.ui.components.IconCircle
import com.centimusic.messages.ui.components.RingAvatar
import com.centimusic.messages.ui.components.StatusLine
import com.centimusic.messages.ui.components.clockTime
import com.centimusic.messages.ui.components.dayLabel
import com.centimusic.messages.ui.components.hudBrackets
import com.centimusic.messages.ui.components.hudGlow
import com.centimusic.messages.ui.components.sameDay
import com.centimusic.messages.ui.inbox.CopyChip
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

/** Gap after which a new message starts a new visual group. */
private const val GROUP_GAP = 5 * 60_000L

private sealed interface ChatRow {
    val key: String
    data class Day(val at: Long) : ChatRow { override val key = "day-$at" }
    data class Bubble(val sms: Sms, val first: Boolean, val last: Boolean) : ChatRow {
        override val key = "m-${sms.id}"
    }
}

private fun rows(messages: List<Sms>): List<ChatRow> = buildList {
    fun joins(a: Sms?, b: Sms?) =
        a != null && b != null && a.sender == b.sender && sameDay(a.date, b.date) && b.date - a.date < GROUP_GAP
    messages.forEachIndexed { i, m ->
        val prev = messages.getOrNull(i - 1)
        if (prev == null || !sameDay(prev.date, m.date)) add(ChatRow.Day(m.date))
        add(ChatRow.Bubble(m, first = !joins(prev, m), last = !joins(m, messages.getOrNull(i + 1))))
    }
}

/**
 * One conversation, laid out like Google Messages: their bubbles on the left with the avatar beside
 * the last of each group, yours on the right, centred day chips, and a rounded composer.
 */
@Composable
fun ChatScreen(
    address: String,
    name: String,
    messages: List<Sms>,
    canReply: Boolean,
    onBack: () -> Unit,
    onSend: (String) -> Boolean,
) {
    val c = NmTheme.colors
    var draft by rememberSaveable(address) { mutableStateOf("") }
    val list = rememberLazyListState()
    val items = remember(messages) { rows(messages).asReversed() }
    val scrolled by remember { derivedStateOf { list.canScrollForward } }

    LaunchedEffect(messages.lastOrNull()?.id) {
        if (list.firstVisibleItemIndex <= 2) list.animateScrollToItem(0)
    }

    Column(Modifier.fillMaxSize().background(c.background).hudGlow(c.accent, 0.10f).imePadding()) {
        TopBar(name, address, onBack)
        AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
        }

        Box(Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                EmptyChat(name, address)
            } else {
                LazyColumn(
                    state = list,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Spacing.m, vertical = Spacing.l),
                ) {
                    items(items, key = { it.key }) { row ->
                        when (row) {
                            is ChatRow.Day -> DayChip(row.at)
                            is ChatRow.Bubble -> Bubble(row, name)
                        }
                    }
                }
            }
        }

        if (canReply) {
            Composer(draft, { draft = it }, onSend = { if (onSend(draft)) draft = "" })
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(Spacing.l)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface)
                    .padding(vertical = 16.dp, horizontal = Spacing.l),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("CAN'T REPLY TO THIS SENDER", style = NmTheme.type.mono, color = c.textTertiary)
            }
        }
    }
}

@Composable
private fun TopBar(name: String, address: String, onBack: () -> Unit) {
    val c = NmTheme.colors
    val t = NmTheme.type
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = Spacing.s, end = Spacing.gutter, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(NmIcons.Back, "Back", onBack, size = 44.dp)
        Spacer(Modifier.width(Spacing.s))
        RingAvatar(name, size = 42.dp, active = true)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(name, style = t.title.copy(fontSize = t.title.fontSize * 1.1f), color = c.textPrimary, maxLines = 1)
            StatusLine(if (name != address) "SMS · $address" else "SMS", live = false)
        }
    }
}

@Composable
private fun DayChip(at: Long) {
    val c = NmTheme.colors
    Box(Modifier.fillMaxWidth().padding(top = Spacing.xl, bottom = Spacing.m), contentAlignment = Alignment.Center) {
        Text(
            dayLabel(at),
            style = NmTheme.type.mono,
            color = c.textSecondary,
            modifier = Modifier
                .hudBrackets(c.textTertiary, length = 6.dp, stroke = 1.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(row: ChatRow.Bubble, name: String) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val m = row.sms
    val mine = m.sender == Sender.ME
    val big = 20.dp
    val tail = 4.dp
    val shape = if (mine) {
        RoundedCornerShape(big, if (row.first) big else tail, if (row.last) big else tail, big)
    } else {
        RoundedCornerShape(if (row.first) big else tail, big, big, if (row.last) big else tail)
    }
    val holo = NmTheme.bubbleStyle == BubbleStyle.HOLO
    val bg = when {
        !mine -> c.surfaceHigh
        holo -> c.accent.copy(alpha = if (c.isDark) 0.16f else 0.12f)
        else -> c.accent
    }
    val fg = if (mine && !holo) c.onAccent else c.textPrimary
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.74f).dp
    val avatar = 30.dp

    Column(
        Modifier.fillMaxWidth().padding(top = if (row.first) Spacing.s else 2.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            // Their avatar sits beside the last bubble of a group, like Google Messages.
            if (!mine) {
                if (row.last) RingAvatar(name, size = avatar) else Spacer(Modifier.width(avatar))
                Spacer(Modifier.width(Spacing.s))
            }
            Box(
                Modifier
                    .widthIn(max = maxWidth)
                    .clip(shape)
                    .background(bg)
                    .then(if (mine && holo) Modifier.border(1.dp, c.accent.copy(alpha = 0.6f), shape) else Modifier)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            copyToClipboard(context, m.body, sensitive = m.otp != null, label = "Message copied")
                        },
                        onLongClickLabel = "Copy message",
                    )
                    .padding(horizontal = 16.dp, vertical = 11.dp),
            ) {
                Text(m.body, style = t.body, color = fg)
            }
        }
        // Google-style suggestion under a code message.
        m.otp?.let { code ->
            Row(Modifier.padding(start = avatar + Spacing.s, top = 6.dp)) {
                CopyChip(code) { copyToClipboard(context, code, sensitive = true, label = "Code copied") }
            }
        }
        if (row.last || m.status == Status.FAILED || m.status == Status.SENDING) {
            Row(
                Modifier.padding(top = Spacing.xs, start = if (mine) 0.dp else avatar + Spacing.s + 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(clockTime(m.date), style = t.mono, color = c.textTertiary)
                when (m.status) {
                    Status.SENT -> Icon(NmIcons.Check, "Sent", tint = c.textTertiary, modifier = Modifier.size(13.dp))
                    Status.SENDING -> Text("· SENDING", style = t.mono, color = c.textTertiary)
                    Status.FAILED -> Text("· NOT SENT", style = t.monoStrong, color = c.accent)
                    Status.RECEIVED -> Unit
                }
            }
        }
    }
}

@Composable
private fun EmptyChat(name: String, address: String) {
    val c = NmTheme.colors
    val t = NmTheme.type
    Column(
        Modifier.fillMaxSize().padding(Spacing.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        RingAvatar(name, size = 120.dp, active = true)
        Spacer(Modifier.height(Spacing.xl))
        Text(name, style = t.headline, color = c.textPrimary, textAlign = TextAlign.Center)
        if (name != address) {
            Spacer(Modifier.height(Spacing.xs))
            Text(address, style = t.mono, color = c.textSecondary)
        }
        Spacer(Modifier.height(Spacing.l))
        Text("CHANNEL OPEN · SAY HELLO", style = t.mono, color = c.textTertiary)
    }
}

@Composable
private fun Composer(value: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    val c = NmTheme.colors
    val ready = value.isNotBlank()
    val sendBg by animateColorAsState(if (ready) c.accent else c.surfaceHigh, tween(180), label = "sendBg")
    val sendFg by animateColorAsState(if (ready) c.onAccent else c.textTertiary, tween(180), label = "sendFg")
    val glow = c.accent

    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Spacing.m, end = Spacing.m, top = Spacing.s, bottom = Spacing.m),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(c.surface)
                .padding(horizontal = 20.dp, vertical = 15.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) Text("Text message", style = NmTheme.type.body, color = c.textTertiary)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = NmTheme.type.body.copy(color = c.textPrimary),
                cursorBrush = SolidColor(c.accent),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Text message" },
            )
        }
        Spacer(Modifier.width(Spacing.s))
        Box(
            Modifier
                .size(52.dp)
                // A soft halo around the send button once there's something to send.
                .drawBehind { if (ready) drawCircle(glow.copy(alpha = 0.22f), radius = size.minDimension / 2) }
                .padding(3.dp)
                .clip(CircleShape)
                .background(sendBg)
                .clickable(enabled = ready, onClick = onSend)
                .semantics { contentDescription = "Send" },
            contentAlignment = Alignment.Center,
        ) { Icon(NmIcons.Send, null, tint = sendFg, modifier = Modifier.size(20.dp)) }
    }
}
