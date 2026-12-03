package com.centimusic.messages.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Incoming texts: one notification per message, with the one-time code pulled out when there is one. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        // A long text arrives as several parts from the same sender.
        parts.filterNotNull().groupBy { it.displayOriginatingAddress.orEmpty() }.forEach { (address, pieces) ->
            val body = pieces.joinToString("") { it.displayMessageBody.orEmpty() }
            if (body.isNotBlank()) Notifier.showIncoming(context, address, body)
        }
    }
}
