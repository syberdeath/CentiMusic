package com.centimusic.messages.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centimusic.messages.ui.chat.ChatScreen
import com.centimusic.messages.ui.inbox.InboxScreen
import com.centimusic.messages.ui.permission.PermissionScreen
import com.centimusic.messages.ui.settings.SettingsScreen
import com.centimusic.messages.ui.theme.NmTheme
import kotlinx.coroutines.flow.MutableStateFlow

/** Route for the settings screen; every other non-null route is a phone number. */
private const val SETTINGS = "#settings"

/** Permission gate, then the inbox with one chat slid in over it. Chats are keyed by phone number. */
@Composable
fun MessagesApp(openRequests: MutableStateFlow<String?>, vm: MessagesViewModel = viewModel()) {
    val hasSms by vm.hasSms.collectAsStateWithLifecycle()
    val threads by vm.threads.collectAsStateWithLifecycle()
    val request by openRequests.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var openAddress by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions() }

    // A tapped notification opens that sender's chat.
    LaunchedEffect(request) {
        request?.let { openAddress = it; openRequests.value = null }
    }
    BackHandler(enabled = openAddress != null) { openAddress = null }

    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
        if (!hasSms) {
            PermissionScreen(onResult = vm::refreshPermissions)
        } else AnimatedContent(
            targetState = openAddress,
            transitionSpec = {
                val dir = if (targetState != null) 1 else -1
                (slideInHorizontally(tween(320)) { it / 3 * dir } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(320)) { -it / 3 * dir } + fadeOut(tween(180)))
            },
            label = "screen",
        ) { address ->
            if (address == null) {
                InboxScreen(
                    threads = threads,
                    onOpen = { openAddress = it },
                    onTogglePin = vm::togglePin,
                    onMarkRead = vm::markSeen,
                    loadContacts = vm::contacts,
                    settings = settings,
                    onMarkAllRead = vm::markAllRead,
                    onSettings = { openAddress = SETTINGS },
                )
            } else if (address == SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    unread = threads.orEmpty().sumOf { it.unread },
                    onChange = vm::updateSettings,
                    onMarkAllRead = vm::markAllRead,
                    onBack = { openAddress = null },
                )
            } else {
                val thread = vm.threadFor(address, threads)
                val messagesFlow = remember(address) { vm.messagesFor(address) }
                val messages by messagesFlow.collectAsStateWithLifecycle(emptyList())
                val name = remember(address, thread?.name) { thread?.name ?: vm.displayName(address) }

                // Reading a chat clears its unread count and its notification, including texts that arrive while open.
                LaunchedEffect(thread?.id, thread?.last?.id) { thread?.let(vm::markSeen) }

                ChatScreen(
                    address = address,
                    name = name,
                    messages = messages,
                    canReply = (thread?.replyable ?: true),
                    onBack = { openAddress = null },
                    onSend = { vm.send(address, it) },
                )
            }
        }
    }
}
