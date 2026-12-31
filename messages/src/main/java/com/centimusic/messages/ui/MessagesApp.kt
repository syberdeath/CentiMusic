package com.centimusic.messages.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centimusic.messages.OpenRequest
import com.centimusic.messages.ui.chat.ChatScreen
import com.centimusic.messages.ui.chat.ScheduledScreen
import com.centimusic.messages.ui.components.LedBadge
import com.centimusic.messages.ui.components.LocalMotion
import com.centimusic.messages.ui.components.Reactor
import com.centimusic.messages.ui.components.TechLines
import com.centimusic.messages.ui.inbox.InboxScreen
import com.centimusic.messages.ui.people.CallsScreen
import com.centimusic.messages.ui.people.ContactsScreen
import com.centimusic.messages.ui.permission.PermissionScreen
import com.centimusic.messages.ui.profile.ProfileScreen
import com.centimusic.messages.ui.settings.SettingsScreen
import com.centimusic.messages.ui.settings.SmsAppDialog
import com.centimusic.messages.ui.settings.askToBeSmsApp
import com.centimusic.messages.ui.settings.defaultAppsSettings
import com.centimusic.messages.ui.theme.NmIcons
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.theme.NmTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

enum class Tab(val label: String, val icon: ImageVector) {
    CHATS("Chats", NmIcons.Chat),
    CALLS("Calls", NmIcons.Phone),
    CONTACTS("Contacts", NmIcons.Users),
}

/** Pages pushed over the tabs, written as "kind:address". */
private object Route {
    const val SETTINGS = "settings"
    const val SCHEDULED = "scheduled"
    fun chat(address: String) = "chat:$address"
    fun search(address: String) = "search:$address"
    fun profile(address: String) = "profile:$address"
}

/** Height of the floating dock with its margins, not counting the system navigation bar under it. */
private val BAR = 80.dp

/** Permission gate, then three tabs with chats, profiles and settings pushed over them. */
@Composable
fun MessagesApp(openRequests: MutableStateFlow<OpenRequest?>, vm: MessagesViewModel = viewModel()) {
    val hasSms by vm.hasSms.collectAsStateWithLifecycle()
    val threads by vm.threads.collectAsStateWithLifecycle()
    val request by openRequests.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val starred by vm.starred.collectAsStateWithLifecycle()
    val waiting by vm.waiting.collectAsStateWithLifecycle()
    var incoming by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(Tab.CHATS) }
    var stack by rememberSaveable { mutableStateOf(listOf<String>()) }
    val motion = LocalMotion.current
    var booted by rememberSaveable { mutableStateOf(!motion) }

    fun push(route: String) { stack = stack + route }
    fun pop() { stack = stack.dropLast(1) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions() }

    // A tapped notification opens that sender's chat.
    LaunchedEffect(request) {
        request?.let { stack = listOf(Route.chat(it.address)); incoming = it.draft; openRequests.value = null }
    }
    BackHandler(enabled = stack.isNotEmpty()) { pop() }
    BackHandler(enabled = stack.isEmpty() && tab != Tab.CHATS) { tab = Tab.CHATS }

    // No bottom bar: CentiMessage is just your chats. Keep clear of the system navigation bar.
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
        SuiteBackdrop()
        if (!hasSms) {
            PermissionScreen(onResult = vm::refreshPermissions)
        } else AnimatedContent(
            targetState = stack,
            transitionSpec = {
                val dir = if (targetState.size >= initialState.size) 1 else -1
                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 3 * dir } + fadeIn(tween(240)))
                    .togetherWith(slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it / 4 * dir } + fadeOut(tween(200)))
            },
            contentKey = { it.lastOrNull() },
            label = "screen",
        ) { routes ->
            val route = routes.lastOrNull()
            val kind = route?.substringBefore(':')
            val address = route?.substringAfter(':', "").orEmpty()
            when {
                route == null -> Box(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(160))) },
                        label = "tab",
                    ) { current ->
                        when (current) {
                            Tab.CHATS -> InboxScreen(
                                threads = threads,
                                onOpen = { push(Route.chat(it)) },
                                onProfile = { push(Route.profile(it)) },
                                onTogglePin = vm::togglePin,
                                onMarkRead = vm::markSeen,
                                loadContacts = vm::contacts,
                                settings = settings,
                                onMarkAllRead = vm::markAllRead,
                                onSettings = { push(Route.SETTINGS) },
                                bottomInset = bottomInset,
                                scheduled = waiting.count { !it.held },
                                onScheduled = { push(Route.SCHEDULED) },
                            )
                            Tab.CALLS -> CallsScreen(
                                threads = threads,
                                onOpen = { push(Route.chat(it)) },
                                onProfile = { push(Route.profile(it)) },
                                onSettings = { push(Route.SETTINGS) },
                                bottomInset = bottomInset,
                            )
                            Tab.CONTACTS -> ContactsScreen(
                                loadContacts = vm::contacts,
                                onOpen = { push(Route.chat(it)) },
                                onSettings = { push(Route.SETTINGS) },
                                bottomInset = bottomInset,
                            )
                        }
                    }
                }
                route == Route.SETTINGS -> SettingsPage(vm, settings, threads, onBack = ::pop)
                route == Route.SCHEDULED -> ScheduledScreen(
                    items = waiting.filter { !it.held },
                    nameOf = vm::displayName,
                    onOpen = { push(Route.chat(it)) },
                    onBack = ::pop,
                )
                kind == "profile" -> {
                    val thread = vm.threadFor(address, threads)
                    val info = remember(address) { vm.contactInfo(address) }
                    val messagesFlow = remember(address) { vm.messagesFor(address) }
                    val messages by messagesFlow.collectAsStateWithLifecycle(emptyList())
                    val fallbackName = remember(address) { vm.displayName(address) }
                    ProfileScreen(
                        address = address,
                        name = thread?.name ?: fallbackName,
                        info = info,
                        messages = messages,
                        starred = starred,
                        muted = thread?.muted ?: false,
                        blocked = thread?.blocked ?: false,
                        onBack = ::pop,
                        onSearch = {
                            // Search opens the chat with its search bar up, replacing a chat underneath.
                            stack = stack.dropLast(1).filterNot { it == Route.chat(address) } + Route.search(address)
                        },
                        onMute = { vm.setMuted(address, it) },
                        onBlock = { vm.setBlocked(address, it) },
                        onTheme = { push(Route.SETTINGS) },
                        onChatSettings = { push(Route.SETTINGS) },
                    )
                }
                else -> {
                    val thread = vm.threadFor(address, threads)
                    val messagesFlow = remember(address) { vm.messagesFor(address) }
                    val messages by messagesFlow.collectAsStateWithLifecycle(emptyList())
                    val name = remember(address, thread?.name) { thread?.name ?: vm.displayName(address) }
                    val contactPhoto = remember(address) { vm.contactInfo(address).photoUri }
                    val photo = thread?.photoUri ?: contactPhoto

                    // Reading a chat clears its unread count and its notification, including texts that arrive while open.
                    LaunchedEffect(thread?.id, thread?.last?.id) { thread?.let(vm::markSeen) }

                    ChatScreen(
                        address = address,
                        name = name,
                        messages = messages,
                        canReply = (thread?.replyable ?: true),
                        onBack = ::pop,
                        onSend = { vm.send(address, it) },
                        photoUri = photo,
                        starred = starred,
                        onToggleStar = vm::toggleStar,
                        onProfile = { push(Route.profile(address)) },
                        startSearch = kind == "search",
                        waiting = remember(waiting, address) { vm.waitingFor(address, waiting) },
                        onSchedule = { text, at -> vm.schedule(address, text, at) },
                        onTakeBack = { vm.takeBack(it.id) },
                        onSendNow = { vm.sendNow(it.id) },
                        savedReplies = settings.savedReplies,
                        onSaveReplies = { list -> vm.updateSettings { it.copy(savedReplies = list) } },
                        incomingDraft = incoming,
                        onDraftTaken = { incoming = null },
                    )
                }
            }
        }

        AnimatedVisibility(!booted, enter = fadeIn(), exit = fadeOut(tween(350))) {
            BootSplash(onDone = { booted = true })
        }
    }
}

