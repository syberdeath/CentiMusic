package com.centi.contacts.ui

import com.centi.kit.components.cardSlice
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.centi.kit.components.CallButton
import com.centi.kit.components.NmIconButton
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.contacts.data.Contact
import com.centi.contacts.data.matches
import com.centi.contacts.ui.components.ContactAvatar
import com.centi.kit.components.EmptyState
import com.centi.kit.components.Kicker
import com.centi.contacts.ui.components.LocalSettings
import com.centi.kit.components.NmDivider
import com.centi.kit.components.PillButton
import com.centi.kit.components.mechanicalBorder
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import kotlin.math.PI
import kotlin.math.sin

/** Everyone, A–Z, under letter headers. */
@Composable
fun ContactsScreen(state: ContactsUiState, nav: Nav) {
    val groups = remember(state.contacts) { state.contacts.groupBy { it.section }.toList() }

    if (state.contacts.isEmpty()) {
        EmptyState(
            title = "No contacts yet",
            message = "People you add show up here, and in CentiDial.",
            actionLabel = "New contact",
            onAction = { nav.open(Page.Edit()) },
        )
        return
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance)) {
        groups.forEach { (letter, people) ->
            item(key = "h-$letter") { LetterHeader(letter, people.size) }
            itemsIndexed(people, key = { _, it -> it.id }) { i, person ->
                Box(Modifier.cardSlice(i == 0, i == people.lastIndex)) { ContactRow(person, onClick = { nav.openContact(person.id) }, line = i < people.lastIndex) }
            }
        }
    }
}

/** "A ··········· 12": the letter in dot type, a dotted rule and the count in gold. */
@Composable
private fun LetterHeader(letter: String, count: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.l, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(letter, style = NmTheme.type.sectionTitle, color = NmTheme.colors.textPrimary)
        Spacer(Modifier.width(Spacing.m))
        NmDivider(Modifier.weight(1f))
        Spacer(Modifier.width(Spacing.m))
        Kicker(count.toString().padStart(2, '0'), color = NmTheme.colors.gold)
    }
}

