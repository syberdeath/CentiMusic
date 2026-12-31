package com.centi.contacts.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.contacts.BirthdayReminders
import com.centi.contacts.data.Birthday
import com.centi.contacts.data.BirthdayPerson
import com.centi.contacts.data.Settings
import com.centi.contacts.data.daysLeftLabel
import com.centi.contacts.data.soonestFirst
import com.centi.contacts.ui.components.ContactAvatar
import com.centi.contacts.ui.components.LocalSettings
import com.centi.kit.components.CardDivider
import com.centi.kit.components.ChoiceDialog
import com.centi.kit.components.EmptyState
import com.centi.kit.components.GroupLabel
import com.centi.kit.components.Kicker
import com.centi.kit.components.NavigationRow
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.ToggleRow
import com.centi.kit.components.TopBar
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import java.time.LocalDate

/** Birthdays, the soonest on top, with the reminder settings under them. */
@Composable
fun BirthdaysScreen(vm: ContactsViewModel, nav: Nav) {
    val context = LocalContext.current
    val people by vm.birthdays.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(BirthdayReminders.notificationsOn(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = BirthdayReminders.notificationsOn(context) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = BirthdayReminders.notificationsOn(context)
        // Refused for good: only the phone's own settings can turn it on.
        if (!granted) ContactActions.appSettings(context)
    }
    BirthdaysContent(
        people, LocalSettings.current, allowed, LocalDate.now(), nav,
        onChange = vm::updateReminders,
        onAllow = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else ContactActions.appSettings(context)
        },
    )
}

@Composable
internal fun BirthdaysContent(
    people: List<BirthdayPerson>?,
    settings: Settings,
    allowed: Boolean,
    today: LocalDate,
    nav: Nav,
    onChange: ((Settings) -> Settings) -> Unit,
    onAllow: () -> Unit,
) {
    val context = LocalContext.current
    val sorted = remember(people, today) { people.orEmpty().soonestFirst(today) }
    var pickHour by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar(nav.back, title = "Birthdays")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockClearance)) {
            item(key = "reminders") {
                GroupLabel("Reminders")
                SettingsCard {
                    ToggleRow(DialIcons.Cake, "Remind me", "A notification on the day", settings.birthdayReminders) { on ->
                        onChange { it.copy(birthdayReminders = on) }
                        if (on && !allowed) onAllow()
                    }
                    if (settings.birthdayReminders) {
                        if (!allowed) {
                            CardDivider()
                            NavigationRow(DialIcons.Info, "Turn on notifications", onAllow, subtitle = "Off now, so no reminder can show")
                        }
                        CardDivider()
                        NavigationRow(DialIcons.Clock, "Time", { pickHour = true }, value = "%02d:00".format(settings.birthdayHour))
                        CardDivider()
                        ToggleRow(DialIcons.Swap, "Also the day before", null, settings.birthdayDayBefore) { on ->
                            onChange { it.copy(birthdayDayBefore = on) }
                        }
                    }
                }
            }
            when {
                people == null -> item(key = "loading") { LoadingState("Reading birthdays") }
                sorted.isEmpty() -> item(key = "none") {
                    EmptyState("No birthdays yet", "Open a contact, tap Edit and add a birthday. It shows up here.")
                }
                else -> {
                    item(key = "label") { GroupLabel("Coming up") }
                    items(sorted, key = { it.contact.id }) { person ->
                        BirthdayRow(person, today, onClick = { nav.openContact(person.contact.id) }) { ContactActions.message(context, it) }
                    }
                }
            }
        }
    }
    if (pickHour) {
        ChoiceDialog(
            "Remind me at", (6..22).toList(), settings.birthdayHour, { "%02d:00".format(it) },
            onSelect = { hour -> pickHour = false; onChange { it.copy(birthdayHour = hour) } }, onDismiss = { pickHour = false },
        )
    }
}

@Composable
private fun BirthdayRow(person: BirthdayPerson, today: LocalDate, onClick: () -> Unit, onMessage: (String) -> Unit) {
    val colors = NmTheme.colors
    val days = person.birthday.daysLeft(today)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(person.contact.name, person.contact.photoThumbUri, 46.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(person.contact.name, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                listOfNotNull(person.birthday.copy(year = null).label, person.birthday.turning(today)?.let { "turning $it" }).joinToString(" · "),
                style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1,
            )
        }
        Spacer(Modifier.width(Spacing.s))
        Kicker(daysLeftLabel(days), color = if (days <= 1) colors.accent else colors.textSecondary)
        val phone = person.contact.phone
        if (phone != null) NmIconButton(DialIcons.Message, "Message ${person.contact.name}", { onMessage(phone) }, iconSize = 20.dp) else Spacer(Modifier.width(Spacing.l))
    }
}

/** Day, month and, if known, the year. [onDone] gets null when the birthday is taken away. */
@Composable
internal fun BirthdayDialog(start: Birthday?, onDone: (Birthday?) -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    var day by remember { mutableStateOf(start?.day?.toString().orEmpty()) }
    var month by remember { mutableStateOf(start?.month?.toString().orEmpty()) }
    var year by remember { mutableStateOf(start?.year?.toString().orEmpty()) }
    val thisYear = remember { LocalDate.now().year }
    val yearOk = year.isEmpty() || year.length == 4 && year.toInt() in 1851..thisYear
    val date = if (yearOk) Birthday.of(month.toIntOrNull() ?: 0, day.toIntOrNull() ?: 0, year.toIntOrNull()) else null
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Birthday", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    DateBox("Day", day, 2, Modifier.weight(1f)) { day = it }
                    DateBox("Month", month, 2, Modifier.weight(1f)) { month = it }
                    DateBox("Year", year, 4, Modifier.weight(1.3f), ImeAction.Done) { year = it }
                }
                Spacer(Modifier.height(Spacing.m))
                Text(
                    when {
                        date != null -> date.label
                        day.isEmpty() || month.isEmpty() -> "The year can stay empty."
                        else -> "That date doesn't exist."
                    },
                    style = NmTheme.type.body, color = if (date != null) colors.accent else colors.textSecondary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onDone(date) }, enabled = date != null) { Text("OK", color = if (date != null) colors.accent else colors.textTertiary) }
        },
        dismissButton = {
            Row {
                if (start != null) TextButton(onClick = { onDone(null) }) { Text("Remove", color = colors.textSecondary) }
                TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
            }
        },
    )
}

@Composable
private fun DateBox(label: String, value: String, length: Int, modifier: Modifier, ime: ImeAction = ImeAction.Next, onChange: (String) -> Unit) {
    val colors = NmTheme.colors
    Column(modifier) {
        Kicker(label)
        Spacer(Modifier.height(Spacing.xs))
        BasicTextField(
            value, { onChange(it.filter { c -> c in '0'..'9' }.take(length)) },
            singleLine = true,
            textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ime),
            modifier = Modifier.semantics { contentDescription = label },
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surfaceHigh).heightIn(min = 48.dp).padding(horizontal = Spacing.m),
                    contentAlignment = Alignment.CenterStart,
                ) { inner() }
            },
        )
    }
}
