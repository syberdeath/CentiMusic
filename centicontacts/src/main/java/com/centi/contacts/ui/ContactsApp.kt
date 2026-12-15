package com.centi.contacts.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centi.contacts.data.CallAction
import com.centi.contacts.data.StartPage
import com.centi.contacts.ui.components.EmptyState
import com.centi.contacts.ui.components.Kicker
import com.centi.contacts.ui.components.LocalSettings
import com.centi.contacts.ui.components.NmIconButton
import com.centi.contacts.ui.components.dotField
import com.centi.contacts.ui.components.mechanicalBorder
import com.centi.contacts.ui.theme.DialIcons
import com.centi.contacts.ui.theme.DotGlyphs
import com.centi.contacts.ui.theme.DotIcon
import com.centi.contacts.ui.theme.NmTheme
import com.centi.contacts.ui.theme.Spacing

/** What another app (usually CentiDial) asked for when it opened CentiContacts. */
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
enum class Tab(val title: String) { Contacts("Contacts"), Favourites("Favourites") }

/** Pages stacked over the tabs. */
sealed interface Page {
    data class Detail(val id: Long) : Page
    data class SaveTo(val number: String?, val email: String?, val name: String?) : Page
    data object SettingsPage : Page
}

/** Places a call the way Settings says (call now or open in the dialer). */
val LocalCall = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Room under scrolling content for the floating bottom bar. */
val DockClearance = 100.dp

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

    CompositionLocalProvider(LocalCall provides call) {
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
                        !state.granted || state.loading -> tab.title
                        tab == Tab.Contacts -> "All  ·  ${state.contacts.size}"
                        else -> "Favourites  ·  ${state.favourites.size}"
                    },
                    searchOpen = searchOpen,
                    onSearch = {
                        searchOpen = !searchOpen
                        if (!searchOpen) query = ""
                    },
                    onAdd = { ContactActions.add(context) },
                    onSettings = { nav.open(Page.SettingsPage) },
                )
                AnimatedVisibility(searchOpen, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    SearchField(query, onChange = { query = it }, modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s))
                }
                Box(Modifier.weight(1f)) {
                    when {
                        state.loading -> LoadingState("Reading contacts")
                        !state.granted -> EmptyState(
                            title = "Contacts access",
                            message = "CentiContacts reads the contacts stored on this phone. Nothing leaves your device.",
                            actionLabel = if (permanentlyDenied) "Open settings" else "Allow access",
                            onAction = if (permanentlyDenied) ({ ContactActions.appSettings(context) }) else requestAccess,
                        )
                        state.error != null -> EmptyState("Couldn't read contacts", state.error ?: "")
                        query.isNotBlank() -> SearchResults(query, state.contacts, nav)
                        tab == Tab.Contacts -> ContactsScreen(state, nav)
                        else -> FavouritesScreen(state, nav)
                    }
                }
            }

            BottomNav(
                selected = tab,
                onSelect = {
                    tab = it
                    searchOpen = false
                    query = ""
                },
                onDialer = { ContactActions.openDialer(context) },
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
            ) { page ->
                if (page != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .dotField()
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

/** "Contacts" in dot-matrix type, the current section under it, and the actions. */
@Composable
internal fun Header(
    section: String,
    searchOpen: Boolean,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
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
            Text("Contacts", style = NmTheme.type.screenTitle, color = colors.textPrimary, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                Spacer(Modifier.width(Spacing.s))
                Kicker(section, color = colors.gold)
            }
        }
        NmIconButton(if (searchOpen) DialIcons.Close else DialIcons.Search, if (searchOpen) "Close search" else "Search", onSearch)
        NmIconButton(DialIcons.PersonAdd, "New contact", onAdd)
        NmIconButton(DialIcons.Settings, "Settings", onSettings)
    }
}

@Composable
fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search names & numbers",
    autoFocus: Boolean = true,
) {
    val colors = NmTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autoFocus) runCatching { focus.requestFocus() } }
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
                    if (value.isEmpty()) Text(placeholder, style = NmTheme.type.title, color = colors.textTertiary)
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
 * The floating bottom bar, as in CentiDial: Contacts and Favourites switch lists; Dialer opens
 * CentiDial (or the phone's dialer).
 */
@Composable
internal fun BottomNav(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    onDialer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NmTheme.colors
    val tick = rememberTick()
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
            NavItem("Contacts", selected == Tab.Contacts, Modifier.weight(1f), onClick = {
                if (selected != Tab.Contacts) tick()
                onSelect(Tab.Contacts)
            }) { tint -> Icon(DialIcons.Person, null, tint = tint, modifier = Modifier.size(22.dp)) }
            NavItem("Favourites", selected == Tab.Favourites, Modifier.weight(1f), onClick = {
                if (selected != Tab.Favourites) tick()
                onSelect(Tab.Favourites)
            }) { tint -> Icon(DialIcons.Star, null, tint = tint, modifier = Modifier.size(22.dp)) }
            NavItem("Dialer", false, Modifier.weight(1f), onClick = onDialer) { tint ->
                DotIcon(DotGlyphs.ArcReactor, tint, size = 22.dp, showGrid = false)
            }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    selected: Boolean,
    modifier: Modifier,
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
        icon(if (selected) colors.textPrimary else colors.textTertiary)
        Spacer(Modifier.height(4.dp))
        Text(
            label.uppercase(),
            style = NmTheme.type.dotCaption.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = if (selected) colors.textPrimary else colors.textTertiary,
        )
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) colors.accent else Color.Transparent),
        )
    }
}
