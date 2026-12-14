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
import com.centidial.ui.components.ConfirmDialog
import com.centidial.ui.components.Kicker
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.components.NmIconButton
import com.centidial.ui.components.dotField
import com.centidial.ui.components.mechanicalBorder
import com.centidial.ui.settings.SettingsScreen
import com.centidial.ui.theme.DialIcons
import com.centidial.ui.theme.DotGlyphs
import com.centidial.ui.theme.DotIcon
import com.centidial.ui.theme.NmTheme
import com.centidial.ui.theme.Spacing
import kotlinx.coroutines.launch

/** A request to open the dialer, optionally with a number (from a tel: link). */
@Immutable
data class DialRequest(val number: String, val seq: Int)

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
val DockClearance = 100.dp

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
            typed = request.number
            tab = Tab.Dialer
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

    // Opening Recents marks missed calls as seen, which clears the red LED.
    LaunchedEffect(tab, recents) {
        if (preview != null || tab != Tab.Recents) return@LaunchedEffect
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

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .dotField(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(
                section = when {
                    query.isNotBlank() -> "Search"
                    else -> tab.title
                },
                searchOpen = searchOpen,
                onSearch = {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                },
                showClear = tab == Tab.Recents && recents.isNotEmpty() && query.isBlank(),
                onClear = actions.clearHistory,
                onSettings = { actions.open(Screen.SettingsPage) },
            )
            AnimatedVisibility(searchOpen, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                SearchField(query, onChange = { query = it }, modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s))
            }
            Box(Modifier.weight(1f)) {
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

        BottomNav(
            selected = tab,
            unseenMissed = unseenMissed,
            onSelect = {
                tab = it
                searchOpen = false
                query = ""
            },
            onContacts = { contactsResult(ExternalContacts.openApp(context)) },
            modifier = Modifier.align(Alignment.BottomCenter),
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
                    }
                }
            }
        }
        BackHandler(enabled = stack.isNotEmpty()) { actions.back() }
        BackHandler(enabled = stack.isEmpty() && searchOpen) {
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

/** "Phone" in dot-matrix type, the current section under it, and the actions. */
@Composable
private fun Header(
    section: String,
    searchOpen: Boolean,
    onSearch: () -> Unit,
    showClear: Boolean,
    onClear: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Phone", style = NmTheme.type.screenTitle, color = colors.textPrimary, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                Spacer(Modifier.width(Spacing.s))
                Kicker(section, color = colors.gold)
            }
        }
        NmIconButton(if (searchOpen) DialIcons.Close else DialIcons.Search, if (searchOpen) "Close search" else "Search", onSearch)
        if (showClear) NmIconButton(DialIcons.Trash, "Clear call history", onClear)
        NmIconButton(DialIcons.Settings, "Settings", onSettings)
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focus),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .mechanicalBorder(RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(colors.surface)
                    .padding(horizontal = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DialIcons.Search, null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.m))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text("Search names & numbers", style = NmTheme.type.title, color = colors.textTertiary)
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
 * The floating bottom bar: Dialer and Recents switch screens; Contacts opens the separate Contacts
 * app. A red LED with a count marks unseen missed calls.
 */
@Composable
private fun BottomNav(
    selected: Tab,
    unseenMissed: Int,
    onSelect: (Tab) -> Unit,
    onContacts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NmTheme.colors
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .width(280.dp)
                .height(64.dp)
                .mechanicalBorder(RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(colors.surface),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem("Dialer", selected == Tab.Dialer, Modifier.weight(1f), onClick = {
                if (selected != Tab.Dialer) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(Tab.Dialer)
            }) { tint -> DotIcon(DotGlyphs.ArcReactor, tint, size = 22.dp, showGrid = false) }
            NavItem("Recents", selected == Tab.Recents, Modifier.weight(1f), badge = unseenMissed, onClick = {
                if (selected != Tab.Recents) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(Tab.Recents)
            }) { tint -> Icon(DialIcons.Clock, null, tint = tint, modifier = Modifier.size(22.dp)) }
            NavItem("Contacts", false, Modifier.weight(1f), onClick = onContacts) { tint ->
                Icon(DialIcons.Person, null, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    badge: Int = 0,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val colors = NmTheme.colors
    Column(
        modifier
            .height(64.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { contentDescription = label; this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            icon(if (selected) colors.textPrimary else colors.textTertiary)
            if (badge > 0) {
                // Red LED with the number of unseen missed calls.
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 9.dp, y = (-5).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (badge > 9) "9+" else badge.toString(),
                        style = NmTheme.type.dotCaption.copy(fontSize = 9.sp, lineHeight = 10.sp),
                        color = colors.onAccent,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label.uppercase(), style = NmTheme.type.dotCaption.copy(fontSize = 10.sp, lineHeight = 12.sp), color = if (selected) colors.textPrimary else colors.textTertiary)
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) colors.accent else Color.Transparent),
        )
    }
}
