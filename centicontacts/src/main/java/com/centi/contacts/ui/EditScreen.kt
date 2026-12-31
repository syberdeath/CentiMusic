package com.centi.contacts.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Resources
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.centi.contacts.data.Birthday
import com.centi.contacts.data.ContactAccount
import com.centi.contacts.data.ContactDraft
import com.centi.contacts.data.DraftField
import com.centi.contacts.ui.components.PersonPicture
import com.centi.kit.components.CardDivider
import com.centi.kit.components.ChoiceDialog
import com.centi.kit.components.ConfirmDialog
import com.centi.kit.components.EmptyState
import com.centi.kit.components.GroupLabel
import com.centi.kit.components.NavigationRow
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.PillButton
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.TopBar
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** The kinds of phone, email and address the editor offers, by Android's own type numbers and names. */
private enum class Kind(val types: List<Int>, val add: String, val hint: String, val icon: ImageVector) {
    PHONE(listOf(Phone.TYPE_MOBILE, Phone.TYPE_HOME, Phone.TYPE_WORK, Phone.TYPE_MAIN, Phone.TYPE_OTHER), "Add phone", "Phone number", DialIcons.PhoneOutline),
    EMAIL(listOf(Email.TYPE_HOME, Email.TYPE_WORK, Email.TYPE_MOBILE, Email.TYPE_OTHER), "Add email", "Email address", DialIcons.Mail),
    ADDRESS(listOf(StructuredPostal.TYPE_HOME, StructuredPostal.TYPE_WORK, StructuredPostal.TYPE_OTHER), "Add address", "Address", DialIcons.Pin);

    fun label(type: Int, custom: String?): String {
        val res = Resources.getSystem()
        return when (this) {
            PHONE -> Phone.getTypeLabel(res, type, custom)
            EMAIL -> Email.getTypeLabel(res, type, custom)
            ADDRESS -> StructuredPostal.getTypeLabel(res, type, custom)
        }.toString()
    }
}

/** Makes or changes a contact on this phone. */
@Composable
fun EditScreen(page: Page.Edit, vm: ContactsViewModel, nav: Nav) {
    val context = LocalContext.current
    LaunchedEffect(page) { vm.startEditing(page) }
    val state = vm.editing?.takeIf { it.page === page }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val leave = { if (state?.changed == true) confirmLeave = true else nav.back() }
    val save = {
        vm.saveEditing { id -> if (id != null) nav.saved(id) else Toast.makeText(context, "Couldn't save the contact", Toast.LENGTH_LONG).show() }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save() else Toast.makeText(context, "Allow contacts access to save", Toast.LENGTH_LONG).show()
    }
    BackHandler { leave() }

    when {
        state == null || state.loading -> Column(Modifier.fillMaxSize()) { TopBar(nav.back); LoadingState("Opening") }
        state.missing -> Column(Modifier.fillMaxSize()) { TopBar(nav.back); EmptyState("Contact not found", "It may have been deleted or merged.") }
        else -> EditForm(
            state,
            onChange = vm::changeDraft,
            onAccount = vm::chooseAccount,
            onBack = leave,
            onSave = {
                when {
                    !state.draft.hasContent -> Toast.makeText(context, "Enter a name or number first", Toast.LENGTH_SHORT).show()
                    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED -> save()
                    else -> permission.launch(Manifest.permission.WRITE_CONTACTS)
                }
            },
            onDelete = { confirmDelete = true },
        )
    }

    if (confirmLeave) {
        ConfirmDialog("Discard changes?", "What you typed won't be saved.", "Discard", { confirmLeave = false; nav.back() }, { confirmLeave = false })
    }
    if (confirmDelete) {
        ConfirmDialog(
            "Delete contact?", "This removes the contact from your phone and from the account it is saved in.", "Delete",
            {
                confirmDelete = false
                vm.deleteEditing { ok -> if (ok) nav.deleted() else Toast.makeText(context, "Couldn't delete the contact", Toast.LENGTH_LONG).show() }
            },
            { confirmDelete = false },
        )
    }
}

