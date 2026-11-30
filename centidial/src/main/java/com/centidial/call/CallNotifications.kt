package com.centidial.call

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.centidial.R

/** The incoming-call (heads-up / full screen) and ongoing-call notifications. */
object CallNotifications {
    private const val CHANNEL_INCOMING = "incoming_calls"
    private const val CHANNEL_ONGOING = "ongoing_calls"
    private const val ID = 7

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_INCOMING, "Incoming calls", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Rings and shows who is calling"
                // Telecom plays the ringtone and vibration itself.
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ONGOING, "Ongoing calls", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "The call in progress, with Hang up"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
    }

    private fun flags() = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun openCall(context: Context, answer: Boolean): PendingIntent =
        PendingIntent.getActivity(
            context,
            if (answer) 2 else 1,
            CallActivity.intent(context).apply { if (answer) action = CallActivity.ACTION_ANSWER },
            flags(),
        )

    private fun broadcast(context: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, CallActionReceiver::class.java).setAction(action),
            flags(),
        )

    @SuppressLint("MissingPermission") // checked through areNotificationsEnabled + SecurityException
    fun update(context: Context, state: CallsState) {
        val call = state.primary
        if (call == null) {
            cancel(context)
            return
        }
        val notification = if (call.phase == CallPhase.Ringing) {
            NotificationCompat.Builder(context, CHANNEL_INCOMING)
                .setSmallIcon(R.drawable.ic_call_notification)
                .setContentTitle(call.title)
                .setContentText("Incoming call")
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(openCall(context, answer = false))
                .setFullScreenIntent(openCall(context, answer = false), true)
                .addAction(0, "Decline", broadcast(context, CallActionReceiver.ACTION_DECLINE, 3))
                .addAction(0, "Answer", openCall(context, answer = true))
                .build()
        } else {
            val text = when (call.phase) {
                CallPhase.Active -> "Ongoing call"
                CallPhase.Holding -> "On hold"
                CallPhase.SelectAccount -> "Choose a SIM"
                CallPhase.Ended -> "Call ended"
                else -> "Calling…"
            }
            NotificationCompat.Builder(context, CHANNEL_ONGOING)
                .setSmallIcon(R.drawable.ic_call_notification)
                .setContentTitle(call.title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openCall(context, answer = false))
                .apply {
                    if (call.phase == CallPhase.Active && call.connectedAt > 0) {
                        setWhen(call.connectedAt)
                        setShowWhen(true)
                        setUsesChronometer(true)
                    }
                }
                .addAction(0, "Hang up", broadcast(context, CallActionReceiver.ACTION_HANG_UP, 4))
                .build()
        }
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(ID, notification)
        } catch (e: SecurityException) {
            // Notifications not allowed; the call screen still works.
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID)
    }
}
