package com.centimusic.messages.ui.inbox

import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.activity.compose.BackHandler
import com.centi.kit.components.cardSlice
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.messages.data.PhoneContact
import com.centimusic.messages.data.Sender
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.Thread
import com.centimusic.messages.sms.copyToClipboard
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.LedBadge
import com.centimusic.messages.ui.components.LocalMotion
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.TopIcon
import com.centimusic.messages.ui.components.entrance
import com.centimusic.messages.ui.components.inboxTime
import com.centimusic.messages.ui.components.pressable
import com.centimusic.messages.ui.theme.NmIcons
import com.centi.kit.components.AppHeader
import com.centi.kit.components.FilterPills
import com.centi.kit.components.SectionRule
import com.centi.kit.components.SuiteFab
import androidx.compose.ui.geometry.Offset
import com.centi.kit.components.dayGroup
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.mechanicalBorder
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import kotlinx.coroutines.delay

/** A code is offered as a "Copy" chip for this long after it arrives. */
private const val CODE_FRESH_MS = 30 * 60_000L

/** Chat list filters. SMS has no groups or work accounts, so these split what SMS does have. */
enum class Filter(val label: String) { ALL("All"), PERSONAL("Personal"), BUSINESS("Business"), UNREAD("Unread") }

private fun Filter.keeps(th: Thread) = when (this) {
    Filter.ALL -> true
    Filter.PERSONAL -> th.replyable
    Filter.BUSINESS -> !th.replyable
    Filter.UNREAD -> th.unread > 0
}

/**
 * The chat list: dot-matrix "Messages" heading with search, mark all read and settings, as in CentiDial, filter pills, one row per
 * conversation (pinned first) and a red compose button.
 */
