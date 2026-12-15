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
import com.centimusic.messages.ui.chat.ChatScreen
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
import com.centimusic.messages.ui.theme.NmIcons
import com.centimusic.messages.ui.theme.NmTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

enum class Tab(val label: String, val icon: ImageVector) {
    CHATS("Chats", NmIcons.Chat),
    CALLS("Calls", NmIcons.Phone),
    CONTACTS("Contacts", NmIcons.Users),
    SETTINGS("Settings", NmIcons.Settings),
}

/** Pages pushed over the tabs, written as "kind:address". */
private object Route {
    const val SETTINGS = "settings"
    fun chat(address: String) = "chat:$address"
    fun search(address: String) = "search:$address"
    fun profile(address: String) = "profile:$address"
}

/** Height of the bottom bar, not counting the system navigation bar under it. */
private val BAR = 68.dp

/** Permission gate, then four tabs with chats, profiles and settings pushed over them. */
@Composable
fun MessagesApp(openRequests: MutableStateFlow<String?>, vm: MessagesViewModel = viewModel()) {
    val hasSms by vm.hasSms.collectAsStateWithLifecycle()
    val threads by vm.threads.collectAsStateWithLifecycle()
    val request by openRequests.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val starred by vm.starred.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.CHATS) }
    var stack by rememberSaveable { mutableStateOf(listOf<String>()) }
    val motion = LocalMotion.current
    var booted by rememberSaveable { mutableStateOf(!motion) }

    fun push(route: String) { stack = stack + route }
    fun pop() { stack = stack.dropLast(1) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions() }

    // A tapped notification opens that sender's chat.
    LaunchedEffect(request) {
        request?.let { stack = listOf(Route.chat(it)); openRequests.value = null }
    }
    BackHandler(enabled = stack.isNotEmpty()) { pop() }
    BackHandler(enabled = stack.isEmpty() && tab != Tab.CHATS) { tab = Tab.CHATS }

    val unread = threads.orEmpty().filter { !it.blocked }.sumOf { it.unread }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = BAR + navInset

    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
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
                                onSettings = { tab = Tab.SETTINGS },
                                bottomInset = bottomInset,
                            )
                            Tab.CALLS -> CallsScreen(
                                threads = threads,
                                onOpen = { push(Route.chat(it)) },
                                onProfile = { push(Route.profile(it)) },
                                bottomInset = bottomInset,
                            )
                            Tab.CONTACTS -> ContactsScreen(
                                loadContacts = vm::contacts,
                                onOpen = { push(Route.chat(it)) },
                                bottomInset = bottomInset,
                            )
                            Tab.SETTINGS -> SettingsPage(vm, settings, threads, onBack = null, bottomInset = bottomInset)
                        }
                    }
                    BottomBar(tab, unread, { tab = it }, Modifier.align(Alignment.BottomCenter))
                }
                route == Route.SETTINGS -> SettingsPage(vm, settings, threads, onBack = ::pop)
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
    SettingsScreen(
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

/** Chats · Calls · Contacts · Settings. The active tab glows red with a dotted underline. */
@Composable
internal fun BottomBar(tab: Tab, unread: Int, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    Column(modifier.fillMaxWidth().background(c.surface)) {
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
        Row(Modifier.fillMaxWidth().height(BAR).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Tab.entries.forEach { t ->
                val on = t == tab
                val tint by animateColorAsState(if (on) c.accent else c.textSecondary, tween(220), label = "tab")
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = androidx.compose.material3.ripple(bounded = false, radius = 36.dp),
                            role = Role.Tab,
                        ) { onSelect(t) }
                        .semantics { contentDescription = if (t == Tab.CHATS && unread > 0) "${t.label}, $unread unread" else t.label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        Icon(t.icon, null, tint = tint, modifier = Modifier.size(24.dp))
                        if (t == Tab.CHATS && unread > 0 && !on) {
                            LedBadge(unread, Modifier.align(Alignment.TopEnd).graphicsLayer { translationX = 14.dp.toPx(); translationY = -8.dp.toPx() }, live = false)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(t.label, color = tint, fontSize = 12.sp, lineHeight = 14.sp)
                    Spacer(Modifier.height(5.dp))
                    // Dotted underline, Nothing style.
                    AnimatedVisibility(on, enter = fadeIn() + scaleIn(initialScale = 0.3f), exit = fadeOut() + scaleOut(targetScale = 0.3f)) {
                        Canvas(Modifier.width(40.dp).height(3.dp)) {
                            val n = 8
                            val step = size.width / n
                            for (i in 0 until n) drawCircle(c.accent, 1.2.dp.toPx(), Offset(step * (i + 0.5f), size.height / 2))
                        }
                    }
                    if (!on) Spacer(Modifier.height(3.dp))
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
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
            "Messages",
            style = NmTheme.type.display,
            color = c.textPrimary,
            modifier = Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 16.dp.toPx() },
        )
        Spacer(Modifier.height(18.dp))
        TechLines(Modifier.width(220.dp).graphicsLayer { alpha = title.value })
    }
}
