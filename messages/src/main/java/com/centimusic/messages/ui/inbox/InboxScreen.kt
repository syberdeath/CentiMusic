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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.PhoneContact
import com.centimusic.messages.data.Sender
import com.centimusic.messages.data.SmsClassifier.Category
import com.centimusic.messages.data.Thread
import com.centimusic.messages.sms.copyToClipboard
import com.centimusic.messages.ui.components.DotAvatar
import com.centimusic.messages.ui.components.inboxTime
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

private enum class Tab(val label: String, val category: Category?) {
    ALL("ALL", null),
    PERSONAL("PERSONAL", Category.PERSONAL),
    CODES("CODES", Category.CODE),
    BANK("BANK", Category.BANK),
    OTHER("OTHER", Category.OTHER),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    threads: List<Thread>?,
    onOpen: (address: String) -> Unit,
    onTogglePin: (threadId: Long) -> Unit,
    onMarkRead: (Thread) -> Unit,
    loadContacts: suspend () -> List<PhoneContact>,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf(Tab.ALL) }
    var composing by rememberSaveable { mutableStateOf(false) }

    val all = threads.orEmpty()
    val unread = all.sumOf { it.unread }
    val q = query.trim()
    val shown = all.filter { th ->
        (tab.category == null || th.category == tab.category) &&
            (q.isEmpty() || th.name.contains(q, true) || th.address.contains(q, true) || th.last.body.contains(q, true))
    }
    val pinned = all.filter { it.pinned }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + Spacing.xxl),
    ) {
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().padding(start = Spacing.gutter, end = Spacing.l, top = Spacing.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (unread > 0) {
                            Box(Modifier.size(6.dp).background(c.accent, CircleShape))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            if (unread > 0) "$unread UNREAD" else "ALL CAUGHT UP",
                            style = t.dotCaption,
                            color = if (unread > 0) c.textPrimary else c.textTertiary,
                        )
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Text("MESSAGES", style = t.screenTitle, color = c.textPrimary)
                }
                Box(
                    Modifier
                        .size(Spacing.touchTarget)
                        .clip(CircleShape)
                        .background(c.inverse)
                        .clickable { composing = true }
                        .semantics { contentDescription = "New message" },
                    contentAlignment = Alignment.Center,
                ) { Icon(NmIcons.Compose, null, tint = c.onInverse, modifier = Modifier.size(22.dp)) }
            }
        }

        item(key = "search") {
            SearchField(query, { query = it }, "Search", Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xl))
        }

        item(key = "tabs") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = Spacing.gutter),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                modifier = Modifier.padding(vertical = Spacing.l),
            ) {
                items(Tab.entries, key = { it.name }) { item ->
                    val selected = item == tab
                    val hasUnread = all.any { (item.category == null || it.category == item.category) && it.unread > 0 }
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(if (selected) c.inverse else c.surface)
                            .clickable { tab = item }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(item.label, style = t.dotCaption, color = if (selected) c.onInverse else c.textSecondary)
                        if (hasUnread && item != Tab.ALL) {
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.size(5.dp).background(c.accent, CircleShape))
                        }
                    }
                }
            }
        }

        if (q.isEmpty() && tab == Tab.ALL && pinned.isNotEmpty()) {
            item(key = "pinned-label") { SectionLabel("PINNED") }
            item(key = "pinned") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Spacing.gutter),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                    modifier = Modifier.padding(bottom = Spacing.xl),
                ) {
                    items(pinned, key = { it.id }) { th -> PinnedChip(th) { onOpen(th.address) } }
                }
            }
        }

        when {
            threads == null -> item(key = "loading") { Hint("LOADING…") }
            shown.isEmpty() -> item(key = "empty") {
                Hint(if (q.isNotEmpty()) "NO MATCHES" else if (tab == Tab.ALL) "NO MESSAGES YET" else "NOTHING HERE")
            }
        }

        items(shown, key = { it.id }) { th ->
            ThreadRow(
                th,
                onOpen = { onOpen(th.address) },
                onTogglePin = { onTogglePin(th.id) },
                onMarkRead = { onMarkRead(th) },
                modifier = Modifier.animateItem(),
            )
        }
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
        style = NmTheme.type.label,
        color = NmTheme.colors.textTertiary,
        modifier = Modifier.fillMaxWidth().padding(Spacing.gutter, Spacing.xxl),
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = NmTheme.type.dotCaption,
        color = NmTheme.colors.textTertiary,
        modifier = Modifier.padding(start = Spacing.gutter, bottom = Spacing.m),
    )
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
        modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(c.surface).padding(horizontal = Spacing.l),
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

