package com.centimusic.contacts.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.contacts.data.Contact
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/** The A–Z groups and the list index of each letter's header, for the fast scroller. */
private data class Sections(val letters: List<String>, val indexOf: Map<String, Int>, val groups: List<Pair<String, List<Contact>>>)

@Composable
fun HomeScreen(
    state: ContactsUiState,
    onOpen: (Contact) -> Unit,
    onFavourites: () -> Unit,
    onRequestPermission: () -> Unit,
    permanentlyDenied: Boolean,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val favourites = state.favourites
    val showFavourites = favourites.isNotEmpty()

    // hero, stats, (favourites), "All contacts" header → then letter headers and rows.
    val leading = 3 + if (showFavourites) 1 else 0
    val sections = remember(state.contacts, leading) {
        val groups = state.contacts.groupBy { it.section }.toList()
        val index = LinkedHashMap<String, Int>()
        var i = leading
        groups.forEach { (letter, people) ->
            index[letter] = i
            i += 1 + people.size
        }
        Sections(groups.map { it.first }, index, groups)
    }
    val pastHero by remember { derivedStateOf { listState.firstVisibleItemIndex >= 2 } }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = DockPadding + Spacing.l),
        ) {
            item(key = "hero") {
                Hero(
                    count = state.contacts.size,
                    onAdd = { ContactActions.add(context) },
                    modifier = Modifier.graphicsLayer {
                        if (listState.firstVisibleItemIndex == 0) {
                            val offset = listState.firstVisibleItemScrollOffset.toFloat()
                            translationY = offset * 0.45f
                            alpha = (1f - offset / size.height.coerceAtLeast(1f) * 1.2f).coerceIn(0f, 1f)
                        }
                    },
                )
            }

            when {
                state.loading -> item(key = "loading") { LoadingState("Reading your contacts") }
                !state.granted -> item(key = "permission") {
                    EmptyState(
                        title = "Your people, offline",
                        message = "Allow access to contacts on this phone. Nothing ever leaves your device.",
                        actionLabel = if (permanentlyDenied) "Open settings" else "Allow access",
                        onAction = if (permanentlyDenied) ({ ContactActions.appSettings(context) }) else onRequestPermission,
                    )
                }
                state.error != null -> item(key = "error") {
                    EmptyState(title = "Couldn't read contacts", message = state.error)
                }
                state.contacts.isEmpty() -> item(key = "empty") {
                    EmptyState(
                        title = "No contacts yet",
                        message = "Add someone and they'll show up here.",
                        icon = ContactIcons.PersonAdd,
                        actionLabel = "New contact",
                        onAction = { ContactActions.add(context) },
                    )
                }
                else -> {
                    item(key = "stats") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                        ) {
                            StatTile(NmIcons.Person, state.contacts.size.toString(), "People", onClick = {
                                scope.launch { listState.animateScrollToItem(leading - 1) }
                            }, modifier = Modifier.weight(1f))
                            StatTile(ContactIcons.Star, favourites.size.toString(), "Favourites", onClick = onFavourites, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(Spacing.l))
                    }
                    if (showFavourites) {
                        item(key = "favourites") {
                            SectionHeader("Favourites", action = "See all", onAction = onFavourites, number = 1)
                            Spacer(Modifier.height(Spacing.s))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = Spacing.gutter),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                            ) {
                                items(favourites, key = { it.id }) { person ->
                                    FavouriteChip(person, onClick = { onOpen(person) })
                                }
                            }
                            Spacer(Modifier.height(Spacing.xxl))
                        }
                    }
                    item(key = "all") {
                        SectionHeader("All contacts", number = if (showFavourites) 2 else 1)
                        Spacer(Modifier.height(Spacing.xs))
                    }
                    sections.groups.forEach { (letter, people) ->
                        item(key = "h-$letter") { LetterHeader(letter) }
                        items(people, key = { it.id }) { person ->
                            ContactRow(
                                person,
                                onClick = { onOpen(person) },
                                onCall = person.phone?.let { number -> { ContactActions.call(context, number) } },
                            )
                        }
                    }
                }
            }
        }

        // A–Z fast scroller: drag along the right edge, the letter shows big in dot-matrix.
        AnimatedVisibility(
            visible = pastHero && sections.letters.size > 1,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp, bottom = DockPadding / 2),
        ) {
            AlphabetScroller(
                letters = sections.letters,
                active = activeLetter,
                onActive = { letter ->
                    if (letter != null && letter != activeLetter) {
                        haptics.gesture()
                        sections.indexOf[letter]?.let { scope.launch { listState.scrollToItem(it) } }
                    }
                    activeLetter = letter
                },
            )
        }
        activeLetter?.let { letter ->
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(NmTheme.colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                Text(letter, style = NmTheme.type.hero.copy(fontSize = 64.sp, lineHeight = 64.sp), color = NmTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
private fun Hero(count: Int, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(380.dp),
    ) {
        DotField(Modifier.fillMaxSize())
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = Spacing.gutter, end = Spacing.xs, top = Spacing.l),
            verticalAlignment = Alignment.Top,
        ) {
            Text("Contacts", style = NmTheme.type.brand, color = colors.textPrimary, modifier = Modifier.weight(1f))
            NmIconButton(ContactIcons.PersonAdd, "New contact", onAdd)
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = Spacing.gutter, bottom = Spacing.xxl),
        ) {
            Text(greeting().uppercase(), style = NmTheme.type.dotCaption, color = colors.textTertiary)
            Spacer(Modifier.height(Spacing.s))
            Text("PEOPLE\nWHO\nMATTER", style = NmTheme.type.hero, color = colors.textPrimary)
            Spacer(Modifier.height(Spacing.xl))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                )
                if (count > 0) {
                    Spacer(Modifier.width(Spacing.m))
                    Text("$count IN YOUR CIRCLE", style = NmTheme.type.dotCaption, color = colors.textSecondary)
                }
            }
        }
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

