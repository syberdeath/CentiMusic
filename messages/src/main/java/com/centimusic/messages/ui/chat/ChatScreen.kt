package com.centimusic.messages.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.Conversation
import com.centimusic.messages.data.Delivery
import com.centimusic.messages.data.Message
import com.centimusic.messages.data.Sender
import com.centimusic.messages.ui.components.DotAvatar
import com.centimusic.messages.ui.components.TypingDots
import com.centimusic.messages.ui.components.clockTime
import com.centimusic.messages.ui.components.dayLabel
import com.centimusic.messages.ui.components.sameDay
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing
import com.centimusic.messages.ui.theme.bubbles

/** Gap after which a new message starts a new visual group. */
private const val GROUP_GAP = 5 * 60_000L

private sealed interface ChatRow {
    val key: String
    data class Day(val at: Long) : ChatRow { override val key = "day-$at" }
    data class Bubble(val message: Message, val first: Boolean, val last: Boolean) : ChatRow {
        override val key = "m-${message.id}"
    }
}

private fun rows(messages: List<Message>): List<ChatRow> = buildList {
    messages.forEachIndexed { i, m ->
        val prev = messages.getOrNull(i - 1)
        val next = messages.getOrNull(i + 1)
        if (prev == null || !sameDay(prev.sentAt, m.sentAt)) add(ChatRow.Day(m.sentAt))
        fun joins(a: Message?, b: Message?) =
            a != null && b != null && a.sender == b.sender && sameDay(a.sentAt, b.sentAt) && b.sentAt - a.sentAt < GROUP_GAP
        add(ChatRow.Bubble(m, first = !joins(prev, m), last = !joins(m, next)))
    }
}

@Composable
fun ChatScreen(conversation: Conversation, onBack: () -> Unit, onSend: (String) -> Unit) {
    val c = NmTheme.colors
    var draft by rememberSaveable(conversation.id) { mutableStateOf("") }
    val list = rememberLazyListState()
    // Newest first, because the list is laid out bottom-up.
    val items = remember(conversation.messages) { rows(conversation.messages).asReversed() }
    val scrolled by remember { derivedStateOf { list.canScrollForward } }

    // Follow the conversation: new messages and the typing bubble bring the list back to the bottom.
    LaunchedEffect(conversation.messages.size, conversation.typing) {
        if (list.firstVisibleItemIndex <= 2) list.animateScrollToItem(0)
    }

    fun send(text: String) {
        if (text.isBlank()) return
        onSend(text)
        draft = ""
    }

    Column(Modifier.fillMaxSize().background(c.background).imePadding()) {
        TopBar(conversation, onBack)
        AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) { HorizontalDivider(color = c.divider) }

        Box(Modifier.weight(1f)) {
            if (conversation.messages.isEmpty() && !conversation.typing) {
                EmptyChat(conversation, onQuickReply = ::send)
            } else {
                LazyColumn(
                    state = list,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.l),
                ) {
                    if (conversation.typing) {
                        item(key = "typing") {
                            Box(Modifier.animateItem().padding(top = Spacing.s)) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp))
                                        .background(c.bubbles.theirs)
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .semantics { contentDescription = "${conversation.contact.name} is typing" },
                                ) { TypingDots(c.textSecondary) }
                            }
                        }
                    }
                    items(items, key = { it.key }) { row ->
                        when (row) {
                            is ChatRow.Day -> DaySeparator(row.at, Modifier.animateItem())
                            is ChatRow.Bubble -> Bubble(row, Modifier.animateItem())
                        }
                    }
                }
            }
        }

        Composer(draft, { draft = it }, onSend = { send(draft) })
    }
}

