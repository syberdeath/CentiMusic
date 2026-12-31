package com.centimusic.messages.ui.chat

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.glow
import com.centi.kit.theme.DialIcons
import com.centimusic.messages.data.BubbleStyle
import com.centimusic.messages.data.Sender
import com.centimusic.messages.data.Sms
import com.centimusic.messages.data.SmsClassifier
import com.centimusic.messages.data.Status
import com.centimusic.messages.data.Waiting
import com.centimusic.messages.sms.copyToClipboard
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.TechLines
import com.centimusic.messages.ui.components.TopIcon
import com.centimusic.messages.ui.components.clockTime
import com.centimusic.messages.ui.components.dayLabel
import com.centimusic.messages.ui.components.dotGrid
import com.centimusic.messages.ui.components.entrance
import com.centimusic.messages.ui.components.pressable
import com.centimusic.messages.ui.components.laterLabel
import com.centimusic.messages.ui.components.sameDay
import com.centimusic.messages.ui.inbox.CopyChip
import com.centimusic.messages.ui.inbox.SearchField
import com.centimusic.messages.ui.theme.NmIcons
import com.centi.kit.theme.NmTheme
import com.centimusic.messages.ui.theme.bubbleStyle
import com.centi.kit.theme.Spacing

/** Gap after which a new message starts a new visual group. */
private const val GROUP_GAP = 5 * 60_000L

private sealed interface ChatRow {
    val key: String
    data class Day(val at: Long) : ChatRow { override val key = "day-$at" }
    data class Later(val item: Waiting) : ChatRow { override val key = "w-${item.id}" }
    data class Bubble(val sms: Sms, val first: Boolean) : ChatRow { override val key = "m-${sms.id}" }
}

private fun rows(messages: List<Sms>): List<ChatRow> = buildList {
    messages.forEachIndexed { i, m ->
        val prev = messages.getOrNull(i - 1)
        if (prev == null || !sameDay(prev.date, m.date)) add(ChatRow.Day(m.date))
        val joins = prev != null && prev.sender == m.sender && sameDay(prev.date, m.date) && m.date - prev.date < GROUP_GAP
        add(ChatRow.Bubble(m, first = !joins))
    }
}

/** Puts the number on CentiDial's keypad, or the phone's own dialer when CentiDial isn't installed. */
fun dial(context: android.content.Context, address: String?) {
    val intent = if (address != null) Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", address, null)) else Intent(Intent.ACTION_DIAL)
    for (candidate in listOf(Intent(intent).setPackage(CENTI_DIAL), intent)) {
        try {
            context.startActivity(candidate)
            return
        } catch (_: ActivityNotFoundException) {
        }
    }
}

/** The companion phone app. */
const val CENTI_DIAL = "com.centidial"

/**
 * One conversation: header with avatar, call and menu; rounded bubbles on a faint dot grid (theirs
 * grey, yours outlined in red) with the time inside; and a pill composer with a red send button.
 */
