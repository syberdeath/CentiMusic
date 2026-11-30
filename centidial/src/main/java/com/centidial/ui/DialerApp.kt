package com.centidial.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centidial.call.Telephony
import com.centidial.data.CallKind
import com.centidial.data.CallLogRepository
import com.centidial.data.Contact
import com.centidial.data.ContactsRepository
import com.centidial.data.NumberFormatter
import com.centidial.data.PhoneNumber
import com.centidial.data.PhoneText
import com.centidial.data.RecentCall
import com.centidial.data.addContactIntent
import com.centidial.data.hasPermission
import com.centidial.ui.theme.Dial
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.DialType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** A request to open the keypad, optionally with a number (from a tel: link). */
@Immutable
data class DialRequest(val number: String, val seq: Int)

private enum class Tab(val label: String, val title: String) {
    Favourites("Favourites", "Favourites"),
    Recents("Recents", "Recents"),
    Contacts("Contacts", "Contacts"),
}

private val startupPermissions: Array<String> = buildList {
    add(Manifest.permission.CALL_PHONE)
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.READ_CALL_LOG)
    add(Manifest.permission.READ_PHONE_STATE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

@Composable
fun DialerApp(request: DialRequest?, resumeTick: Int) {
    val context = LocalContext.current
    val formatter = remember { NumberFormatter(context) }

    var permissionsVersion by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionsVersion++
    }
    LaunchedEffect(Unit) {
        val missing = startupPermissions.filter { !context.hasPermission(it) }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    var isDefault by remember { mutableStateOf(Telephony.isDefaultDialer(context)) }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = Telephony.isDefaultDialer(context)
    }

    var contacts by remember { mutableStateOf<List<Contact>>(emptyList()) }
    var recents by remember { mutableStateOf<List<RecentCall>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(resumeTick, permissionsVersion) {
        isDefault = Telephony.isDefaultDialer(context)
        contacts = ContactsRepository(context.applicationContext).loadContacts()
        recents = CallLogRepository(context.applicationContext).loadRecents()
        loaded = true
    }

    var tab by rememberSaveable { mutableStateOf(Tab.Recents) }
    var keypadOpen by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(request) {
        if (request != null) {
            typed = request.number
            keypadOpen = true
        }
    }

    var pendingCall by remember { mutableStateOf<String?>(null) }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val number = pendingCall
        pendingCall = null
        if (granted && number != null) Telephony.call(context, number)
    }
    val placeCall: (String) -> Unit = { number ->
        if (number.isNotBlank() && !Telephony.call(context, number) && !Telephony.canCall(context)) {
            pendingCall = number
            callPermission.launch(Manifest.permission.CALL_PHONE)
        }
    }
    val openSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Dial.Background),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Txt(
                if (query.isNotBlank()) "Search" else tab.title,
                DialType.screenTitle,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 18.dp),
            )
            SearchField(query, onChange = { query = it }, modifier = Modifier.padding(horizontal = 20.dp))
            if (!isDefault) {
                DefaultAppBanner(onClick = {
                    Telephony.defaultDialerRequest(context)?.let { roleLauncher.launch(it) }
                })
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f)) {
                when {
                    query.isNotBlank() -> ContactsList(
                        contacts = contacts.filter { c -> c.numbers.any { PhoneText.matchesText(c.name, it.number, query) } },
                        formatter = formatter,
                        onCall = placeCall,
                        empty = { EmptyState("No matches for “${query.trim()}”") },
                    )
                    tab == Tab.Recents -> RecentsList(
                        recents = recents,
                        formatter = formatter,
                        onCall = placeCall,
                        empty = {
                            if (!context.hasPermission(Manifest.permission.READ_CALL_LOG)) {
                                EmptyState("Allow call history to see your recent calls.", "Allow", openSettings)
                            } else if (loaded) {
                                EmptyState("No calls yet.")
                            }
                        },
                    )
                    tab == Tab.Contacts -> ContactsList(
                        contacts = contacts,
                        formatter = formatter,
                        onCall = placeCall,
                        empty = {
                            if (!context.hasPermission(Manifest.permission.READ_CONTACTS)) {
                                EmptyState("Allow contacts to see names and photos.", "Allow", openSettings)
                            } else if (loaded) {
                                EmptyState("No contacts with phone numbers.")
                            }
                        },
                    )
                    else -> FavouritesGrid(
                        favourites = contacts.filter { it.starred },
                        onCall = placeCall,
                        empty = {
                            EmptyState(
                                if (!context.hasPermission(Manifest.permission.READ_CONTACTS)) {
                                    "Allow contacts to see your favourites."
                                } else {
                                    "Star a contact in your contacts app and it appears here."
                                },
                            )
                        },
                    )
                }
            }
            TabBar(selected = tab, onSelect = { tab = it; query = "" })
        }

        // Keypad button, floating above the tab bar.
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = 92.dp),
        ) {
            RoundButton(
                icon = DialIcons.Dialpad,
                label = null,
                onClick = { keypadOpen = true },
                size = 68.dp,
                background = Dial.White,
                iconTint = Dial.Black,
                iconSize = 26.dp,
            )
        }

        AnimatedVisibility(
            visible = keypadOpen,
            enter = slideInVertically { it / 3 } + fadeIn(),
            exit = slideOutVertically { it / 3 } + fadeOut(),
        ) {
            DialpadScreen(
                typed = typed,
                onTypedChange = { typed = it },
                contacts = contacts,
                recents = recents,
                formatter = formatter,
                onCall = placeCall,
                onClose = { keypadOpen = false },
            )
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = DialType.title,
        cursorBrush = SolidColor(Dial.Red),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Dial.Surface)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DialIcons.Search, null, tint = Dial.TextTertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Txt("Search contacts & numbers", DialType.title, color = Dial.TextTertiary)
                    inner()
                }
                if (value.isNotEmpty()) {
                    Icon(
                        DialIcons.Close, "Clear", tint = Dial.TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onChange("") },
                    )
                }
            }
        },
    )
}

