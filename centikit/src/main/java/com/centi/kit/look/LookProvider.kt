package com.centi.kit.look

import android.content.ComponentCallbacks
import android.content.ContentProvider
import android.content.ContentValues
import android.content.res.Configuration
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.centi.kit.theme.WallpaperColors

/**
 * Serves this app's look to the other Centi apps (read-only). Guarded by the signature permission
 * `com.centi.permission.LOOK`, declared in the kit's manifest.
 */
class LookProvider : ContentProvider() {
    /** Runs before anything else in the app, so the Wallpaper theme starts in the right colours and follows changes. */
    override fun onCreate(): Boolean {
        val app = context?.applicationContext ?: return true
        WallpaperColors.refresh(app)
        LookStore.get(app) // Reads the chosen font before the first screen is drawn.
        app.registerComponentCallbacks(object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                if (WallpaperColors.refresh(app)) LookStore.get(app).wallpaperChanged()
            }

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() = Unit
        })
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val store = LookStore.get(requireNotNull(context))
        val look = store.own
        val auto = store.dayNight.value
        return MatrixCursor(arrayOf(LookStore.COL_THEME, LookStore.COL_ACCENT, LookStore.COL_PURE_BLACK, LookStore.COL_STAMP, LookStore.COL_FONT, LookStore.COL_FONT_STAMP,
            LookStore.COL_AUTO, LookStore.COL_DAY, LookStore.COL_NIGHT, LookStore.COL_DAY_FROM, LookStore.COL_NIGHT_FROM, LookStore.COL_AUTO_STAMP), 1).apply {
            addRow(arrayOf<Any>(look.theme.name, look.accent.name, if (look.pureBlack) 1 else 0, store.stamp, look.font.name, store.fontStamp,
                if (auto.on) 1 else 0, auto.day.name, auto.night.name, auto.dayFrom, auto.nightFrom, store.dayNightStamp))
        }
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.centi.look"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
