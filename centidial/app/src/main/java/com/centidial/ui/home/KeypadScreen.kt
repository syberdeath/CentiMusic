package com.centidial.ui.home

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
import com.centidial.ui.components.NmDivider
import com.centidial.ui.components.PillButton
import com.centidial.ui.components.rememberKeyTones
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.DotGlyphs
import com.centidial.ui.theme.DotIcon
import com.centidial.ui.theme.NmTheme
import com.centidial.ui.theme.Spacing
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
        // Number + keypad + call row must fit above the bottom bar; keys shrink on short screens.
        val keySize = ((maxHeight - DockClearance - 64.dp - 52.dp - 96.dp - 60.dp) / 4.6f).coerceIn(52.dp, 74.dp)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                reverseLayout = true,
            ) {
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
                        Icon(DialIcons.PhoneOutline, "Call", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // The number, large, with backspace beside it. Long-press the number to paste.
            val display = if (typed.length >= 6) actions.formatter.format(typed) else typed
            val size = when {
                display.length <= 11 -> 40.sp
                display.length <= 15 -> 30.sp
                else -> 23.sp
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.size(Spacing.touchTarget))
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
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
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (typed.isEmpty()) {
                        Text("ENTER A NUMBER", style = NmTheme.type.label, color = colors.textTertiary)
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
                Box(
                    Modifier
                        .size(Spacing.touchTarget)
                        .clip(CircleShape)
                        .combinedClickable(
                            enabled = typed.isNotEmpty(),
                            onClickLabel = "Delete",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTypedChange(typed.dropLast(1))
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTypedChange("")
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (typed.isNotEmpty()) DotIcon(DotGlyphs.Backspace, colors.textSecondary, size = 24.dp, showGrid = false)
                }
            }
            NmDivider(Modifier.padding(horizontal = Spacing.gutter))
            Box(Modifier.height(52.dp), contentAlignment = Alignment.Center) {
                if (typed.length >= 3 && matches.isEmpty()) {
                    // Saving goes to the separate Contacts app.
                    PillButton("Add to contacts", { actions.saveNumber(typed) }, icon = DialIcons.PersonAdd)
                }
            }

            Keypad(
                onDigit = { onTypedChange(typed + it) },
                tones = tones,
                keySize = keySize,
                rowGap = keySize * 0.16f,
                onLongPress = { key ->
                    when {
                        key == '0' -> {
                            onTypedChange("$typed+")
                            true
                        }
                        key == '1' && typed.isEmpty() -> Telephony.callVoicemail(context)
                        else -> false
                    }
                },
            )

            Spacer(Modifier.height(Spacing.l))
            CallButton(
                onClick = {
                    if (typed.isNotBlank()) {
                        actions.call(typed)
                    } else {
                        // Empty: bring back the last number dialled.
                        recents.firstOrNull { it.kind == CallKind.Outgoing && it.number.isNotBlank() }
                            ?.let { onTypedChange(it.number) }
                    }
                },
            )
            Spacer(Modifier.height(DockClearance))
        }
    }
}

/** The red round call button inside a slowly turning ring of metallic dots. */
@Composable
private fun CallButton(onClick: () -> Unit) {
    val colors = NmTheme.colors
    val turn by rememberInfiniteTransition(label = "callRing").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "turn",
    )
    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(92.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 2.dp.toPx()
            val count = 48
            for (k in 0 until count) {
                val deg = k * 360f / count + turn
                // Ten coils with gaps, like an arc reactor ring.
                if ((k % 5) == 4) continue
                val a = deg * PI.toFloat() / 180f
                drawCircle(colors.gold, radius = 1.1.dp.toPx(), center = Offset(c.x + r * cos(a), c.y + r * sin(a)), alpha = 0.55f)
            }
        }
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.accent)
                .clickable(role = Role.Button, onClickLabel = "Call", onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            DotIcon(DotGlyphs.Phone, colors.onAccent, size = 28.dp, showGrid = false)
        }
    }
}
