package com.centi.contacts.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.contacts.data.Contact
import com.centi.contacts.data.matches
import com.centi.contacts.ui.components.Avatar
import com.centi.contacts.ui.components.DotLine
import com.centi.contacts.ui.components.DotLoader
import com.centi.contacts.ui.components.Label
import com.centi.contacts.ui.components.Notice
import com.centi.contacts.ui.components.RoundButton
import com.centi.contacts.ui.components.SearchPill
import com.centi.contacts.ui.components.rememberHaptics
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.CIcons
import kotlinx.coroutines.launch

/** A contact in the list, plus where it sits in its letter card (for the card's rounded corners). */
private data class Entry(val contact: Contact, val first: Boolean, val last: Boolean)

private val Alphabet = ('A'..'Z').map { it.toString() } + "#"

@Composable
fun PeoplePage(
    state: ContactsUiState,
    showNumbers: Boolean,
    onOpen: (Contact) -> Unit,
    gate: @Composable () -> Unit,
) {
    if (!state.granted || state.loading || state.error != null) {
        gate()
        return
    }
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    val people = remember(state.contacts, query) { state.contacts.filter { it.matches(query) } }
    val groups = remember(people) {
        people.groupBy { it.section }.map { (letter, group) ->
            letter to group.mapIndexed { i, c -> Entry(c, i == 0, i == group.lastIndex) }
        }
    }
    // List index of each letter's header: item 0 is the search capsule, then header + rows per letter.
    val letterIndex = remember(groups) {
        val map = LinkedHashMap<String, Int>()
        var i = 1
        groups.forEach { (letter, rows) ->
            map[letter] = i
            i += 1 + rows.size
        }
        map
    }

    // The scroller shows while the list moves or is being dragged, then fades away.
    var railVisible by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress, activeLetter) {
        if (listState.isScrollInProgress || activeLetter != null) {
            railVisible = true
        } else {
            delay(1_200)
            railVisible = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = C.gutter, end = C.gutter, bottom = 24.dp),
        ) {
            item(key = "search") {
                SearchPill(query, { query = it }, placeholder = "Search ${state.contacts.size} people")
            }
            when {
                state.contacts.isEmpty() -> item(key = "empty") {
                    Notice("+", "No one yet", "Contacts you add will show up here.", action = "New contact", onAction = { ContactActions.add(context) })
                }
                people.isEmpty() -> item(key = "nomatch") {
                    Notice("?", "No match", "Nobody matches \u201c${query.trim()}\u201d.")
                }
                else -> groups.forEach { (letter, rows) ->
                    item(key = "h-$letter") { LetterHeader(letter, rows.size) }
                    items(rows, key = { it.contact.id }) { r ->
                        PersonRow(
                            r,
                            showNumber = showNumbers,
                            onClick = { onOpen(r.contact) },
                            onCall = r.contact.phone?.let { n -> { ContactActions.call(context, n) } },
                        )
                    }
                }
            }
            item(key = "foot") {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 20.dp), contentAlignment = Alignment.Center) {
                    Label(if (query.isBlank()) "${people.size} people" else "${people.size} of ${state.contacts.size}")
                }
            }
        }

        if (query.isBlank() && letterIndex.size > 1) {
            FastScroller(
                present = letterIndex.keys,
                visible = railVisible,
                active = activeLetter,
                onActive = { letter ->
                    if (letter != null && letter != activeLetter) {
                        haptics.gesture()
                        letterIndex[letter]?.let { scope.launch { listState.scrollToItem(it) } }
                    }
                    activeLetter = letter
                },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
        activeLetter?.let { letter ->
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(112.dp)
                    .clip(RoundedCornerShape(C.cardRadius))
                    .background(C.colors.text),
                contentAlignment = Alignment.Center,
            ) {
                Text(letter, style = C.type.display.copy(fontSize = 64.sp, lineHeight = 64.sp), color = C.colors.bg)
            }
        }
    }
}

/** "A ........ 12": the letter in dot type above its card. */
@Composable
private fun LetterHeader(letter: String, count: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(letter, style = C.type.dot, color = C.colors.text)
        Spacer(Modifier.width(12.dp))
        DotLine(Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Label(count.toString().padStart(2, '0'))
    }
}

