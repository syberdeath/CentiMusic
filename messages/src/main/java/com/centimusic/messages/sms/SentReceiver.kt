package com.centimusic.messages.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/** Result of an outgoing text. Success needs no word; a failure gets one. */
class SentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (resultCode != Activity.RESULT_OK) {
            Toast.makeText(context, "Message not sent. Check your signal and SIM.", Toast.LENGTH_LONG).show()
        }
    }
}