@Composable
fun ChatScreen(
    address: String,
    name: String,
    messages: List<Sms>,
    canReply: Boolean,
    onBack: () -> Unit,
    onSend: (String) -> Boolean,
    photoUri: String? = null,
    starred: Set<Long> = emptySet(),
    onToggleStar: (Long) -> Unit = {},
    onProfile: () -> Unit = {},
    startSearch: Boolean = false,
    waiting: List<Waiting> = emptyList(),
    onSchedule: (text: String, at: Long) -> Boolean = { _, _ -> false },
    onTakeBack: (Waiting) -> Waiting? = { null },
    onSendNow: (Waiting) -> Unit = {},
    savedReplies: List<String> = emptyList(),
    onSaveReplies: (List<String>) -> Unit = {},
    incomingDraft: String? = null,
    onDraftTaken: () -> Unit = {},
) {
    val c = NmTheme.colors
    val context = LocalContext.current
    var draft by rememberSaveable(address) { mutableStateOf("") }
    var searching by rememberSaveable(address) { mutableStateOf(startSearch) }
    var query by rememberSaveable(address) { mutableStateOf("") }
    val list = rememberLazyListState()
    val q = query.trim()
    val visible = if (searching && q.isNotEmpty()) messages.filter { it.body.contains(q, true) } else messages
    // What still has to go out sits under the last text, in the order it will be sent.
    val items = remember(visible, waiting, searching) {
        (rows(visible) + if (searching) emptyList() else waiting.map { ChatRow.Later(it) }).asReversed()
    }
    val held = waiting.lastOrNull { it.held }
    var picking by rememberSaveable(address) { mutableStateOf(false) }
    var editingReplies by remember { mutableStateOf(false) }

    // Put back in the text box without losing what is being written there.
    fun restore(item: Waiting) {
        onTakeBack(item)?.let { draft = if (draft.isBlank()) it.body else it.body + "\n" + draft }
    }

    LaunchedEffect(incomingDraft) { incomingDraft?.let { draft = it; onDraftTaken() } }

    LaunchedEffect(messages.lastOrNull()?.id, waiting.size) {
        if (list.firstVisibleItemIndex <= 2) list.animateScrollToItem(0)
    }

    Box(Modifier.fillMaxSize().background(c.background)) {
    SuiteBackdrop(intensity = 0.55f, quiet = false)
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(
            name = name,
            address = address,
            photoUri = photoUri,
            onBack = onBack,
            onProfile = onProfile,
            onCall = if (canReply) ({ dial(context, address) }) else null,
            onSearch = { searching = !searching; if (!searching) query = "" },
        )
        AnimatedVisibility(searching, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            SearchField(
                query, { query = it }, "Search this conversation",
                Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s).focusRequester(focus),
            )
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .dotGrid(c.textTertiary.copy(alpha = if (c.isDark) 0.10f else 0.14f), step = 14.dp, radius = 0.8.dp),
        ) {
            when {
                messages.isEmpty() && waiting.isEmpty() -> EmptyChat(name, address, photoUri)
                items.isEmpty() -> Text(
                    "No messages match \"$q\"",
                    style = NmTheme.type.body,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(Spacing.xl),
                )
                else -> LazyColumn(
                    state = list,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.l),
                ) {
                    itemsIndexed(items, key = { _, it -> it.key }) { index, row ->
                        when (row) {
                            is ChatRow.Day -> DayChip(row.at)
                            is ChatRow.Later -> LaterBubble(
                                row.item,
                                onSendNow = { onSendNow(row.item) },
                                onEdit = { restore(row.item) },
                                onDelete = { onTakeBack(row.item) },
                                modifier = Modifier.animateItem(),
                            )
                            is ChatRow.Bubble -> Bubble(
                                row,
                                starred = row.sms.id in starred,
                                onToggleStar = { onToggleStar(row.sms.id) },
                                modifier = Modifier.animateItem().entrance(index),
                            )
                        }
                    }
                }
            }
        }

        if (canReply) {
            AnimatedVisibility(held != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                UndoBar { held?.let(::restore) }
            }
            Composer(
                draft, { draft = it }, onSend = { if (onSend(draft)) draft = "" },
                onLater = { picking = true },
                savedReplies = savedReplies,
                onEditReplies = { editingReplies = true },
            )
        } else {
            Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(Spacing.l)
                        .clip(CircleShape)
                        .background(c.surface)
                        .border(1.dp, c.divider, CircleShape)
                        .padding(vertical = 16.dp, horizontal = Spacing.l),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("You can't reply to this sender", style = NmTheme.type.bodySmall, color = c.textSecondary)
                }
                TechLines(Modifier.padding(horizontal = Spacing.l))
            }
        }
    }
    }

    if (picking) SendLaterDialog(
        onPick = { at -> if (onSchedule(draft, at)) draft = ""; picking = false },
        onDismiss = { picking = false },
    )
    if (editingReplies) SavedRepliesDialog(
        savedReplies,
        onSave = { onSaveReplies(it); editingReplies = false },
        onDismiss = { editingReplies = false },
    )
}

/** Shown for the few seconds in which a text can be taken back. */
@Composable
private fun UndoBar(onUndo: () -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.l).clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh)
            .padding(start = Spacing.l, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Sending…", style = NmTheme.type.body, color = c.textPrimary, modifier = Modifier.weight(1f))
        Box(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onUndo).heightIn(min = 48.dp).padding(horizontal = Spacing.l),
            contentAlignment = Alignment.Center,
        ) { Text("Undo", style = NmTheme.type.title, color = c.accent) }
    }
}

