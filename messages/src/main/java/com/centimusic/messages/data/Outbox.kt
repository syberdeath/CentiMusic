package com.centimusic.messages.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import com.centi.kit.time.Alarms
import com.centimusic.messages.sms.Notifier
import com.centimusic.messages.sms.OutboxReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZonedDateTime

/** A text that hasn't gone out yet. */
data class Waiting(
    val id: Int,
    val address: String,
    val body: String,
    /** When it goes out, in epoch millis. */
    val at: Long,
    /** Just sent by the user, and held a few seconds so it can be undone. */
    val held: Boolean = false,
    /** Its time came but it could not be sent; it stays here until the user decides. */
    val failed: Boolean = false,
)

/** The quick choices for sending later. */
enum class LaterTime(val label: String) {
    ONE_HOUR("In 1 hour"),
    EVENING("This evening at 19:00"),
    TOMORROW("Tomorrow at 9:00");

    fun from(now: ZonedDateTime): ZonedDateTime = when (this) {
        ONE_HOUR -> now.plusHours(1)
        EVENING -> now.toLocalDate().atTime(19, 0).atZone(now.zone)
        TOMORROW -> now.toLocalDate().plusDays(1).atTime(9, 0).atZone(now.zone)
    }

    companion object {
        /** The evening is only offered while it is still some way off. */
        fun offered(now: ZonedDateTime = ZonedDateTime.now()) = entries.filter { it != EVENING || it.from(now).isAfter(now.plusMinutes(30)) }
    }
}

/**
 * Texts to send later, and texts just sent that can still be undone. They are kept on the phone, so
 * neither closing the app nor a restart loses one, and each is taken out before it is sent, so none goes twice.
 */
object Outbox {
    const val UNDO_MS = 5_000L

    /** A text this late (the phone was off) is not sent any more without asking. */
    const val TOO_LATE_MS = 6 * 60 * 60_000L

    internal const val EXTRA_ID = "com.centimusic.messages.extra.WAITING_ID"

    /** How a text leaves the phone. Tests put their own in its place. */
    internal var send: (Context, String, String) -> Boolean = { context, address, body -> SmsRepository(context).send(address, body) }

    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow<List<Waiting>>(emptyList())
    private val main = Handler(Looper.getMainLooper())

    /** Everything waiting, the soonest first. */
    fun state(context: Context): StateFlow<List<Waiting>> {
        ensure(context)
        return _state.asStateFlow()
    }

    /** Sends [body] at [at]. */
    fun schedule(context: Context, address: String, body: String, at: Long): Boolean {
        val item = add(context, address, body, at, held = false) ?: return false
        Alarms.set(context, at, alarm(context, item.id))
        return true
    }

    /** Sends [body] in a few seconds, unless it is undone. Only the newest text can be undone. */
    fun hold(context: Context, address: String, body: String): Boolean {
        flushHeld(context)
        val item = add(context, address, body, System.currentTimeMillis() + UNDO_MS, held = true) ?: return false
        val app = context.applicationContext
        main.postDelayed({ deliver(app, item.id) }, UNDO_MS)
        // Only matters if Android closes the app in those seconds.
        Alarms.set(context, item.at + UNDO_MS, alarm(context, item.id))
        return true
    }

    /** Leaving the app sends what was held: nobody is there to undo it. */
    fun flushHeld(context: Context) {
        ensure(context)
        _state.value.filter { it.held && !it.failed }.forEach { deliver(context, it.id) }
    }

    /** Takes a text back: to undo, edit or delete it. Null when it has already gone out. */
    @Synchronized
    fun take(context: Context, id: Int): Waiting? {
        ensure(context)
        val item = _state.value.firstOrNull { it.id == id } ?: return null
        save(_state.value - item)
        Alarms.cancel(context, alarm(context, id))
        return item
    }

    /** Sends it now. When that fails it comes back marked as failed, with a notification. */
    fun deliver(context: Context, id: Int) {
        val item = take(context, id) ?: return
        if (!send(context.applicationContext, item.address, item.body)) fail(context, item)
    }

    /** At start-up and after a restart, when Android has forgotten the alarms. */
    fun resume(context: Context, now: Long = System.currentTimeMillis()) {
        ensure(context)
        _state.value.filter { !it.failed }.forEach { item ->
            when {
                item.at > now -> Alarms.set(context, item.at + if (item.held) UNDO_MS else 0, alarm(context, item.id))
                now - item.at > TOO_LATE_MS -> take(context, item.id)?.let { fail(context, it) }
                else -> deliver(context, item.id)
            }
        }
    }

    @Synchronized
    private fun fail(context: Context, item: Waiting) {
        save(_state.value + item.copy(held = false, failed = true))
        Notifier.showNotSent(context, item.address)
    }

    @Synchronized
    private fun add(context: Context, address: String, body: String, at: Long, held: Boolean): Waiting? {
        if (address.isBlank() || body.isBlank()) return null
        ensure(context)
        val id = (prefs?.getInt("last_id", 0) ?: 0) + 1
        prefs?.edit()?.putInt("last_id", id)?.apply()
        return Waiting(id, address, body.trim(), at, held).also { save(_state.value + it) }
    }

    private fun alarm(context: Context, id: Int) = PendingIntent.getBroadcast(
        context, id, Intent(context, OutboxReceiver::class.java).setAction(OutboxReceiver.ACTION_SEND).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun save(items: List<Waiting>) {
        val sorted = items.sortedBy { it.at }
        _state.value = sorted
        val json = JSONArray(
            sorted.map {
                JSONObject().put("id", it.id).put("address", it.address).put("body", it.body).put("at", it.at).put("held", it.held).put("failed", it.failed)
            },
        )
        // Written before going on: a text that is being sent must not still be listed after a crash.
        prefs?.edit()?.putString("items", json.toString())?.commit()
    }

    @Synchronized
    private fun ensure(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("outbox", Context.MODE_PRIVATE)
        prefs = p
        _state.value = runCatching {
            val list = JSONArray(p.getString("items", null) ?: "[]")
            List(list.length()) { i ->
                list.getJSONObject(i).let {
                    Waiting(it.getInt("id"), it.getString("address"), it.getString("body"), it.getLong("at"), it.optBoolean("held"), it.optBoolean("failed"))
                }
            }
        }.getOrDefault(emptyList())
    }
}
