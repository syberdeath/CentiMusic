package com.centidial.ui.home

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.centidial.call.Telephony
import com.centidial.data.CallLogEditor
import com.centidial.data.CallLogRepository
import com.centidial.data.Contact
import com.centidial.data.ContactsRepository
import com.centidial.data.NumberFormatter
import com.centidial.data.PhoneText
import com.centidial.data.RecentCall
import com.centidial.data.StartTab
import com.centidial.data.hasPermission
import com.centidial.ui.components.ConfirmDialog
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.components.NmIconButton
import com.centidial.ui.components.ScreenTitle
import com.centidial.ui.contact.ContactScreen
import com.centidial.ui.contact.EditContactScreen
import com.centidial.ui.settings.SettingsScreen
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.DotGlyphs
import com.centidial.ui.theme.DotIcon
import com.centidial.ui.theme.NmTheme
import com.centidial.ui.theme.Spacing
import kotlinx.coroutines.launch

/** A request to open the keypad, optionally with a number (from a tel: link). */
@Immutable
data class DialRequest(val number: String, val seq: Int)

enum class Tab(val title: String, val icon: ImageVector) {
    Favourites("Favourites", DialIcons.Star),
    Recents("Recents", DialIcons.Clock),
    Contacts("Contacts", DialIcons.Person),
}

/** Fixed data for screenshot tests: skips permissions and loading. */
data class DialerPreview(
    val contacts: List<Contact>,
    val recents: List<RecentCall>,
    val tab: Tab = Tab.Recents,
    val expandedRecent: Long? = null,
)

/** Screens stacked over the tabs. */
sealed interface Screen {
    data class ContactPage(val id: Long) : Screen
    data class Edit(val id: Long?, val number: String = "") : Screen
    data object SettingsPage : Screen
}

/** Everything the screens share: the data, the formatter and the actions. */
class DialerActions(
    val formatter: NumberFormatter,
    val call: (String) -> Unit,
    val open: (Screen) -> Unit,
    val back: () -> Unit,
    val reload: () -> Unit,
    val openAppSettings: () -> Unit,
    /** Deletes these call log rows (asks for the permission first if needed). */
    val deleteCalls: (List<Long>) -> Unit,
    /** Asks to confirm, then clears the whole call history. */
    val clearHistory: () -> Unit,
)

