package com.centidial.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.centidial.ui.components.Kicker
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.components.NmDivider
import com.centidial.ui.components.NmIconButton
import com.centidial.ui.components.PillButton
import com.centidial.ui.components.rememberKeyTones
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.DotGlyphs
import com.centidial.ui.theme.DotIcon
import com.centidial.ui.theme.NmTheme
import com.centidial.ui.theme.Spacing

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    typed: String,
    onTypedChange: (String) -> Unit,
    contacts: List<Contact>,
    recents: List<RecentCall>,
    actions: DialerActions,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val tones = rememberKeyTones()
    val t9 = LocalPrefs.current.t9Search
    BackHandler(onBack = onClose)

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

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NmIconButton(DialIcons.Back, "Close keypad", onClose)
            Spacer(Modifier.weight(1f))
            Kicker("Keypad", color = colors.textTertiary)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(Spacing.touchTarget))
        }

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

        // The number, in dots, with delete beside it. Long-press the number to paste.
        val display = if (typed.length >= 6) actions.formatter.format(typed) else typed
        val size = when {
            display.length <= 11 -> 36.sp
            display.length <= 15 -> 28.sp
            else -> 22.sp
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
        val known = typed.isNotEmpty() && matches.any { (_, n) -> PhoneText.normalize(n.number).endsWith(PhoneText.normalize(typed)) }
        Box(Modifier.height(52.dp), contentAlignment = Alignment.Center) {
            if (typed.length >= 3 && !known) {
                PillButton("Save number", { actions.open(Screen.Edit(null, typed)) }, icon = DialIcons.PersonAdd)
            }
        }

        Keypad(
            onDigit = { onTypedChange(typed + it) },
            tones = tones,
            keySize = 72.dp,
            rowGap = 14.dp,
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

        Spacer(Modifier.height(Spacing.xl))
        // Call: a red capsule with the dot handset and a dot-matrix label.
        Row(
            Modifier
                .height(64.dp)
                .width(176.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.accent)
                .clickable(role = Role.Button, onClickLabel = "Call") {
                    if (typed.isNotBlank()) {
                        actions.call(typed)
                    } else {
                        // Empty keypad: bring back the last number dialled.
                        recents.firstOrNull { it.kind == CallKind.Outgoing && it.number.isNotBlank() }
                            ?.let { onTypedChange(it.number) }
                    }
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DotIcon(DotGlyphs.Phone, colors.onAccent, size = 22.dp, showGrid = false)
            Spacer(Modifier.width(Spacing.m))
            Text("CALL", style = NmTheme.type.label.copy(fontSize = 16.sp, lineHeight = 18.sp), color = colors.onAccent)
        }
        Spacer(Modifier.height(Spacing.xl))
    }
}
