package com.centidial.call

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.centidial.data.DialSettings
import com.centidial.data.IncomingStyle

/** How an incoming call is put in front of the user, and what on the phone can get in its way. */
object CallAlerts {

    /** [openScreen]: open the call screen ourselves. [popUp]: post the heads-up / full screen alert. */
    data class Plan(val openScreen: Boolean, val popUp: Boolean)

    /**
     * While the phone is in use, one of the two shows: the call screen, or the pop-up if that was
     * chosen and Android will show it. On a locked or sleeping phone both are used, as either one
     * can be held back; during Do Not Disturb only the notification, so Android's rules decide.
     */
    fun plan(style: IncomingStyle, inUse: Boolean, canPopUp: Boolean, doNotDisturb: Boolean): Plan = when {
        !inUse -> Plan(openScreen = !doNotDisturb, popUp = true)
        style == IncomingStyle.FULL_SCREEN || !canPopUp -> Plan(openScreen = true, popUp = false)
        else -> Plan(openScreen = false, popUp = true)
    }

    fun plan(context: Context): Plan = plan(
        style = DialSettings.current(context).incomingStyle,
        inUse = isInUse(context),
        canPopUp = notificationsOn(context) && popUpsOn(context),
        doNotDisturb = doNotDisturb(context),
    )

    /** Screen on and unlocked. */
    fun isInUse(context: Context): Boolean {
        val awake = context.getSystemService(PowerManager::class.java)?.isInteractive != false
        val locked = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        return awake && !locked
    }

    private fun doNotDisturb(context: Context): Boolean {
        val filter = context.getSystemService(NotificationManager::class.java)?.currentInterruptionFilter
        return filter == NotificationManager.INTERRUPTION_FILTER_PRIORITY ||
            filter == NotificationManager.INTERRUPTION_FILTER_ALARMS ||
            filter == NotificationManager.INTERRUPTION_FILTER_NONE
    }

    // ---- Phone settings that hide calls ----

    fun notificationsOn(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** False when the "Incoming calls" category was turned down, so it can no longer pop up. */
    fun popUpsOn(context: Context): Boolean {
        val channel = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(CallNotifications.CHANNEL_INCOMING) ?: return true
        return channel.importance >= NotificationManager.IMPORTANCE_HIGH
    }

    /** Android 14+ can withhold full screen alerts, which wake a locked phone. */
    fun fullScreenOn(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() != false

    /** Phone makers with their own switches for showing on the lock screen and opening from the background. */
    fun hasMakerSwitches(maker: String = Build.MANUFACTURER): Boolean =
        maker.lowercase() in setOf("xiaomi", "redmi", "poco", "vivo", "oppo", "realme", "oneplus")

    fun openNotificationSettings(context: Context) = open(
        context,
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
    )

    fun openPopUpSettings(context: Context) = open(
        context,
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, CallNotifications.CHANNEL_INCOMING),
    )

    @SuppressLint("InlinedApi") // the row that calls this only shows on Android 14+
    fun openFullScreenSettings(context: Context) = open(
        context,
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.fromParts("package", context.packageName, null)),
    )

    fun openMakerSettings(context: Context) = open(
        context,
        // Xiaomi's "Other permissions" page; other phones fall back to the app's own page.
        Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", context.packageName),
    )

    private fun open(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent) }.recoverCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
            )
        }
    }
}
