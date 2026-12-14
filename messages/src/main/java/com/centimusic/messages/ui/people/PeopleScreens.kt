package com.centimusic.messages.ui.people

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.PhoneContact
import com.centimusic.messages.data.Thread
import com.centimusic.messages.ui.chat.dial
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.GoldTick
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.entrance
import com.centimusic.messages.ui.components.inboxTime
import com.centimusic.messages.ui.components.pressable
import com.centimusic.messages.ui.inbox.SearchField
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import com.centimusic.messages.ui.theme.Spacing

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.l + 6.dp, bottom = Spacing.m)) {
        Text(title, style = NmTheme.type.display, color = NmTheme.colors.textPrimary)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoldTick()
            Spacer(Modifier.width(Spacing.s))
            Text(subtitle, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary)
        }
    }
}

/** Round outlined call button. */
@Composable
private fun CallButton(onClick: () -> Unit) {
    val c = NmTheme.colors
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(1.2.dp, c.accent.copy(alpha = 0.8f), CircleShape)
            .pressable(label = "Call", onClick = onClick)
            .semantics { contentDescription = "Call" },
        contentAlignment = Alignment.Center,
    ) { Icon(NmIcons.Phone, null, tint = c.accent, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun PersonRow(
    name: String,
    detail: String,
    photoUri: String?,
    onClick: () -> Unit,
    onAvatar: (() -> Unit)?,
    onCall: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val c = NmTheme.colors
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.xl, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            name,
            size = 52.dp,
            photoUri = photoUri,
            modifier = if (onAvatar != null) Modifier.clip(CircleShape).clickable(onClick = onAvatar) else Modifier,
        )
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(name, style = NmTheme.type.title, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary, maxLines = 1)
        }
        if (onCall != null) {
            Spacer(Modifier.width(Spacing.m))
            CallButton(onCall)
        }
    }
}

/**
 * Calls tab. CentiMessages has no call-log access, so it offers the dial pad and a quick way to call
 * the people you text.
 */
@Composable
fun CallsScreen(
    threads: List<Thread>?,
    onOpen: (address: String) -> Unit,
    onProfile: (address: String) -> Unit,
    bottomInset: Dp = 0.dp,
) {
    val c = NmTheme.colors
    val context = LocalContext.current
    val people = threads.orEmpty().filter { it.replyable && !it.blocked }
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + Spacing.xl),
    ) {
        item { Header("Calls", "Call anyone you text") }
        item {
            val shape = RoundedCornerShape(22.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l, vertical = Spacing.s)
                    .clip(shape)
                    .background(c.surface)
                    .border(1.dp, c.divider.copy(alpha = 0.6f), shape)
                    .pressable(label = "Open dial pad") {
                        try { context.startActivity(Intent(Intent.ACTION_DIAL)) } catch (_: ActivityNotFoundException) { }
                    }
                    .padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                    Icon(NmIcons.Dialpad, null, tint = c.onAccent, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text("Dial pad", style = NmTheme.type.title, color = c.textPrimary)
                    Text("Opens your phone app", style = NmTheme.type.bodySmall, color = c.textSecondary)
                }
                Icon(NmIcons.ChevronRight, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
            }
        }
        item {
            Text(
                "PEOPLE YOU TEXT",
                style = NmTheme.type.mono,
                color = c.textTertiary,
                modifier = Modifier.padding(start = Spacing.xl, top = Spacing.xl, bottom = Spacing.s),
            )
        }
        if (people.isEmpty()) item {
            Text(
                if (threads == null) "Loading…" else "No one yet",
                style = NmTheme.type.body,
                color = c.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.l),
            )
        }
        itemsIndexed(people, key = { _, it -> it.id }) { i, th ->
            PersonRow(
                th.name,
                if (th.name != th.address) "${th.address} · ${inboxTime(th.last.date)}" else inboxTime(th.last.date),
                th.photoUri,
                onClick = { onOpen(th.address) },
                onAvatar = { onProfile(th.address) },
                onCall = { dial(context, th.address) },
                modifier = Modifier.entrance(i),
            )
        }
    }
}

/** Contacts tab: the phone's contacts, searchable; tap to text, or call. */
@Composable
fun ContactsScreen(
    loadContacts: suspend () -> List<PhoneContact>,
    onOpen: (address: String) -> Unit,
    bottomInset: Dp = 0.dp,
) {
    val c = NmTheme.colors
    val context = LocalContext.current
    var contacts by remember { mutableStateOf<List<PhoneContact>?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { contacts = loadContacts() }
    val q = query.trim()
    val digits = q.filter(Char::isDigit)
    val shown = contacts.orEmpty().filter {
        q.isEmpty() || it.name.contains(q, true) || (digits.isNotEmpty() && it.number.filter(Char::isDigit).contains(digits))
    }

    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + Spacing.xl),
    ) {
        item { Header("Contacts", contacts?.let { "${it.size} people" } ?: "Loading…") }
        item { SearchField(query, { query = it }, "Search contacts", Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) }
        if (contacts != null && shown.isEmpty()) item {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                Reactor(size = 88.dp)
                Text(
                    if (q.isNotEmpty()) "No contacts match \"$q\"" else "No contacts found.\nAllow Contacts access in App info to see them here.",
                    style = NmTheme.type.body,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        itemsIndexed(shown, key = { _, it -> it.name + "|" + it.number }) { i, p ->
            PersonRow(
                p.name, p.number, null,
                onClick = { onOpen(p.number) },
                onAvatar = null,
                onCall = { dial(context, p.number) },
                modifier = Modifier.entrance(i),
            )
        }
    }
}
