package com.centidial.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centidial.call.Telephony
import com.centidial.data.CallKind
import com.centidial.data.Contact
import com.centidial.data.PhoneText
import com.centidial.data.RecentCall
import com.centidial.ui.components.ContactAvatar
import com.centidial.ui.components.EmptyState
import com.centidial.ui.components.Kicker
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.components.NmDivider
import com.centidial.ui.components.mechanicalBorder
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.NmTheme
import com.centidial.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// ---- Shared helpers ----

private fun dayHeader(date: Long, today: LocalDate): String {
    val day = Instant.ofEpochMilli(date).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (ChronoUnit.DAYS.between(day, today)) {
        0L -> "Today"
        1L -> "Yesterday"
        in 2L..6L -> "This week"
        else -> "Earlier"
    }
}

fun kindLabel(kind: CallKind) = when (kind) {
    CallKind.Incoming -> "Incoming"
    CallKind.Outgoing -> "Outgoing"
    CallKind.Missed -> "Missed"
    CallKind.Rejected -> "Declined"
    CallKind.Blocked -> "Blocked"
    CallKind.Voicemail -> "Voicemail"
}

fun kindIcon(kind: CallKind): ImageVector = when (kind) {
    CallKind.Incoming -> DialIcons.Incoming
    CallKind.Outgoing -> DialIcons.Outgoing
    CallKind.Missed, CallKind.Rejected -> DialIcons.Missed
    CallKind.Blocked -> DialIcons.Blocked
    CallKind.Voicemail -> DialIcons.Voicemail
}

/** Contacts by normalized number, for matching call log rows to people. */
fun contactIndex(contacts: List<Contact>): Map<String, Contact> {
    val map = HashMap<String, Contact>()
    contacts.forEach { c -> c.numbers.forEach { n -> map[PhoneText.normalize(n.number).takeLast(9)] = c } }
    return map
}

fun Map<String, Contact>.forNumber(number: String): Contact? =
    PhoneText.normalize(number).takeLast(9).takeIf { it.length >= 5 }?.let { this[it] }

// ---- Recents ----

enum class CallFilter(val label: String) { All("All"), Missed("Missed"), Incoming("Incoming"), Outgoing("Outgoing") }

private fun CallFilter.accepts(call: RecentCall) = when (this) {
    CallFilter.All -> true
    CallFilter.Missed -> call.kind == CallKind.Missed || call.kind == CallKind.Rejected
    CallFilter.Incoming -> call.kind == CallKind.Incoming
    CallFilter.Outgoing -> call.kind == CallKind.Outgoing
}

/**
 * Call history: filter chips, favourites for one-tap calling, then calls grouped by day with
 * avatar, name, number, time, call type and a callback button. Missed calls are red.
 */
@Composable
fun RecentsScreen(
    recents: List<RecentCall>,
    contacts: List<Contact>,
    actions: DialerActions,
    permitted: Boolean,
    loaded: Boolean,
    initiallyExpanded: Long? = null,
) {
    if (recents.isEmpty()) {
        when {
            !permitted -> EmptyState(
                "Call history is off", "Allow call history to see your recent calls.",
                actionLabel = "Allow", onAction = actions.openAppSettings,
            )
            loaded -> EmptyState("No calls yet", "Calls you make and receive show up here.")
        }
        return
    }
    val index = remember(contacts) { contactIndex(contacts) }
    var filter by rememberSaveable { mutableStateOf(CallFilter.All) }
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val today = remember(recents) { LocalDate.now() }
    val now = remember(recents) { System.currentTimeMillis() }
    val shown = remember(recents, filter) { recents.filter { filter.accepts(it) } }
    val missedCount = remember(recents) { recents.count { CallFilter.Missed.accepts(it) } }
    val favourites = remember(contacts) { contacts.filter { it.starred && it.numbers.isNotEmpty() } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance + Spacing.l)) {
        item(key = "filters") {
            FilterChips(filter, missedCount, onSelect = { filter = it })
        }
        if (filter == CallFilter.All && favourites.isNotEmpty()) {
            item(key = "favourites") { FavouritesStrip(favourites, actions) }
        }
        if (shown.isEmpty()) {
            item(key = "none") {
                Text(
                    "No ${filter.label.lowercase()} calls.",
                    style = NmTheme.type.body,
                    color = NmTheme.colors.textSecondary,
                    modifier = Modifier.padding(Spacing.gutter),
                )
            }
        }
        var lastHeader: String? = null
        shown.forEach { call ->
            val header = dayHeader(call.date, today)
            if (header != lastHeader) {
                lastHeader = header
                item(key = "h-$header-${call.id}") {
                    Row(
                        Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.l, bottom = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Kicker(header, color = NmTheme.colors.gold)
                        Spacer(Modifier.width(Spacing.m))
                        NmDivider(Modifier.weight(1f))
                    }
                }
            }
            item(key = call.id) {
                RecentRow(
                    call = call,
                    contact = index.forNumber(call.number),
                    now = now,
                    actions = actions,
                    expanded = expanded == call.id,
                    onToggle = { expanded = if (expanded == call.id) null else call.id },
                )
            }
        }
    }
}

