package com.centidial.call

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.centidial.MainActivity
import com.centidial.R
import com.centidial.data.ContactsRepository
import com.centidial.data.PhoneText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The missed call notification. Android hands this job to the default phone app when it has a
 * receiver for it, so a tap always lands on CentiDial's Recents.
 */
object MissedCalls {
    const val CHANNEL = "missed_calls"
    const val ID = 8
    private const val EXTRA_NUMBER = "com.centidial.extra.MISSED_NUMBER"

    private fun flags() = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun ensureChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, "Missed calls", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Calls you didn't answer"
                // The phone has just been ringing; no second sound.
                setSound(null, null)
                enableVibration(false)
            },
        )
    }

    fun build(context: Context, count: Int, number: String?, name: String?): Notification {
        val single = count == 1
        val caller = name ?: number?.takeIf { it.isNotBlank() } ?: "Unknown"
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_call_notification)
            .setContentTitle(if (single) "Missed call" else "$count missed calls")
            .setContentText(if (single) caller else "Tap to see who called")
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setNumber(count)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(context, 10, MainActivity.recentsIntent(context), flags()))
            .setDeleteIntent(
                PendingIntent.getBroadcast(
                    context, 11,
                    Intent(context, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_CLEAR_MISSED),
                    flags(),
                ),
            )
        if (single && !number.isNullOrBlank()) {
            builder.extras.putString(EXTRA_NUMBER, number)
            val tel = Uri.fromParts("tel", number, null)
            // Without the call permission this opens the keypad with the number typed in.
            val call = if (Telephony.canCall(context)) {
                Intent(Intent.ACTION_CALL, tel)
            } else {
                Intent(Intent.ACTION_DIAL, tel).setPackage(context.packageName)
            }
            val message = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
            builder.addAction(0, "Call back", activity(context, 12, call))
            builder.addAction(0, "Message", activity(context, 13, message))
        }
        return builder.build()
    }

    private fun activity(context: Context, code: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(context, code, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags())

    @SuppressLint("MissingPermission") // checked through areNotificationsEnabled + runCatching
    fun show(context: Context, count: Int, number: String?, name: String?) {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) runCatching { manager.notify(ID, build(context, count, number, name)) }
    }

    fun hide(context: Context) = NotificationManagerCompat.from(context).cancel(ID)

    /** Seen: takes the notification away and has Android forget the count. */
    @SuppressLint("MissingPermission") // allowed for the default phone app; refused otherwise
    fun clear(context: Context) {
        hide(context)
        runCatching { context.getSystemService(TelecomManager::class.java)?.cancelMissedCallsNotification() }
    }

    /** Calling or talking to the person who was missed: that notification is done. */
    fun onTalkingTo(context: Context, number: String) {
        if (number.isBlank()) return
        val shown = context.getSystemService(NotificationManager::class.java)?.activeNotifications
            ?.firstOrNull { it.id == ID }?.notification ?: return
        val missed = shown.extras.getString(EXTRA_NUMBER) ?: return
        if (PhoneText.normalize(missed) == PhoneText.normalize(number)) clear(context)
    }
}

/** Android's note to the default phone app: this many calls were missed (0: take it away). */
class MissedCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION) return
        val app = context.applicationContext
        val count = intent.getIntExtra(TelecomManager.EXTRA_NOTIFICATION_COUNT, 0)
        val number = intent.getStringExtra(TelecomManager.EXTRA_NOTIFICATION_PHONE_NUMBER)
        val turn = ++latest
        if (count <= 0) {
            MissedCalls.hide(app)
            return
        }
        // Up right away with the number, then again with the contact's name.
        MissedCalls.show(app, count, number, null)
        if (count > 1 || number.isNullOrBlank()) return
        val pending = goAsync()
        scope.launch {
            try {
                val name = withContext(Dispatchers.IO) { ContactsRepository(app).lookup(number).name }
                if (name != null && turn == latest) MissedCalls.show(app, count, number, name)
            } finally {
                pending?.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        /** Main thread only: a newer note wins over a slow name lookup. */
        var latest = 0
    }
}
