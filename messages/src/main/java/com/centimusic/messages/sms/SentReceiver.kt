package com.centimusic.messages.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.centimusic.messages.MainActivity
import com.centimusic.messages.data.SmsBox

/** Result of an outgoing text. Success needs no word; a failure gets one. */
class SentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // As the phone's SMS app, CentiMessage keeps the record of the text itself.
        intent.data?.let { SmsBox.finishOutgoing(context, it, resultCode == Activity.RESULT_OK) }
        if (resultCode != Activity.RESULT_OK) {
            val to = intent.getStringExtra(EXTRA_TO)
            // A scheduled text goes out with the app closed, where a passing message is easily missed.
            if (MainActivity.visible || to == null) {
                Toast.makeText(context, "Message not sent. Check your signal and SIM.", Toast.LENGTH_LONG).show()
            } else {
                Notifier.showNotSent(context, to)
            }
        }
    }

    companion object {
        const val EXTRA_TO = "com.centimusic.messages.extra.TO"
    }
}
