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
import com.centimusic.messages.ui.chat.CENTI_DIAL
import com.centimusic.messages.ui.chat.dial
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import com.centi.kit.components.AppHeader
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SearchField
import com.centi.kit.components.SectionRule
import com.centi.kit.components.dayGroup
import com.centi.kit.theme.DialIcons
import com.centi.kit.components.CallButton
import com.centi.kit.components.Kicker
import com.centi.kit.components.mechanicalBorder
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.GoldTick
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.entrance
import com.centimusic.messages.ui.components.inboxTime
import com.centimusic.messages.ui.components.pressable
import com.centimusic.messages.ui.theme.NmIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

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
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            name,
            size = 46.dp,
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
            CallButton("Call $name", onCall)
        }
    }
}

/**
 * Calls tab, laid out like CentiDial's Recents. CentiMessages has no call-log access, so it lists the
 * people you text by when you last texted, each with a call button. The header's dial pad opens CentiDial.
 */
@Composable
fun CallsScreen(
    threads: List<Thread>?,
    onOpen: (address: String) -> Unit,
    onProfile: (address: String) -> Unit,
    onSettings: () -> Unit,
    bottomInset: Dp = 0.dp,
) {
    val c = NmTheme.colors
    val context = LocalContext.current
    val people = threads.orEmpty().filter { it.replyable && !it.blocked }.sortedByDescending { it.last.date }
    val now = remember { System.currentTimeMillis() }
    Column(Modifier.fillMaxSize().background(c.background)) {
        AppHeader("Messages", "Calls  ·  ${people.size}") {
            NmIconButton(DialIcons.Dialpad, "Open dial pad", { dial(context, null) })
            NmIconButton(DialIcons.Settings, "Settings", onSettings)
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = bottomInset + Spacing.xl),
        ) {
            if (people.isEmpty()) item {
                EmptyState(if (threads == null) "Loading…" else "No one to call yet")
            }
            var last: String? = null
            people.forEachIndexed { i, th ->
                val group = dayGroup(th.last.date, now)
                if (group != last) {
                    last = group
                    item(key = "h-$group") { SectionRule(group) }
                }
                item(key = th.id) {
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
    }
}

/** Contacts tab, laid out like CentiContacts: A–Z sections, a call button on each, search in the header. */
@Composable
fun ContactsScreen(
    loadContacts: suspend () -> List<PhoneContact>,
    onOpen: (address: String) -> Unit,
    onSettings: () -> Unit,
    bottomInset: Dp = 0.dp,
) {
    val c = NmTheme.colors
    val context = LocalContext.current
    var contacts by remember { mutableStateOf<List<PhoneContact>?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { contacts = loadContacts() }
    val q = query.trim()
    val digits = q.filter(Char::isDigit)
    val shown = contacts.orEmpty().filter {
        q.isEmpty() || it.name.contains(q, true) || (digits.isNotEmpty() && it.number.filter(Char::isDigit).contains(digits))
    }.sortedBy { it.name.lowercase() }
    val groups = shown.groupBy { p -> p.name.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() }?.toString() ?: "#" }

    Column(Modifier.fillMaxSize().background(c.background)) {
        AppHeader("Messages", when {
            q.isNotEmpty() -> "Search"
            contacts != null -> "Contacts  ·  ${contacts!!.size}"
            else -> "Contacts"
        }) {
            NmIconButton(if (searching) DialIcons.Close else DialIcons.Search, if (searching) "Close search" else "Search", {
                searching = !searching
                if (!searching) query = ""
            })
            NmIconButton(DialIcons.Settings, "Settings", onSettings)
        }
        AnimatedVisibility(searching, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            SearchField(query, onChange = { query = it }, modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s))
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = bottomInset + Spacing.xl),
        ) {
            if (contacts != null && shown.isEmpty()) item {
                EmptyState(
                    if (q.isNotEmpty()) "No contacts match \"$q\"" else "No contacts found.\nAllow Contacts access in App info to see them here.",
                )
            }
            var i = 0
            groups.forEach { (letter, people) ->
                item(key = "h-$letter") { SectionRule(letter, count = people.size, letter = true) }
                people.forEach { p ->
                    val n = i++
                    item(key = p.name + "|" + p.number) {
                        PersonRow(
                            p.name, p.number, null,
                            onClick = { onOpen(p.number) },
                            onAvatar = null,
                            onCall = { dial(context, p.number) },
                            modifier = Modifier.entrance(n),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Reactor(size = 88.dp)
        Text(text, style = NmTheme.type.body, color = NmTheme.colors.textSecondary, textAlign = TextAlign.Center)
    }
}
