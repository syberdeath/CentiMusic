package com.centidial.ui.home

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import com.centi.kit.components.GlowCallButton
import com.centi.kit.components.NmIconButton
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centidial.call.Telephony
import com.centidial.data.CallKind
import com.centidial.data.Contact
import com.centidial.data.PhoneText
import com.centidial.data.RecentCall
import com.centidial.ui.components.ContactAvatar
import com.centidial.ui.components.Keypad
import com.centidial.ui.components.LocalPrefs
import com.centi.kit.components.NmDivider
import com.centi.kit.components.Kicker
import com.centi.kit.components.PillButton
import com.centidial.ui.components.rememberKeyTones
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.DotGlyphs
import com.centi.kit.theme.DotIcon
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Dialer tab: matching contacts above, the number in large dot-matrix type with backspace, the
 * keypad, and the red round call button. Sized to the space left above the bottom bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialerPad(
    typed: String,
    onTypedChange: (String) -> Unit,
    contacts: List<Contact>,
    recents: List<RecentCall>,
    actions: DialerActions,
) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val tones = rememberKeyTones()
    val t9 = LocalPrefs.current.t9Search
    val speedDial = LocalPrefs.current.speedDial

    val matches = remember(typed, contacts, t9) {
        if (typed.isEmpty()) {
            emptyList()
        } else {
            contacts.asSequence()
                .flatMap { c -> c.numbers.asSequence().map { c to it } }
                .filter { (c, n) ->
                    if (t9) PhoneText.matches(c.name, n.number, typed) else n.number.filter { it.isDigit() }.contains(typed.filter { it.isDigit() })
                }
                .take(40)
                .toList()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Hero (or matches) + glass keypad card + call row must fit above the bottom bar.
        val keySize = ((maxHeight - DockClearance - 64.dp - 108.dp - 150.dp) / 4.4f).coerceIn(46.dp, 66.dp)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Nothing typed: favourites and recent calls. Typing: matching contacts.
                if (typed.isEmpty()) {
                    QuickDial(contacts, recents, actions, onFill = onTypedChange)
                }
                if (typed.isNotEmpty()) LazyColumn(Modifier.fillMaxSize(), reverseLayout = true) {
                    items(matches, key = { (c, n) -> "${c.id}-${n.number}" }) { (contact, number) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { actions.call(number.number) }
                                .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ContactAvatar(contact.name, contact.photoUri, 40.dp)
                            Spacer(Modifier.width(Spacing.m))
                            Column(Modifier.weight(1f)) {
                                Text(contact.name, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${number.label} · ${actions.formatter.format(number.number)}",
                                    style = NmTheme.type.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            Icon(DialIcons.PhoneOutline, "Call", tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // The glass dial pad: the number on top, then the keys.
            val card = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .padding(horizontal = Spacing.l)
                    .fillMaxWidth()
                    .border(1.dp, colors.divider, card)
                    .clip(card)
                    .background(Brush.verticalGradient(listOf(colors.surfaceHigh.copy(alpha = 0.82f), colors.surface.copy(alpha = 0.92f))))
                    .padding(vertical = Spacing.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The number, large, in dot type. Long-press to paste.
                val display = if (typed.length >= 6) actions.formatter.format(typed) else typed
                val size = when {
                    display.length <= 11 -> 36.sp
                    display.length <= 15 -> 28.sp
                    else -> 22.sp
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                            onLongClick = {
                                val pasted = clipboard.getText()?.text?.filter { it.isDigit() || it in "+*#" }
                                if (!pasted.isNullOrEmpty()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTypedChange(pasted)
                                }
                            },
                        )
                        .padding(horizontal = Spacing.l),
                    contentAlignment = Alignment.Center,
                ) {
                    if (typed.isEmpty()) {
                        Text("Enter a number", style = NmTheme.type.body, color = colors.textSecondary)
                    } else {
                        Text(
                            display,
                            style = NmTheme.type.number.copy(fontSize = size, lineHeight = size * 1.15f),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl).height(1.dp).background(colors.divider))
                Spacer(Modifier.height(Spacing.s))
                Keypad(
                    onDigit = { onTypedChange(typed + it) },
                    tones = tones,
                    keySize = keySize,
                    rowGap = keySize * 0.08f,
                    modifier = Modifier.fillMaxWidth(),
                    onLongPress = { key ->
                        when {
                            key == '0' -> {
                                onTypedChange("$typed+")
                                true
                            }
                            key == '1' && typed.isEmpty() -> Telephony.callVoicemail(context)
                            key in '2'..'9' && typed.isEmpty() -> {
                                val who = speedDial[key - '0']
                                if (who != null) actions.call(who.number) else actions.open(Screen.SpeedDialPage(key - '0'))
                                true
                            }
                            else -> false
                        }
                    },
                )
            }

            // Add contact · call · delete, each centred under its keypad column.
            Spacer(Modifier.height(Spacing.s))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    // Empty: a new contact; with a number: save it. Saving goes to the Contacts app.
                    PadSideButton(
                        icon = DialIcons.PersonAdd,
                        label = if (typed.isEmpty()) "New contact" else "Add to contacts",
                        active = true,
                        onClick = { actions.saveNumber(typed) },
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    GlowCallButton(
                        onClick = {
                            if (typed.isNotBlank()) {
                                actions.call(typed)
                            } else {
                                // Empty: bring back the last number dialled.
                                recents.firstOrNull { it.kind == CallKind.Outgoing && it.number.isNotBlank() }
                                    ?.let { onTypedChange(it.number) }
                            }
                        },
                        size = 68.dp,
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    PadSideButton(
                        icon = DialIcons.Backspace,
                        label = "Delete",
                        active = typed.isNotEmpty(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTypedChange(typed.dropLast(1))
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTypedChange("")
                        },
                    )
                }
            }
            Spacer(Modifier.height(DockClearance))
        }
    }
}

/**
 * A round button beside the call button: a solid disc with a hairline so it stays visible over
 * any theme's backdrop. When [active] is false it dims but never disappears.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PadSideButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = NmTheme.colors
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(colors.surfaceHigh)
            .border(1.dp, if (active) colors.textSecondary.copy(alpha = 0.45f) else colors.divider, CircleShape)
            .combinedClickable(
                enabled = active,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            label,
            tint = if (active) colors.textPrimary else colors.textSecondary.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * What the empty dialer shows above the pad: recent calls closest to the keys (tap to put the
 * number on the pad, the phone to call straight away) and starred contacts above them.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickDial(contacts: List<Contact>, recents: List<RecentCall>, actions: DialerActions, onFill: (String) -> Unit) {
    val colors = NmTheme.colors
    val index = remember(contacts) { contactIndex(contacts) }
    val favourites = remember(contacts) { contacts.filter { it.starred && it.numbers.isNotEmpty() }.take(12) }
    val latest = remember(recents) {
        recents.asSequence()
            .filter { it.number.isNotBlank() }
            .distinctBy { PhoneText.normalize(it.number).takeLast(9) }
            .take(8)
            .toList()
    }
    val now = remember(recents) { System.currentTimeMillis() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
    // Show only as many recent calls as fit, so favourites and every row stay fully visible.
    val favHeight = if (favourites.isNotEmpty()) 108.dp else 0.dp
    val fit = ((maxHeight - favHeight - 36.dp) / 56.dp).toInt().coerceIn(0, latest.size)
    val shown = latest.take(fit)
    if (favourites.isEmpty() && latest.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(Spacing.gutter), contentAlignment = Alignment.BottomCenter) {
            Text(
                "Your favourites and recent calls will show here.",
                style = NmTheme.type.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = Spacing.l),
            )
        }
        return@BoxWithConstraints
    }
    // Reversed so the newest call sits right above the keypad.
    LazyColumn(Modifier.fillMaxSize(), reverseLayout = true) {
        item(key = "gap") { Spacer(Modifier.height(Spacing.s)) }
        items(shown, key = { "r-${it.id}" }) { call ->
            val contact = index.forNumber(call.number)
            val name = contact?.name ?: call.name
            val number = actions.formatter.format(call.number)
            val missed = call.kind == CallKind.Missed || call.kind == CallKind.Rejected
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClickLabel = "Put number on the keypad",
                        onClick = { onFill(call.number) },
                        onLongClick = { actions.openNumberInContacts(call.number) },
                    )
                    .padding(start = Spacing.gutter, end = Spacing.s, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ContactAvatar(name, contact?.photoUri ?: call.photoUri, 40.dp)
                Spacer(Modifier.width(Spacing.m))
                Column(Modifier.weight(1f)) {
                    Text(
                        name ?: number,
                        style = NmTheme.type.title,
                        color = if (missed) colors.accent else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(kindIcon(call.kind), kindLabel(call.kind), tint = if (missed) colors.accent else colors.textSecondary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            listOfNotNull(
                                number.takeIf { name != null },
                                android.text.format.DateUtils.getRelativeTimeSpanString(
                                    call.date, now, android.text.format.DateUtils.MINUTE_IN_MILLIS,
                                    android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE,
                                ).toString(),
                            ).joinToString(" · "),
                            style = NmTheme.type.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    Modifier
                        .size(Spacing.touchTarget)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = "Call") { actions.call(call.number) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceHigh).border(1.dp, colors.divider, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(DialIcons.PhoneOutline, "Call ${name ?: number}", tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        if (shown.isNotEmpty()) {
            item(key = "recent-h") {
                Kicker("Recent", Modifier.padding(start = Spacing.gutter, top = Spacing.m, bottom = Spacing.xs))
            }
        }
        if (favourites.isNotEmpty()) {
            item(key = "fav") {
                androidx.compose.foundation.lazy.LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.l),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    items(favourites, key = { it.id }) { contact ->
                        Column(
                            Modifier
                                .width(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { contact.numbers.firstOrNull()?.let { actions.call(it.number) } },
                                    onLongClick = { actions.openContact(contact) },
                                )
                                .padding(vertical = Spacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ContactAvatar(contact.name, contact.photoUri, 48.dp)
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                contact.name.substringBefore(' '),
                                style = NmTheme.type.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            item(key = "fav-h") {
                Kicker("Favourites", Modifier.padding(start = Spacing.gutter, top = Spacing.s, bottom = Spacing.xs))
            }
        }
    }
    }
}