@Composable
private fun SettingsPage(
    vm: MessagesViewModel,
    settings: com.centimusic.messages.data.Settings,
    threads: List<com.centimusic.messages.data.Thread>?,
    onBack: (() -> Unit)?,
    bottomInset: Dp = 0.dp,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val smsApp by vm.smsApp.collectAsStateWithLifecycle()
    var asking by rememberSaveable { mutableStateOf(false) }
    var refused by rememberSaveable { mutableStateOf(false) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) {
        vm.refreshPermissions()
        refused = !vm.smsApp.value
    }
    if (asking) SmsAppDialog(
        onConfirm = {
            asking = false
            runCatching { ask.launch(askToBeSmsApp(context)) }.onFailure { refused = true }
        },
        onDismiss = { asking = false },
    )
    SettingsScreen(
        smsApp = smsApp,
        smsAppRefused = refused,
        onSmsApp = { if (smsApp) runCatching { context.startActivity(defaultAppsSettings()) } else asking = true },
        settings = settings,
        unread = threads.orEmpty().filter { !it.blocked }.sumOf { it.unread },
        onChange = vm::updateSettings,
        onMarkAllRead = vm::markAllRead,
        onBack = onBack,
        blocked = threads.orEmpty().filter { it.blocked },
        onUnblock = { vm.setBlocked(it, false) },
        bottomInset = bottomInset,
    )
}


/** A second-long start-up: the cell charges segment by segment, then the name fades in. Tap to skip. */
@Composable
private fun BootSplash(onDone: () -> Unit) {
    val c = NmTheme.colors
    val charge = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        charge.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        title.animateTo(1f, tween(300))
        delay(250)
        onDone()
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDone),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Reactor(size = 148.dp, charge = charge.value)
        Spacer(Modifier.height(28.dp))
        Text(
            "CentiMessage",
            style = NmTheme.type.display,
            color = c.textPrimary,
            modifier = Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 16.dp.toPx() },
        )
        Spacer(Modifier.height(18.dp))
        TechLines(Modifier.width(220.dp).graphicsLayer { alpha = title.value })
    }
}
