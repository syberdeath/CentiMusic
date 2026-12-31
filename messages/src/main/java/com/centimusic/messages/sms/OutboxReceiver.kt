package com.centimusic.messages.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.centimusic.messages.data.Outbox

/** The time of a scheduled text, and setting the times again after a restart. */
class OutboxReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        when (intent.action) {
            ACTION_SEND -> Outbox.deliver(app, intent.getIntExtra(Outbox.EXTRA_ID, 0))
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED -> Outbox.resume(app)
        }
    }

    companion object {
        const val ACTION_SEND = "com.centimusic.messages.action.SEND_WAITING"
    }
}
