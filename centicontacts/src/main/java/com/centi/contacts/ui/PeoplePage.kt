package com.centi.contacts.ui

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
private data class Entry(val contact: Contact, val letter: String, val first: Boolean, val last: Boolean)

@Composable
fun PeoplePage(
    state: ContactsUiState,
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
    val rows = remember(people) {
        val out = ArrayList<Entry>(people.size)
        people.groupBy { it.section }.forEach { (letter, group) ->
            group.forEachIndexed { i, c -> out += Entry(c, letter, i == 0, i == group.lastIndex) }
        }
        out
    }
    // Item 0 is the search pill, so a letter's first row is at its index + 1.
    val letterIndex = remember(rows) {
        LinkedHashMap<String, Int>().apply { rows.forEachIndexed { i, r -> if (r.first) put(r.letter, i + 1) } }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = C.gutter, end = C.gutter + 18.dp, bottom = 24.dp),
        ) {
            item(key = "search") {
                SearchPill(query, { query = it }, placeholder = "Search ${state.contacts.size} people")
                Spacer(Modifier.height(16.dp))
            }
            when {
                state.contacts.isEmpty() -> item(key = "empty") {
                    Notice("+", "No one yet", "Contacts you add will show up here.", action = "New contact", onAction = { ContactActions.add(context) })
                }
                rows.isEmpty() -> item(key = "nomatch") {
                    Notice("?", "No match", "Nobody matches “${query.trim()}”.")
                }
                else -> itemsIndexed(rows, key = { _, r -> r.contact.id }) { _, r ->
                    PersonRow(
                        r,
                        onClick = { onOpen(r.contact) },
                        onCall = r.contact.phone?.let { n -> { ContactActions.call(context, n) } },
                    )
                    if (r.last) Spacer(Modifier.height(10.dp))
                }
            }
            item(key = "foot") {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                    Label("${people.size} / ${state.contacts.size}")
                }
            }
        }

        // Letter rail: drag along the right edge to jump.
        val letters = letterIndex.keys.toList()
        AnimatedVisibility(
            visible = letters.size > 3 && query.isBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp),
        ) {
            LetterRail(letters, activeLetter) { letter ->
                if (letter != null && letter != activeLetter) {
                    haptics.gesture()
                    letterIndex[letter]?.let { scope.launch { listState.scrollToItem(it) } }
                }
                activeLetter = letter
            }
        }
        activeLetter?.let { letter ->
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(104.dp)
                    .clip(RoundedCornerShape(C.cardRadius))
                    .background(C.colors.text),
                contentAlignment = Alignment.Center,
            ) {
                Text(letter, style = C.type.display.copy(fontSize = 60.sp, lineHeight = 60.sp), color = C.colors.bg)
            }
        }
    }
}

/**
 * One row of a letter card. Rows of the same letter join into one rounded card, with the letter
 * in dot-matrix in a left column on the first row.
 */
@Composable
private fun PersonRow(row: Entry, onClick: () -> Unit, onCall: (() -> Unit)?) {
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
                .padding(start = 4.dp, end = 4.dp, top = if (row.first) 10.dp else 2.dp, bottom = if (row.last) 10.dp else 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
                if (row.first) Text(row.letter, style = C.type.dotSmall, color = colors.textFaint)
            }
            Avatar(row.contact.initials, row.contact.photoThumbUri, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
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
                row.contact.phone?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it, style = C.type.mono.copy(letterSpacing = 0.5.sp), color = colors.textFaint, maxLines = 1)
                }
            }
            if (onCall != null) {
                RoundButton(CIcons.Call, "Call ${row.contact.name}", onCall, size = 40.dp, background = colors.cardHigh, tint = colors.text)
                Spacer(Modifier.width(8.dp))
            }
        }
        if (!row.last) DotLine(Modifier.padding(start = 96.dp, end = 20.dp))
    }
}

@Composable
private fun LetterRail(letters: List<String>, active: String?, onActive: (String?) -> Unit) {
    val colors = C.colors
    val current by rememberUpdatedState(onActive)
    Column(
        Modifier
            .width(18.dp)
            .pointerInput(letters) {
                fun pick(y: Float) {
                    val i = ((y / size.height.coerceAtLeast(1)) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                    current(letters[i])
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
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            Text(letter, style = C.type.monoSmall.copy(letterSpacing = 0.sp, lineHeight = 14.sp), color = if (letter == active) colors.red else colors.textFaint)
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
