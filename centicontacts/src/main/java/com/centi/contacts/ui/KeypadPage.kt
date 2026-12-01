package com.centi.contacts.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.contacts.data.Contact
import com.centi.contacts.data.matchesKeypad
import com.centi.contacts.ui.components.Avatar
import com.centi.contacts.ui.components.Label
import com.centi.contacts.ui.components.RoundButton
import com.centi.contacts.ui.components.rememberHaptics
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.CIcons

private val Keys = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)

/**
 * Keypad: type a number to dial, or letters by key (T9) to find someone. Calls are handed to
 * the phone app, so no call permission is needed.
 */
@Composable
fun KeypadPage(state: ContactsUiState, onOpen: (Contact) -> Unit) {
    val context = LocalContext.current
    val colors = C.colors
    var number by rememberSaveable { mutableStateOf("") }
    val digits = number.filter { it.isDigit() }
    val matches = remember(digits, state.contacts) {
        if (digits.isEmpty()) emptyList() else state.contacts.filter { it.matchesKeypad(digits) }.take(20)
    }

    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = C.gutter),
    ) {
        // The number, in big dot-matrix, right under the switch.
        Box(
            Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(C.cardRadius))
                .background(colors.card)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (number.isEmpty()) {
                Label("Dial or spell a name")
            } else {
                val size = when {
                    number.length > 15 -> 24.sp
                    number.length > 11 -> 30.sp
                    else -> 38.sp
                }
                Text(
                    number,
                    style = C.type.display.copy(fontSize = size, lineHeight = size),
                    color = colors.text,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // People whose name or number matches what's typed.
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp)) {
            if (matches.isNotEmpty()) {
                LazyColumn(Modifier.fillMaxSize().clip(RoundedCornerShape(C.cardRadius)).background(colors.card)) {
                    items(matches, key = { it.id }) { person ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(person) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(person.initials, person.photoThumbUri, 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(person.name, style = C.type.body, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                person.phone?.let { Label(it) }
                            }
                            person.phone?.let { n ->
                                RoundButton(CIcons.Call, "Call ${person.name}", { ContactActions.call(context, n) }, size = 40.dp, background = colors.cardHigh)
                            }
                        }
                    }
                }
            } else if (digits.isNotEmpty()) {
                Label("No contact matches", Modifier.align(Alignment.Center))
            }
        }

        // 4 × 3 keys, filling the width.
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Keys.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (digit, letters) ->
                        Key(
                            digit,
                            letters,
                            onTap = { if (number.length < 32) number += digit },
                            onLong = if (digit == "0") ({ if (number.length < 32) number += "+" }) else null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                RoundButton(
                    CIcons.PersonAdd, "Save number", { ContactActions.addNumber(context, number) },
                    size = 56.dp, background = Color.Transparent, enabled = number.isNotEmpty(),
                )
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                RoundButton(
                    CIcons.CallFilled, "Call", { ContactActions.call(context, number) },
                    size = 72.dp,
                    background = if (number.isEmpty()) colors.red.copy(alpha = 0.35f) else colors.red,
                    tint = colors.onRed,
                    enabled = number.isNotEmpty(),
                )
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BackspaceKey(
                    onTap = { number = number.dropLast(1) },
                    onLong = { number = "" },
                    enabled = number.isNotEmpty(),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Key(digit: String, letters: String, onTap: () -> Unit, onLong: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = C.colors
    val haptics = rememberHaptics()
    Column(
        modifier
            .height(64.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.card)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = digit,
                onLongClick = onLong?.let { l -> { haptics.confirm(); l() } },
                onClick = { haptics.tick(); onTap() },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(digit, style = C.type.dot.copy(fontSize = 28.sp, lineHeight = 28.sp), color = colors.text)
        Spacer(Modifier.height(2.dp))
        Text(letters.ifEmpty { " " }, style = C.type.monoSmall, color = colors.textFaint)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackspaceKey(onTap: () -> Unit, onLong: () -> Unit, enabled: Boolean) {
    val colors = C.colors
    val haptics = rememberHaptics()
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = "Delete",
                onLongClick = { haptics.confirm(); onLong() },
                onClick = { haptics.tick(); onTap() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            CIcons.Backspace,
            contentDescription = "Delete",
            tint = if (enabled) colors.text else colors.text.copy(alpha = 0.3f),
            modifier = Modifier.size(24.dp),
        )
    }
}
