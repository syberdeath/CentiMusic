package com.centidial.ui.contact

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centidial.call.Telephony
import com.centidial.data.ContactDetail
import com.centidial.data.ContactEditor
import com.centidial.data.EditablePhoneTypes
import com.centidial.data.PhoneEntry
import com.centidial.data.PhoneText
import com.centidial.data.RecentCall
import com.centidial.data.hasPermission
import com.centidial.data.phoneTypeLabel
import com.centidial.data.viewContactIntent
import com.centidial.ui.components.CardDivider
import com.centidial.ui.components.ChoiceDialog
import com.centidial.ui.components.ConfirmDialog
import com.centidial.ui.components.PersonPicture
import com.centidial.ui.components.EmptyState
import com.centidial.ui.components.GroupLabel
import com.centidial.ui.components.Kicker
import com.centidial.ui.components.NavigationRow
import com.centidial.ui.components.NmIconButton
import com.centidial.ui.components.PillButton
import com.centidial.ui.components.SettingsCard
import com.centidial.ui.components.TopBar
import com.centidial.ui.components.rememberContactPhoto
import com.centidial.ui.home.DialerActions
import com.centidial.ui.home.Screen
import com.centidial.ui.home.kindIcon
import com.centidial.ui.home.kindLabel
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.NmTheme
import com.centidial.ui.theme.Spacing
import kotlinx.coroutines.launch

/** Asks for WRITE_CONTACTS when needed, then runs the action. */
@Composable
private fun rememberWriteGuard(): (() -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pending
        pending = null
        if (granted) {
            action?.invoke()
        } else {
            Toast.makeText(context, "Allow contacts access to edit contacts", Toast.LENGTH_SHORT).show()
        }
    }
    return { action ->
        if (context.hasPermission(Manifest.permission.WRITE_CONTACTS)) {
            action()
        } else {
            pending = action
            launcher.launch(Manifest.permission.WRITE_CONTACTS)
        }
    }
}

// ---- Contact page ----