/** One row of a letter card; rows of the same letter join into one rounded card. */
@Composable
private fun PersonRow(row: Entry, showNumber: Boolean, onClick: () -> Unit, onCall: (() -> Unit)?) {
    val colors = C.colors
    val r = C.cardRadius
    val shape = RoundedCornerShape(
        topStart = if (row.first) r else 0.dp,
        topEnd = if (row.first) r else 0.dp,
        bottomStart = if (row.last) r else 0.dp,
        bottomEnd = if (row.last) r else 0.dp,
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = if (row.first) 8.dp else 0.dp, bottom = if (row.last) 8.dp else 0.dp)
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(row.contact.initials, row.contact.photoThumbUri, 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.contact.name,
                        style = C.type.body,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (row.contact.starred) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(colors.red))
                    }
                }
                if (showNumber) {
                    row.contact.phone?.let {
                        Spacer(Modifier.height(3.dp))
                        Text(it, style = C.type.mono.copy(letterSpacing = 0.5.sp), color = colors.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (onCall != null) {
                Spacer(Modifier.width(8.dp))
                RoundButton(CIcons.Call, "Call ${row.contact.name}", onCall, size = 42.dp, background = colors.cardHigh, tint = colors.text)
            }
        }
        if (!row.last) DotLine(Modifier.padding(start = 72.dp, end = 20.dp))
    }
}

/**
 * A–Z fast scroller on the right edge. A thin edge strip always takes drags; while the list moves
 * (or during a drag) the full alphabet appears as a capsule, letters with nobody under them dimmed.
 */
@Composable
private fun FastScroller(
    present: Set<String>,
    visible: Boolean,
    active: String?,
    onActive: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = C.colors
    val current by rememberUpdatedState(onActive)
    val presentNow by rememberUpdatedState(present)
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "rail")
    Box(
        modifier
            .fillMaxHeight()
            .padding(top = 64.dp, bottom = 24.dp, end = 4.dp)
            .width(if (visible || alpha > 0.01f) 36.dp else 14.dp)
            .pointerInput(Unit) {
                fun pick(y: Float) {
                    val i = ((y / size.height.coerceAtLeast(1)) * Alphabet.size).toInt().coerceIn(0, Alphabet.lastIndex)
                    // Snap to the nearest letter that has people: forward first, then back.
                    val target = (i until Alphabet.size).firstOrNull { Alphabet[it] in presentNow }
                        ?: (i downTo 0).firstOrNull { Alphabet[it] in presentNow }
                    target?.let { current(Alphabet[it]) }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pick(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        pick(change.position.y)
                        change.consume()
                    }
                    current(null)
                }
            },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Column(
            Modifier
                .width(36.dp)
                .fillMaxHeight()
                .graphicsLayer { this.alpha = alpha }
                .clip(RoundedCornerShape(50))
                .background(colors.card)
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Alphabet.forEach { letter ->
                val color = when {
                    letter == active -> colors.red
                    letter in present -> colors.text
                    else -> colors.textFaint.copy(alpha = 0.45f)
                }
                Text(letter, style = C.type.mono.copy(fontSize = 13.sp, lineHeight = 14.sp, letterSpacing = 0.sp), color = color)
            }
        }
    }
}

/** Shared loading/permission/error gate for the People and Starred pages. */
@Composable
fun ContactsGate(state: ContactsUiState, permanentlyDenied: Boolean, onRequest: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            state.loading -> {
                Spacer(Modifier.height(96.dp))
                DotLoader()
                Spacer(Modifier.height(16.dp))
                Label("Reading contacts")
            }
            !state.granted -> Notice(
                code = "!",
                title = "Access needed",
                message = "CentiContacts reads the contacts stored on this phone. Nothing leaves your device.",
                action = if (permanentlyDenied) "Open settings" else "Allow access",
                onAction = if (permanentlyDenied) ({ ContactActions.appSettings(context) }) else onRequest,
            )
            else -> Notice("x", "Couldn't read", state.error ?: "Something went wrong.")
        }
    }
}
