package com.centikeys.keyboard

import android.content.Context
import android.provider.Settings

/** What kind of system navigation the phone uses. */
object SystemNavigation {
    private const val GESTURAL = 2

    /** True with full-screen gesture navigation (where system buttons may sit over the keyboard). */
    fun isGesture(context: Context): Boolean {
        val res = context.resources
        @Suppress("DiscouragedApi")
        val id = res.getIdentifier("config_navBarInteractionMode", "integer", "android")
        if (id != 0 && runCatching { res.getInteger(id) }.getOrNull() == GESTURAL) return true
        return runCatching { Settings.Secure.getInt(context.contentResolver, "navigation_mode", 0) == GESTURAL }.getOrDefault(false)
    }
}
