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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centimusic.messages.ui.chat.ChatScreen
import com.centimusic.messages.ui.inbox.InboxScreen
import com.centimusic.messages.ui.theme.NmTheme

/** Two screens: the inbox, and one chat slid in over it. */
@Composable
fun MessagesApp(vm: MessagesViewModel = viewModel()) {
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(openId) { openId?.let(vm::open) ?: vm.close() }
    // A chat that no longer exists (deleted) falls back to the inbox.
    LaunchedEffect(openId, conversations) {
        if (openId != null && conversations.none { it.id == openId }) openId = null
    }
    BackHandler(enabled = openId != null) { openId = null }

    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
        AnimatedContent(
            targetState = openId,
            transitionSpec = {
                val forward = targetState != null
                val dir = if (forward) 1 else -1
                (slideInHorizontally(tween(320)) { it / 3 * dir } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(320)) { -it / 3 * dir } + fadeOut(tween(180)))
            },
            label = "screen",
        ) { id ->
            val chat = id?.let { cid -> conversations.firstOrNull { it.id == cid } }
            if (chat == null) {
                InboxScreen(
                    conversations = conversations,
                    contacts = vm.contacts,
                    onOpen = { openId = it },
                    onStart = { contactId -> vm.conversationWith(contactId)?.let { openId = it } },
                    onTogglePin = vm::togglePin,
                    onMarkRead = vm::markRead,
                    onDelete = vm::delete,
                )
            } else {
                ChatScreen(
                    conversation = chat,
                    onBack = { openId = null },
                    onSend = { vm.send(chat.id, it) },
                )
            }
        }
    }
}