@Composable
private fun DefaultAppBanner(onClick: () -> Unit) {
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, Dial.Divider, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Dial.Red),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Txt("Make CentiDial your phone app", DialType.title.copy(fontSize = 15.sp))
            Txt("Needed for the call screen and answering calls.", DialType.caption, maxLines = 2)
        }
        Spacer(Modifier.width(12.dp))
        Txt("SET", DialType.dotLabel)
    }
}

@Composable
private fun EmptyState(message: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DotAvatar(photo = null, size = 96.dp, resolution = 20)
        Spacer(Modifier.height(20.dp))
        Txt(message, DialType.body, align = TextAlign.Center, maxLines = 3)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Txt(
                action.uppercase(),
                DialType.dotLabel,
                color = Dial.Black,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Dial.White)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Dial.Background)
            .navigationBarsPadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Dial.Divider),
        )
        Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.CenterVertically) {
            Tab.entries.forEach { t ->
                val active = t == selected
                val icon: ImageVector = when (t) {
                    Tab.Favourites -> DialIcons.Star
                    Tab.Recents -> DialIcons.Clock
                    Tab.Contacts -> DialIcons.Person
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { onSelect(t) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(icon, null, tint = if (active) Dial.Text else Dial.TextTertiary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(5.dp))
                    Txt(t.label.uppercase(), DialType.dotLabel.copy(fontSize = 11.sp), color = if (active) Dial.Text else Dial.TextTertiary)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (active) Dial.Red else Color.Transparent),
                    )
                }
            }
        }
    }
}

// ---- Recents ----

private fun dayHeader(date: Long, today: LocalDate): String {
    val day = Instant.ofEpochMilli(date).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (ChronoUnit.DAYS.between(day, today)) {
        0L -> "TODAY"
        1L -> "YESTERDAY"
        in 2L..6L -> "THIS WEEK"
        else -> "EARLIER"
    }
}

private fun kindLabel(kind: CallKind) = when (kind) {
    CallKind.Incoming -> "Incoming"
    CallKind.Outgoing -> "Outgoing"
    CallKind.Missed -> "Missed"
    CallKind.Rejected -> "Declined"
    CallKind.Blocked -> "Blocked"
    CallKind.Voicemail -> "Voicemail"
}

private fun kindIcon(kind: CallKind) = when (kind) {
    CallKind.Incoming -> DialIcons.Incoming
    CallKind.Outgoing -> DialIcons.Outgoing
    CallKind.Missed, CallKind.Rejected -> DialIcons.Missed
    CallKind.Blocked -> DialIcons.Blocked
    CallKind.Voicemail -> DialIcons.Voicemail
}

