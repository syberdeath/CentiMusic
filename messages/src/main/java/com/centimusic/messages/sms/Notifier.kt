package com.centimusic.messages.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.centimusic.messages.MainActivity
import com.centimusic.messages.R
import com.centi.kit.look.Accent
import com.centi.kit.look.LookStore
import com.centimusic.messages.data.AppSettings
import com.centimusic.messages.data.SmsClassifier
import com.centimusic.messages.data.SmsRepository

object Notifier {
    private const val CHANNEL_MESSAGES = "messages"
    private const val CHANNEL_CODES = "codes"
    private const val PICTURE_ID = -2

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Texts from people and services"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_CODES, "One-time codes", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "OTPs and verification codes, with a Copy button"
            },
        )
    }

    fun showIncoming(context: Context, address: String, body: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33
        ) return
        val settings = AppSettings.get(context).current
        if (!settings.notifications) return
        if (SmsRepository.silenced(context, address)) return
        createChannels(context)
        val look = LookStore.get(context).look.value
        val accent = if (look.accent == Accent.MONO) 0xFF8A8A8A.toInt() else look.accent.argb.toInt()

        val name = SmsRepository(context).displayName(address)
        val code = SmsClassifier.otp(body)
        val id = (address.lowercase().hashCode() and 0x7fffffff).coerceAtLeast(1)

        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_ADDRESS, address)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val builder = NotificationCompat.Builder(context, if (code != null) CHANNEL_CODES else CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(accent)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(if (settings.hideOnLockScreen) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL_MESSAGES)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setColor(accent)
                    .setContentTitle(if (code != null) "Code from $name" else "Message from $name")
                    .build(),
            )

        if (code != null) {
            val copy = PendingIntent.getBroadcast(
                context, id,
                Intent(context, CopyCodeReceiver::class.java)
                    .putExtra(CopyCodeReceiver.EXTRA_CODE, code)
                    .putExtra(CopyCodeReceiver.EXTRA_NOTIFICATION_ID, id),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder
                .setContentTitle("$code · $name")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            if (settings.copyAction) builder.addAction(0, "Copy $code", copy)
            // Codes are short-lived; don't leave them lying in the shade.
            if (settings.autoClearCodes) builder.setTimeoutAfter(10 * 60_000L)
        } else {
            builder
                .setContentTitle(name)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
        }
    }

    /** A picture message came while CentiMessage is the SMS app; it can't be shown here. */
    fun showPictureMessage(context: Context) {
        createChannels(context)
        val text = "CentiMessage can't open picture messages. Ask the sender to send it another way, or switch back to your old SMS app and ask them to resend it."
        val open = PendingIntent.getActivity(
            context, PICTURE_ID, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Someone sent a picture message")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(PICTURE_ID, n)
        } catch (_: SecurityException) {
        }
    }

    /** A text could not be sent; tapping opens that chat, where it can be tried again. */
    fun showNotSent(context: Context, address: String) {
        createChannels(context)
        val id = ("not sent " + address.lowercase()).hashCode() and 0x7fffffff
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_ADDRESS, address)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Your text to ${SmsRepository(context).displayName(address)} wasn't sent")
            .setContentText("Tap to open the chat and try again")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    fun cancelAll(context: Context) = NotificationManagerCompat.from(context).cancelAll()

    fun cancelFor(context: Context, address: String) {
        val id = (address.lowercase().hashCode() and 0x7fffffff).coerceAtLeast(1)
        NotificationManagerCompat.from(context).cancel(id)
    }
}
