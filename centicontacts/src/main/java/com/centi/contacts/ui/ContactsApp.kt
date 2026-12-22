package com.centi.contacts.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.unit.Dp
import com.centi.kit.components.FilterPills
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.components.SuiteDockClearance
import com.centi.kit.components.SuiteFab
import com.centi.kit.components.SuiteNavBar
import com.centi.kit.components.SuiteTab
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centi.contacts.data.CallAction
import com.centi.contacts.data.StartPage
import com.centi.contacts.ui.components.LocalSettings
import com.centi.kit.components.AppHeader
import com.centi.kit.components.Dock
import com.centi.kit.components.DockItem
import com.centi.kit.components.EmptyState
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SearchField
import com.centi.kit.components.dotField
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.DotGlyphs
import com.centi.kit.theme.DotIcon
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** What another app (usually CentiDial) asked for when it opened CentiContact. */
sealed interface ContactRequest {
    val seq: Int

    /** Show this contact (a contact or lookup URI). */
    data class Open(val uri: Uri, override val seq: Int) : ContactRequest

    /** Show whoever has this number, or offer to save it. */
    data class ShowNumber(val number: String, override val seq: Int) : ContactRequest

    data class ShowEmail(val email: String, override val seq: Int) : ContactRequest

    /** Add this number / email to a new or existing contact. */
    data class Save(val number: String?, val email: String?, val name: String?, override val seq: Int) : ContactRequest
}

/** The two lists inside the app. The third bottom-bar button opens CentiDial. */
enum class Tab(val title: String) { Contacts("All"), Favourites("Favorites"), Groups("Groups") }

/** Pages stacked over the tabs. */
sealed interface Page {
    data class Detail(val id: Long) : Page
    data class SaveTo(val number: String?, val email: String?, val name: String?) : Page
    data object SettingsPage : Page
}

/** Places a call the way Settings says (call now or open in the dialer). */
val LocalCall = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Room under scrolling content for the floating bottom bar. */
val DockClearance: Dp
    @Composable get() = SuiteDockClearance + 76.dp

