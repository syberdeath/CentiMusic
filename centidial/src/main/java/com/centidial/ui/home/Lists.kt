package com.centidial.ui.home

import androidx.compose.foundation.lazy.itemsIndexed
import com.centi.kit.components.cardSlice
import com.centi.kit.components.ReachBarHeight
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SettingsCard
import com.centidial.call.CallBack
import com.centidial.call.CallBacks
import com.centidial.call.Telephony
import com.centidial.data.CallNote
import com.centidial.data.CallNotes
import com.centidial.data.CallKind
import com.centidial.data.Contact
import com.centidial.data.PhoneText
import com.centidial.data.RecentCall
import com.centidial.ui.components.ContactAvatar
import com.centi.kit.components.EmptyState
import com.centi.kit.components.Kicker
import com.centidial.ui.components.LocalPrefs
import com.centi.kit.components.NmDivider
import com.centi.kit.components.mechanicalBorder
import com.centi.kit.components.FilterPills
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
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
    val waiting = remember(recents, filter, now) { if (filter == CallFilter.All) missedAndWaiting(recents, now) else emptyList() }
    val missedCount = remember(recents) { recents.count { CallFilter.Missed.accepts(it) } }
    val favourites = remember(contacts) { contacts.filter { it.starred && it.numbers.isNotEmpty() } }
    val context = LocalContext.current
    val callBacks by CallBacks.state(context).collectAsStateWithLifecycle()
    val notes by CallNotes.state(context).collectAsStateWithLifecycle()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance + ReachBarHeight + Spacing.s)) {
        item(key = "filters") {
            FilterPills(
                options = CallFilter.entries,
                selected = filter,
                label = { it.label },
                onSelect = { filter = it },
                dot = { it == CallFilter.Missed && missedCount > 0 },
            )
        }
        if (filter == CallFilter.All && callBacks.isNotEmpty()) {
            item(key = "call-back") { CallBackCard(callBacks, now, actions) }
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
        // Missed calls nobody has answered yet come first, then each day in a card of its own.
        val groups = buildList {
            if (waiting.isNotEmpty()) add("Missed" to waiting)
            addAll((shown - waiting.toSet()).groupBy { dayHeader(it.date, today) }.toList())
        }
        groups.forEach { (header, calls) ->
            item(key = "h-$header") {
                Kicker(
                    header, Modifier.padding(start = Spacing.gutter, top = Spacing.l, bottom = Spacing.s),
                    color = if (header == "Missed") NmTheme.colors.accent else NmTheme.colors.gold,
                )
            }
            itemsIndexed(calls, key = { _, call -> call.id }) { i, call ->
                Box(Modifier.cardSlice(i == 0, i == calls.lastIndex)) {
                    RecentRow(
                        call = call,
                        contact = index.forNumber(call.number),
                        now = now,
                        actions = actions,
                        note = notes[CallNotes.key(call.number)]?.firstOrNull(),
                        expanded = expanded == call.id,
                        onToggle = { expanded = if (expanded == call.id) null else call.id },
                    )
                }
            }
        }
    }
}

/** Calls missed since yesterday whose number hasn't been spoken to or called since. */
internal fun missedAndWaiting(recents: List<RecentCall>, now: Long): List<RecentCall> =
    recents.filter { it.number.isNotBlank() }.sortedByDescending { it.date }.distinctBy { PhoneText.normalize(it.number).takeLast(9) }
        .filter { it.kind == CallKind.Missed && now - it.date < 2 * 24 * 3_600_000L }.take(3)

/** Who still has to be called back, and when. */
@Composable
private fun CallBackCard(items: List<CallBack>, now: Long, actions: DialerActions) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    Column(Modifier.padding(bottom = Spacing.s)) {
        Kicker("Call back", Modifier.padding(start = Spacing.gutter, top = Spacing.s, bottom = Spacing.s), color = colors.gold)
        SettingsCard {
            items.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clickable(onClickLabel = "Call") { CallBacks.cancel(context, item.id); actions.call(item.number) }
                        .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(DialIcons.Clock, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(Spacing.l))
                    Column(Modifier.weight(1f)) {
                        Text(item.name ?: actions.formatter.format(item.number), style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (item.at <= now) "Now" else android.text.format.DateUtils.formatDateTime(
                                context, item.at,
                                android.text.format.DateUtils.FORMAT_SHOW_TIME or
                                    if (android.text.format.DateUtils.isToday(item.at)) 0 else android.text.format.DateUtils.FORMAT_SHOW_WEEKDAY,
                            ),
                            style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1,
                        )
                    }
                    NmIconButton(DialIcons.Close, "Remove reminder", { CallBacks.cancel(context, item.id) }, tint = colors.textSecondary, iconSize = 18.dp)
                }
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
        Kicker("Favourites", Modifier.padding(start = Spacing.gutter, top = Spacing.s, bottom = Spacing.s), color = colors.gold)
        LazyRow(
            Modifier.cardSlice(first = true, last = true),
            contentPadding = PaddingValues(horizontal = Spacing.s, vertical = Spacing.xs),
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
    note: CallNote?,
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
    var reminding by remember { mutableStateOf(false) }
    var noting by remember { mutableStateOf(false) }
    if (reminding) RemindDialog(call.number, name) { reminding = false }
    if (noting) NotesDialog(call.number, title) { noting = false }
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
                if (note != null) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text("“${note.text}”", style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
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
                }
                Row(Modifier.fillMaxWidth()) {
                    if (call.number.isNotBlank()) {
                        QuickAction(DialIcons.Clock, "Remind", Modifier.weight(1f)) { reminding = true }
                        QuickAction(DialIcons.Note, "Note", Modifier.weight(1f)) { noting = true }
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance + ReachBarHeight + Spacing.s)) {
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