/** One person: avatar, name, number, and a round call button, as in CentiDial's Recents. */
@Composable
fun ContactRow(contact: Contact, onClick: () -> Unit, showCall: Boolean = true, line: Boolean = true, trailing: (@Composable () -> Unit)? = null) {
    val colors = NmTheme.colors
    val call = LocalCall.current
    val showNumbers = LocalSettings.current.showNumbers
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .drawBehind {
                // A hairline under the text, as in the CentiSuite lists.
                if (!line) return@drawBehind
                val x = (Spacing.gutter + 46.dp + Spacing.l).toPx()
                drawLine(colors.divider, Offset(x, size.height - 0.5f), Offset(size.width - Spacing.gutter.toPx(), size.height - 0.5f), 1f)
            }
            .padding(horizontal = Spacing.gutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(contact.name, contact.photoThumbUri, 46.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    contact.name,
                    style = NmTheme.type.title,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (contact.starred) {
                    Spacer(Modifier.width(6.dp))
                    Text("\u2665", style = NmTheme.type.title, color = colors.accent, modifier = Modifier.semantics { contentDescription = "Favourite" })
                }
            }
            if (showNumbers && contact.phone != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(contact.phone, style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (showCall && contact.phone != null) {
            Spacer(Modifier.width(Spacing.s))
            CallButton("Call ${contact.name}", { call(contact.phone) })
        }
    }
}

/** Groups from the phone's accounts; open one to see its people. */
@Composable
fun GroupsScreen(state: ContactsUiState, open: Long?, onOpenGroup: (Long?) -> Unit, nav: Nav) {
    val colors = NmTheme.colors
    val group = state.groups.firstOrNull { it.id == open }
    if (group != null) {
        val people = state.contacts.filter { it.id in group.memberIds }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance)) {
            item(key = "head") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.xs, end = Spacing.gutter, top = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NmIconButton(DialIcons.Back, "All groups", { onOpenGroup(null) })
                    Text(group.title, style = NmTheme.type.sectionTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
                    Text("${people.size}", style = NmTheme.type.bodySmall, color = colors.accent)
                }
            }
            itemsIndexed(people, key = { _, it -> it.id }) { i, person ->
                Box(Modifier.cardSlice(i == 0, i == people.lastIndex)) { ContactRow(person, onClick = { nav.openContact(person.id) }, line = i < people.lastIndex) }
            }
        }
        return
    }
    if (state.groups.isEmpty()) {
        EmptyState(
            title = "No groups",
            message = "Groups made in your Google or phone contacts (Family, Work…) show up here.",
        )
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = Spacing.xs, bottom = DockClearance)) {
        items(state.groups, key = { it.id }) { g ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGroup(g.id) }
                    .padding(horizontal = Spacing.gutter, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .border(1.dp, colors.divider, CircleShape)
                        .clip(CircleShape)
                        .background(colors.surfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(DialIcons.Account, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text(g.title, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Group · ${g.memberIds.size} ${if (g.memberIds.size == 1) "member" else "members"}",
                        style = NmTheme.type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Icon(DialIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Starred contacts as round shortcuts: tap to open, hold to call. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouritesStrip(favourites: List<Contact>, nav: Nav) {
    val colors = NmTheme.colors
    val call = LocalCall.current
    Column(Modifier.padding(bottom = Spacing.xs)) {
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
                            onClick = { nav.openContact(contact.id) },
                            onLongClick = { contact.phone?.let(call) },
                        )
                        .padding(vertical = Spacing.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ContactAvatar(contact.name, contact.photoThumbUri, 52.dp)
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

/** Favourites as a grid of tiles, each with a call button. */
@Composable
fun FavouritesScreen(state: ContactsUiState, nav: Nav) {
    val colors = NmTheme.colors
    val call = LocalCall.current
    val favourites = state.favourites
    if (favourites.isEmpty()) {
        EmptyState(
            title = "No favourites yet",
            message = "Open someone and tap the star. Favourites also show up in CentiDial.",
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.s, bottom = DockClearance),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        items(favourites.size, key = { favourites[it].id }) { i ->
            val contact = favourites[i]
            Column(
                Modifier
                    .fillMaxWidth()
                    .mechanicalBorder(RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .clickable { nav.openContact(contact.id) }
                    .padding(vertical = Spacing.l, horizontal = Spacing.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ContactAvatar(contact.name, contact.photoThumbUri, 64.dp)
                Spacer(Modifier.height(Spacing.s))
                Text(
                    contact.name.substringBefore(' ').uppercase(),
                    style = NmTheme.type.label,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.s))
                val number = contact.phone
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (number != null) colors.inverse else colors.surfaceHigh)
                        .clickable(enabled = number != null, role = Role.Button) { number?.let(call) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        DialIcons.Phone, "Call ${contact.name}",
                        tint = if (number != null) colors.onInverse else colors.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(Spacing.s)) }
    }
}

/** Search across names, numbers and initials; offers to save a typed number nobody has. */
@Composable
fun SearchResults(query: String, contacts: List<Contact>, nav: Nav) {
    val results = remember(query, contacts) { contacts.filter { it.matches(query) } }
    val digits = query.filter { it.isDigit() || it == '+' }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance)) {
        item(key = "count") {
            Kicker(
                "${results.size} ${if (results.size == 1) "result" else "results"}",
                Modifier.padding(start = Spacing.gutter, top = Spacing.s, bottom = Spacing.xs),
                color = NmTheme.colors.gold,
            )
        }
        items(results, key = { it.id }) { person -> ContactRow(person, onClick = { nav.openContact(person.id) }) }
        if (results.isEmpty() && digits.length >= 3) {
            item(key = "save") {
                Box(Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                    PillButton("Save $digits", { nav.open(Page.SaveTo(digits, null, null)) }, icon = DialIcons.PersonAdd, filled = true)
                }
            }
        }
    }
}

/** A row of dots with a pulse running across, while contacts load. */
@Composable
fun LoadingState(label: String) {
    val colors = NmTheme.colors
    val phase by rememberInfiniteTransition(label = "loader").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing)),
        label = "phase",
    )
    Column(Modifier.fillMaxWidth().padding(top = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(width = 84.dp, height = 12.dp)) {
            val n = 7
            val step = size.width / n
            for (i in 0 until n) {
                val wave = (0.5f + 0.5f * sin(2f * PI.toFloat() * (phase - i / n.toFloat()))).let { it * it * it }
                drawCircle(
                    if (i == n / 2 && wave > 0.6f) colors.accent else colors.textPrimary,
                    radius = step * 0.22f,
                    center = Offset(step * (i + 0.5f), size.height / 2),
                    alpha = 0.15f + 0.85f * wave,
                )
            }
        }
        Spacer(Modifier.height(Spacing.l))
        Kicker(label, color = colors.gold)
    }
}
