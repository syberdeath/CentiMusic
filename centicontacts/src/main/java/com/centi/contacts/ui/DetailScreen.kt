package com.centi.contacts.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.contacts.data.ContactDetail
import com.centi.contacts.data.LabeledValue
import com.centi.contacts.ui.components.CallPill
import com.centi.contacts.ui.components.DotLine
import com.centi.contacts.ui.components.DotLoader
import com.centi.contacts.ui.components.DotPortrait
import com.centi.contacts.ui.components.Label
import com.centi.contacts.ui.components.Notice
import com.centi.contacts.ui.components.OutlinePill
import com.centi.contacts.ui.components.RoundButton
import com.centi.contacts.ui.components.rememberContactPhoto
import com.centi.contacts.ui.components.rememberHaptics
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.CIcons

@Composable
fun DetailScreen(id: Long, vm: ContactsViewModel, onBack: () -> Unit) {
    val flow = remember(id) { vm.detail(id) }
    val state by flow.collectAsStateWithLifecycle(initialValue = DetailState.Loading)
    Box(
        Modifier
            .fillMaxSize()
            .background(C.colors.bg),
    ) {
        when (val s = state) {
            DetailState.Loading -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Bar(onBack)
                Spacer(Modifier.height(120.dp))
                DotLoader()
            }
            DetailState.Missing -> Column(Modifier.fillMaxSize()) {
                Bar(onBack)
                Notice("?", "Not found", "This contact may have been deleted or merged.")
            }
            is DetailState.Loaded -> Content(s.detail, vm, onBack)
        }
    }
}

@Composable
private fun Bar(onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = C.gutter, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RoundButton(CIcons.Back, "Back", onBack)
        Spacer(Modifier.weight(1f))
        actions()
    }
}

@Composable
private fun Content(detail: ContactDetail, vm: ContactsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = C.colors
    val haptics = rememberHaptics()
    val contact = detail.contact
    val phone = detail.phones.firstOrNull()?.value
    val email = detail.emails.firstOrNull()?.value
    val photo = rememberContactPhoto(detail.photoUri ?: contact.photoThumbUri, 320.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "bar") {
            Bar(onBack) {
                RoundButton(
                    if (contact.starred) CIcons.StarFilled else CIcons.Star,
                    if (contact.starred) "Unstar" else "Star",
                    onClick = {
                        haptics.confirm()
                        vm.setStarred(contact.id, !contact.starred) { ok ->
                            if (!ok) Toast.makeText(context, "Couldn't update", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
                RoundButton(CIcons.Edit, "Edit", { ContactActions.edit(context, contact) })
            }
        }

        // Identity card: portrait on the matrix, name in dot type, spec line in mono.
        item(key = "identity") {
            Column(
                Modifier
                    .padding(horizontal = C.gutter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(C.cardRadius))
                    .background(colors.card)
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(if (contact.starred) "Starred" else "Contact", color = if (contact.starred) colors.red else colors.textFaint)
                    Spacer(Modifier.weight(1f))
                    Label("No. ${contact.id.toString().padStart(4, '0')}")
                }
                Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    DotPortrait(contact.initials, photo, size = 220.dp)
                }
                Text(contact.name, style = C.type.display, color = colors.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                val spec = listOfNotNull(detail.title, detail.organization).joinToString(" / ")
                if (spec.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Label(spec, color = colors.textDim)
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CallPill("Call", { phone?.let { ContactActions.call(context, it) } }, Modifier.weight(1f), enabled = phone != null)
                    RoundButton(CIcons.Message, "Message", { phone?.let { ContactActions.message(context, it) } }, size = 56.dp, background = colors.cardHigh, enabled = phone != null)
                    RoundButton(CIcons.Mail, "Email", { email?.let { ContactActions.email(context, it) } }, size = 56.dp, background = colors.cardHigh, enabled = email != null)
                }
            }
        }

        if (detail.phones.isNotEmpty()) item(key = "phones") {
            InfoCard("Phone", detail.phones, CIcons.Call, onClick = { ContactActions.call(context, it.value) }, trailing = CIcons.Message to { v: LabeledValue -> ContactActions.message(context, v.value) })
        }
        if (detail.emails.isNotEmpty()) item(key = "emails") {
            InfoCard("Email", detail.emails, CIcons.Mail, onClick = { ContactActions.email(context, it.value) })
        }
        if (detail.addresses.isNotEmpty()) item(key = "addresses") {
            InfoCard("Address", detail.addresses, CIcons.Pin, onClick = { ContactActions.map(context, it.value) })
        }
        val about = buildList {
            detail.birthday?.let { add(LabeledValue("Birthday", it)) }
            detail.note?.let { add(LabeledValue("Note", it)) }
        }
        if (about.isNotEmpty()) item(key = "about") { InfoCard("About", about, null, onClick = null) }

        item(key = "foot") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 20.dp, start = C.gutter, end = C.gutter),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                OutlinePill("Share", { ContactActions.share(context, contact) }, icon = CIcons.Share)
                OutlinePill("Edit", { ContactActions.edit(context, contact) }, icon = CIcons.Edit)
            }
        }
    }
}

/** A titled card of values: mono label above each value, dotted rules between. */
@Composable
private fun InfoCard(
    title: String,
    values: List<LabeledValue>,
    icon: ImageVector?,
    onClick: ((LabeledValue) -> Unit)?,
    trailing: Pair<ImageVector, (LabeledValue) -> Unit>? = null,
) {
    val colors = C.colors
    Column(
        Modifier
            .padding(start = C.gutter, end = C.gutter, top = 10.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(C.cardRadius))
            .background(colors.card)
            .padding(vertical = 8.dp),
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(colors.text))
            Spacer(Modifier.width(8.dp))
            Label(title, color = colors.text)
        }
        values.forEachIndexed { i, v ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(if (onClick != null) Modifier.clickable { onClick(v) } else Modifier)
                    .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Label(v.label)
                    Spacer(Modifier.height(4.dp))
                    Text(v.value, style = C.type.body, color = colors.text)
                }
                if (trailing != null) {
                    RoundButton(trailing.first, "Message ${v.value}", { trailing.second(v) }, size = 40.dp, background = colors.cardHigh)
                } else if (icon != null) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = colors.textFaint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (i < values.lastIndex) DotLine(Modifier.padding(horizontal = 20.dp))
        }
    }
}
