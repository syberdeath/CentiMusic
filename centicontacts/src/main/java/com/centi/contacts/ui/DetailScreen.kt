package com.centi.contacts.ui

import androidx.compose.ui.graphics.asImageBitmap
import com.centi.contacts.data.AvatarStyle
import com.centi.contacts.ui.components.rememberContactPhoto
import com.centi.contacts.ui.components.LocalSettings
import com.centi.kit.components.rememberSceneTime
import com.centi.kit.components.ThemePortrait
import com.centi.kit.theme.Scene
import com.centi.kit.components.ArcRing
import com.centi.kit.components.glow
import com.centi.kit.components.LocalArcMotion
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centi.contacts.data.Birthday
import com.centi.contacts.data.ContactDetail
import com.centi.contacts.data.LabeledValue
import com.centi.kit.components.CardDivider
import com.centi.kit.components.CircleIcon
import com.centi.kit.components.EmptyState
import com.centi.kit.components.GroupLabel
import com.centi.kit.components.Kicker
import com.centi.kit.components.NmIconButton
import com.centi.contacts.ui.components.PersonPicture
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.TopBar
import com.centi.kit.components.mechanicalBorder
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** One person: big halftone portrait, the quick actions, then every number, email and address. */
@Composable
fun DetailScreen(id: Long, vm: ContactsViewModel, nav: Nav) {
    val flow = remember(id) { vm.detail(id) }
    val state by flow.collectAsState(DetailState.Loading)
    Column(Modifier.fillMaxSize()) {
        when (val s = state) {
            DetailState.Loading -> {
                TopBar(nav.back)
                LoadingState("Opening")
            }
            DetailState.Missing -> {
                TopBar(nav.back)
                EmptyState("Contact not found", "It may have been deleted or merged.")
            }
            is DetailState.Loaded -> DetailBody(s.detail, vm, nav)
        }
    }
}

