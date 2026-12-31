package com.centidial

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import com.centidial.call.CallBackReceiver
import com.centidial.call.CallBackTime
import com.centidial.call.CallBacks
import com.centidial.data.CallNotes
import com.centidial.data.DialSettings
import com.centidial.data.SpeedDial
import org.junit.After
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
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CallBackAndNotesTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val number = "+15550102030"

    /** The stores live as long as the process, which tests share. */
    @After fun clear() {
        CallBacks.state(app).value.forEach { CallBacks.cancel(app, it.id) }
        CallNotes.state(app).value.forEach { (key, notes) -> notes.forEach { CallNotes.remove(app, key, it) } }
        DialSettings.update(app) { it.copy(speedDial = emptyMap()) }
    }

    @Test fun reminderIsSetShownAndGone() {
        val at = System.currentTimeMillis() + 600_000
        val item = CallBacks.add(app, number, "Ana", at)!!
        assertEquals(at, shadowOf(alarms).peekNextScheduledAlarm()!!.triggerAtMs)
        CallBackReceiver().onReceive(app, shadowOf(shadowOf(alarms).peekNextScheduledAlarm()!!.operation).savedIntent)
        val shown = shadowOf(manager).getNotification("call_back", item.id)
        assertEquals("Call back Ana", shown.extras.getCharSequence("android.title").toString())
        assertEquals(listOf("Call", "In 10 min"), shown.actions.map { it.title.toString() })
        assertTrue(CallBacks.state(app).value.isEmpty())
        // "In 10 min" takes the notification away and sets it again.
        CallBackReceiver().onReceive(app, shadowOf(shown.actions[1].actionIntent).savedIntent)
        assertNull(shadowOf(manager).getNotification("call_back", item.id))
        assertEquals("Ana", CallBacks.state(app).value.single().name)
    }

    @Test fun oneReminderPerPerson() {
        CallBacks.add(app, number, "Ana", 2_000)
        CallBacks.add(app, "+1 555 010 2030", "Ana", 1_000)
        CallBacks.add(app, "+15550199999", null, 500)
        assertEquals(listOf(500L, 1_000L), CallBacks.state(app).value.map { it.at })
        assertNull("nobody to call", CallBacks.add(app, "", null, 1))
    }

    @Test fun remindersComeBackAfterARestart() {
        CallBacks.add(app, number, "Ana", System.currentTimeMillis() + 60_000)
        shadowOf(alarms).scheduledAlarms.toList().forEach { alarms.cancel(it.operation!!) }
        assertNull(shadowOf(alarms).peekNextScheduledAlarm())
        CallBackReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNotNull(shadowOf(alarms).peekNextScheduledAlarm())
    }

    @Test fun eveningIsOnlyOfferedBeforeIt() {
        val noon = ZonedDateTime.of(2026, 5, 12, 12, 0, 0, 0, ZoneId.of("UTC"))
        assertTrue(CallBackTime.EVENING in CallBackTime.offered(noon))
        assertFalse(CallBackTime.EVENING in CallBackTime.offered(noon.withHour(18).withMinute(45)))
        assertEquals(noon.plusHours(21), CallBackTime.TOMORROW.from(noon))
    }

    @Test fun notesFollowTheNumberInAnyFormat() {
        CallNotes.add(app, number, "  Wants the invoice ", at = 1)
        CallNotes.add(app, "(555) 010-2030", "Paid", at = 2)
        CallNotes.add(app, number, "   ")
        assertEquals("Paid", CallNotes.latest(app, number)?.text)
        assertEquals(listOf("Paid", "Wants the invoice"), CallNotes.state(app).value[CallNotes.key(number)]?.map { it.text })
        assertNull(CallNotes.latest(app, "+15550199999"))
    }

    @Test fun speedDialIsKept() {
        DialSettings.update(app) { it.copy(speedDial = mapOf(2 to SpeedDial(number, "Mom"), 3 to SpeedDial("911", null))) }
        val stored = app.getSharedPreferences("centidial_settings", 0).getString("speed_dial", null)!!
        assertTrue(stored.contains("Mom") && stored.contains("911"))
        assertEquals("Mom", DialSettings.current(app).speedDial[2]?.name)
    }
}
