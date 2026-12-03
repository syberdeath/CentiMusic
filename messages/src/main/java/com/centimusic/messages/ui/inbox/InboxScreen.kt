package com.centimusic.messages.ui.inbox

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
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
import com.centimusic.messages.ui.components.DotAvatar
import com.centimusic.messages.ui.components.IconCircle
import com.centimusic.messages.ui.components.NmCard
import com.centimusic.messages.ui.components.PillButton
import com.centimusic.messages.ui.components.RowDivider
import com.centimusic.messages.ui.components.SectionLabel
import com.centimusic.messages.ui.components.SignalDot
import com.centimusic.messages.ui.components.dotGrid
import com.centimusic.messages.ui.components.inboxTime
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

/** Codes older than this are no longer worth a big card. */
private const val CODE_FRESH_MS = 10 * 60_000L

/** Rows of one card: only the first and last get rounded outer corners. */
private fun cardShape(index: Int, count: Int): Shape {
    val r = Spacing.card
    val top = if (index == 0) r else 0.dp
    val bottom = if (index == count - 1) r else 0.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}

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

    val all = threads.orEmpty()
    val unread = all.sumOf { it.unread }
    val q = query.trim()
    val searching = q.isNotEmpty()
    val shown = if (!searching) all else all.filter { th ->
        th.name.contains(q, true) || th.address.contains(q, true) || th.last.body.contains(q, true)
    }
    val pinned = all.filter { it.pinned }
    val latestCode = all
        .filter { it.last.otp != null && now - it.last.date in 0..CODE_FRESH_MS }
        .maxByOrNull { it.last.date }
        ?.takeIf { settings.codeChips && !searching }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(c.background)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = Spacing.gutter, end = Spacing.gutter, bottom = navBottom + 104.dp),
        ) {
            item(key = "top") {
                Row(Modifier.fillMaxWidth().padding(top = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).padding(start = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                        if (unread > 0) {
                            SignalDot()
                            Spacer(Modifier.width(Spacing.s))
                            Text("$unread UNREAD", style = t.monoStrong, color = c.textPrimary)
                            Text(
                                "READ ALL",
                                style = t.monoStrong,
                                color = c.accent,
                                modifier = Modifier
                                    .padding(start = Spacing.s)
                                    .clip(CircleShape)
                                    .clickable(onClick = onMarkAllRead)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .semantics { contentDescription = "Mark all as read" },
                            )
                        } else {
                            Text("ALL CAUGHT UP", style = t.mono, color = c.textTertiary)
                        }
                    }
                    IconCircle(NmIcons.Settings, "Settings", onSettings)
                }
            }

            item(key = "title") {
                Text(
                    "Messages",
                    style = t.display,
                    color = c.textPrimary,
                    modifier = Modifier.padding(start = Spacing.s, top = Spacing.l, bottom = Spacing.l),
                )
            }

            item(key = "search") { SearchField(query, { query = it }, "Search messages") }

            if (latestCode != null) {
                item(key = "code") { CodeWidget(latestCode, now) { onOpen(latestCode.address) } }
            }

            if (!searching && pinned.isNotEmpty()) {
                item(key = "pinned-label") { SectionLabel("Pinned") }
                item(key = "pinned") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        items(pinned, key = { it.id }) { th -> PinnedChip(th) { onOpen(th.address) } }
                    }
                }
            }

            item(key = "list-label") {
                SectionLabel(if (searching) "Results" else "Conversations", trailing = {
                    if (threads != null) Text("${shown.size}", style = t.mono, color = c.textTertiary)
                })
            }

            when {
                threads == null -> item(key = "loading") { EmptyCard("LOADING…") }
                shown.isEmpty() -> item(key = "empty") { EmptyCard(if (searching) "NO MATCHES" else "NO MESSAGES YET") }
            }

            itemsIndexed(shown, key = { _, th -> th.id }) { i, th ->
                ThreadRow(
                    th,
                    shape = cardShape(i, shown.size),
                    showDivider = i < shown.size - 1,
                    showCode = settings.codeChips,
                    showAmount = settings.bankAmounts,
                    now = now,
                    onOpen = { onOpen(th.address) },
                    onTogglePin = { onTogglePin(th.id) },
                    onMarkRead = { onMarkRead(th) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        PillButton(
            "New message",
            onClick = { composing = true },
            icon = NmIcons.Compose,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = Spacing.xl),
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
private fun EmptyCard(text: String) {
    NmCard {
        Text(
            text,
            style = NmTheme.type.monoStrong,
            color = NmTheme.colors.textTertiary,
            modifier = Modifier.padding(horizontal = Spacing.xl, vertical = 40.dp),
        )
    }
}

@Composable
private fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = NmTheme.colors
    Row(
        modifier.fillMaxWidth().height(50.dp).clip(CircleShape).background(c.surface).padding(horizontal = 18.dp),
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

/** The newest one-time code, big, like a Nothing widget. */
@Composable
private fun CodeWidget(th: Thread, now: Long, onOpen: () -> Unit) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val context = LocalContext.current
    val code = th.last.otp ?: return
    val minutes = ((now - th.last.date) / 60_000L).coerceAtLeast(0)
    Box(
        Modifier
            .padding(top = Spacing.l)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Spacing.card))
            .background(c.surface)
            .dotGrid(c.textTertiary.copy(alpha = 0.16f), step = 9.dp, radius = 0.9.dp)
            .clickable(onClick = onOpen)
            .padding(Spacing.xl),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignalDot()
                Spacer(Modifier.width(Spacing.s))
                Text(
                    "LATEST CODE · ${th.name.uppercase()} · ${if (minutes == 0L) "NOW" else "$minutes MIN AGO"}",
                    style = t.mono,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(Spacing.l))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(code, style = t.code, color = c.textPrimary, modifier = Modifier.weight(1f), maxLines = 1)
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
}

@Composable
private fun PinnedChip(th: Thread, onClick: () -> Unit) {
    Column(
        Modifier.width(72.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            DotAvatar(th.name, size = 60.dp)
            if (th.unread > 0) SignalDot(Modifier.align(Alignment.TopEnd).padding(4.dp), size = 10.dp)
        }
        Spacer(Modifier.height(Spacing.s))
        Text(
            th.name.substringBefore(' ').uppercase(),
            style = NmTheme.type.mono,
            color = NmTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UnreadBadge(count: Int) {
    Box(
        Modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .background(NmTheme.colors.accent, CircleShape)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 99) "99+" else "$count", style = NmTheme.type.monoStrong, color = NmTheme.colors.onAccent)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreadRow(
    th: Thread,
    shape: Shape,
    showDivider: Boolean,
    showCode: Boolean,
    showAmount: Boolean,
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
    val code = last.otp?.takeIf { showCode && now - last.date < 30 * 60_000L }
    val tx = last.transaction?.takeIf { showAmount }

    Box(modifier.clip(shape).background(c.surface)) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onOpen,
                        onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                        onLongClickLabel = "More options",
                    )
                    .padding(horizontal = Spacing.l, vertical = 14.dp),
            ) {
                DotAvatar(th.name, size = 48.dp)
                Spacer(Modifier.width(Spacing.m))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Name and pin share the left; the time always sits flush right.
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                th.name,
                                style = if (hasUnread) t.title.copy(fontWeight = FontWeight.SemiBold) else t.title,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (th.pinned) {
                                Spacer(Modifier.width(6.dp))
                                Icon(NmIcons.Pin, "Pinned", tint = c.textTertiary, modifier = Modifier.size(13.dp))
                            }
                        }
                        Spacer(Modifier.width(Spacing.s))
                        Text(
                            inboxTime(last.date, now),
                            style = t.mono,
                            color = if (hasUnread) c.accent else c.textTertiary,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            (if (last.sender == Sender.ME) "You: " else "") + last.body.replace('\n', ' '),
                            style = t.bodySmall,
                            color = if (hasUnread) c.textPrimary else c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (hasUnread) {
                            Spacer(Modifier.width(Spacing.m))
                            UnreadBadge(th.unread)
                        }
                    }
                    if (code != null || tx != null) {
                        Spacer(Modifier.height(Spacing.s))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            if (tx != null) {
                                Tag(
                                    (if (tx.debit) "− " else "+ ") + tx.amount,
                                    color = if (tx.debit) c.accent else c.textPrimary,
                                )
                            }
                            if (code != null) {
                                Tag(code, icon = true) { copyToClipboard(context, code, sensitive = true, label = "Code copied") }
                            }
                        }
                    }
                }
            }
            if (showDivider) RowDivider(start = 76.dp)
        }

        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            containerColor = c.surfaceHigh,
            shape = RoundedCornerShape(18.dp),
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