@Composable
private fun FilterChips(selected: CallFilter, missedCount: Int, onSelect: (CallFilter) -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        CallFilter.entries.forEach { f ->
            val active = f == selected
            Row(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .then(if (active) Modifier else Modifier.mechanicalBorder(RoundedCornerShape(50)))
                    .clip(RoundedCornerShape(50))
                    .background(if (active) colors.inverse else colors.surface)
                    .clickable(role = Role.Tab) { onSelect(f) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (f == CallFilter.Missed && missedCount > 0) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    f.label.uppercase(),
                    style = NmTheme.type.dotCaption.copy(fontSize = 11.sp, lineHeight = 13.sp),
                    color = if (active) colors.onInverse else colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Starred contacts as round shortcuts: tap to call, hold to open them in the Contacts app. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouritesStrip(favourites: List<Contact>, actions: DialerActions) {
    val colors = NmTheme.colors
    Column {
        Kicker("Favourites", Modifier.padding(start = Spacing.gutter, top = Spacing.s, bottom = Spacing.xs), color = colors.gold)
        LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            items(favourites, key = { it.id }) { contact ->
                Column(
                    Modifier
                        .width(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = { contact.numbers.firstOrNull()?.let { actions.call(it.number) } },
                            onLongClick = { actions.openContact(contact) },
                        )
                        .padding(vertical = Spacing.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ContactAvatar(contact.name, contact.photoUri, 52.dp)
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        contact.name.substringBefore(' ').uppercase(),
                        style = NmTheme.type.dotCaption.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentRow(
    call: RecentCall,
    contact: Contact?,
    now: Long,
    actions: DialerActions,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val tapToCall = LocalPrefs.current.tapRecentToCall
    val missed = call.kind == CallKind.Missed
    val name = contact?.name ?: call.name
    val number = actions.formatter.format(call.number)
    val title = name ?: number.ifBlank { "Private number" }
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    Column(
        Modifier
            .fillMaxWidth()
            .clickable {
                if (tapToCall && call.number.isNotBlank()) actions.call(call.number) else onToggle()
            }
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                ContactAvatar(name, contact?.photoUri ?: call.photoUri, 46.dp)
                if (missed) {
                    // Red LED on missed calls.
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(colors.background)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                    )
                }
            }
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Text(
                    if (call.count > 1) "$title  (${call.count})" else title,
                    style = NmTheme.type.title,
                    color = if (missed) colors.accent else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.xxs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        kindIcon(call.kind), kindLabel(call.kind),
                        tint = if (missed) colors.accent else colors.gold,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        listOfNotNull(
                            number.takeIf { name != null && it.isNotBlank() } ?: kindLabel(call.kind),
                            PhoneText.whenLabel(call.date, now, is24Hour = is24),
                        ).joinToString(" · "),
                        style = NmTheme.type.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (call.number.isNotBlank()) {
                Box(
                    Modifier
                        .size(44.dp)
                        .mechanicalBorder(CircleShape)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .clickable(role = Role.Button, onClickLabel = "Call back") { actions.call(call.number) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(DialIcons.PhoneOutline, "Call $title", tint = if (missed) colors.accent else colors.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(start = 54.dp, top = Spacing.s, bottom = Spacing.xs)) {
                val details = listOfNotNull(
                    kindLabel(call.kind),
                    call.durationSeconds.takeIf { it > 0 }?.let(PhoneText::shortDuration),
                ).joinToString("  ·  ")
                Text(details.uppercase(), style = NmTheme.type.dotCaption, color = colors.textTertiary)
                Spacer(Modifier.height(Spacing.s))
                // Equal-width quick actions: always one tidy row.
                Row(Modifier.fillMaxWidth()) {
                    if (call.number.isNotBlank()) {
                        QuickAction(DialIcons.PhoneOutline, "Call", Modifier.weight(1f), primary = true) { actions.call(call.number) }
                        QuickAction(DialIcons.Message, "Message", Modifier.weight(1f)) { Telephony.message(context, call.number) }
                        if (contact != null) {
                            QuickAction(DialIcons.Person, "Contact", Modifier.weight(1f)) { actions.openContact(contact) }
                        } else {
                            QuickAction(DialIcons.PersonAdd, "Save", Modifier.weight(1f)) { actions.saveNumber(call.number) }
                        }
                    }
                    QuickAction(
                        DialIcons.Trash,
                        if (call.count > 1) "Delete ${call.count}" else "Delete",
                        Modifier.weight(1f),
                        danger = true,
                    ) { actions.deleteCalls(call.ids) }
                }
            }
        }
    }
}

/** A round icon with a small dot-font label under it, for a row of actions. */
@Composable
fun QuickAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = NmTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .then(if (primary) Modifier else Modifier.mechanicalBorder(CircleShape))
                .clip(CircleShape)
                .background(if (primary) colors.inverse else colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, null,
                tint = when {
                    primary -> colors.onInverse
                    danger -> colors.accent
                    else -> colors.textPrimary
                },
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            label.uppercase(),
            style = NmTheme.type.dotCaption.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = if (danger) colors.accent else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---- Search ----

/** Contacts and call-log numbers matching [query]; tap to call, the person icon opens the Contacts app. */
@Composable
fun SearchResults(query: String, contacts: List<Contact>, recents: List<RecentCall>, actions: DialerActions) {
    val colors = NmTheme.colors
    val people = remember(query, contacts) {
        contacts.filter { c -> c.numbers.any { PhoneText.matchesText(c.name, it.number, query) } }.take(50)
    }
    val known = remember(contacts) { contactIndex(contacts) }
    val numbers = remember(query, recents, known) {
        recents.filter { it.number.isNotBlank() && known.forNumber(it.number) == null && PhoneText.matchesText(it.name.orEmpty(), it.number, query) }
            .distinctBy { PhoneText.normalize(it.number) }
            .take(20)
    }
    if (people.isEmpty() && numbers.isEmpty()) {
        EmptyState("No matches", "Nothing in your contacts or calls matches “${query.trim()}”.")
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance + Spacing.l)) {
        if (people.isNotEmpty()) {
            item(key = "people") { Kicker("Contacts", Modifier.padding(start = Spacing.gutter, top = Spacing.m, bottom = Spacing.xs), color = colors.gold) }
            items(people, key = { "c${it.id}" }) { contact ->
                val first = contact.numbers.first()
                ResultRow(
                    title = contact.name,
                    subtitle = "${first.label} · ${actions.formatter.format(first.number)}" +
                        if (contact.numbers.size > 1) "  +${contact.numbers.size - 1}" else "",
                    avatarName = contact.name,
                    photoUri = contact.photoUri,
                    onCall = { actions.call(first.number) },
                    onOpen = { actions.openContact(contact) },
                )
            }
        }
        if (numbers.isNotEmpty()) {
            item(key = "numbers") { Kicker("From your calls", Modifier.padding(start = Spacing.gutter, top = Spacing.m, bottom = Spacing.xs), color = colors.gold) }
            items(numbers, key = { "n${it.id}" }) { call ->
                ResultRow(
                    title = actions.formatter.format(call.number),
                    subtitle = kindLabel(call.kind),
                    avatarName = null,
                    photoUri = null,
                    onCall = { actions.call(call.number) },
                    onOpen = { actions.openNumberInContacts(call.number) },
                )
            }
        }
    }
}

@Composable
private fun ResultRow(
    title: String,
    subtitle: String,
    avatarName: String?,
    photoUri: String?,
    onCall: () -> Unit,
    onOpen: () -> Unit,
) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onCall)
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(avatarName, photoUri, 44.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1)
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = "Open in Contacts", onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) { Icon(DialIcons.Person, "Open in Contacts", tint = colors.textSecondary, modifier = Modifier.size(20.dp)) }
        Box(
            Modifier
                .size(40.dp)
                .mechanicalBorder(CircleShape)
                .clip(CircleShape)
                .background(colors.surface)
                .clickable(role = Role.Button, onClickLabel = "Call", onClick = onCall),
            contentAlignment = Alignment.Center,
        ) { Icon(DialIcons.PhoneOutline, "Call", tint = colors.textPrimary, modifier = Modifier.size(18.dp)) }
    }
}
