package com.centimusic.messages.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.centimusic.messages.data.SmsBox

/**
 * Incoming texts: one notification per message, with the one-time code pulled out when there is one.
 *
 * Android sends every app SMS_RECEIVED, and the phone's SMS app SMS_DELIVER as well. As the SMS app,
 * CentiMessage saves the text on SMS_DELIVER and skips the second copy.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val deliver = intent.action == Telephony.Sms.Intents.SMS_DELIVER_ACTION
        if (!deliver && intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!deliver && SmsBox.isSmsApp(context)) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        // A long text arrives as several parts from the same sender.
        parts.filterNotNull().groupBy { it.displayOriginatingAddress.orEmpty() }.forEach { (address, pieces) ->
            val body = pieces.joinToString("") { it.displayMessageBody.orEmpty() }
            if (deliver) SmsBox.saveIncoming(context, address, body, pieces.first().timestampMillis, SmsBox.subscriptionOf(intent))
            if (body.isNotBlank()) Notifier.showIncoming(context, address, body)
        }
    }
}