/**
 * A slow ripple through a dot lattice, radiating from the top-right corner: the hero's backdrop,
 * in place of CentiMusic's orb. Fades out toward the headline so text stays readable.
 */
@Composable
private fun DotField(modifier: Modifier = Modifier) {
    val color = NmTheme.colors.textPrimary
    val phase by rememberInfiniteTransition(label = "field").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6_000, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(modifier) {
        val step = 16.dp.toPx()
        val origin = Offset(size.width * 0.92f, size.height * 0.18f)
        val maxDist = hypot(size.width, size.height)
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                val d = hypot(x - origin.x, y - origin.y) / maxDist
                val wave = 0.5f + 0.5f * sin(2f * PI.toFloat() * (d * 3f - phase))
                // Strongest near the origin, gone by the lower-left where the headline sits.
                val falloff = (1f - d * 1.6f).coerceIn(0f, 1f)
                val a = 0.05f + 0.35f * wave * falloff
                val r = (0.8f + 1.4f * wave * falloff).dp.toPx()
                drawCircle(color, radius = r, center = Offset(x, y), alpha = a)
                x += step
            }
            y += step
        }
    }
}

@Composable
private fun FavouriteChip(contact: Contact, onClick: () -> Unit) {
    Column(
        Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ContactAvatar(contact, 64.dp)
        Spacer(Modifier.height(Spacing.s))
        Text(
            contact.name.substringBefore(' '),
            style = NmTheme.type.bodySmall,
            color = NmTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LetterHeader(letter: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.gutter, end = Spacing.xxxl, top = Spacing.l, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(letter, style = NmTheme.type.sectionTitle, color = NmTheme.colors.textPrimary, modifier = Modifier.width(32.dp))
        NmDivider(Modifier.weight(1f))
    }
}

@Composable
private fun AlphabetScroller(letters: List<String>, active: String?, onActive: (String?) -> Unit) {
    val colors = NmTheme.colors
    val currentOnActive by rememberUpdatedState(onActive)
    Column(
        Modifier
            .width(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active != null) colors.surface else colors.background.copy(alpha = 0f))
            .pointerInput(letters) {
                fun pick(y: Float) {
                    val i = ((y / size.height.coerceAtLeast(1)) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                    currentOnActive(letters[i])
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
                    currentOnActive(null)
                }
            }
            .padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            Text(
                letter,
                style = NmTheme.type.dotCaption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = if (letter == active) colors.accent else colors.textTertiary,
            )
        }
    }
}
