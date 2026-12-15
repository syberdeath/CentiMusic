package com.centimusic.messages.data

import androidx.compose.runtime.Immutable

enum class Sender { ME, THEM }

enum class Status { RECEIVED, SENT, SENDING, FAILED }

@Immutable
data class Sms(
    val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    /** Epoch millis. */
    val date: Long,
    val sender: Sender,
    val status: Status,
    val read: Boolean,
) {
    val otp: String? by lazy { if (sender == Sender.THEM) SmsClassifier.otp(body) else null }
}

/** One row of the inbox: a thread and its latest message. */
@Immutable
data class Thread(
    val id: Long,
    val address: String,
    val name: String,
    val last: Sms,
    val unread: Int,
    val pinned: Boolean,
    /** Contact photo thumbnail, when the sender is a saved contact with a photo. */
    val photoUri: String? = null,
    /** No notifications from this conversation. */
    val muted: Boolean = false,
    /** Hidden from the chat list and silenced, until unblocked. */
    val blocked: Boolean = false,
) {
    /** Letter senders ("HDFCBK") don't accept replies. */
    val replyable: Boolean get() = !SmsClassifier.isBusiness(address)
}

@Immutable
data class PhoneContact(val name: String, val number: String)

/** What the phone's contacts know about a sender. Everything is null for unknown numbers. */
@Immutable
data class ContactInfo(
    val name: String? = null,
    val photoUri: String? = null,
    /** content://com.android.contacts/contacts/lookup/… for opening the saved contact. */
    val lookupUri: String? = null,
)
