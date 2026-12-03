package com.centimusic.messages.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * In-memory chats. Nothing leaves the phone: the other side of every conversation is simulated, so
 * sending a message walks it through delivered → read → typing → a reply, like a real messenger.
 *
 * [conversations] is always ordered pinned first, then by most recent activity.
 */
class ChatRepository(
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    seed: List<Conversation> = SampleData.conversations(clock()),
    val contacts: List<Contact> = SampleData.contacts,
    private val timing: Timing = Timing(),
) {
    /** Delays of the simulated other side, in millis. */
    data class Timing(val deliver: Long = 400, val read: Long = 1_200, val typing: Long = 1_800)

    private val _conversations = MutableStateFlow(sorted(seed))
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private var nextId = (seed.flatMap { it.messages }.maxOfOrNull { it.id } ?: 0L) + 1
    private var openId: String? = null
    private var replyCursor = 0

    fun conversation(id: String): Conversation? = _conversations.value.firstOrNull { it.id == id }

    /** The chat on screen: its unread count is cleared and stays clear while replies arrive. */
    fun open(id: String) {
        openId = id
        edit(id) { it.copy(unread = 0) }
    }

    fun close() {
        openId = null
    }

    fun send(id: String, text: String) {
        val body = text.trim()
        if (body.isEmpty() || conversation(id) == null) return
        val mine = Message(nextId++, Sender.ME, body, clock(), Delivery.SENT)
        edit(id) { it.copy(messages = it.messages + mine) }

        scope.launch {
            delay(timing.deliver)
            setDelivery(id, mine.id, Delivery.DELIVERED)
            delay(timing.read)
            setDelivery(id, mine.id, Delivery.READ)
            edit(id) { it.copy(typing = true) }
            delay(timing.typing)
            val reply = Message(nextId++, Sender.THEM, SampleData.replies[replyCursor++ % SampleData.replies.size], clock())
            edit(id) {
                it.copy(
                    messages = it.messages + reply,
                    typing = false,
                    unread = if (openId == id) 0 else it.unread + 1,
                )
            }
        }
    }

    fun togglePin(id: String) = edit(id) { it.copy(pinned = !it.pinned) }

    fun markRead(id: String) = edit(id) { it.copy(unread = 0) }

    fun delete(id: String) {
        _conversations.update { list -> list.filterNot { it.id == id } }
    }

    /** The conversation with [contactId], created empty if there isn't one yet. Returns its id. */
    fun conversationWith(contactId: String): String? {
        _conversations.value.firstOrNull { it.contact.id == contactId }?.let { return it.id }
        val contact = contacts.firstOrNull { it.id == contactId } ?: return null
        val created = Conversation(id = "c-${contact.id}", contact = contact, messages = emptyList())
        _conversations.update { sorted(it + created) }
        return created.id
    }

    val unreadTotal: Int get() = _conversations.value.sumOf { it.unread }

    private fun setDelivery(id: String, messageId: Long, delivery: Delivery) = edit(id) { c ->
        c.copy(messages = c.messages.map { if (it.id == messageId) it.copy(delivery = delivery) else it })
    }

    private fun edit(id: String, change: (Conversation) -> Conversation) {
        _conversations.update { list -> sorted(list.map { if (it.id == id) change(it) else it }) }
    }

    private fun sorted(list: List<Conversation>) =
        list.sortedWith(compareByDescending<Conversation> { it.pinned }.thenByDescending { it.lastActivity })
}
