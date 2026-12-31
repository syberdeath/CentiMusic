package com.centidial.call

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.centi.kit.time.Alarms
import com.centidial.MainActivity
import com.centidial.R
import com.centidial.data.PhoneText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZonedDateTime

/** Someone to call back at [at]. */
data class CallBack(val id: Int, val number: String, val name: String?, val at: Long) {
    val title: String get() = name ?: number
}

/** When to be reminded. */
enum class CallBackTime(val label: String) {
    TEN_MINUTES("In 10 minutes"),
    ONE_HOUR("In 1 hour"),
    THREE_HOURS("In 3 hours"),
    EVENING("This evening at 19:00"),
    TOMORROW("Tomorrow at 9:00");

    fun from(now: ZonedDateTime): ZonedDateTime = when (this) {
        TEN_MINUTES -> now.plusMinutes(10)
        ONE_HOUR -> now.plusHours(1)
        THREE_HOURS -> now.plusHours(3)
        EVENING -> now.toLocalDate().atTime(19, 0).atZone(now.zone)
        TOMORROW -> now.toLocalDate().plusDays(1).atTime(9, 0).atZone(now.zone)
    }

    companion object {
        /** The evening is only offered while it is still some way off. */
        fun offered(now: ZonedDateTime = ZonedDateTime.now()) = entries.filter { it != EVENING || it.from(now).isAfter(now.plusMinutes(30)) }
    }
}

/** Reminders to call someone back: kept across restarts, shown as a notification when due. */
object CallBacks {
    const val CHANNEL = "call_back"
    private const val TAG = "call_back"
    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow<List<CallBack>>(emptyList())

    /** Still to come, the soonest first. */
    fun state(context: Context): StateFlow<List<CallBack>> {
        ensure(context)
        return _state.asStateFlow()
    }

    /** One reminder per person: a new one takes the place of the old. */
    fun add(context: Context, number: String, name: String?, at: Long): CallBack? {
        if (number.isBlank()) return null
        ensure(context)
        val key = PhoneText.normalize(number)
        _state.value.filter { PhoneText.normalize(it.number) == key }.forEach { cancel(context, it.id) }
        val id = (prefs?.getInt("last_id", 0) ?: 0) + 1
        prefs?.edit()?.putInt("last_id", id)?.apply()
        val item = CallBack(id, number, name, at)
        save((_state.value + item).sortedBy { it.at })
        Alarms.set(context, at, alarm(context, id))
        return item
    }

    fun cancel(context: Context, id: Int) {
        ensure(context)
        Alarms.cancel(context, alarm(context, id))
        save(_state.value.filter { it.id != id })
    }

    /** Android forgets alarms when the phone restarts; what came due meanwhile shows right away. */
    fun scheduleAll(context: Context) {
        ensure(context)
        _state.value.forEach { Alarms.set(context, it.at, alarm(context, it.id)) }
    }

    @SuppressLint("MissingPermission") // checked through areNotificationsEnabled + runCatching
    internal fun ring(context: Context, id: Int) {
        ensure(context)
        val item = _state.value.firstOrNull { it.id == id } ?: return
        val manager = NotificationManagerCompat.from(context)
        // Without notifications it stays in Recents, where it can still be seen.
        if (!manager.areNotificationsEnabled()) return
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, "Call back reminders", NotificationManager.IMPORTANCE_HIGH),
        )
        if (runCatching { manager.notify(TAG, id, build(context, item)) }.isSuccess) save(_state.value - item)
    }

    internal fun hide(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(TAG, id)

    fun build(context: Context, item: CallBack): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val tel = Uri.fromParts("tel", item.number, null)
        val call = if (Telephony.canCall(context)) Intent(Intent.ACTION_CALL, tel) else Intent(Intent.ACTION_DIAL, tel).setPackage(context.packageName)
        val later = Intent(context, CallBackReceiver::class.java).setAction(CallBackReceiver.ACTION_LATER)
            .putExtra(EXTRA_ID, item.id).putExtra(EXTRA_NUMBER, item.number).putExtra(EXTRA_NAME, item.name)
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_call_notification)
            .setContentTitle("Call back ${item.title}")
            .setContentText(if (item.name != null) item.number else "You asked to be reminded")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, 20, MainActivity.recentsIntent(context), flags))
            .addAction(0, "Call", PendingIntent.getActivity(context, 1000 + item.id, call.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags))
            .addAction(0, "In 10 min", PendingIntent.getBroadcast(context, 1000 + item.id, later, flags))
            .build()
    }

    internal const val EXTRA_ID = "com.centidial.extra.CALL_BACK_ID"
    internal const val EXTRA_NUMBER = "com.centidial.extra.CALL_BACK_NUMBER"
    internal const val EXTRA_NAME = "com.centidial.extra.CALL_BACK_NAME"

    private fun alarm(context: Context, id: Int) = PendingIntent.getBroadcast(
        context, id, Intent(context, CallBackReceiver::class.java).setAction(CallBackReceiver.ACTION_RING).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun save(items: List<CallBack>) {
        _state.value = items
        val json = JSONArray(items.map { JSONObject().put("id", it.id).put("number", it.number).put("name", it.name ?: "").put("at", it.at) })
        prefs?.edit()?.putString("items", json.toString())?.apply()
    }

    @Synchronized
    private fun ensure(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("call_backs", Context.MODE_PRIVATE)
        prefs = p
        _state.value = runCatching {
            val list = JSONArray(p.getString("items", null) ?: "[]")
            List(list.length()) { i ->
                list.getJSONObject(i).let { CallBack(it.getInt("id"), it.getString("number"), it.getString("name").ifEmpty { null }, it.getLong("at")) }
            }
        }.getOrDefault(emptyList())
    }
}

/** A reminder coming due, "In 10 min" on it, and setting the reminders again after a restart. */
class CallBackReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val id = intent.getIntExtra(CallBacks.EXTRA_ID, 0)
        when (intent.action) {
            ACTION_RING -> CallBacks.ring(app, id)
            ACTION_LATER -> {
                CallBacks.hide(app, id)
                CallBacks.add(
                    app, intent.getStringExtra(CallBacks.EXTRA_NUMBER).orEmpty(), intent.getStringExtra(CallBacks.EXTRA_NAME),
                    System.currentTimeMillis() + 10 * 60_000L,
                )
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED -> CallBacks.scheduleAll(app)
        }
    }

    companion object {
        const val ACTION_RING = "com.centidial.action.CALL_BACK"
        const val ACTION_LATER = "com.centidial.action.CALL_BACK_LATER"
    }
}
