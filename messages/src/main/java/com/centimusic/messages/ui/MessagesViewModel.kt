package com.centimusic.messages.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centimusic.messages.data.ChatRepository
import com.centimusic.messages.data.Contact
import com.centimusic.messages.data.Conversation
import kotlinx.coroutines.flow.StateFlow

class MessagesViewModel : ViewModel() {
    private val repo = ChatRepository(viewModelScope)

    val conversations: StateFlow<List<Conversation>> = repo.conversations
    val contacts: List<Contact> get() = repo.contacts

    fun open(id: String) = repo.open(id)
    fun close() = repo.close()
    fun send(id: String, text: String) = repo.send(id, text)
    fun togglePin(id: String) = repo.togglePin(id)
    fun markRead(id: String) = repo.markRead(id)
    fun delete(id: String) = repo.delete(id)
    fun conversationWith(contactId: String): String? = repo.conversationWith(contactId)
}