@Composable
fun ContactScreen(contactId: Long, recents: List<RecentCall>, actions: DialerActions, preview: ContactDetail? = null) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val scope = rememberCoroutineScope()
    val editor = remember { ContactEditor(context.applicationContext) }
    val guard = rememberWriteGuard()
    var version by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf(preview) }
    var missing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(contactId, version) {
        if (preview != null && version == 0) return@LaunchedEffect
        val loaded = editor.load(contactId)
        detail = loaded
        missing = loaded == null
    }

    val contact = detail
    if (contact == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar(onBack = actions.back)
            if (missing) EmptyState("Contact not found", "It may have been deleted.")
        }
        return
    }
    val photo = rememberContactPhoto(contact.photoUri)
    val history = remember(recents, contact) {
        val numbers = contact.phones.map { PhoneText.normalize(it.number).takeLast(9) }.toSet()
        recents.filter { PhoneText.normalize(it.number).takeLast(9) in numbers }.take(6)
    }
    val is24 = android.text.format.DateFormat.is24HourFormat(context)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xxxl)) {
        item {
            TopBar(onBack = actions.back) {
                NmIconButton(
                    if (contact.starred) DialIcons.StarFilled else DialIcons.Star,
                    if (contact.starred) "Remove from favourites" else "Add to favourites",
                    {
                        guard {
                            scope.launch {
                                if (editor.setStarred(contact.id, !contact.starred)) {
                                    version++
                                    actions.reload()
                                }
                            }
                        }
                    },
                    tint = if (contact.starred) colors.accent else colors.textPrimary,
                )
                NmIconButton(DialIcons.Edit, "Edit contact", { actions.open(Screen.Edit(contact.id)) })
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(Spacing.s))
                Box(
                    Modifier
                        .size(168.dp)
                        .border(1.5.dp, colors.divider, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    PersonPicture(photo = photo, size = 156.dp, resolution = 29, accentDot = contact.starred)
                }
                Spacer(Modifier.height(Spacing.xl))
                Kicker(if (contact.starred) "Favourite" else "Contact", color = colors.textTertiary)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    contact.name.ifBlank { "No name" },
                    style = NmTheme.type.screenTitle,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Spacing.gutter),
                )
                Spacer(Modifier.height(Spacing.xl))
                val primary = contact.phones.firstOrNull()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                    ActionCircle(DialIcons.Message, "Message", enabled = primary != null) {
                        primary?.let { Telephony.message(context, it.number) }
                    }
                    ActionCircle(DialIcons.Phone, "Call", big = true, enabled = primary != null) {
                        primary?.let { actions.call(it.number) }
                    }
                    ActionCircle(DialIcons.Edit, "Edit") { actions.open(Screen.Edit(contact.id)) }
                }
            }
        }

        item {
            GroupLabel("Phone")
            SettingsCard {
                if (contact.phones.isEmpty()) {
                    NavigationRow(DialIcons.Plus, "Add a number", { actions.open(Screen.Edit(contact.id)) })
                }
                contact.phones.forEachIndexed { i, phone ->
                    if (i > 0) CardDivider()
                    NumberRow(
                        phone = phone,
                        formatted = actions.formatter.format(phone.number),
                        onCall = { actions.call(phone.number) },
                        onMessage = { Telephony.message(context, phone.number) },
                    )
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                GroupLabel("Recent calls")
                SettingsCard {
                    history.forEachIndexed { i, call ->
                        if (i > 0) CardDivider()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.gutter, vertical = Spacing.m),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    kindIcon(call.kind), null,
                                    tint = if (call.kind == com.centidial.data.CallKind.Missed) colors.accent else colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(Spacing.l))
                            Column(Modifier.weight(1f)) {
                                Text(kindLabel(call.kind), style = NmTheme.type.title, color = colors.textPrimary)
                                Text(
                                    PhoneText.whenLabel(call.date, System.currentTimeMillis(), is24Hour = is24),
                                    style = NmTheme.type.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            if (call.durationSeconds > 0) {
                                Text(PhoneText.shortDuration(call.durationSeconds), style = NmTheme.type.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        item {
            GroupLabel("More")
            SettingsCard {
                NavigationRow(DialIcons.Share, "Share contact", {
                    val lookup = contact.lookupKey ?: return@NavigationRow
                    val vcard = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_VCARD_URI, lookup)
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND)
                                    .setType(ContactsContract.Contacts.CONTENT_VCARD_TYPE)
                                    .putExtra(Intent.EXTRA_STREAM, vcard)
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                "Share contact",
                            ),
                        )
                    }
                }, showChevron = false)
                CardDivider()
                NavigationRow(DialIcons.Person, "Open in Contacts app", {
                    runCatching { context.startActivity(viewContactIntent(contact.id, contact.lookupKey)) }
                }, subtitle = "Email, address, birthday and more")
                CardDivider()
                NavigationRow(
                    DialIcons.Trash, "Delete contact", { guard { confirmDelete = true } },
                    showChevron = false, iconTint = colors.accent,
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ${contact.name.ifBlank { "contact" }}?",
            message = "This removes the contact from this phone and its synced accounts.",
            confirm = "Delete",
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    if (editor.delete(contact.id)) {
                        actions.reload()
                        actions.back()
                    }
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun ActionCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    big: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = NmTheme.colors
    val size = if (big) 68.dp else 52.dp
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (big) colors.inverse else colors.surfaceHigh)
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, label,
                tint = (if (big) colors.onInverse else colors.textPrimary).copy(alpha = if (enabled) 1f else 0.3f),
                modifier = Modifier.size(size * 0.4f),
            )
        }
        Spacer(Modifier.height(Spacing.s))
        Text(label, style = NmTheme.type.caption.copy(fontSize = NmTheme.type.caption.fontSize * 1.1f), color = colors.textSecondary)
    }
}