@Composable
fun InboxScreen(
    threads: List<Thread>?,
    onOpen: (address: String) -> Unit,
    onProfile: (address: String) -> Unit,
    onTogglePin: (threadId: Long) -> Unit,
    onMarkRead: (Thread) -> Unit,
    loadContacts: suspend () -> List<PhoneContact>,
    settings: Settings,
    onMarkAllRead: () -> Unit,
    onSettings: () -> Unit,
    now: Long = System.currentTimeMillis(),
    bottomInset: Dp = 0.dp,
    scheduled: Int = 0,
    onScheduled: () -> Unit = {},
) {
    val c = NmTheme.colors
    val t = NmTheme.type
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var composing by rememberSaveable { mutableStateOf(false) }

    val all = threads.orEmpty().filter { !it.blocked }
    val unread = all.sumOf { it.unread }
    val q = query.trim()
    val shown = all.filter { th ->
        filter.keeps(th) && (q.isEmpty() || th.name.contains(q, true) || th.address.contains(q, true) || th.last.body.contains(q, true))
    }

    var menu by remember { mutableStateOf(false) }
    val navBottom = maxOf(bottomInset, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    BackHandler(enabled = query.isNotEmpty()) { query = "" }
    Box(Modifier.fillMaxSize()) {
      Column(Modifier.fillMaxSize()) {
        AppHeader(
            title = "CentiMessage",
            section = when {
                q.isNotEmpty() -> "Search"
                unread > 0 -> "$unread unread"
                else -> ""
            },
        ) {
            Box {
                NmIconButton(DialIcons.More, "More options", { menu = true })
                DropdownMenu(
                    expanded = menu,
                    onDismissRequest = { menu = false },
                    containerColor = c.surfaceHigh,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    MenuItem(if (unread > 0) "Mark all as read ($unread)" else "Mark all as read", enabled = unread > 0) {
                        menu = false; onMarkAllRead()
                    }
                    if (scheduled > 0) MenuItem("Scheduled texts ($scheduled)") { menu = false; onScheduled() }
                    MenuItem("Settings") { menu = false; onSettings() }
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).imePadding(),
            contentPadding = PaddingValues(bottom = navBottom + 82.dp),
        ) {
            item(key = "filters") {
                FilterPills(
                    options = Filter.entries,
                    selected = filter,
                    label = { it.label },
                    onSelect = { filter = it },
                    count = { if (it == Filter.ALL) unread else 0 },
                )
            }

            when {
                threads == null -> item(key = "loading") { EmptyState("Loading messages…", charging = true) }
                shown.isEmpty() -> item(key = "empty") {
                    EmptyState(
                        when {
                            q.isNotEmpty() -> "No matches for \"$q\""
                            filter == Filter.UNREAD -> "You're all caught up"
                            filter != Filter.ALL -> "No ${filter.label.lowercase()} conversations"
                            else -> "No conversations yet.\nTap the red button to start one."
                        },
                        charging = false,
                    )
                }
            }

            // Pinned conversations in one card, the rest, newest first, in another.
            val (pinned, rest) = shown.partition { it.pinned }
            listOf(pinned, rest).filter { it.isNotEmpty() }.forEachIndexed { part, list ->
                if (part > 0) item(key = "gap") { Spacer(Modifier.height(Spacing.m)) }
                list.forEachIndexed { index, th ->
                    item(key = th.id) {
                        ThreadRow(
                            th,
                            showCode = settings.codeChips,
                            now = now,
                            onOpen = { onOpen(th.address) },
                            onAvatar = { onProfile(th.address) },
                            onTogglePin = { onTogglePin(th.id) },
                            onMarkRead = { onMarkRead(th) },
                            line = index < list.lastIndex,
                            modifier = Modifier.animateItem().entrance(index).cardSlice(index == 0, index == list.lastIndex),
                        )
                    }
                }
            }
        }
      }

        com.centi.kit.components.ReachBar(
            query, { query = it }, "Search conversations", Modifier.align(Alignment.BottomCenter), resting = navBottom + Spacing.l,
        ) { com.centi.kit.components.ReachAction(DialIcons.Edit, "Start chat") { composing = true } }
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
private fun EmptyState(text: String, charging: Boolean) {
    // While loading, the cell charges segment by segment.
    val animate = charging && LocalMotion.current
    var charge by remember { mutableStateOf(if (animate) 0f else 1f) }
    if (animate) {
        LaunchedEffect(Unit) {
            while (true) {
                for (i in 0..12) { charge = i / 12f; delay(90) }
                delay(300)
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        Reactor(size = 104.dp, charge = charge)
        Text(text, style = NmTheme.type.body, color = NmTheme.colors.textSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
fun SearchField(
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
            .height(48.dp)
            .mechanicalBorder(CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(DialIcons.Search, null, tint = c.textTertiary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.m))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = NmTheme.type.title, color = c.textTertiary, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = NmTheme.type.title.copy(color = c.textPrimary),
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

/** The round red compose button with a soft glow, like CentiDial's call button. */
@Composable
private fun ComposeButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    val glow = c.accent
    Box(
        modifier
            .size(60.dp)
            .drawBehind {
                drawCircle(glow.copy(alpha = 0.22f))
            }
            .padding(4.dp)
            .clip(CircleShape)
            .background(c.accent)
            .pressable(label = "Start chat", onClick = onClick)
            .semantics { contentDescription = "Start chat" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(NmIcons.Chat, null, tint = c.onAccent, modifier = Modifier.size(26.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreadRow(
    th: Thread,
    showCode: Boolean,
    now: Long,
    onOpen: () -> Unit,
    onAvatar: () -> Unit,
    onTogglePin: () -> Unit,
    onMarkRead: () -> Unit,
    line: Boolean = true,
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
    val hair = c.divider.copy(alpha = 0.6f)

    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                    onLongClickLabel = "More options",
                )
                .drawBehind {
                    if (!line) return@drawBehind
                    val inset = (Spacing.gutter + 58.dp + Spacing.l).toPx()
                    drawLine(hair, Offset(inset, size.height - 0.5f), Offset(size.width - Spacing.gutter.toPx(), size.height - 0.5f), 1f)
                }
                .padding(horizontal = Spacing.gutter, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                th.name,
                size = 58.dp,
                photoUri = th.photoUri,
                active = hasUnread,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAvatar)
                    .semantics { contentDescription = "Profile of ${th.name}" },
            )
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        th.name,
                        style = t.title.copy(fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal),
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (th.muted) {
                        Spacer(Modifier.width(6.dp))
                        Icon(NmIcons.BellOff, "Muted", tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    }
                    if (th.pinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(NmIcons.Pin, "Pinned", tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    }
                  }
                    Spacer(Modifier.width(Spacing.s))
                    Text(
                        inboxTime(last.date, now),
                        style = t.bodySmall.copy(fontSize = 13.sp),
                        color = if (hasUnread) c.accent else c.textSecondary,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (last.sender == Sender.ME) "You: " else "") + last.body.replace('\n', ' '),
                        style = t.body.copy(fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal),
                        color = if (hasUnread) c.textPrimary.copy(alpha = 0.85f) else c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasUnread) {
                        Spacer(Modifier.width(Spacing.m))
                        LedBadge(th.unread)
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
            MenuItem("View profile") { menu = false; onAvatar() }
            last.otp?.let { otp ->
                MenuItem("Copy code $otp") { menu = false; copyToClipboard(context, otp, sensitive = true, label = "Code copied") }
            }
            MenuItem("Copy message") { menu = false; copyToClipboard(context, last.body, sensitive = false) }
        }
    }
}

/** Suggestion chip "COPY 482913" that flips to "COPIED" for a moment when tapped. */
@Composable
fun CopyChip(code: String, onClick: () -> Unit) {
    val c = NmTheme.colors
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(1_500); copied = false } }
    val bg by animateColorAsState(if (copied) c.accent else c.accent.copy(alpha = 0.12f), label = "chip")
    Row(
        Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, c.accent.copy(alpha = 0.6f), CircleShape)
            .pressable { onClick(); copied = true }
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { contentDescription = "Copy code $code" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            copied,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.7f)).togetherWith(fadeOut()) },
            label = "copied",
        ) { done ->
            val tint = if (done) c.onAccent else c.accent
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (done) NmIcons.Check else NmIcons.Copy, null, tint = tint, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(Spacing.s))
                Text(if (done) "COPIED" else "COPY $code", style = NmTheme.type.monoStrong, color = tint)
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = NmTheme.type.body, color = if (enabled) NmTheme.colors.textPrimary else NmTheme.colors.textTertiary) },
        onClick = onClick,
        enabled = enabled,
    )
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
        Column(Modifier.padding(horizontal = Spacing.l)) {
            Text("New message", style = t.headline, color = c.textPrimary, modifier = Modifier.padding(start = Spacing.xs))
            Spacer(Modifier.height(Spacing.l))
            SearchField(
                query, { query = it }, "Type a name or number",
                keyboard = KeyboardOptions(keyboardType = if (q.firstOrNull()?.isLetter() == true) KeyboardType.Text else KeyboardType.Phone),
            )
        }
        LazyColumn(contentPadding = PaddingValues(top = Spacing.m, bottom = Spacing.xxl)) {
            if (rows.isEmpty()) item(key = "hint") {
                Text(
                    "Type a number to begin",
                    style = t.body,
                    color = c.textTertiary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = 48.dp),
                )
            }
            itemsIndexed(rows, key = { _, it -> it.name + it.number }) { _, contact ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(contact.number) }.padding(horizontal = Spacing.xl, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(contact.name, size = 46.dp)
                    Spacer(Modifier.width(Spacing.l))
                    Column {
                        Text(contact.name, style = t.title, color = c.textPrimary)
                        Text(contact.number, style = t.bodySmall, color = c.textSecondary)
                    }
                }
            }
        }
    }
}