private val startupPermissions: Array<String> = buildList {
    add(Manifest.permission.CALL_PHONE)
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.WRITE_CONTACTS)
    add(Manifest.permission.READ_CALL_LOG)
    add(Manifest.permission.WRITE_CALL_LOG)
    add(Manifest.permission.READ_PHONE_STATE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

@Composable
fun DialerApp(request: DialRequest?, resumeTick: Int, preview: DialerPreview? = null) {
    val context = LocalContext.current
    val prefs = LocalPrefs.current
    val formatter = remember { NumberFormatter(context) }
    val colors = NmTheme.colors

    var permissionsVersion by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionsVersion++
    }
    LaunchedEffect(Unit) {
        if (preview != null) return@LaunchedEffect
        val missing = startupPermissions.filter { !context.hasPermission(it) }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    var reloadVersion by remember { mutableIntStateOf(0) }
    var contacts by remember { mutableStateOf(preview?.contacts ?: emptyList()) }
    var recents by remember { mutableStateOf(preview?.recents ?: emptyList()) }
    var loaded by remember { mutableStateOf(preview != null) }
    LaunchedEffect(resumeTick, permissionsVersion, reloadVersion, prefs.groupRecents) {
        if (preview != null) return@LaunchedEffect
        contacts = ContactsRepository(context.applicationContext).loadContacts()
        recents = CallLogRepository(context.applicationContext).loadRecents(group = prefs.groupRecents)
        loaded = true
    }

    var tab by rememberSaveable {
        mutableStateOf(
            preview?.tab ?: when (prefs.startTab) {
                StartTab.FAVOURITES -> Tab.Favourites
                StartTab.CONTACTS -> Tab.Contacts
                else -> Tab.Recents
            },
        )
    }
    var keypadOpen by rememberSaveable { mutableStateOf(prefs.startTab == StartTab.KEYPAD) }
    var typed by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    val stack = remember { mutableStateListOf<Screen>() }
    LaunchedEffect(request) {
        if (request != null) {
            stack.clear()
            typed = request.number
            keypadOpen = true
        }
    }

    // Call log writes: run now if allowed, else after the permission prompt.
    val scope = rememberCoroutineScope()
    val callLogEditor = remember { CallLogEditor(context.applicationContext) }
    var pendingLogWrite by remember { mutableStateOf<(() -> Unit)?>(null) }
    val logPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingLogWrite
        pendingLogWrite = null
        if (granted) {
            action?.invoke()
        } else {
            Toast.makeText(context, "Allow call log access to delete calls", Toast.LENGTH_SHORT).show()
        }
    }
    val withLogWrite: (() -> Unit) -> Unit = { action ->
        if (callLogEditor.canWrite()) {
            action()
        } else {
            pendingLogWrite = action
            logPermission.launch(Manifest.permission.WRITE_CALL_LOG)
        }
    }
    var confirmClear by remember { mutableStateOf(false) }

    var pendingCall by remember { mutableStateOf<String?>(null) }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val number = pendingCall
        pendingCall = null
        if (granted && number != null) Telephony.call(context, number)
    }
    val actions = remember(formatter) {
        DialerActions(
            formatter = formatter,
            call = { number ->
                if (number.isNotBlank() && !Telephony.call(context, number) && !Telephony.canCall(context)) {
                    pendingCall = number
                    callPermission.launch(Manifest.permission.CALL_PHONE)
                }
            },
            open = { screen -> stack.add(screen) },
            back = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) },
            reload = { reloadVersion++ },
            openAppSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            },
            deleteCalls = { ids ->
                withLogWrite {
                    scope.launch {
                        val removed = callLogEditor.delete(ids)
                        if (removed > 0) {
                            reloadVersion++
                            Toast.makeText(context, if (removed == 1) "Call deleted" else "$removed calls deleted", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            clearHistory = { withLogWrite { confirmClear = true } },
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // ---- Tabs ----
        Column(Modifier.fillMaxSize()) {
            ScreenTitle(if (query.isNotBlank()) "Search" else tab.title) {
                if (tab == Tab.Contacts) NmIconButton(DialIcons.Plus, "New contact", { actions.open(Screen.Edit(null)) })
                if (tab == Tab.Recents && recents.isNotEmpty() && query.isBlank()) {
                    NmIconButton(DialIcons.Trash, "Clear call history", actions.clearHistory)
                }
                NmIconButton(DialIcons.Settings, "Settings", { actions.open(Screen.SettingsPage) })
            }
            SearchField(query, onChange = { query = it }, modifier = Modifier.padding(horizontal = Spacing.l))
            Spacer(Modifier.height(Spacing.s))
            Box(Modifier.weight(1f)) {
                val contactsAllowed = context.hasPermission(Manifest.permission.READ_CONTACTS)
                when {
                    query.isNotBlank() -> ContactsList(
                        contacts = contacts.filter { c -> c.numbers.any { PhoneText.matchesText(c.name, it.number, query) } },
                        actions = actions,
                        emptyTitle = "No matches",
                        emptyMessage = "Nothing in your contacts matches “${query.trim()}”.",
                    )
                    tab == Tab.Recents -> RecentsList(
                        recents = recents,
                        contacts = contacts,
                        actions = actions,
                        permitted = preview != null || context.hasPermission(Manifest.permission.READ_CALL_LOG),
                        loaded = loaded,
                        initiallyExpanded = preview?.expandedRecent,
                    )
                    tab == Tab.Contacts -> ContactsList(
                        contacts = contacts,
                        actions = actions,
                        emptyTitle = if (contactsAllowed) "No contacts yet" else "Contacts are off",
                        emptyMessage = if (contactsAllowed) "Tap + to add someone." else "Allow contacts to see names and photos.",
                        showEmpty = loaded || !contactsAllowed,
                        onAllow = if (contactsAllowed) null else actions.openAppSettings,
                    )
                    else -> FavouritesGrid(
                        favourites = contacts.filter { it.starred },
                        actions = actions,
                        permitted = contactsAllowed,
                    )
                }
            }
        }

        BottomDock(
            selected = tab,
            onSelect = { tab = it; query = "" },
            onKeypad = { keypadOpen = true },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // ---- Keypad ----
        AnimatedVisibility(
            visible = keypadOpen,
            enter = slideInVertically { it / 4 } + fadeIn(),
            exit = slideOutVertically { it / 4 } + fadeOut(),
        ) {
            KeypadScreen(
                typed = typed,
                onTypedChange = { typed = it },
                contacts = contacts,
                recents = recents,
                actions = actions,
                onClose = { keypadOpen = false },
            )
        }

        // ---- Pages over the tabs ----
        AnimatedContent(
            targetState = stack.lastOrNull(),
            transitionSpec = {
                if (targetState != null && (initialState == null || stack.size > 1)) {
                    (slideInHorizontally { it / 3 } + fadeIn(tween(200))) togetherWith fadeOut(tween(150))
                } else {
                    fadeIn(tween(200)) togetherWith (slideOutHorizontally { it / 3 } + fadeOut(tween(150)))
                }
            },
            label = "pages",
        ) { screen ->
            if (screen != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        // Swallow taps so the tabs underneath don't react.
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                ) {
                    when (screen) {
                        is Screen.ContactPage -> ContactScreen(screen.id, recents, actions)
                        is Screen.Edit -> EditContactScreen(screen.id, screen.number, actions)
                        Screen.SettingsPage -> SettingsScreen(actions)
                    }
                }
            }
        }
        BackHandler(enabled = stack.isNotEmpty()) { actions.back() }

        if (confirmClear) {
            ConfirmDialog(
                title = "Clear call history?",
                message = "Every call in Recents will be deleted from this phone. This can't be undone.",
                confirm = "Clear all",
                onConfirm = {
                    confirmClear = false
                    scope.launch {
                        val removed = callLogEditor.clearAll()
                        reloadVersion++
                        Toast.makeText(context, if (removed > 0) "Call history cleared" else "Nothing to clear", Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = { confirmClear = false },
            )
        }
        BackHandler(enabled = stack.isEmpty() && query.isNotEmpty() && !keypadOpen) { query = "" }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.surface)
                    .padding(horizontal = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DialIcons.Search, null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.m))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text("Search contacts & numbers", style = NmTheme.type.title, color = colors.textTertiary)
                    inner()
                }
                if (value.isNotEmpty()) {
                    Icon(
                        DialIcons.Close, "Clear", tint = colors.textSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onChange("") },
                    )
                }
            }
        },
    )
}

/**
 * The floating dock: a rounded capsule of tab icons with a dot under the active one, and
 * the keypad as a round button beside it.
 */
@Composable
private fun BottomDock(selected: Tab, onSelect: (Tab) -> Unit, onKeypad: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val haptics = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .width(220.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(colors.surface),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                Column(
                    Modifier
                        .weight(1f)
                        .height(60.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 30.dp),
                            role = Role.Tab,
                        ) {
                            if (!isSelected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(tab)
                        }
                        .semantics { contentDescription = tab.title; this.selected = isSelected },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        tab.icon, null,
                        tint = if (isSelected) colors.textPrimary else colors.textTertiary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) colors.accent else Color.Transparent),
                    )
                }
            }
        }
        Spacer(Modifier.width(Spacing.m))
        Box(
            Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .clickable(role = Role.Button, onClickLabel = "Keypad", onClick = onKeypad),
            contentAlignment = Alignment.Center,
        ) {
            DotIcon(DotGlyphs.Keypad, colors.textPrimary, size = 24.dp, showGrid = false)
            // The signature red dot.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
        }
    }
}