@Composable
private fun NumberRow(phone: PhoneEntry, formatted: String, onCall: () -> Unit, onMessage: () -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onCall)
            .padding(start = Spacing.gutter, end = Spacing.m, top = Spacing.m, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(formatted, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1)
            Spacer(Modifier.height(Spacing.xxs))
            Text(phone.label.uppercase(), style = NmTheme.type.dotCaption, color = colors.textTertiary)
        }
        NmIconButton(DialIcons.Message, "Message $formatted", onMessage, tint = colors.textSecondary, iconSize = 20.dp)
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surfaceHigh)
                .clickable(role = Role.Button, onClickLabel = "Call $formatted", onClick = onCall),
            contentAlignment = Alignment.Center,
        ) {
            Icon(DialIcons.PhoneOutline, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

// ---- Edit / new contact ----

private class EditablePhone(val dataId: Long?, number: String, type: Int) {
    var number by mutableStateOf(number)
    var type by mutableIntStateOf(type)
}

@Composable
fun EditContactScreen(contactId: Long?, prefillNumber: String, actions: DialerActions) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val scope = rememberCoroutineScope()
    val editor = remember { ContactEditor(context.applicationContext) }
    val guard = rememberWriteGuard()
    var original by remember { mutableStateOf<ContactDetail?>(null) }
    var ready by remember { mutableStateOf(contactId == null) }
    var name by remember { mutableStateOf("") }
    val phones = remember { mutableStateListOf<EditablePhone>() }
    var typePickerFor by remember { mutableStateOf<EditablePhone?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(contactId) {
        if (contactId != null) {
            val loaded = editor.load(contactId)
            original = loaded
            name = loaded?.name.orEmpty()
            phones.clear()
            loaded?.phones?.forEach { phones += EditablePhone(it.dataId, it.number, it.type) }
            if (phones.isEmpty()) phones += EditablePhone(null, "", EditablePhoneTypes.first().first)
            ready = true
        } else if (phones.isEmpty()) {
            phones += EditablePhone(null, prefillNumber, EditablePhoneTypes.first().first)
        }
    }

    val canSave = ready && !saving && (name.isNotBlank() || phones.any { it.number.isNotBlank() })
    val save = {
        guard {
            saving = true
            scope.launch {
                val id = editor.save(
                    original,
                    name.trim(),
                    phones.map { PhoneEntry(it.dataId, it.number.trim(), it.type, phoneTypeLabel(it.type)) },
                )
                saving = false
                if (id != null) {
                    actions.reload()
                    actions.back()
                    if (contactId == null) actions.open(Screen.ContactPage(id))
                } else {
                    Toast.makeText(context, "Couldn't save the contact", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        TopBar(onBack = actions.back, title = if (contactId == null) "New contact" else "Edit contact") {
            PillButton("Save", { if (canSave) save() }, filled = canSave, modifier = Modifier.padding(end = Spacing.s))
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = Spacing.xxxl)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(Spacing.l))
                    val photo = rememberContactPhoto(original?.photoUri)
                    Box(
                        Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(colors.surface),
                        contentAlignment = Alignment.Center,
                    ) { PersonPicture(photo = photo, size = 120.dp, resolution = 25) }
                    Spacer(Modifier.height(Spacing.s))
                }
            }
            item {
                GroupLabel("Name")
                Field(
                    value = name,
                    onChange = { name = it },
                    placeholder = "Full name",
                    keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.padding(horizontal = Spacing.l),
                )
            }
            item { GroupLabel("Phone") }
            phones.forEachIndexed { index, phone ->
                item(key = "phone-$index-${phone.dataId}") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = Spacing.l, end = Spacing.xs, bottom = Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .height(52.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.surfaceHigh)
                                .clickable { typePickerFor = phone }
                                .padding(horizontal = Spacing.m),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(phoneTypeLabel(phone.type).uppercase(), style = NmTheme.type.dotCaption, color = colors.textPrimary)
                        }
                        Spacer(Modifier.width(Spacing.s))
                        Field(
                            value = phone.number,
                            onChange = { phone.number = it },
                            placeholder = "Phone number",
                            keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                            modifier = Modifier.weight(1f),
                        )
                        NmIconButton(DialIcons.Close, "Remove number", { phones.remove(phone) }, tint = colors.textSecondary, iconSize = 20.dp)
                    }
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s)) {
                    PillButton("Add number", { phones += EditablePhone(null, "", EditablePhoneTypes.first().first) }, icon = DialIcons.Plus)
                }
            }
            if (contactId != null) {
                item {
                    Text(
                        "Email, address and other details can be edited in your Contacts app.",
                        style = NmTheme.type.caption,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.l),
                    )
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }

    typePickerFor?.let { target ->
        ChoiceDialog(
            title = "Label",
            options = EditablePhoneTypes.map { it.first },
            selected = target.type,
            label = ::phoneTypeLabel,
            onSelect = {
                target.type = it
                typePickerFor = null
            },
            onDismiss = { typePickerFor = null },
        )
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboard: KeyboardOptions,
    modifier: Modifier = Modifier,
) {
    val colors = NmTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = keyboard,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .padding(horizontal = Spacing.l),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = NmTheme.type.title, color = colors.textTertiary)
                inner()
            }
        },
    )
}