/** A light tick, unless haptics are off in Settings. */
@Composable
fun rememberTick(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val on = LocalSettings.current.haptics
    return remember(haptics, on) { { if (on) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
}

@Composable
fun ContactsApp(request: ContactRequest?) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val settings = LocalSettings.current
    val vm: ContactsViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }

    fun hasRead() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.READ_CONTACTS] == true || hasRead()
        vm.setPermission(granted)
        val activity = context as? Activity
        permanentlyDenied = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_CONTACTS)
    }
    val requestAccess = { launcher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val granted = hasRead()
        vm.setPermission(granted)
        if (granted) permanentlyDenied = false
    }
    LaunchedEffect(Unit) { if (!hasRead()) requestAccess() }

    // Calls: straight through the phone app (asking for the permission once), or via the dialer.
    var pendingCall by remember { mutableStateOf<String?>(null) }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val number = pendingCall ?: return@rememberLauncherForActivityResult
        pendingCall = null
        if (granted) ContactActions.callNow(context, number) else ContactActions.dial(context, number)
    }
    val call: (String) -> Unit = { number ->
        when {
            number.isBlank() -> Unit
            settings.callAction == CallAction.DIAL -> ContactActions.dial(context, number)
            ContactActions.canCallDirectly(context) -> ContactActions.callNow(context, number)
            else -> {
                pendingCall = number
                callPermission.launch(Manifest.permission.CALL_PHONE)
            }
        }
    }

    var tab by rememberSaveable { mutableStateOf(if (settings.startPage == StartPage.FAVOURITES) Tab.Favourites else Tab.Contacts) }
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val stack = remember { mutableStateListOf<Page>() }
    // Opened by another app for one contact: Back returns to that app.
    var finishOnEmpty by remember { mutableStateOf(false) }

    LaunchedEffect(request?.seq) {
        val r = request ?: return@LaunchedEffect
        val page: Page? = when (r) {
            is ContactRequest.Open -> vm.contactIdFor(r.uri)?.let { Page.Detail(it) }
            is ContactRequest.ShowNumber -> vm.contactIdForNumber(r.number)?.let { Page.Detail(it) } ?: Page.SaveTo(r.number, null, null)
            is ContactRequest.ShowEmail -> vm.contactIdForEmail(r.email)?.let { Page.Detail(it) } ?: Page.SaveTo(null, r.email, null)
            is ContactRequest.Save -> Page.SaveTo(r.number, r.email, r.name)
        }
        if (page == null) {
            Toast.makeText(context, "Contact not found", Toast.LENGTH_SHORT).show()
            return@LaunchedEffect
        }
        stack.clear()
        stack.add(page)
        finishOnEmpty = true
    }

    val back: () -> Unit = {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
        if (stack.isEmpty() && finishOnEmpty) {
            finishOnEmpty = false
            (context as? Activity)?.finish()
        }
    }
    val nav = Nav(
        open = { page -> stack.add(page) },
        back = back,
        openContact = { id -> stack.add(Page.Detail(id)) },
    )

    var openGroup by rememberSaveable { mutableStateOf<Long?>(null) }

    CompositionLocalProvider(LocalCall provides call) {
        Box(Modifier.fillMaxSize()) {
            SuiteBackdrop()
            Column(Modifier.fillMaxSize()) {
                AppHeader(
                    title = "CentiContact",
                    section = when {
                        !state.granted || state.loading -> ""
                        else -> "${state.contacts.size} contacts"
                    },
                ) {
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        NmIconButton(DialIcons.More, "More options", { menu = true })
                        DropdownMenu(
                            expanded = menu,
                            onDismissRequest = { menu = false },
                            containerColor = colors.surfaceHigh,
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            DropdownMenuItem(
                                text = { Text("New contact", style = NmTheme.type.body, color = colors.textPrimary) },
                                leadingIcon = { Icon(DialIcons.PersonAdd, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                                onClick = { menu = false; ContactActions.add(context) },
                            )
                            DropdownMenuItem(
                                text = { Text("Settings", style = NmTheme.type.body, color = colors.textPrimary) },
                                leadingIcon = { Icon(DialIcons.Settings, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                                onClick = { menu = false; nav.open(Page.SettingsPage) },
                            )
                        }
                    }
                }
                if (state.granted && !state.loading) {
                    SearchField(
                        query,
                        onChange = { query = it },
                        placeholder = "Search contacts...",
                        autoFocus = false,
                        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs),
                    )
                    if (query.isBlank()) {
                        val tick = rememberTick()
                        FilterPills(
                            options = Tab.entries,
                            selected = tab,
                            label = { it.title },
                            onSelect = { t ->
                                if (t != tab) tick()
                                tab = t
                                openGroup = null
                            },
                            icon = { t ->
                                when (t) {
                                    Tab.Contacts -> null
                                    Tab.Favourites -> DialIcons.StarFilled
                                    Tab.Groups -> DialIcons.Account
                                }
                            },
                        )
                    }
                }
                Box(Modifier.weight(1f)) {
                    when {
                        state.loading -> LoadingState("Reading contacts")
                        !state.granted -> EmptyState(
                            title = "Contacts access",
                            message = "CentiContact reads the contacts stored on this phone. Nothing leaves your device.",
                            actionLabel = if (permanentlyDenied) "Open settings" else "Allow access",
                            onAction = if (permanentlyDenied) ({ ContactActions.appSettings(context) }) else requestAccess,
                        )
                        state.error != null -> EmptyState("Couldn't read contacts", state.error ?: "")
                        query.isNotBlank() -> SearchResults(query, state.contacts, nav)
                        tab == Tab.Contacts -> ContactsScreen(state, nav)
                        tab == Tab.Favourites -> FavouritesScreen(state, nav)
                        else -> GroupsScreen(state, openGroup, onOpenGroup = { openGroup = it }, nav = nav)
                    }
                }
            }

            if (state.granted && stack.isEmpty()) {
                SuiteFab(
                    DialIcons.Plus, "New contact", { ContactActions.add(context) },
                    Modifier.align(Alignment.BottomEnd).padding(end = Spacing.xl, bottom = SuiteDockClearance),
                )
            }

            SuiteNavBar(
                current = SuiteTab.CONTACTS,
                modifier = Modifier.align(Alignment.BottomCenter),
                // CentiContact links only to CentiDial; no Messages or Music tabs.
                tabs = listOf(SuiteTab.DIALER, SuiteTab.RECENTS, SuiteTab.CONTACTS),
                onLocal = { target ->
                    if (target == SuiteTab.CONTACTS) {
                        stack.clear()
                        searchOpen = false
                        query = ""
                        true
                    } else {
                        false
                    }
                },
            )
            BackHandler(enabled = stack.isEmpty() && openGroup != null) { openGroup = null }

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
            ) { page ->
                if (page != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            // Swallow taps so the tabs underneath don't react.
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                    ) {
                        when (page) {
                            is Page.Detail -> DetailScreen(page.id, vm, nav)
                            is Page.SaveTo -> SaveScreen(page, state, nav)
                            Page.SettingsPage -> SettingsScreen(state, vm, nav)
                        }
                    }
                }
            }
            BackHandler(enabled = stack.isNotEmpty()) { back() }
            BackHandler(enabled = stack.isEmpty() && searchOpen) {
                searchOpen = false
                query = ""
            }
        }
    }
}

/** Navigation the screens share. */
class Nav(
    val open: (Page) -> Unit,
    val back: () -> Unit,
    val openContact: (Long) -> Unit,
)