@Composable
private fun DetailBody(detail: ContactDetail, vm: ContactsViewModel, nav: Nav) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val call = LocalCall.current
    val tick = rememberTick()
    val contact = detail.contact
    val primary = detail.phones.firstOrNull()?.value
    val email = detail.emails.firstOrNull()?.value

    TopBar(nav.back) {
        NmIconButton(
            if (contact.starred) DialIcons.StarFilled else DialIcons.Star,
            if (contact.starred) "Remove from favourites" else "Add to favourites",
            {
                tick()
                vm.setStarred(contact.id, !contact.starred) { ok ->
                    if (!ok) Toast.makeText(context, "Couldn't update favourites", Toast.LENGTH_SHORT).show()
                }
            },
            tint = if (contact.starred) colors.accent else colors.textPrimary,
        )
        NmIconButton(DialIcons.Edit, "Edit", { nav.open(Page.Edit(contact.id)) })
        NmIconButton(DialIcons.Share, "Share", { ContactActions.share(context, contact) })
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = Spacing.xxxl),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(Spacing.s))
            // The portrait inside the arc ring in JARVIS, and with the theme's own pulse elsewhere.
            if (colors.scene != Scene.SUITE) {
                val photo = if (LocalSettings.current.avatarStyle == AvatarStyle.PHOTO) rememberContactPhoto(detail.photoUri ?: contact.photoThumbUri) else null
                val image = remember(photo) { photo?.asImageBitmap() }
                val time = rememberSceneTime()
                ThemePortrait(image, 236.dp, time = { time.floatValue }, energy = { 0.25f })
            } else Box(contentAlignment = Alignment.Center) {
                ArcRing(236.dp, animate = LocalArcMotion.current)
                PersonPicture(detail.photoUri ?: contact.photoThumbUri, 132.dp, accentDot = true)
            }
            Spacer(Modifier.height(Spacing.xl))
            val kicker = listOfNotNull(detail.title, detail.organization).joinToString("  ·  ").ifBlank { "Contact" }
            Kicker(kicker, color = colors.gold)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                contact.name,
                style = NmTheme.type.callerName.copy(fontSize = 34.sp, lineHeight = 40.sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (primary != null) {
                Spacer(Modifier.height(Spacing.xs))
                Text(primary, style = NmTheme.type.body, color = colors.textSecondary)
            }
            Spacer(Modifier.height(Spacing.xl))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                QuickAction(DialIcons.PhoneOutline, "Call", Modifier.weight(1f), primary = true, enabled = primary != null) {
                    primary?.let(call)
                }
                QuickAction(DialIcons.Message, "Message", Modifier.weight(1f), enabled = primary != null) {
                    primary?.let { ContactActions.message(context, it) }
                }
                QuickAction(DialIcons.Mail, "Email", Modifier.weight(1f), enabled = email != null) {
                    email?.let { ContactActions.email(context, it) }
                }
                QuickAction(DialIcons.Edit, "Edit", Modifier.weight(1f)) { nav.open(Page.Edit(contact.id)) }
            }
        }

        if (detail.phones.isNotEmpty()) {
            GroupLabel("Phone")
            Section(detail.phones, DialIcons.PhoneOutline, onClick = { call(it.value) }) { v ->
                NmIconButton(DialIcons.Message, "Message ${v.value}", { ContactActions.message(context, v.value) }, iconSize = 20.dp)
            }
        }
        if (detail.emails.isNotEmpty()) {
            GroupLabel("Email")
            Section(detail.emails, DialIcons.Mail, onClick = { ContactActions.email(context, it.value) })
        }
        if (detail.addresses.isNotEmpty()) {
            GroupLabel("Address")
            Section(detail.addresses, DialIcons.Pin, onClick = { ContactActions.map(context, it.value) })
        }
        val about = buildList {
            detail.organization?.let { add(Triple(DialIcons.Work, "Work", listOfNotNull(detail.title, it).joinToString(", "))) }
            detail.birthday?.let { add(Triple(DialIcons.Cake, "Birthday", Birthday.parse(it)?.label ?: it)) }
            detail.note?.takeIf { it.isNotBlank() }?.let { add(Triple(DialIcons.Note, "Note", it)) }
        }
        if (about.isNotEmpty()) {
            GroupLabel("About")
            SettingsCard {
                about.forEachIndexed { i, (icon, label, value) ->
                    if (i > 0) CardDivider()
                    InfoRow(icon, value, label, onClick = null)
                }
            }
        }
    }
}

@Composable
private fun Section(
    values: List<LabeledValue>,
    icon: ImageVector,
    onClick: (LabeledValue) -> Unit,
    trailing: (@Composable (LabeledValue) -> Unit)? = null,
) {
    SettingsCard {
        values.forEachIndexed { i, v ->
            if (i > 0) CardDivider()
            val row: (@Composable () -> Unit)? = if (trailing != null) {
                { trailing(v) }
            } else {
                null
            }
            InfoRow(icon, v.value, v.label, onClick = { onClick(v) }, trailing = row)
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = Spacing.l, end = Spacing.s, top = Spacing.m, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(icon, size = 40.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(value, style = NmTheme.type.title, color = colors.textPrimary)
            Spacer(Modifier.height(Spacing.xxs))
            Kicker(label)
        }
        trailing?.invoke()
    }
}

/** A round icon with a small dot-font label under it, for a row of actions (from CentiDial). */
@Composable
fun QuickAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = NmTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val strong = primary && enabled
        Box(
            Modifier
                .size(52.dp)
                .then(if (strong) Modifier.glow(colors.accent, 18.dp, 0.5f) else Modifier.mechanicalBorder(CircleShape))
                .clip(CircleShape)
                .background(if (strong) colors.inverse else colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, null,
                tint = when {
                    strong -> colors.onInverse
                    enabled -> colors.accent
                    else -> colors.textTertiary
                },
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            label.uppercase(),
            style = NmTheme.type.dotCaption.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = if (enabled) colors.textSecondary else colors.textTertiary,
            maxLines = 1,
        )
    }
}
