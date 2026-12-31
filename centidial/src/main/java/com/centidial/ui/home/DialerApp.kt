package com.centidial.ui.home

import com.centi.kit.components.ReachBar
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.unit.Dp
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.components.SuiteDockClearance
import com.centi.kit.components.SuiteNavBar
import com.centi.kit.components.SuiteTab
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centidial.call.MissedCalls
import com.centidial.call.Telephony
import com.centidial.contacts.ExternalContacts
import com.centidial.data.CallKind
import com.centidial.data.CallLogEditor
import com.centidial.data.CallLogRepository
import com.centidial.data.Contact
import com.centidial.data.ContactsRepository
import com.centidial.data.NumberFormatter
import com.centidial.data.RecentCall
import com.centidial.data.StartTab
import com.centidial.data.hasPermission
import com.centi.kit.components.ConfirmDialog
import com.centi.kit.components.Kicker
import com.centidial.ui.components.LocalPrefs
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.dotField
import com.centi.kit.components.mechanicalBorder
import com.centidial.ui.settings.SettingsScreen
import com.centi.kit.components.AppHeader
import com.centi.kit.components.Dock
import com.centi.kit.components.DockItem
import com.centi.kit.components.SearchField
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.DotGlyphs
import com.centi.kit.theme.DotIcon
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A request to open the dialer, optionally with a number (from a tel: link). */
@Immutable
data class DialRequest(val number: String, val seq: Int, val recents: Boolean = false, val keepTyped: Boolean = false)

/** The two screens inside the app. Contacts is a third bottom-bar button that opens the separate Contacts app. */
enum class Tab(val title: String) { Dialer("Dialer"), Recents("Recents") }

/** Fixed data for screenshot tests: skips permissions and loading. */
data class DialerPreview(
    val contacts: List<Contact>,
    val recents: List<RecentCall>,
    val tab: Tab = Tab.Recents,
    val expandedRecent: Long? = null,
    val typed: String = "",
    val query: String = "",
)

/** Screens stacked over the tabs. */
sealed interface Screen {
    data object SettingsPage : Screen

    /** Who the held keys call; with [pick], choosing someone for that key. */
    data class SpeedDialPage(val pick: Int? = null) : Screen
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
    /** Opens a contact in the separate Contacts app. */
    val openContact: (Contact) -> Unit = {},
    /** Shows the contact for a number (or offers to create one) in the separate Contacts app. */
    val openNumberInContacts: (String) -> Unit = {},
    /** Saves a number through the separate Contacts app. */
    val saveNumber: (String) -> Unit = {},
)

