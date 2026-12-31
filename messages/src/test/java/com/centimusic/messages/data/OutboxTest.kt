package com.centimusic.messages.data

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import com.centimusic.messages.MainActivity
import com.centimusic.messages.sms.OutboxReceiver
import com.centimusic.messages.ui.components.laterLabel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OutboxTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val to = "+15550102030"
    private class Text(val destinationAddress: String, val text: String)
    private var sent: Text? = null
    private val realSend = Outbox.send

    @Before fun catchTexts() { Outbox.send = { _, address, body -> sent = Text(address, body); true } }
    private val waiting get() = Outbox.state(app).value

    /** The store lives as long as the process, which tests share. */
    @After fun clear() {
        waiting.forEach { Outbox.take(app, it.id) }
        Outbox.send = realSend
    }

    @Test fun scheduledTextGoesOutAtItsTime() {
        val at = System.currentTimeMillis() + 3_600_000
        assertTrue(Outbox.schedule(app, to, " Happy birthday ", at))
        val alarm = shadowOf(alarms).peekNextScheduledAlarm()!!
        assertEquals(at, alarm.triggerAtMs)
        assertNull(sent)
        val intent = shadowOf(alarm.operation).savedIntent
        OutboxReceiver().onReceive(app, intent)
        assertEquals("Happy birthday", sent?.text)
        assertEquals(to, sent?.destinationAddress)
        assertTrue(waiting.isEmpty())
        // The same alarm twice must not send it twice.
        sent = null
        OutboxReceiver().onReceive(app, intent)
        assertNull(sent)
    }

    @Test fun undoTakesATextBack() {
        Outbox.hold(app, to, "Oops")
        ShadowLooper.idleMainLooper(4, TimeUnit.SECONDS)
        assertNull(sent)
        assertEquals("Oops", Outbox.take(app, waiting.single().id)!!.body)
        ShadowLooper.idleMainLooper(10, TimeUnit.SECONDS)
        assertNull(sent)
    }

    @Test fun heldTextIsSentAfterFiveSecondsOrOnLeaving() {
        Outbox.hold(app, to, "One")
        ShadowLooper.idleMainLooper(Outbox.UNDO_MS, TimeUnit.MILLISECONDS)
        assertEquals("One", sent?.text)
        Outbox.hold(app, to, "Two")
        Outbox.flushHeld(app)
        assertEquals("Two", sent?.text)
        // A new text sends the one before it.
        Outbox.hold(app, to, "Three")
        Outbox.hold(app, to, "Four")
        assertEquals("Three", sent?.text)
        // One that can't be sent comes back instead of getting lost.
        Outbox.send = { _, _, _ -> false }
        Outbox.flushHeld(app)
        assertEquals(listOf("Four" to true), waiting.map { it.body to it.failed })
        assertEquals("Four", waiting.single().body)
    }

    @Test fun afterARestart() {
        val now = System.currentTimeMillis()
        Outbox.schedule(app, to, "Soon", now + 100_000)
        Outbox.schedule(app, to, "A bit late", now - 60_000)
        Outbox.schedule(app, to, "Much too late", now - Outbox.TOO_LATE_MS - 60_000)
        OutboxReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals("A bit late", sent?.text)
        assertEquals(listOf("Much too late" to true, "Soon" to false), waiting.map { it.body to it.failed })
        assertEquals(1, shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.size)
    }

    @Test fun times() {
        val now = ZonedDateTime.of(2027, 1, 4, 20, 15, 0, 0, ZoneId.of("UTC"))
        assertEquals(listOf(LaterTime.ONE_HOUR, LaterTime.TOMORROW), LaterTime.offered(now))
        fun label(t: ZonedDateTime) = laterLabel(t.toInstant().toEpochMilli(), now.toInstant().toEpochMilli(), now.zone)
        assertTrue(label(now.plusHours(1)).startsWith("Today "))
        assertTrue(label(LaterTime.TOMORROW.from(now)).startsWith("Tomorrow "))
        assertTrue(label(now.plusDays(8)).contains(","))
    }

    @Test fun wordsFromOtherAppsReachTheTextBox() {
        val link = Intent(Intent.ACTION_SENDTO, Uri.parse("sms:123?body=Hi%20there%20%26%20you"))
        assertEquals("Hi there & you", MainActivity.draftOf(link))
        assertEquals("Hello", MainActivity.draftOf(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:123")).putExtra("sms_body", "Hello")))
        assertNull(MainActivity.draftOf(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:123"))))
    }

    @Test fun savedRepliesAreKept() {
        val store = AppSettings.get(app)
        store.update { it.copy(savedReplies = listOf("Yes, \"really\"", "No"), undoSend = false) }
        val prefs = app.getSharedPreferences("centimessages_settings", 0)
        assertEquals("[\"Yes, \\\"really\\\"\",\"No\"]", prefs.getString("saved_replies", null))
        assertFalse(prefs.getBoolean("undo_send", true))
        store.update { Settings() }
    }
}