@Composable
private fun RecentsList(
    recents: List<RecentCall>,
    formatter: NumberFormatter,
    onCall: (String) -> Unit,
    empty: @Composable () -> Unit,
) {
    if (recents.isEmpty()) {
        empty()
        return
    }
    var expanded by rememberSaveable { mutableStateOf<Long?>(null) }
    val today = remember { LocalDate.now() }
    val now = remember(recents) { System.currentTimeMillis() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp)) {
        var lastHeader: String? = null
        recents.forEach { call ->
            val header = dayHeader(call.date, today)
            if (header != lastHeader) {
                lastHeader = header
                item(key = "h-$header-${call.id}") { SectionHeader(header) }
            }
            item(key = call.id) {
                RecentRow(
                    call = call,
                    now = now,
                    formatter = formatter,
                    expanded = expanded == call.id,
                    onToggle = { expanded = if (expanded == call.id) null else call.id },
                    onCall = onCall,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Txt(text, DialType.section, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 6.dp))
}

@Composable
private fun RecentRow(
    call: RecentCall,
    now: Long,
    formatter: NumberFormatter,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCall: (String) -> Unit,
) {
    val context = LocalContext.current
    val missed = call.kind == CallKind.Missed
    val title = call.name ?: formatter.format(call.number).ifBlank { "Private number" }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 24.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Monogram(call.name, 46.dp, call.photoUri)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Txt(
                    if (call.count > 1) "$title  (${call.count})" else title,
                    DialType.title,
                    color = if (missed) Dial.Red else Dial.Text,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        kindIcon(call.kind), null,
                        tint = if (missed) Dial.Red else Dial.TextTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Txt(
                        "${kindLabel(call.kind)} · ${PhoneText.whenLabel(call.date, now, is24Hour = android.text.format.DateFormat.is24HourFormat(context))}",
                        DialType.caption,
                    )
                }
            }
            if (call.number.isNotBlank()) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onCall(call.number) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(DialIcons.PhoneOutline, "Call", tint = Dial.Text, modifier = Modifier.size(22.dp))
                }
            }
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(start = 62.dp, top = 12.dp)) {
                if (call.durationSeconds > 0) {
                    Txt("${PhoneText.shortDuration(call.durationSeconds)} · ${formatter.format(call.number)}", DialType.caption)
                    Spacer(Modifier.height(10.dp))
                } else if (call.name != null) {
                    Txt(formatter.format(call.number), DialType.caption)
                    Spacer(Modifier.height(10.dp))
                }
                if (call.number.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill("Call", DialIcons.PhoneOutline) { onCall(call.number) }
                        Pill("Message", DialIcons.Message) { Telephony.message(context, call.number) }
                        if (call.name == null) {
                            Pill("Add", DialIcons.PersonAdd) {
                                runCatching { context.startActivity(addContactIntent(call.number)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Dial.Button)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Dial.Text, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Txt(label, DialType.body, color = Dial.Text)
    }
}

// ---- Contacts ----

@Composable
private fun ContactsList(
    contacts: List<Contact>,
    formatter: NumberFormatter,
    onCall: (String) -> Unit,
    empty: @Composable () -> Unit,
) {
    if (contacts.isEmpty()) {
        empty()
        return
    }
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf<Long?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp)) {
        var lastLetter: String? = null
        contacts.forEach { contact ->
            val letter = contact.name.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() }?.toString() ?: "#"
            if (letter != lastLetter) {
                lastLetter = letter
                item(key = "l-$letter-${contact.id}") { SectionHeader(letter) }
            }
            item(key = contact.id) {
                val open = expanded == contact.id
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { expanded = if (open) null else contact.id }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Monogram(contact.name, 46.dp, contact.photoUri)
                        Spacer(Modifier.width(16.dp))
                        Txt(contact.name, DialType.title, modifier = Modifier.weight(1f))
                        if (contact.starred) {
                            Icon(DialIcons.Star, null, tint = Dial.TextTertiary, modifier = Modifier.size(16.dp))
                        }
                    }
                    AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Column(Modifier.padding(start = 62.dp, top = 8.dp)) {
                            contact.numbers.forEach { n -> NumberLine(n, formatter, onCall, onMessage = { Telephony.message(context, n.number) }) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberLine(number: PhoneNumber, formatter: NumberFormatter, onCall: (String) -> Unit, onMessage: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Txt(formatter.format(number.number), DialType.body, color = Dial.Text)
            Txt(number.label, DialType.caption)
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onMessage),
            contentAlignment = Alignment.Center,
        ) { Icon(DialIcons.Message, "Message", tint = Dial.TextSecondary, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Dial.Button)
                .clickable { onCall(number.number) },
            contentAlignment = Alignment.Center,
        ) { Icon(DialIcons.PhoneOutline, "Call", tint = Dial.Text, modifier = Modifier.size(20.dp)) }
    }
}

// ---- Favourites ----

@Composable
private fun FavouritesGrid(favourites: List<Contact>, onCall: (String) -> Unit, empty: @Composable () -> Unit) {
    if (favourites.isEmpty()) {
        empty()
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        items(favourites, key = { it.id }) { contact ->
            val photo = rememberContactPhoto(contact.photoUri)
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { contact.numbers.firstOrNull()?.let { onCall(it.number) } }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DotAvatar(photo = photo, size = 92.dp, resolution = 24)
                Spacer(Modifier.height(10.dp))
                Txt(contact.name.substringBefore(' '), DialType.dotLabel.copy(fontSize = 15.sp))
                Txt(contact.numbers.firstOrNull()?.label.orEmpty(), DialType.caption)
            }
        }
    }
}

// ---- Keypad screen ----

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialpadScreen(
    typed: String,
    onTypedChange: (String) -> Unit,
    contacts: List<Contact>,
    recents: List<RecentCall>,
    formatter: NumberFormatter,
    onCall: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val tones = rememberKeyTones()
    BackHandler(onBack = onClose)

    val matches = remember(typed, contacts) {
        if (typed.isEmpty()) {
            emptyList()
        } else {
            contacts.asSequence()
                .flatMap { c -> c.numbers.asSequence().map { c to it } }
                .filter { (c, n) -> PhoneText.matches(c.name, n.number, typed) }
                .take(40)
                .toList()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Dial.Background)
            .systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Icon(DialIcons.Back, "Close keypad", tint = Dial.Text, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.weight(1f))
            Txt("KEYPAD", DialType.dotLabel, color = Dial.TextTertiary)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(48.dp))
        }

        LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true) {
            items(matches, key = { (c, n) -> "${c.id}-${n.number}" }) { (contact, number) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onCall(number.number) }
                        .padding(horizontal = 24.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Monogram(contact.name, 40.dp, contact.photoUri)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(contact.name, DialType.title)
                        Txt("${number.label} · ${formatter.format(number.number)}", DialType.caption)
                    }
                }
            }
        }

        // The number, in dots. Long-press to paste.
        val display = if (typed.length >= 6) formatter.format(typed) else typed
        val size = when {
            display.length <= 11 -> 40.sp
            display.length <= 15 -> 32.sp
            else -> 24.sp
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        val pasted = clipboard.getText()?.text?.filter { it.isDigit() || it in "+*#" }
                        if (!pasted.isNullOrEmpty()) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTypedChange(pasted)
                        }
                    },
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Txt(display, DialType.number.copy(fontSize = size, lineHeight = size * 1.15f), align = TextAlign.Center)
        }
        val known = typed.isNotEmpty() && matches.any { (_, n) -> PhoneText.normalize(n.number).endsWith(PhoneText.normalize(typed)) }
        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
            if (typed.length >= 3 && !known) {
                Txt(
                    "+ Add to contacts",
                    DialType.body,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { runCatching { context.startActivity(addContactIntent(typed)) } }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        Keypad(
            onDigit = { onTypedChange(typed + it) },
            tones = tones,
            onLongPress = { key ->
                when {
                    key == '0' -> {
                        onTypedChange("$typed+")
                        true
                    }
                    key == '1' && typed.isEmpty() -> {
                        Telephony.callVoicemail(context)
                    }
                    else -> false
                }
            },
        )

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Spacer(Modifier.size(76.dp))
            RoundButton(
                icon = DialIcons.Phone,
                label = null,
                onClick = {
                    if (typed.isNotBlank()) {
                        onCall(typed)
                    } else {
                        // Empty keypad: bring back the last number dialled.
                        recents.firstOrNull { it.kind == CallKind.Outgoing && it.number.isNotBlank() }
                            ?.let { onTypedChange(it.number) }
                    }
                },
                size = 76.dp,
                background = Dial.White,
                iconTint = Dial.Black,
                iconSize = 30.dp,
            )
            Box(
                Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        enabled = typed.isNotEmpty(),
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
                if (typed.isNotEmpty()) {
                    Icon(DialIcons.Backspace, "Delete", tint = Dial.TextSecondary, modifier = Modifier.size(28.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
