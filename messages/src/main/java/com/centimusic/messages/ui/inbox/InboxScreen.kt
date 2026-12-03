package com.centimusic.messages.ui.inbox

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.Contact
import com.centimusic.messages.data.Conversation
import com.centimusic.messages.data.Sender
import com.centimusic.messages.ui.components.DotAvatar
import com.centimusic.messages.ui.components.inboxTime
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    conversations: List<Conversation>,
    contacts: List<Contact>,
    onOpen: (String) -> Unit,
    onStart: (contactId: String) -> Unit,
    onTogglePin: (String) -> Unit,
    onMarkRead: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    var query by rememberSaveable { mutableStateOf("") }
    var picking by rememberSaveable { mutableStateOf(false) }

    val unread = conversations.sumOf { it.unread }
    val q = query.trim()
    val searching = q.isNotEmpty()
    val shown = if (!searching) conversations else conversations.filter { conv ->
        conv.contact.name.contains(q, ignoreCase = true) || conv.messages.any { it.text.contains(q, ignoreCase = true) }
    }
    val pinned = conversations.filter { it.pinned }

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
                        .clickable { picking = true }
                        .semantics { contentDescription = "New message" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(NmIcons.Compose, null, tint = c.onInverse, modifier = Modifier.size(22.dp))
                }
            }
        }

        item(key = "search") {
            SearchField(query, { query = it }, Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.xl))
        }

        if (!searching && pinned.isNotEmpty()) {
            item(key = "pinned-label") { SectionLabel("PINNED") }
            item(key = "pinned") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Spacing.gutter),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                    modifier = Modifier.padding(bottom = Spacing.xl),
                ) {
                    items(pinned, key = { it.id }) { conv -> PinnedChip(conv) { onOpen(conv.id) } }
                }
            }
        }

        item(key = "list-label") { SectionLabel(if (searching) "RESULTS" else "RECENT") }

        if (shown.isEmpty()) {
            item(key = "empty") {
                Text(
                    if (searching) "NO MATCHES" else "NO CONVERSATIONS YET",
                    style = t.label,
                    color = c.textTertiary,
                    modifier = Modifier.fillMaxWidth().padding(Spacing.gutter, Spacing.xxl),
                )
            }
        }

        items(shown, key = { it.id }) { conv ->
            ConversationRow(
                conv,
                onOpen = { onOpen(conv.id) },
                onTogglePin = { onTogglePin(conv.id) },
                onMarkRead = { onMarkRead(conv.id) },
                onDelete = { onDelete(conv.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }

    if (picking) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { picking = false },
            sheetState = sheet,
            containerColor = c.background,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Text(
                "NEW MESSAGE",
                style = t.chatTitle,
                color = c.textPrimary,
                modifier = Modifier.padding(horizontal = Spacing.gutter).padding(bottom = Spacing.l),
            )
            LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xxl)) {
                items(contacts, key = { it.id }) { contact ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { picking = false; onStart(contact.id) }
                            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DotAvatar(contact.name, size = 44.dp)
                        Spacer(Modifier.width(Spacing.l))
                        Column {
                            Text(contact.name, style = t.title, color = c.textPrimary)
                            Text(contact.about, style = t.bodySmall, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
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
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    Row(
        modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(c.surface).padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NmIcons.Search, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.m))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Search", style = NmTheme.type.body, color = c.textTertiary)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = NmTheme.type.body.copy(color = c.textPrimary),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search messages" },
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                NmIcons.Close, "Clear search", tint = c.textSecondary,
                modifier = Modifier.size(20.dp).clip(CircleShape).clickable { onChange("") },
            )
        }
    }
}

@Composable
private fun PinnedChip(conv: Conversation, onClick: () -> Unit) {
    val c = NmTheme.colors
    Column(
        Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            DotAvatar(conv.contact.name, size = 60.dp)
            if (conv.unread > 0) {
                UnreadBadge(conv.unread, Modifier.align(Alignment.TopEnd))
            }
        }
        Spacer(Modifier.height(Spacing.s))
        Text(
            conv.contact.name.substringBefore(' '),
            style = NmTheme.type.caption,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UnreadBadge(count: Int, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    Box(
        modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .background(c.accent, CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 9) "9+" else "$count", style = NmTheme.type.dotCaption, color = c.onAccent)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conv: Conversation,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    val haptics = LocalHapticFeedback.current
    var menu by remember { mutableStateOf(false) }
    val last = conv.last
    val hasUnread = conv.unread > 0

    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                    onLongClickLabel = "More options",
                )
                .padding(horizontal = Spacing.gutter, vertical = Spacing.m)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DotAvatar(conv.contact.name, size = 52.dp)
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        conv.contact.name,
                        style = t.title,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (conv.pinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(NmIcons.Pin, "Pinned", tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(2.dp))
                when {
                    conv.typing -> Text("TYPING…", style = t.dotCaption, color = c.accent)
                    last == null -> Text("Say hello", style = t.bodySmall, color = c.textTertiary)
                    else -> Text(
                        (if (last.sender == Sender.ME) "You: " else "") + last.text,
                        style = t.bodySmall,
                        color = if (hasUnread) c.textPrimary else c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(Spacing.m))
            Column(horizontalAlignment = Alignment.End) {
                if (last != null) {
                    Text(inboxTime(last.sentAt), style = t.dotCaption, color = if (hasUnread) c.textPrimary else c.textTertiary)
                }
                Spacer(Modifier.height(6.dp))
                if (hasUnread) UnreadBadge(conv.unread) else Spacer(Modifier.height(20.dp))
            }
        }

        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            MenuItem(if (conv.pinned) "Unpin" else "Pin") { menu = false; onTogglePin() }
            if (hasUnread) MenuItem("Mark as read") { menu = false; onMarkRead() }
            MenuItem("Delete", destructive = true) { menu = false; onDelete() }
        }
    }
}

@Composable
private fun MenuItem(text: String, destructive: Boolean = false, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(text, style = NmTheme.type.body, color = if (destructive) NmTheme.colors.accent else NmTheme.colors.textPrimary)
        },
        onClick = onClick,
    )
}
