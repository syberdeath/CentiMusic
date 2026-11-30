package com.centikeys.keyboard

import android.content.Context
import android.provider.Settings

/** What kind of system navigation the phone uses. */
object SystemNavigation {
    private const val GESTURAL = 2

    /** True with full-screen gesture navigation (where system buttons may sit over the keyboard). */
    fun isGesture(context: Context): Boolean {
        // The system setting first (same answer for the keyboard and the app), then the resource.
        val setting = runCatching { Settings.Secure.getInt(context.contentResolver, "navigation_mode", -1) }.getOrDefault(-1)
        if (setting >= 0) return setting == GESTURAL
        val res = context.resources
        @Suppress("DiscouragedApi")
        val id = res.getIdentifier("config_navBarInteractionMode", "integer", "android")
        return id != 0 && runCatching { res.getInteger(id) }.getOrNull() == GESTURAL
    }
}
