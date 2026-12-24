package com.centimusic.messages.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import android.util.Log

/**
 * What only the phone's SMS app may do: write to Android's store of texts.
 *
 * CentiMessage works beside another SMS app, but Android then holds back texts made for automatic
 * code filling for three hours, so some codes seem never to arrive. The SMS app is exempt. In
 * return it has to save every text itself, because Android no longer does.
 */
object SmsBox {
    private const val TAG = "SmsBox"

    fun isSmsApp(context: Context): Boolean = Telephony.Sms.getDefaultSmsPackage(context) == context.packageName

    /** Saves a text that just arrived. Returns false when Android refused it. */
    fun saveIncoming(context: Context, address: String, body: String, sentAt: Long, subscription: Int?): Boolean = insert(
        context, Telephony.Sms.Inbox.CONTENT_URI,
        ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.DATE_SENT, sentAt)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.SEEN, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
            subscription?.let { put(Telephony.Sms.SUBSCRIPTION_ID, it) }
        },
    ) != null

    /** Records a text on its way out; [finishOutgoing] marks how it went. */
    fun startOutgoing(context: Context, address: String, body: String): Uri? = insert(
        context, Telephony.Sms.CONTENT_URI,
        ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
        },
    )

    /** A long text reports once per part: one failed part means the text failed. */
    fun finishOutgoing(context: Context, row: Uri, ok: Boolean) {
        val type = if (ok) Telephony.Sms.MESSAGE_TYPE_SENT else Telephony.Sms.MESSAGE_TYPE_FAILED
        attempt { context.contentResolver.update(row, ContentValues().apply { put(Telephony.Sms.TYPE, type) }, "${Telephony.Sms.TYPE} != ${Telephony.Sms.MESSAGE_TYPE_FAILED}", null) }
    }

    fun discard(context: Context, row: Uri) {
        attempt { context.contentResolver.delete(row, null, null) }
    }

    /** Marks threads as read for every app on the phone, not just this one. */
    fun markRead(context: Context, threadIds: Collection<Long>) {
        if (threadIds.isEmpty() || !isSmsApp(context)) return
        val values = ContentValues().apply { put(Telephony.Sms.READ, 1); put(Telephony.Sms.SEEN, 1) }
        threadIds.forEach { id ->
            attempt { context.contentResolver.update(Telephony.Sms.CONTENT_URI, values, "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0", arrayOf(id.toString())) }
        }
    }

    /** The SIM a text came in on, when Android says. */
    fun subscriptionOf(intent: Intent): Int? =
        intent.getIntExtra("android.telephony.extra.SUBSCRIPTION_INDEX", intent.getIntExtra("subscription", -1)).takeIf { it >= 0 }

    private fun insert(context: Context, uri: Uri, values: ContentValues): Uri? = attempt { context.contentResolver.insert(uri, values) }

    private fun <T> attempt(block: () -> T?): T? = try {
        block()
    } catch (e: RuntimeException) {
        Log.w(TAG, "SMS store refused a change", e)
        null
    }
}
