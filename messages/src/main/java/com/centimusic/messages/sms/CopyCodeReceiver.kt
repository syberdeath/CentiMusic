package com.centimusic.messages.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

/** The "Copy code" button on a notification. */
class CopyCodeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(EXTRA_CODE) ?: return
        copyToClipboard(context, code, sensitive = true, label = "Code copied")
        val id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        if (id != 0) NotificationManagerCompat.from(context).cancel(id)
    }

    companion object {
        const val EXTRA_CODE = "code"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