@Composable
internal fun EditForm(
    state: EditingState,
    onChange: (ContactDraft) -> Unit,
    onAccount: (ContactAccount) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    val draft = state.draft
    val isNew = state.source.contactId == null
    val firstField = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (isNew && draft.first.isBlank()) runCatching { firstField.requestFocus() } }
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(onBack, title = if (isNew) "New contact" else "Edit contact") {
            PillButton(if (state.saving) "Saving" else "Save", { if (!state.saving) onSave() }, Modifier.padding(end = Spacing.m), accent = true)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Spacing.xxxl),
        ) {
            if (!isNew) {
                Box(Modifier.fillMaxWidth().padding(top = Spacing.m), contentAlignment = Alignment.Center) { PersonPicture(state.source.photoUri, 88.dp) }
            }
            GroupLabel("Name")
            SettingsCard {
                Line(DialIcons.Person) { Field(draft.first, "First name", words, Modifier.weight(1f).focusRequester(firstField)) { onChange(draft.copy(first = it)) } }
                CardDivider()
                Line(null) { Field(draft.last, "Last name", words, Modifier.weight(1f)) { onChange(draft.copy(last = it)) } }
            }
            Fields("Phone", Kind.PHONE, draft.phones, KeyboardOptions(keyboardType = KeyboardType.Phone)) { onChange(draft.copy(phones = it)) }
            Fields("Email", Kind.EMAIL, draft.emails, KeyboardOptions(keyboardType = KeyboardType.Email)) { onChange(draft.copy(emails = it)) }
            GroupLabel("Work")
            SettingsCard {
                Line(DialIcons.Work) { Field(draft.company, "Company", words, Modifier.weight(1f)) { onChange(draft.copy(company = it)) } }
                CardDivider()
                Line(null) { Field(draft.title, "Job title", words, Modifier.weight(1f)) { onChange(draft.copy(title = it)) } }
            }
            Fields("Address", Kind.ADDRESS, draft.addresses, KeyboardOptions(capitalization = KeyboardCapitalization.Words), singleLine = false) { onChange(draft.copy(addresses = it)) }
            GroupLabel("Birthday")
            SettingsCard {
                var picking by remember { mutableStateOf(false) }
                val date = Birthday.parse(draft.birthday)
                NavigationRow(
                    DialIcons.Cake, date?.label ?: draft.birthday.ifBlank { "Add birthday" }, { picking = true }, showChevron = false,
                )
                if (picking) BirthdayDialog(date, { picking = false; onChange(draft.copy(birthday = it?.stored.orEmpty())) }, { picking = false })
            }
            GroupLabel("Note")
            SettingsCard {
                Line(DialIcons.Note) {
                    Field(draft.note, "Note", KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), Modifier.weight(1f), singleLine = false) { onChange(draft.copy(note = it)) }
                }
            }
            // A new entry needs a place; an existing one stays where it is.
            if (state.source.rawId == null && state.accounts.size > 1) {
                var choosing by remember { mutableStateOf(false) }
                GroupLabel("Save to")
                SettingsCard { NavigationRow(DialIcons.Account, state.account.label, { choosing = true }) }
                if (choosing) {
                    ChoiceDialog("Save to", state.accounts, state.account, { it.label }, { choosing = false; onAccount(it) }, { choosing = false })
                }
            }
            if (!isNew) {
                GroupLabel("Contact")
                SettingsCard { NavigationRow(DialIcons.Trash, "Delete contact", onDelete, showChevron = false) }
            }
        }
    }
}

/** A list of phones, emails or addresses: a type to tap, the value, and a button to take it away. */
@Composable
private fun Fields(
    title: String, kind: Kind, fields: List<DraftField>, keyboard: KeyboardOptions, singleLine: Boolean = true, onChange: (List<DraftField>) -> Unit,
) {
    val colors = NmTheme.colors
    var choosing by remember { mutableStateOf<DraftField?>(null) }
    GroupLabel(title)
    SettingsCard {
        fields.forEachIndexed { i, field ->
            key(field.key) {
                val label = kind.label(field.type, field.label)
                Line(if (i == 0) kind.icon else null) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "$label  ▾",
                            style = NmTheme.type.bodySmall,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClickLabel = "Change type") { choosing = field }
                                .padding(top = Spacing.s, bottom = Spacing.xs, end = Spacing.l),
                        )
                        Field(field.value, kind.hint, keyboard, Modifier.fillMaxWidth(), singleLine) { v ->
                            onChange(fields.map { if (it.key == field.key) it.copy(value = v) else it })
                        }
                    }
                    NmIconButton(
                        DialIcons.Close, "Remove ${field.value.ifBlank { kind.hint }}", { onChange(fields.filter { it.key != field.key }) },
                        tint = colors.textSecondary, iconSize = 18.dp,
                    )
                }
            }
            CardDivider()
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    onChange(fields + DraftField((fields.maxOfOrNull { it.key } ?: NEW_KEYS).coerceAtLeast(NEW_KEYS) + 1, "", kind.types.first()))
                }
                .heightIn(min = 56.dp)
                .padding(horizontal = Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Icon(DialIcons.Plus, null, tint = colors.accent, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(Spacing.l))
            Text(kind.add, style = NmTheme.type.title, color = colors.accent)
        }
    }
    choosing?.let { field ->
        ChoiceDialog(
            "Type", kind.types, field.type, { kind.label(it, null) },
            onSelect = { t ->
                choosing = null
                onChange(fields.map { if (it.key == field.key) it.copy(type = t, label = null) else it })
            },
            onDismiss = { choosing = null },
        )
    }
}

/** Keys of fields added in the editor start above those read from the phone, so the two never meet. */
internal const val NEW_KEYS = 100_000

/** One row of the form: an icon in the left column (or its empty space), then the content. */
@Composable
private fun Line(icon: ImageVector?, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = Spacing.l, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(icon, null, tint = NmTheme.colors.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(Spacing.l))
        content()
    }
}

@Composable
private fun Field(value: String, hint: String, keyboard: KeyboardOptions, modifier: Modifier, singleLine: Boolean = true, onChange: (String) -> Unit) {
    val colors = NmTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = keyboard,
        modifier = modifier.semantics { contentDescription = hint },
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = NmTheme.type.title, color = colors.textTertiary)
                inner()
            }
        },
    )
}
