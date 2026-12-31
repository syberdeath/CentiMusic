package com.centi.kit.time

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build

/** Waking an app at a set time, for reminders and texts sent later. */
object Alarms {
    /** Android lets this app ring on the minute; otherwise it may be some minutes late while the phone sleeps. */
    fun canBeExact(context: Context): Boolean {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
    }

    @SuppressLint("MissingPermission") // only when canBeExact; a refusal falls back to an inexact alarm
    fun set(context: Context, at: Long, intent: PendingIntent) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val exact = canBeExact(context) && runCatching { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent) }.isSuccess
        if (!exact) alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
    }

    fun cancel(context: Context, intent: PendingIntent) {
        context.getSystemService(AlarmManager::class.java)?.cancel(intent)
    }
}