/** A text that hasn't gone out yet; tapping it offers to send, change or delete it. */
@Composable
private fun LaterBubble(item: Waiting, onSendNow: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    val t = NmTheme.type
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.76f).dp
    Box(modifier.fillMaxWidth().padding(top = Spacing.m), contentAlignment = Alignment.CenterEnd) {
        Box {
            Column(
                Modifier.widthIn(min = 96.dp, max = maxWidth).clip(shape).background(c.surface).border(1.dp, c.divider, shape)
                    .clickable(enabled = !item.held, onClickLabel = "Options") { menu = true }
                    .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Text(item.body, style = t.body.copy(fontSize = 16.sp, lineHeight = 22.sp), color = c.textPrimary, modifier = Modifier.padding(end = 4.dp))
                Spacer(Modifier.height(4.dp))
                Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (!item.held) Icon(DialIcons.Clock, null, tint = c.accent, modifier = Modifier.size(14.dp))
                    Text(
                        when {
                            item.held -> "Sending…"
                            item.failed -> "Not sent. Tap to try again"
                            else -> laterLabel(item.at)
                        },
                        style = t.bodySmall.copy(fontSize = 12.sp),
                        color = if (item.failed) c.accent else c.textSecondary,
                    )
                }
            }
            DropdownMenu(menu, { menu = false }, containerColor = c.surfaceHigh, shape = RoundedCornerShape(16.dp)) {
                MenuItem(if (item.failed) "Try again" else "Send now") { menu = false; onSendNow() }
                MenuItem("Edit") { menu = false; onEdit() }
                MenuItem("Delete") { menu = false; onDelete() }
            }
        }
    }
}

@Composable
private fun TopBar(
    name: String,
    address: String,
    photoUri: String?,
    onBack: () -> Unit,
    onProfile: () -> Unit,
    onCall: (() -> Unit)?,
    onSearch: () -> Unit,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = Spacing.xs, end = Spacing.xs, top = Spacing.m, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopIcon(NmIcons.Back, "Back", onBack)
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .clickable(onClickLabel = "View profile", onClick = onProfile)
                .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name, size = 48.dp, photoUri = photoUri)
            Spacer(Modifier.width(Spacing.m))
            Column(Modifier.weight(1f)) {
                Text(name, style = t.title.copy(fontSize = 19.sp), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        SmsClassifier.isBusiness(address) -> "Business sender"
                        name != address -> address
                        else -> "SMS"
                    },
                    style = t.bodySmall.copy(fontSize = 13.sp),
                    color = c.textSecondary,
                    maxLines = 1,
                )
            }
        }
        if (onCall != null) TopIcon(NmIcons.Phone, "Call", onCall)
        Box {
            TopIcon(NmIcons.More, "More options", { menu = true })
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                containerColor = c.surfaceHigh,
                shape = RoundedCornerShape(16.dp),
            ) {
                MenuItem("View profile") { menu = false; onProfile() }
                MenuItem("Search") { menu = false; onSearch() }
                MenuItem("Copy number") {
                    menu = false
                    copyToClipboard(context, address, sensitive = false, label = "Number copied")
                }
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, style = NmTheme.type.body, color = NmTheme.colors.textPrimary) }, onClick = onClick)
}

@Composable
private fun DayChip(at: Long) {
    val c = NmTheme.colors
    Box(Modifier.fillMaxWidth().padding(top = Spacing.xl, bottom = Spacing.s), contentAlignment = Alignment.Center) {
        Text(
            dayLabel(at),
            style = NmTheme.type.mono,
            color = c.textSecondary,
            modifier = Modifier
                .clip(CircleShape)
                .background(c.surface)
                .border(1.dp, c.divider, CircleShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(row: ChatRow.Bubble, starred: Boolean, onToggleStar: () -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var menu by remember { mutableStateOf(false) }
    val m = row.sms
    val mine = m.sender == Sender.ME
    val shape = if (mine) RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp) else RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp)
    val solid = mine && NmTheme.bubbleStyle == BubbleStyle.SOLID
    // CentiSuite bubbles: charcoal for them, a deep red-tinted metal for you, both with a fine edge.
    val bg: Brush = when {
        solid -> SolidColor(c.accent)
        mine -> Brush.verticalGradient(listOf(lerp(c.surface, c.accentDeep, 0.55f), lerp(c.surface, c.accentDeep, 0.3f)))
        else -> Brush.verticalGradient(listOf(c.surfaceHigh, c.surface))
    }
    val edge = when {
        solid -> c.accent
        mine -> c.accent.copy(alpha = 0.55f)
        else -> c.divider
    }
    val fg = if (solid) c.onAccent else c.textPrimary
    val meta = if (solid) c.onAccent.copy(alpha = 0.8f) else c.textSecondary
    val tick = if (solid) c.onAccent else c.accent
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.76f).dp

    Column(
        modifier.fillMaxWidth().padding(top = if (row.first) Spacing.m else 6.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Box {
            Column(
                Modifier
                    .widthIn(min = 96.dp, max = maxWidth)
                    .clip(shape)
                    .background(bg)
                    .border(1.dp, edge, shape)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                        onLongClickLabel = "Message options",
                    )
                    .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Text(m.body, style = t.body.copy(fontSize = 16.sp, lineHeight = 22.sp), color = fg, modifier = Modifier.padding(end = 4.dp))
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (starred) Icon(NmIcons.Star, "Starred", tint = c.gold, modifier = Modifier.size(12.dp))
                    Text(clockTime(m.date), style = t.bodySmall.copy(fontSize = 12.sp), color = meta)
                    when (m.status) {
                        Status.SENT -> Icon(NmIcons.Check, "Sent", tint = tick, modifier = Modifier.size(14.dp))
                        Status.SENDING -> Text("Sending…", style = t.bodySmall.copy(fontSize = 12.sp), color = meta)
                        Status.FAILED -> Text("Not sent", style = t.bodySmall.copy(fontSize = 12.sp), color = c.accent)
                        Status.RECEIVED -> Unit
                    }
                }
            }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                containerColor = c.surfaceHigh,
                shape = RoundedCornerShape(16.dp),
            ) {
                MenuItem("Copy") {
                    menu = false
                    copyToClipboard(context, m.body, sensitive = m.otp != null, label = "Message copied")
                }
                MenuItem(if (starred) "Unstar" else "Star") { menu = false; onToggleStar() }
            }
        }
        m.otp?.let { code ->
            Row(Modifier.padding(top = 8.dp)) {
                CopyChip(code) { copyToClipboard(context, code, sensitive = true, label = "Code copied") }
            }
        }
    }
}

