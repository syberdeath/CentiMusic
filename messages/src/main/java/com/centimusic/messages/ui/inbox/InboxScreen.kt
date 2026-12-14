package com.centimusic.messages.ui.inbox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.PhoneContact
import com.centimusic.messages.data.Sender
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.Thread
import com.centimusic.messages.sms.copyToClipboard
import com.centimusic.messages.ui.components.IconCircle
import com.centimusic.messages.ui.components.RingAvatar
import com.centimusic.messages.ui.components.SectionLabel
import com.centimusic.messages.ui.components.SignalDot
import com.centimusic.messages.ui.components.StatusLine
import com.centimusic.messages.ui.components.hudBrackets
import com.centimusic.messages.ui.components.hudGlow
import com.centimusic.messages.ui.components.inboxTime
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

/** A code is offered as a "Copy" chip for this long after it arrives. */
private const val CODE_FRESH_MS = 30 * 60_000L

/**
 * The conversation list, laid out like Google Messages: a search bar, one row per conversation
 * (pinned first), and a "Start chat" button that shrinks to an icon while you scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    threads: List<Thread>?,
    onOpen: (address: String) -> Unit,
    onTogglePin: (threadId: Long) -> Unit,
    onMarkRead: (Thread) -> Unit,
    loadContacts: suspend () -> List<PhoneContact>,
    settings: Settings,
    onMarkAllRead: () -> Unit,
    onSettings: () -> Unit,
    now: Long = System.currentTimeMillis(),
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    var query by rememberSaveable { mutableStateOf("") }
    var composing by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    val expanded by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }

    val all = threads.orEmpty()
    val unread = all.sumOf { it.unread }
    val q = query.trim()
    val searching = q.isNotEmpty()
    val shown = if (!searching) all else all.filter { th ->
        th.name.contains(q, true) || th.address.contains(q, true) || th.last.body.contains(q, true)
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(c.background).hudGlow(c.accent)) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = navBottom + 96.dp),
        ) {
            item(key = "top") {
                Row(
                    Modifier.fillMaxWidth().padding(start = Spacing.xl, end = Spacing.gutter, top = Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Messages", style = t.display, color = c.textPrimary, modifier = Modifier.weight(1f))
                    IconCircle(NmIcons.Settings, "Settings", onSettings)
                }
            }

            item(key = "status") {
                Row(
                    Modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.gutter, top = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusLine(
                        if (threads == null) "SYNCING…" else if (unread > 0) "ONLINE · $unread UNREAD" else "ONLINE · ALL CLEAR",
                        Modifier.weight(1f),
                    )
                    if (unread > 0) {
                        Text(
                            "MARK ALL READ",
                            style = t.monoStrong,
                            color = c.accent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onMarkAllRead)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .semantics { contentDescription = "Mark all as read" },
                        )
                    }
                }
            }

            item(key = "search") {
                SearchBar(
                    query, { query = it }, "Search conversations",
                    Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.l),
                )
            }

            if (searching) item(key = "results") { SectionLabel("Results · ${shown.size}", Modifier.padding(horizontal = Spacing.s)) }

            when {
                threads == null -> item(key = "loading") { Hint("SCANNING MESSAGES…") }
                shown.isEmpty() -> item(key = "empty") { Hint(if (searching) "NO MATCHES" else "NO CONVERSATIONS YET") }
            }

            items(shown, key = { it.id }) { th ->
                ThreadRow(
                    th,
                    showCode = settings.codeChips,
                    now = now,
                    onOpen = { onOpen(th.address) },
                    onTogglePin = { onTogglePin(th.id) },
                    onMarkRead = { onMarkRead(th) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        StartChatButton(
            expanded = expanded,
            onClick = { composing = true },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = Spacing.xl, bottom = Spacing.xl),
        )
    }

    if (composing) {
        NewMessageSheet(
            loadContacts = loadContacts,
            onDismiss = { composing = false },
            onPick = { composing = false; onOpen(it) },
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = NmTheme.type.monoStrong,
        color = NmTheme.colors.textTertiary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = 48.dp),
    )
}

@Composable
private fun SearchBar(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = NmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .hudBrackets(c.accent.copy(alpha = 0.7f), length = 10.dp, stroke = 1.5.dp, inset = 3.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NmIcons.Search, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.m))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = NmTheme.type.body, color = c.textTertiary)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = NmTheme.type.body.copy(color = c.textPrimary),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = keyboard,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = placeholder },
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                NmIcons.Close, "Clear", tint = c.textSecondary,
                modifier = Modifier.size(20.dp).clip(CircleShape).clickable { onChange("") },
            )
        }
    }
}

/** Extended FAB: "Start chat" at rest, just the icon once the list scrolls. */
@Composable
private fun StartChatButton(expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(c.accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp)
            .semantics { contentDescription = "Start chat" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NmIcons.Chat, null, tint = c.onAccent, modifier = Modifier.size(22.dp))
        AnimatedVisibility(expanded, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
            Text("START CHAT", style = NmTheme.type.monoStrong, color = c.onAccent, modifier = Modifier.padding(start = Spacing.m))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreadRow(
    th: Thread,
    showCode: Boolean,
    now: Long,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onMarkRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var menu by remember { mutableStateOf(false) }
    val last = th.last
    val hasUnread = th.unread > 0
    val code = last.otp?.takeIf { showCode && now - last.date in 0..CODE_FRESH_MS }

    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                    onLongClickLabel = "More options",
                )
                .padding(horizontal = Spacing.l, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RingAvatar(th.name, size = 52.dp, active = hasUnread)
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        th.name,
                        style = t.title.copy(fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal),
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(Spacing.s))
                    if (th.pinned) {
                        Icon(NmIcons.Pin, "Pinned", tint = c.textTertiary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        inboxTime(last.date, now),
                        style = if (hasUnread) t.monoStrong else t.mono,
                        color = if (hasUnread) c.accent else c.textTertiary,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (last.sender == Sender.ME) "You: " else "") + last.body.replace('\n', ' '),
                        style = t.bodySmall.copy(fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal),
                        color = if (hasUnread) c.textPrimary else c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasUnread) {
                        Spacer(Modifier.width(Spacing.m))
                        SignalDot(size = 8.dp)
                    }
                }
                if (code != null) {
                    Spacer(Modifier.height(Spacing.s))
                    CopyChip(code) { copyToClipboard(context, code, sensitive = true, label = "Code copied") }
                }
            }
        }

        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            containerColor = c.surfaceHigh,
            shape = RoundedCornerShape(16.dp),
        ) {
            MenuItem(if (th.pinned) "Unpin" else "Pin") { menu = false; onTogglePin() }
            if (hasUnread) MenuItem("Mark as read") { menu = false; onMarkRead() }
            last.otp?.let { otp ->
                MenuItem("Copy code $otp") { menu = false; copyToClipboard(context, otp, sensitive = true, label = "Code copied") }
            }
            MenuItem("Copy message") { menu = false; copyToClipboard(context, last.body, sensitive = false) }
        }
    }
}

