package com.centidial

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.provider.CallLog
import android.telecom.TelecomManager
import com.centidial.call.CallActivity
import com.centidial.call.CallAlerts
import com.centidial.call.CallAlerts.Plan
import com.centidial.call.CallInfo
import com.centidial.call.CallNotifications
import com.centidial.call.CallPhase
import com.centidial.call.CallsState
import com.centidial.call.MissedCallReceiver
import com.centidial.call.MissedCalls
import com.centidial.data.IncomingStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IncomingAndMissedCallsTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val shown: Notification? get() = shadowOf(manager).getNotification(MissedCalls.ID)

    private fun missed(count: Int, number: String?) = MissedCallReceiver().onReceive(
        app,
        Intent(TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION)
            .putExtra(TelecomManager.EXTRA_NOTIFICATION_COUNT, count)
            .putExtra(TelecomManager.EXTRA_NOTIFICATION_PHONE_NUMBER, number),
    )

    // ---- Missed calls ----

    @Test fun androidsMissedCallTapOpensCentiDial() {
        val tap = Intent(Intent.ACTION_VIEW).setType(CallLog.Calls.CONTENT_TYPE)
        val target = app.packageManager.queryIntentActivities(Intent(tap).setPackage(app.packageName), 0)
        assertEquals(MainActivity::class.java.name, target.single().activityInfo.name)
        assertTrue(MainActivity.wantsRecents(tap))
    }

    @Test fun otherIntentsDoNotOpenRecents() {
        assertFalse(MainActivity.wantsRecents(Intent(Intent.ACTION_MAIN)))
        assertFalse(MainActivity.wantsRecents(Intent(Intent.ACTION_DIAL)))
    }

    @Test fun androidHandsMissedCallsToCentiDial() {
        val note = Intent(TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION).setPackage(app.packageName)
        val receiver = app.packageManager.queryBroadcastReceivers(note, 0).single().activityInfo
        assertEquals(MissedCallReceiver::class.java.name, receiver.name)
        assertTrue(receiver.exported)
    }

    @Test fun missedCallShowsNumberAndOpensRecents() {
        missed(1, "+15550102030")
        val n = shown!!
        assertEquals("Missed call", n.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertEquals("+15550102030", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(listOf("Call back", "Message"), n.actions.map { it.title.toString() })
        val opens = shadowOf(n.contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, opens.component?.className)
        assertTrue(MainActivity.wantsRecents(opens))
    }

    @Test fun severalMissedCallsShowTheCount() {
        missed(3, null)
        assertEquals("3 missed calls", shown!!.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertNull(shown!!.actions)
    }

    @Test fun zeroMissedCallsTakesItAway() {
        missed(1, "+15550102030")
        assertNotNull(shown)
        missed(0, null)
        assertNull(shown)
    }

    @Test fun callingThePersonBackTakesItAway() {
        missed(1, "+15550102030")
        MissedCalls.onTalkingTo(app, "+15550199999")
        assertNotNull(shown)
        MissedCalls.onTalkingTo(app, "+15550102030")
        assertNull(shown)
    }

    // ---- Incoming calls ----

    @Test fun phoneInUseOpensTheCallScreen() {
        assertEquals(Plan(true, false), CallAlerts.plan(IncomingStyle.FULL_SCREEN, inUse = true, canPopUp = true, doNotDisturb = false))
    }

    @Test fun popUpChoiceFallsBackToTheCallScreenWhenBlocked() {
        assertEquals(Plan(false, true), CallAlerts.plan(IncomingStyle.POP_UP, inUse = true, canPopUp = true, doNotDisturb = false))
        assertEquals(Plan(true, false), CallAlerts.plan(IncomingStyle.POP_UP, inUse = true, canPopUp = false, doNotDisturb = false))
    }

    @Test fun lockedPhoneUsesBothButRespectsDoNotDisturb() {
        for (style in IncomingStyle.entries) {
            assertEquals(Plan(true, true), CallAlerts.plan(style, inUse = false, canPopUp = true, doNotDisturb = false))
            assertEquals(Plan(false, true), CallAlerts.plan(style, inUse = false, canPopUp = true, doNotDisturb = true))
        }
    }

    @Test fun ringingNotificationPopsUpOnlyWhenAsked() {
        val call = CallInfo(1, "+15550102030", "Aki", null, CallPhase.Ringing, 0, false, false, false, null)
        CallNotifications.ensureChannels(app)

        CallNotifications.update(app, CallsState(primary = call), popUp = true)
        val loud = shadowOf(manager).allNotifications.single()
        assertEquals(CallNotifications.CHANNEL_INCOMING, loud.channelId)
        assertEquals(CallActivity::class.java.name, shadowOf(loud.fullScreenIntent).savedIntent.component?.className)

        CallNotifications.update(app, CallsState(primary = call), popUp = false)
        val quiet = shadowOf(manager).allNotifications.single()
        assertNull(quiet.fullScreenIntent)
        assertEquals(listOf("Decline", "Answer"), quiet.actions.map { it.title.toString() })
    }
}
