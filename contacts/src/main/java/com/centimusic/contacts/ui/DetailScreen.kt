package com.centimusic.contacts.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.contacts.data.ContactDetail
import com.centimusic.contacts.data.LabeledValue

@Composable
fun DetailScreen(id: Long, vm: ContactsViewModel, onBack: () -> Unit) {
    val flow = remember(id) { vm.detail(id) }
    val state by flow.collectAsStateWithLifecycle(initialValue = DetailState.Loading)
    when (val s = state) {
        DetailState.Loading -> Column(Modifier.fillMaxSize()) {
            TopBar(onBack)
            LoadingState("Opening contact")
        }
        DetailState.Missing -> Column(Modifier.fillMaxSize()) {
            TopBar(onBack)
            EmptyState("Contact not found", "It may have been deleted or merged.")
        }
        is DetailState.Loaded -> DetailContent(s.detail, vm, onBack)
    }
}

@Composable
private fun DetailContent(detail: ContactDetail, vm: ContactsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val haptics = rememberHaptics()
    val contact = detail.contact
    val primaryPhone = detail.phones.firstOrNull()?.value
    val primaryEmail = detail.emails.firstOrNull()?.value

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.xxxl),
    ) {
        item(key = "header") {
            Box(Modifier.fillMaxWidth()) {
                // Dotted backdrop fading into the page, like CentiMusic's album header.
                Box(
                    Modifier
                        .matchParentSize()
                        .dotGrid(colors.textPrimary, spacing = 14.dp, alpha = 0.12f),
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Brush.verticalGradient(listOf(colors.background.copy(alpha = 0.2f), colors.background.copy(alpha = 0.85f), colors.background))),
                )
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    TopBar(onBack) {
                        NmIconButton(
                            if (contact.starred) ContactIcons.StarFilled else ContactIcons.Star,
                            if (contact.starred) "Remove from favourites" else "Add to favourites",
                            onClick = {
                                haptics.confirm()
                                vm.setStarred(contact.id, !contact.starred) { ok ->
                                    if (!ok) Toast.makeText(context, "Couldn't update favourites", Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                        NmIconButton(ContactIcons.Share, "Share contact", { ContactActions.share(context, contact) })
                        NmIconButton(NmIcons.Edit, "Edit contact", { ContactActions.edit(context, contact) })
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Avatar(contact.name, contact.initials, detail.photoUri ?: contact.photoThumbUri, 136.dp)
                    Spacer(Modifier.height(Spacing.xl))
                    val kicker = listOfNotNull(detail.title, detail.organization).joinToString("  ·  ").ifEmpty { "CONTACT" }
                    Text(
                        kicker.uppercase(),
                        style = NmTheme.type.dotCaption,
                        color = colors.textTertiary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = Spacing.gutter),
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        contact.name,
                        style = NmTheme.type.screenTitle,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = Spacing.gutter),
                    )
                    if (primaryPhone != null) {
                        Spacer(Modifier.height(Spacing.xs))
                        Text(primaryPhone, style = NmTheme.type.title, color = colors.textSecondary)
                    }
                    Spacer(Modifier.height(Spacing.xl))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xxl), verticalAlignment = Alignment.Top) {
                        LabeledDisc(ContactIcons.Message, "Text", enabled = primaryPhone != null) {
                            primaryPhone?.let { ContactActions.message(context, it) }
                        }
                        LabeledDisc(ContactIcons.CallFilled, "Call", primary = true, size = 64.dp, enabled = primaryPhone != null) {
                            primaryPhone?.let { ContactActions.call(context, it) }
                        }
                        LabeledDisc(ContactIcons.Mail, "Email", enabled = primaryEmail != null) {
                            primaryEmail?.let { ContactActions.email(context, it) }
                        }
                    }
                    Spacer(Modifier.height(Spacing.xl))
                }
            }
        }

        var n = 0
        if (detail.phones.isNotEmpty()) {
            section(++n, "Phone", detail.phones, ContactIcons.Call,
                onClick = { ContactActions.call(context, it.value) },
                trailing = ContactIcons.Message to { v: LabeledValue -> ContactActions.message(context, v.value) })
        }
        if (detail.emails.isNotEmpty()) {
            section(++n, "Email", detail.emails, ContactIcons.Mail, onClick = { ContactActions.email(context, it.value) })
        }
        if (detail.addresses.isNotEmpty()) {
            section(++n, "Address", detail.addresses, ContactIcons.Pin, onClick = { ContactActions.map(context, it.value) })
        }
        val about = buildList {
            detail.organization?.let { add(LabeledValue(detail.title ?: "Company", it)) }
            detail.birthday?.let { add(LabeledValue("Birthday", it)) }
            detail.note?.let { add(LabeledValue("Note", it)) }
        }
        if (about.isNotEmpty()) {
            section(++n, "About", about, null, onClick = null)
        }
        item(key = "footer") {
            Spacer(Modifier.height(Spacing.xxl))
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.gutter),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
            ) {
                PillButton("Edit", { ContactActions.edit(context, contact) }, icon = NmIcons.Edit)
                PillButton("Share", { ContactActions.share(context, contact) }, icon = ContactIcons.Share)
            }
        }
    }
}

private fun LazyListScope.section(
    number: Int,
    title: String,
    values: List<LabeledValue>,
    icon: ImageVector?,
    onClick: ((LabeledValue) -> Unit)?,
    trailing: Pair<ImageVector, (LabeledValue) -> Unit>? = null,
) {
    item(key = "s-$title") {
        Spacer(Modifier.height(Spacing.l))
        SectionHeader(title, number = number)
        Spacer(Modifier.height(Spacing.xs))
    }
    items(values, key = { "$title-${it.label}-${it.value}" }) { v ->
        DetailRow(v, icon, onClick?.let { f -> { f(v) } }, trailing?.let { (i, action) -> i to { action(v) } })
    }
}

@Composable
private fun DetailRow(value: LabeledValue, icon: ImageVector?, onClick: (() -> Unit)?, trailing: Pair<ImageVector, () -> Unit>?) {
    val colors = NmTheme.colors
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(start = Spacing.gutter, end = Spacing.xs, top = Spacing.m, bottom = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.l))
            }
            Column(Modifier.weight(1f)) {
                Text(value.value, style = NmTheme.type.title, color = colors.textPrimary)
                Spacer(Modifier.height(Spacing.xxs))
                Text(value.label.uppercase(), style = NmTheme.type.dotCaption, color = colors.textTertiary)
            }
            if (trailing != null) {
                NmIconButton(trailing.first, "Text ${value.value}", trailing.second, tint = colors.textSecondary, iconSize = 20.dp)
            } else {
                Spacer(Modifier.width(Spacing.l))
            }
        }
        NmDivider(Modifier.padding(end = Spacing.gutter), startIndent = Spacing.gutter)
    }
}

@Composable
private fun LabeledDisc(
    icon: ImageVector,
    label: String,
    primary: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 52.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(64.dp), contentAlignment = Alignment.Center) {
            ActionDisc(icon, label, onClick, size = size, primary = primary, enabled = enabled)
        }
        Spacer(Modifier.height(Spacing.s))
        Text(label.uppercase(), style = NmTheme.type.dotCaption, color = if (enabled) NmTheme.colors.textSecondary else NmTheme.colors.textTertiary)
    }
}