/** Google-style suggestion chip, drawn as a HUD tag: "⧉ COPY 482913". */
@Composable
fun CopyChip(code: String, onClick: () -> Unit) {
    val c = NmTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .clip(shape)
            .background(c.accent.copy(alpha = 0.12f))
            .border(1.dp, c.accent.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .semantics { contentDescription = "Copy code $code" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NmIcons.Copy, null, tint = c.accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(Spacing.s))
        Text("COPY $code", style = NmTheme.type.monoStrong, color = c.accent)
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, style = NmTheme.type.body, color = NmTheme.colors.textPrimary) }, onClick = onClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewMessageSheet(
    loadContacts: suspend () -> List<PhoneContact>,
    onDismiss: () -> Unit,
    onPick: (address: String) -> Unit,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    var query by rememberSaveable { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    LaunchedEffect(Unit) { contacts = loadContacts() }

    val q = query.trim()
    val digits = q.filter { it.isDigit() }
    val looksLikeNumber = digits.length >= 3 && q.all { it.isDigit() || it in "+ -()" }
    val matches = if (q.isEmpty()) contacts else contacts.filter {
        it.name.contains(q, true) || (digits.isNotEmpty() && it.number.filter(Char::isDigit).contains(digits))
    }
    val rows = buildList {
        if (looksLikeNumber) add(PhoneContact("Send to $q", q))
        addAll(matches)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.padding(horizontal = Spacing.gutter)) {
            Text("Start chat", style = t.headline, color = c.textPrimary, modifier = Modifier.padding(start = Spacing.s))
            Spacer(Modifier.height(Spacing.l))
            SearchBar(
                query, { query = it }, "Type a name or number",
                keyboard = KeyboardOptions(keyboardType = if (q.firstOrNull()?.isLetter() == true) KeyboardType.Text else KeyboardType.Phone),
            )
        }
        LazyColumn(contentPadding = PaddingValues(top = Spacing.m, bottom = Spacing.xxl)) {
            if (rows.isEmpty()) item(key = "hint") { Hint("TYPE A NUMBER TO BEGIN") }
            itemsIndexed(rows, key = { _, it -> it.name + it.number }) { _, contact ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(contact.number) }.padding(horizontal = Spacing.l, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RingAvatar(contact.name, size = 44.dp)
                    Spacer(Modifier.width(Spacing.l))
                    Column {
                        Text(contact.name, style = t.title, color = c.textPrimary)
                        Text(contact.number, style = t.mono, color = c.textSecondary)
                    }
                }
            }
        }
    }
}