/** Small mono chip: an amount, or a code you can tap to copy. */
@Composable
private fun Tag(text: String, color: androidx.compose.ui.graphics.Color = NmTheme.colors.textPrimary, icon: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = NmTheme.colors
    Row(
        Modifier
            .clip(CircleShape)
            .background(c.surfaceHigh)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = NmTheme.type.monoStrong, color = color)
        if (icon) {
            Spacer(Modifier.width(6.dp))
            Icon(NmIcons.Copy, "Copy", tint = c.textSecondary, modifier = Modifier.size(13.dp))
        }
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(Modifier.padding(horizontal = Spacing.gutter)) {
            Text("New message", style = t.headline, color = c.textPrimary, modifier = Modifier.padding(start = Spacing.s))
            Spacer(Modifier.height(Spacing.l))
            SearchField(
                query, { query = it }, "Name or number",
                keyboard = KeyboardOptions(keyboardType = if (q.firstOrNull()?.isLetter() == true) KeyboardType.Text else KeyboardType.Phone),
            )
        }
        val rows = buildList {
            if (looksLikeNumber) add(PhoneContact("Send to $q", q))
            addAll(matches)
        }
        LazyColumn(contentPadding = PaddingValues(Spacing.gutter, Spacing.l, Spacing.gutter, Spacing.xxl)) {
            if (rows.isEmpty()) item(key = "hint") { EmptyCard("TYPE A NUMBER") }
            itemsIndexed(rows, key = { _, it -> it.name + it.number }) { i, contact ->
                Column(Modifier.clip(cardShape(i, rows.size)).background(c.surface)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(contact.number) }.padding(horizontal = Spacing.l, vertical = Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DotAvatar(contact.name, size = 40.dp)
                        Spacer(Modifier.width(Spacing.m))
                        Column {
                            Text(contact.name, style = t.title, color = c.textPrimary)
                            Text(contact.number, style = t.mono, color = c.textSecondary)
                        }
                    }
                    if (i < rows.size - 1) RowDivider(start = 68.dp)
                }
            }
        }
    }
}