private val startupPermissions: Array<String> = buildList {
    add(Manifest.permission.CALL_PHONE)
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.READ_CALL_LOG)
    add(Manifest.permission.WRITE_CALL_LOG)
    add(Manifest.permission.READ_PHONE_STATE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

/** Room under scrolling content for the floating bottom bar. */
val DockClearance: Dp
    @Composable get() = SuiteDockClearance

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
        mutableStateOf(preview?.tab ?: if (prefs.startTab == StartTab.RECENTS) Tab.Recents else Tab.Dialer)
    }
    var typed by rememberSaveable { mutableStateOf(preview?.typed ?: "") }
    var query by rememberSaveable { mutableStateOf(preview?.query ?: "") }
    var searchOpen by rememberSaveable { mutableStateOf(preview?.query?.isNotEmpty() == true) }
    val stack = remember { mutableStateListOf<Screen>() }
    LaunchedEffect(request) {
        if (request != null) {
            stack.clear()
            searchOpen = false
            query = ""
            if (request.recents) {
                tab = Tab.Recents
            } else {
                if (!request.keepTyped) typed = request.number
                tab = Tab.Dialer
            }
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

    // Opening Recents marks missed calls as seen, which clears the red LED and the notification.
    LaunchedEffect(tab, recents, resumeTick) {
        if (preview != null || tab != Tab.Recents) return@LaunchedEffect
        withContext(Dispatchers.IO) { MissedCalls.clear(context.applicationContext) }
        if (recents.any { it.kind == CallKind.Missed && it.isNew } && callLogEditor.markMissedSeen() > 0) {
            reloadVersion++
        }
    }

    val contactsResult: (ExternalContacts.Result) -> Unit = { result ->
        if (result == ExternalContacts.Result.NotInstalled) {
            Toast.makeText(context, ExternalContacts.NOT_INSTALLED_MESSAGE, Toast.LENGTH_LONG).show()
        }
    }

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
            openContact = { c -> contactsResult(ExternalContacts.openContact(context, c.id, c.lookupKey)) },
            openNumberInContacts = { n -> contactsResult(ExternalContacts.openNumber(context, n)) },
            saveNumber = { n -> contactsResult(ExternalContacts.addNumber(context, n)) },
        )
    }
    val unseenMissed = recents.count { it.kind == CallKind.Missed && it.isNew }

    Box(Modifier.fillMaxSize()) {
        SuiteBackdrop()
        Column(Modifier.fillMaxSize()) {
            AppHeader(
                title = "CentiDial",
                section = if (query.isNotBlank()) "Search" else if (tab == Tab.Recents) "Recents" else "",
            ) {
                // Recents has the search field at the bottom, under the thumb.
                if (tab == Tab.Dialer && query.isBlank()) {
                    NmIconButton(DialIcons.Search, "Search", {
                        tab = Tab.Recents
                        searchOpen = true
                    })
                }
                var menu by remember { mutableStateOf(false) }
                Box {
                    NmIconButton(DialIcons.More, "More options", { menu = true })
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        containerColor = colors.surfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        if (recents.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Clear call history", style = NmTheme.type.body, color = colors.textPrimary) },
                                leadingIcon = { Icon(DialIcons.Trash, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                                onClick = { menu = false; actions.clearHistory() },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Settings", style = NmTheme.type.body, color = colors.textPrimary) },
                            leadingIcon = { Icon(DialIcons.Settings, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = { menu = false; actions.open(Screen.SettingsPage) },
                        )
                    }
                }
            }
            Box(Modifier.weight(1f).imePadding()) {
                when {
                    query.isNotBlank() -> SearchResults(query, contacts, recents, actions)
                    tab == Tab.Dialer -> DialerPad(
                        typed = typed,
                        onTypedChange = { typed = it },
                        contacts = contacts,
                        recents = recents,
                        actions = actions,
                    )
                    else -> RecentsScreen(
                        recents = recents,
                        contacts = contacts,
                        actions = actions,
                        permitted = preview != null || context.hasPermission(Manifest.permission.READ_CALL_LOG),
                        loaded = loaded,
                        initiallyExpanded = preview?.expandedRecent,
                    )
                }
            }
        }

        if ((tab == Tab.Recents || query.isNotBlank()) && stack.isEmpty()) {
            ReachBar(query, { query = it }, "Search names & numbers", Modifier.align(Alignment.BottomCenter), autoFocus = searchOpen)
        }

        SuiteNavBar(
            current = if (tab == Tab.Dialer) SuiteTab.DIALER else SuiteTab.RECENTS,
            modifier = Modifier.align(Alignment.BottomCenter),
            badge = { if (it == SuiteTab.RECENTS) unseenMissed else 0 },
            // CentiDial links only to Contacts; no Messages or Music tabs.
            tabs = listOf(SuiteTab.DIALER, SuiteTab.RECENTS, SuiteTab.CONTACTS),
            onLocal = { target ->
                when (target) {
                    SuiteTab.DIALER, SuiteTab.RECENTS -> {
                        tab = if (target == SuiteTab.DIALER) Tab.Dialer else Tab.Recents
                        searchOpen = false
                        query = ""
                        true
                    }
                    // The Contacts app chosen in Settings (CentiContact when it's installed).
                    SuiteTab.CONTACTS -> {
                        contactsResult(ExternalContacts.openApp(context))
                        true
                    }
                    // Not shown in CentiDial.
                    SuiteTab.MESSAGES, SuiteTab.MUSIC -> true
                }
            },
        )

        // ---- Pages over the tabs ----
        AnimatedContent(
            targetState = stack.lastOrNull(),
            transitionSpec = {
                if (targetState != null) {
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
                        Screen.SettingsPage -> SettingsScreen(actions)
                        is Screen.SpeedDialPage -> SpeedDialScreen(contacts, actions, screen.pick)
                    }
                }
            }
        }
        BackHandler(enabled = stack.isNotEmpty()) { actions.back() }
        BackHandler(enabled = stack.isEmpty() && (searchOpen || query.isNotBlank())) {
            searchOpen = false
            query = ""
        }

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
    }
}
