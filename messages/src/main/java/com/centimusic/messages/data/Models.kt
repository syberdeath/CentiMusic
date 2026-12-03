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
    val transaction: SmsClassifier.Transaction? by lazy {
        if (sender == Sender.THEM) SmsClassifier.transaction(body) else null
    }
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
    val category: SmsClassifier.Category,
) {
    /** Letter senders ("HDFCBK") don't accept replies. */
    val replyable: Boolean get() = !SmsClassifier.isBusiness(address)
}

@Immutable
data class PhoneContact(val name: String, val number: String)
