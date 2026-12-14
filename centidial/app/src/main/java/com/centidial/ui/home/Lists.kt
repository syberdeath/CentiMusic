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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centidial.call.Telephony
import com.centidial.data.CallKind
import com.centidial.data.Contact
import com.centidial.data.PhoneText
import com.centidial.data.RecentCall
import com.centidial.ui.components.ContactAvatar
import com.centidial.ui.components.PersonPicture
import com.centidial.ui.components.EmptyState
import com.centidial.ui.components.Kicker
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.components.NmDivider
import com.centidial.ui.components.PillButton
import com.centidial.ui.components.rememberContactPhoto
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.NmTheme
import com.centidial.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Room under the lists for the floating dock. */
private val DockClearance = 104.dp

// ---- Recents ----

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

@Composable
fun RecentsList(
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
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val today = remember(recents) { LocalDate.now() }
    val now = remember(recents) { System.currentTimeMillis() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance)) {
        var lastHeader: String? = null
        recents.forEach { call ->
            val header = dayHeader(call.date, today)
            if (header != lastHeader) {
                lastHeader = header
                item(key = "h-$header-${call.id}") {
                    Kicker(header, Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xl, bottom = Spacing.xs))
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
    val title = name ?: actions.formatter.format(call.number).ifBlank { "Private number" }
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
            ContactAvatar(
                name, contact?.photoUri ?: call.photoUri, 46.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = contact != null) { contact?.let { actions.open(Screen.ContactPage(it.id)) } },
            )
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
                        kindIcon(call.kind), null,
                        tint = if (missed) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        "${kindLabel(call.kind)} · ${PhoneText.whenLabel(call.date, now, is24Hour = is24)}",
                        style = NmTheme.type.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
            if (call.number.isNotBlank()) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .clickable { actions.call(call.number) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(DialIcons.PhoneOutline, "Call ${title}", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(start = 54.dp, top = Spacing.s, bottom = Spacing.xs)) {
                val details = listOfNotNull(
                    actions.formatter.format(call.number).takeIf { name != null && call.number.isNotBlank() },
                    call.durationSeconds.takeIf { it > 0 }?.let(PhoneText::shortDuration),
                ).joinToString("  ·  ")
                if (details.isNotEmpty()) {
                    Text(details, style = NmTheme.type.bodySmall, color = colors.textSecondary)
                    Spacer(Modifier.height(Spacing.m))
                }
                // Equal-width quick actions: always one tidy row, whatever the labels.
                Row(Modifier.fillMaxWidth()) {
                    if (call.number.isNotBlank()) {
                        QuickAction(DialIcons.PhoneOutline, "Call", Modifier.weight(1f), primary = true) { actions.call(call.number) }
                        QuickAction(DialIcons.Message, "Message", Modifier.weight(1f)) { Telephony.message(context, call.number) }
                        if (contact != null) {
                            QuickAction(DialIcons.Person, "Contact", Modifier.weight(1f)) { actions.open(Screen.ContactPage(contact.id)) }
                        } else {
                            QuickAction(DialIcons.PersonAdd, "Save", Modifier.weight(1f)) { actions.open(Screen.Edit(null, call.number)) }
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
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = label, onClick = onClick)
            .padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(44.dp)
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
            style = NmTheme.type.dotCaption.copy(fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp)),
            color = if (danger) colors.accent else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---- Contacts ----

@Composable
fun ContactsList(
    contacts: List<Contact>,
    actions: DialerActions,
    emptyTitle: String,
    emptyMessage: String,
    showEmpty: Boolean = true,
    onAllow: (() -> Unit)? = null,
) {
    if (contacts.isEmpty()) {
        if (showEmpty) EmptyState(emptyTitle, emptyMessage, actionLabel = onAllow?.let { "Allow" }, onAction = onAllow)
        return
    }
    val colors = NmTheme.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance)) {
        var lastLetter: String? = null
        contacts.forEach { contact ->
            val letter = contact.name.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() }?.toString() ?: "#"
            if (letter != lastLetter) {
                lastLetter = letter
                item(key = "l-$letter-${contact.id}") {
                    Row(
                        Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.l, bottom = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(letter, style = NmTheme.type.sectionTitle, color = colors.textPrimary)
                        Spacer(Modifier.width(Spacing.m))
                        NmDivider(Modifier.weight(1f))
                    }
                }
            }
            item(key = contact.id) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { actions.open(Screen.ContactPage(contact.id)) }
                        .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContactAvatar(contact.name, contact.photoUri, 46.dp)
                    Spacer(Modifier.width(Spacing.l))
                    Column(Modifier.weight(1f)) {
                        Text(contact.name, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val first = contact.numbers.firstOrNull()
                        if (first != null) {
                            Text(
                                "${first.label} · ${actions.formatter.format(first.number)}" +
                                    if (contact.numbers.size > 1) "  +${contact.numbers.size - 1}" else "",
                                style = NmTheme.type.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (contact.starred) {
                        Icon(DialIcons.StarFilled, "Favourite", tint = colors.textTertiary, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

// ---- Favourites ----

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavouritesGrid(favourites: List<Contact>, actions: DialerActions, permitted: Boolean) {
    if (favourites.isEmpty()) {
        if (permitted) {
            EmptyState("No favourites", "Open a contact and tap the star to keep them here.")
        } else {
            EmptyState("Contacts are off", "Allow contacts to see your favourites.", actionLabel = "Allow", onAction = actions.openAppSettings)
        }
        return
    }
    val colors = NmTheme.colors
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = DockClearance),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        items(favourites, key = { it.id }) { contact ->
            val photo = rememberContactPhoto(contact.photoUri)
            Column(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .combinedClickable(
                        onClick = { contact.numbers.firstOrNull()?.let { actions.call(it.number) } },
                        onLongClick = { actions.open(Screen.ContactPage(contact.id)) },
                    )
                    .padding(vertical = Spacing.l, horizontal = Spacing.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(76.dp).clip(CircleShape).background(colors.surfaceHigh), contentAlignment = Alignment.Center) {
                    PersonPicture(photo = photo, size = 76.dp, resolution = 21)
                }
                Spacer(Modifier.height(Spacing.m))
                Text(contact.name.substringBefore(' '), style = NmTheme.type.label, color = colors.textPrimary, maxLines = 1)
                Text(
                    contact.numbers.firstOrNull()?.label.orEmpty().uppercase(),
                    style = NmTheme.type.dotCaption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(3) }) {
            Text(
                "Tap to call · hold for details",
                style = NmTheme.type.caption,
                color = colors.textTertiary,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.m),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
