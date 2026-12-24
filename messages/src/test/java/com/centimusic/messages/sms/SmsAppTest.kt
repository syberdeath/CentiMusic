package com.centimusic.messages.sms

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import com.centimusic.messages.data.SmsBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowTelephony

/** CentiMessage as the phone's SMS app: it can be chosen, and it keeps every text. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmsAppTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    /** Android's SMS store, as far as these tests need it. */
    class Store : ContentProvider() {
        override fun onCreate() = true
        override fun getType(uri: Uri): String? = null
        override fun query(uri: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
        override fun insert(uri: Uri, values: ContentValues?): Uri {
            rows += ContentValues(values)
            return ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, rows.size.toLong())
        }
        override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<String>?): Int {
            val row = rows[ContentUris.parseId(uri).toInt() - 1]
            if (row.getAsInteger(Telephony.Sms.TYPE) != Telephony.Sms.MESSAGE_TYPE_FAILED) row.putAll(values)
            return 1
        }
        override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
        companion object { val rows = mutableListOf<ContentValues>() }
    }

    @Before fun setUp() {
        Store.rows.clear()
        Robolectric.buildContentProvider(Store::class.java).create("sms")
    }

    private fun smsApp(on: Boolean) = ShadowTelephony.ShadowSms.setDefaultSmsPackage(if (on) context.packageName else "com.other.sms")

    @Test fun hasEverythingAndroidAsksOfAnSmsApp() {
        val pm = context.packageManager
        val deliver = pm.queryBroadcastReceivers(Intent(Telephony.Sms.Intents.SMS_DELIVER_ACTION).setPackage(context.packageName), 0)
        assertEquals("android.permission.BROADCAST_SMS", deliver.single().activityInfo.permission)
        val mms = pm.queryBroadcastReceivers(Intent(Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION).setType("application/vnd.wap.mms-message").setPackage(context.packageName), 0)
        assertEquals("android.permission.BROADCAST_WAP_PUSH", mms.single().activityInfo.permission)
        for (scheme in listOf("sms", "smsto", "mms", "mmsto")) {
            val to = Uri.parse("$scheme:123")
            val reply = pm.queryIntentServices(Intent("android.intent.action.RESPOND_VIA_MESSAGE", to).setPackage(context.packageName), 0)
            assertEquals(scheme, "android.permission.SEND_RESPOND_VIA_MESSAGE", reply.single().serviceInfo.permission)
            assertEquals(scheme, 1, pm.queryIntentActivities(Intent(Intent.ACTION_SENDTO, to).setPackage(context.packageName), 0).size)
        }
    }

    @Test fun savesTheTextOnceAsSmsApp() {
        smsApp(true)
        SmsReceiver().onReceive(context, text(Telephony.Sms.Intents.SMS_DELIVER_ACTION))
        SmsReceiver().onReceive(context, text(Telephony.Sms.Intents.SMS_RECEIVED_ACTION))
        val row = Store.rows.single()
        assertEquals("hellohello", row.getAsString(Telephony.Sms.BODY))
        assertEquals("+46708251358", row.getAsString(Telephony.Sms.ADDRESS))
        assertEquals(Telephony.Sms.MESSAGE_TYPE_INBOX, row.getAsInteger(Telephony.Sms.TYPE))
        assertEquals(0, row.getAsInteger(Telephony.Sms.READ))
        assertEquals(3, row.getAsInteger(Telephony.Sms.SUBSCRIPTION_ID))
    }

    @Test fun writesNothingBesideAnotherSmsApp() {
        smsApp(false)
        SmsReceiver().onReceive(context, text(Telephony.Sms.Intents.SMS_RECEIVED_ACTION))
        assertFalse(SmsBox.isSmsApp(context))
        assertTrue(Store.rows.isEmpty())
    }

    @Test fun oneFailedPartMeansTheTextFailed() {
        val row = SmsBox.startOutgoing(context, "+971501234567", "hi")!!
        assertEquals(Telephony.Sms.MESSAGE_TYPE_OUTBOX, Store.rows.single().getAsInteger(Telephony.Sms.TYPE))
        SmsBox.finishOutgoing(context, row, ok = false)
        SmsBox.finishOutgoing(context, row, ok = true)
        assertEquals(Telephony.Sms.MESSAGE_TYPE_FAILED, Store.rows.single().getAsInteger(Telephony.Sms.TYPE))
    }

    /** The well-known GSM 7-bit sample from +46708251358 saying "hellohello". */
    private fun text(action: String): Intent {
        val pdu = "07911326040000F0040B916407281553F80000208062917314080AE8329BFD4697D9EC37"
            .chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return Intent(action).putExtra("pdus", arrayOf<Any>(pdu)).putExtra("format", "3gpp").putExtra("subscription", 3)
    }
}