@Composable
private fun TopBar(conversation: Conversation, onBack: () -> Unit) {
    val c = NmTheme.colors
    val t = NmTheme.type
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.xs, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(Spacing.touchTarget).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Icon(NmIcons.Back, "Back", tint = c.textPrimary) }
        Spacer(Modifier.width(Spacing.xs))
        DotAvatar(conversation.contact.name, size = 40.dp)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(conversation.contact.name.uppercase(), style = t.chatTitle, color = c.textPrimary, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            if (conversation.typing) {
                Text("TYPING…", style = t.dotCaption, color = c.accent)
            } else {
                Text(conversation.contact.about, style = t.caption, color = c.textSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DaySeparator(at: Long, modifier: Modifier = Modifier) {
    Text(
        dayLabel(at),
        style = NmTheme.type.dotCaption,
        color = NmTheme.colors.textTertiary,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(top = Spacing.xl, bottom = Spacing.s),
    )
}

@Composable
private fun Bubble(row: ChatRow.Bubble, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val m = row.message
    val mine = m.sender == Sender.ME
    val big = 20.dp
    val tail = 6.dp
    // Within a group the sender-side corners tighten, and the last bubble keeps a small "tail" corner.
    val shape = if (mine) {
        RoundedCornerShape(big, if (row.first) big else tail, tail, big)
    } else {
        RoundedCornerShape(if (row.first) big else tail, big, big, tail)
    }
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.76f).dp

    Column(
        modifier.fillMaxWidth().padding(top = if (row.first) Spacing.s else 2.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Box(
            Modifier
                .widthIn(max = maxWidth)
                .clip(shape)
                .background(if (mine) c.bubbles.mine else c.bubbles.theirs)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(m.text, style = t.body, color = if (mine) c.bubbles.onMine else c.bubbles.onTheirs)
        }
        if (row.last) {
            Row(
                Modifier.padding(top = Spacing.xs, start = Spacing.xs, end = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(clockTime(m.sentAt), style = t.dotCaption, color = c.textTertiary)
                if (mine) DeliveryMark(m.delivery)
            }
        }
    }
}

@Composable
private fun DeliveryMark(delivery: Delivery) {
    val c = NmTheme.colors
    when (delivery) {
        Delivery.SENT -> Icon(NmIcons.Check, "Sent", tint = c.textTertiary, modifier = Modifier.size(14.dp))
        Delivery.DELIVERED -> Icon(NmIcons.DoubleCheck, "Delivered", tint = c.textTertiary, modifier = Modifier.size(14.dp))
        Delivery.READ -> Text("READ", style = NmTheme.type.dotCaption, color = c.accent)
    }
}

@Composable
private fun EmptyChat(conversation: Conversation, onQuickReply: (String) -> Unit) {
    val c = NmTheme.colors
    val t = NmTheme.type
    Column(
        Modifier.fillMaxSize().padding(Spacing.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DotAvatar(conversation.contact.name, size = 112.dp)
        Spacer(Modifier.height(Spacing.xl))
        Text(conversation.contact.name.uppercase(), style = t.chatTitle, color = c.textPrimary)
        Spacer(Modifier.height(Spacing.xs))
        Text(conversation.contact.about, style = t.bodySmall, color = c.textSecondary)
        Spacer(Modifier.height(Spacing.xxl))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            listOf("Hey!", "How's it going?", "●").forEach { text ->
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(c.surface)
                        .clickable { onQuickReply(text) }
                        .padding(horizontal = Spacing.l, vertical = 10.dp),
                ) { Text(text, style = t.bodySmall, color = c.textPrimary) }
            }
        }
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
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.s, bottom = Spacing.m),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(c.surface)
                .padding(horizontal = 18.dp, vertical = 13.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) Text("Message", style = NmTheme.type.body, color = c.textTertiary)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = NmTheme.type.body.copy(color = c.textPrimary),
                cursorBrush = SolidColor(c.accent),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Message" },
            )
        }
        Spacer(Modifier.width(Spacing.s))
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(sendBg)
                .clickable(enabled = ready, onClick = onSend)
                .semantics { contentDescription = "Send" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(NmIcons.Send, null, tint = sendFg, modifier = Modifier.size(22.dp))
        }
    }
}
