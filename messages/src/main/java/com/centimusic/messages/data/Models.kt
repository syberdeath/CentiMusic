package com.centimusic.messages.data

import androidx.compose.runtime.Immutable

@Immutable
data class Contact(
    val id: String,
    val name: String,
    /** Short line under the name in a chat: "Design, London". */
    val about: String,
)

enum class Sender { ME, THEM }

/** Delivery state of a message I sent. Messages from the other side are always [READ]. */
enum class Delivery { SENT, DELIVERED, READ }

@Immutable
data class Message(
    val id: Long,
    val sender: Sender,
    val text: String,
    /** Epoch millis. */
    val sentAt: Long,
    val delivery: Delivery = Delivery.READ,
)

@Immutable
data class Conversation(
    val id: String,
    val contact: Contact,
    val messages: List<Message>,
    val pinned: Boolean = false,
    val unread: Int = 0,
    /** The other side is typing a reply right now. */
    val typing: Boolean = false,
) {
    val last: Message? get() = messages.lastOrNull()
    val lastActivity: Long get() = last?.sentAt ?: 0L
}
