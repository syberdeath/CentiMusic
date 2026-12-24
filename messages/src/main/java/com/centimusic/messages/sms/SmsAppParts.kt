package com.centimusic.messages.sms

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.centimusic.messages.data.SmsRepository

// Android only lets an app be the phone's SMS app when it also has these two parts.

/** Picture messages (MMS) reach the SMS app here. CentiMessage can't open them, so it says one came. */
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // The second byte is the kind of message; 0x82 is a new one, the rest are delivery reports.
        val data = intent.getByteArrayExtra("data") ?: return
        if (data.size > 1 && data[1] == 0x82.toByte()) Notifier.showPictureMessage(context)
    }
}

/** "Can't talk now" replies sent from the phone app while a call rings. */
class QuickReplyService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val text = intent?.getStringExtra(Intent.EXTRA_TEXT)
        val to = intent?.data?.schemeSpecificPart?.substringBefore('?').orEmpty()
        if (!text.isNullOrBlank()) {
            val repo = SmsRepository(applicationContext)
            to.split(',', ';').map { it.trim().trimStart('/') }.filter { it.isNotEmpty() }.forEach { repo.send(it, text) }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