@Composable
private fun PinnedChip(th: Thread, onClick: () -> Unit) {
    Column(
        Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            DotAvatar(th.name, size = 60.dp)
            if (th.unread > 0) UnreadBadge(th.unread, Modifier.align(Alignment.TopEnd))
        }
        Spacer(Modifier.height(Spacing.s))
        Text(
            th.name.substringBefore(' '),
            style = NmTheme.type.caption,
            color = NmTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UnreadBadge(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .background(NmTheme.colors.accent, CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 99) "99+" else "$count", style = NmTheme.type.dotCaption, color = NmTheme.colors.onAccent)
    }
}

/** "CODE 482913" pill with a copy button, shown right in the inbox row. */
@Composable
private fun CodeChip(code: String) {
    val c = NmTheme.colors
    val context = LocalContext.current
    Row(
        Modifier
            .clip(CircleShape)
            .background(c.inverse)
            .clickable { copyToClipboard(context, code, sensitive = true, label = "Code copied") }
            .padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp)
            .semantics { contentDescription = "Copy code $code" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(code, style = NmTheme.type.label, color = c.onInverse)
        Spacer(Modifier.width(6.dp))
        Icon(NmIcons.Copy, null, tint = c.onInverse, modifier = Modifier.size(14.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreadRow(
    th: Thread,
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
    // Codes go stale fast: only offer the copy chip for recent ones.
    val code = last.otp?.takeIf { System.currentTimeMillis() - last.date < 30 * 60_000L }
    val tx = last.transaction

    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                    onLongClickLabel = "More options",
                )
                .padding(horizontal = Spacing.gutter, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DotAvatar(th.name, size = 52.dp)
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        th.name,
                        style = t.title,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (th.pinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(NmIcons.Pin, "Pinned", tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    }
                    if (tx != null) {
                        Spacer(Modifier.width(Spacing.s))
                        Text(
                            (if (tx.debit) "−" else "+") + tx.amount,
                            style = t.dotCaption,
                            color = if (tx.debit) c.accent else c.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    (if (last.sender == Sender.ME) "You: " else "") + last.body.replace('\n', ' '),
                    style = t.bodySmall,
                    color = if (hasUnread) c.textPrimary else c.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (code != null) {
                    Spacer(Modifier.height(Spacing.s))
                    CodeChip(code)
                }
            }
            Spacer(Modifier.width(Spacing.m))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.align(Alignment.Top).padding(top = 4.dp)) {
                Text(inboxTime(last.date), style = t.dotCaption, color = if (hasUnread) c.textPrimary else c.textTertiary)
                Spacer(Modifier.height(6.dp))
                if (hasUnread) UnreadBadge(th.unread)
            }
        }

        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            containerColor = c.surface,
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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Text(
            "NEW MESSAGE",
            style = t.chatTitle,
            color = c.textPrimary,
            modifier = Modifier.padding(horizontal = Spacing.gutter),
        )
        SearchField(
            query, { query = it }, "Name or number",
            Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.l),
            keyboard = KeyboardOptions(keyboardType = if (q.firstOrNull()?.isLetter() == true) KeyboardType.Text else KeyboardType.Phone),
        )
        LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xxl)) {
            if (looksLikeNumber) {
                item(key = "typed") {
                    PickRow(name = "Send to $q", detail = "New number", onClick = { onPick(q) })
                }
            }
            if (contacts.isEmpty() && !looksLikeNumber) {
                item(key = "hint") { Hint("TYPE A NUMBER") }
            }
            items(matches, key = { it.name + it.number }) { contact ->
                PickRow(contact.name, contact.number) { onPick(contact.number) }
            }
        }
    }
}

@Composable
private fun PickRow(name: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotAvatar(name, size = 44.dp)
        Spacer(Modifier.width(Spacing.l))
        Column {
            Text(name, style = NmTheme.type.title, color = NmTheme.colors.textPrimary)
            Text(detail, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary)
        }
    }
}