@Composable
private fun EmptyChat(name: String, address: String, photoUri: String?) {
    val c = NmTheme.colors
    val t = NmTheme.type
    Column(
        Modifier.fillMaxSize().padding(Spacing.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Avatar(name, size = 120.dp, photoUri = photoUri, active = true)
        Spacer(Modifier.height(Spacing.xl))
        Text(name, style = t.headline, color = c.textPrimary, textAlign = TextAlign.Center)
        if (name != address) {
            Spacer(Modifier.height(Spacing.xs))
            Text(address, style = t.body, color = c.textSecondary)
        }
        Spacer(Modifier.height(Spacing.l))
        Text("Say hello 👋", style = t.body, color = c.textTertiary)
    }
}

@Composable
private fun Composer(
    value: String,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
    onLater: () -> Unit,
    savedReplies: List<String>,
    onEditReplies: () -> Unit,
) {
    val c = NmTheme.colors
    var replies by remember { mutableStateOf(false) }
    val ready = value.isNotBlank()
    val sendBg by animateColorAsState(if (ready) c.accent else c.surfaceHigh, tween(200), label = "sendBg")
    val sendFg by animateColorAsState(if (ready) c.onAccent else c.textTertiary, tween(200), label = "sendFg")
    val glow = c.accent

    Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.m, top = Spacing.s, bottom = Spacing.s),
            verticalAlignment = Alignment.Bottom,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(Brush.verticalGradient(listOf(c.surfaceHigh, c.surface)))
                    .border(1.dp, c.divider, RoundedCornerShape(27.dp)),
                verticalAlignment = Alignment.Bottom,
            ) {
            Box(
                Modifier.weight(1f).padding(start = 22.dp, top = 16.dp, bottom = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text("Type a message…", style = NmTheme.type.body, color = c.textTertiary)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    textStyle = NmTheme.type.body.copy(color = c.textPrimary),
                    cursorBrush = SolidColor(c.accent),
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Type a message" },
                )
            }
            // One small button: saved replies while the box is empty, send later once there are words.
            Box(Modifier.padding(bottom = 3.dp, end = 3.dp)) {
                NmIconButton(
                    if (ready) DialIcons.Clock else DialIcons.Note, if (ready) "Send later" else "Saved replies",
                    { if (ready) onLater() else replies = true }, tint = c.textSecondary, iconSize = 21.dp,
                )
                DropdownMenu(replies, { replies = false }, containerColor = c.surfaceHigh, shape = RoundedCornerShape(16.dp)) {
                    savedReplies.forEach { reply -> MenuItem(reply) { replies = false; onChange(reply) } }
                    DropdownMenuItem(
                        text = { Text("Edit saved replies", style = NmTheme.type.body, color = c.accent) },
                        onClick = { replies = false; onEditReplies() },
                    )
                }
            }
            }
            Spacer(Modifier.width(Spacing.s))
            Box(
                Modifier
                    .size(54.dp)
                    // A soft red halo once there's something to send.
                    .then(if (ready) Modifier.glow(glow, radius = 14.dp, alpha = 0.55f) else Modifier)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(sendBg)
                    .pressable(enabled = ready, label = "Send", onClick = onSend)
                    .semantics { contentDescription = "Send" },
                contentAlignment = Alignment.Center,
            ) { Icon(NmIcons.Plane, null, tint = sendFg, modifier = Modifier.size(22.dp)) }
        }
        TechLines(Modifier.padding(horizontal = Spacing.l))
    }
}
