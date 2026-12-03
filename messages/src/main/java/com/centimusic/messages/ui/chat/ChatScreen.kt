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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.em
import com.centimusic.messages.data.BubbleStyle
import com.centimusic.messages.data.Sender
import com.centimusic.messages.data.Sms
import com.centimusic.messages.data.Status
import com.centimusic.messages.sms.copyToClipboard
import com.centimusic.messages.ui.components.DotAvatar
import com.centimusic.messages.ui.components.IconCircle
import com.centimusic.messages.ui.components.PillButton
import com.centimusic.messages.ui.components.SignalDot
import com.centimusic.messages.ui.components.clockTime
import com.centimusic.messages.ui.components.dayLabel
import com.centimusic.messages.ui.components.sameDay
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
    // Newest first, because the list is laid out bottom-up.
    val items = remember(messages) { rows(messages).asReversed() }
    val scrolled by remember { derivedStateOf { list.canScrollForward } }

    LaunchedEffect(messages.lastOrNull()?.id) {
        if (list.firstVisibleItemIndex <= 2) list.animateScrollToItem(0)
    }

    Column(Modifier.fillMaxSize().background(c.background).imePadding()) {
        TopBar(name, address, onBack)
        AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) { HorizontalDivider(color = c.divider) }

        Box(Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                EmptyChat(name, address)
            } else {
                LazyColumn(
                    state = list,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.l),
                ) {
                    items(items, key = { it.key }) { row ->
                        when (row) {
                            is ChatRow.Day -> DaySeparator(row.at)
                            is ChatRow.Bubble -> Bubble(row)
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
                    .clip(CircleShape)
                    .background(c.surface)
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("THIS SENDER DOESN'T ACCEPT REPLIES", style = NmTheme.type.mono, color = c.textTertiary)
            }
        }
    }
}

@Composable
private fun TopBar(name: String, address: String, onBack: () -> Unit) {
    val c = NmTheme.colors
    val t = NmTheme.type
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(NmIcons.Back, "Back", onBack)
        Spacer(Modifier.width(Spacing.m))
        DotAvatar(name, size = 40.dp)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(name, style = t.headline, color = c.textPrimary, maxLines = 1)
            if (name != address) Text(address, style = t.mono, color = c.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun DaySeparator(at: Long) {
    val c = NmTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.xl, bottom = Spacing.s, start = Spacing.xl, end = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(c.divider))
        Text(dayLabel(at), style = NmTheme.type.mono, color = c.textTertiary, modifier = Modifier.padding(horizontal = Spacing.m))
        Box(Modifier.weight(1f).height(1.dp).background(c.divider))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(row: ChatRow.Bubble) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val m = row.sms
    val mine = m.sender == Sender.ME
    val big = 20.dp
    val tail = 6.dp
    val shape = if (mine) {
        RoundedCornerShape(big, if (row.first) big else tail, tail, big)
    } else {
        RoundedCornerShape(if (row.first) big else tail, big, big, tail)
    }
    val outline = NmTheme.bubbleStyle == BubbleStyle.OUTLINE
    val bg = when {
        !mine -> c.surface
        outline -> c.background
        else -> c.inverse
    }
    val fg = if (mine && !outline) c.onInverse else c.textPrimary
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.8f).dp

    Column(
        Modifier.fillMaxWidth().padding(top = if (row.first) Spacing.s else 2.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Column(
            Modifier
                .widthIn(max = maxWidth)
                .clip(shape)
                .background(bg)
                .then(if (mine && outline) Modifier.border(1.2.dp, c.textSecondary, shape) else Modifier)
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        copyToClipboard(context, m.body, sensitive = m.otp != null, label = "Message copied")
                    },
                    onLongClickLabel = "Copy message",
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            m.transaction?.let { tx ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SignalDot(color = if (tx.debit) c.accent else fg)
                    Spacer(Modifier.width(Spacing.s))
                    Text(
                        (if (tx.debit) "DEBIT  − " else "CREDIT  + ") + tx.amount,
                        style = t.monoStrong,
                        color = if (tx.debit) c.accent else fg,
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            Text(m.body, style = t.body, color = fg)
            m.otp?.let { code -> OtpCard(code) }
        }
        if (row.last || m.status == Status.FAILED || m.status == Status.SENDING) {
            Row(
                Modifier.padding(top = Spacing.xs, start = Spacing.xs, end = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(clockTime(m.date), style = t.mono, color = c.textTertiary)
                when (m.status) {
                    Status.SENT -> Icon(NmIcons.Check, "Sent", tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    Status.SENDING -> Text("SENDING", style = t.mono, color = c.textTertiary)
                    Status.FAILED -> Text("NOT SENT", style = t.mono, color = c.accent)
                    Status.RECEIVED -> Unit
                }
            }
        }
    }
}

/** The code, large in dot-matrix, with a copy button: the point of most bank and login texts. */
@Composable
private fun OtpCard(code: String) {
    val c = NmTheme.colors
    val context = LocalContext.current
    Spacer(Modifier.height(Spacing.m))
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.background)
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
    ) {
        Text("ONE-TIME CODE", style = NmTheme.type.mono, color = c.textTertiary)
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(code, style = NmTheme.type.code.copy(fontSize = NmTheme.type.code.fontSize * 0.8f), color = c.textPrimary)
            Spacer(Modifier.width(Spacing.l))
            PillButton(
                "Copy",
                onClick = { copyToClipboard(context, code, sensitive = true, label = "Code copied") },
                icon = NmIcons.Copy,
                background = c.accent,
                content = c.onAccent,
            )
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
        DotAvatar(name, size = 112.dp)
        Spacer(Modifier.height(Spacing.xl))
        Text(name, style = t.headline, color = c.textPrimary, textAlign = TextAlign.Center)
        if (name != address) {
            Spacer(Modifier.height(Spacing.xs))
            Text(address, style = t.mono, color = c.textSecondary)
        }
        Spacer(Modifier.height(Spacing.l))
        Text("NO MESSAGES YET", style = t.mono, color = c.textTertiary)
    }
}

@Composable
private fun Composer(value: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    val c = NmTheme.colors
    val ready = value.isNotBlank()
    val sendBg by animateColorAsState(if (ready) c.accent else c.surfaceHigh, tween(180), label = "sendBg")
    val sendFg by animateColorAsState(if (ready) c.onAccent else c.textTertiary, tween(180), label = "sendFg")

    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.s, bottom = Spacing.m)
            .clip(RoundedCornerShape(28.dp))
            .background(c.surface)
            .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(Modifier.weight(1f).heightIn(min = 44.dp).padding(vertical = 11.dp), contentAlignment = Alignment.CenterStart) {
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
                .size(44.dp)
                .clip(CircleShape)
                .background(sendBg)
                .clickable(enabled = ready, onClick = onSend)
                .semantics { contentDescription = "Send" },
            contentAlignment = Alignment.Center,
        ) { Icon(NmIcons.Send, null, tint = sendFg, modifier = Modifier.size(20.dp)) }
    }
}
