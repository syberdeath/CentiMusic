package com.centi.contacts

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.centi.contacts.data.BirthdayPerson
import com.centi.contacts.data.ContactsRepository
import com.centi.contacts.data.Settings
import com.centi.contacts.data.SettingsStore
import com.centi.kit.time.Alarms
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** One notification per birthday, at the hour chosen on the Birthdays page. */
object BirthdayReminders {
    const val CHANNEL = "birthdays"
    private const val PREFS = "birthday_reminders"

    fun notificationsOn(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun alarm(context: Context) = PendingIntent.getBroadcast(
        context, 1, Intent(context, BirthdayReceiver::class.java).setAction(BirthdayReceiver.ACTION_CHECK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Today at [hour], or tomorrow once that has passed. */
    fun nextCheck(now: LocalDateTime, hour: Int): LocalDateTime =
        now.toLocalDate().atTime(hour, 0).let { if (it.isAfter(now)) it else it.plusDays(1) }

    /** Sets the next daily check, or takes it away when reminders are off. */
    fun schedule(context: Context, settings: Settings = SettingsStore.get(context).settings.value) {
        if (!settings.birthdayReminders) return Alarms.cancel(context, alarm(context))
        val at = nextCheck(LocalDateTime.now(), settings.birthdayHour).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        Alarms.set(context, at, alarm(context))
    }

    /** Who to mention on [today]: today's birthdays, and tomorrow's when asked for. */
    fun due(people: List<BirthdayPerson>, today: LocalDate, dayBefore: Boolean): List<BirthdayPerson> =
        people.filter { it.birthday.daysLeft(today).let { d -> d == 0 || dayBefore && d == 1 } }

    /** Shows what is due. A second check on the same day shows nothing twice. */
    @SuppressLint("MissingPermission") // checked through notificationsOn + runCatching
    fun check(context: Context, people: List<BirthdayPerson>, today: LocalDate) {
        if (!notificationsOn(context)) return
        val settings = SettingsStore.get(context).settings.value
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val shown = prefs.getStringSet("shown_$today", emptySet()).orEmpty()
        val due = due(people, today, settings.birthdayDayBefore).filter { it.contact.lookupKey !in shown }
        if (due.isEmpty()) return
        val manager = NotificationManagerCompat.from(context)
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, "Birthdays", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "On the day, and the day before if you choose" },
        )
        due.forEach { runCatching { manager.notify("birthday", it.contact.id.toInt(), build(context, it, today)) } }
        prefs.edit().clear().putStringSet("shown_$today", shown + due.map { it.contact.lookupKey }).apply()
    }

    fun build(context: Context, person: BirthdayPerson, today: LocalDate): Notification {
        val contact = person.contact
        val isToday = person.birthday.daysLeft(today) == 0
        val turning = person.birthday.turning(today)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val code = contact.id.toInt() * 4
        val open = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
            .setData(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id))
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_cake)
            .setContentTitle(if (isToday) "${contact.name}'s birthday is today" else "${contact.name}'s birthday is tomorrow")
            .setContentText(if (turning != null) "Turning $turning" else person.birthday.label)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, code, open, flags))
        if (isToday && !contact.phone.isNullOrBlank()) {
            val call = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", contact.phone, null))
            val text = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", contact.phone, null)).putExtra("sms_body", "Happy birthday!")
            builder.addAction(0, "Call", PendingIntent.getActivity(context, code + 1, call, flags))
            builder.addAction(0, "Message", PendingIntent.getActivity(context, code + 2, text, flags))
        }
        return builder.build()
    }
}

/** The daily check, and setting it again after a restart, an update or a clock change. */
class BirthdayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        BirthdayReminders.schedule(app)
        if (intent.action != ACTION_CHECK || !SettingsStore.get(app).settings.value.birthdayReminders) return
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                BirthdayReminders.check(app, ContactsRepository(app).loadBirthdays(), LocalDate.now())
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHECK = "com.centi.contacts.action.CHECK_BIRTHDAYS"
    }
}
