package com.centi.contacts.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.centi.kit.look.DayNight
import com.centi.kit.look.LookStore
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.CentiFont
import com.centi.kit.theme.FontChoice
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Another Centi app's look; [row] is what it answers with. */
class FakeLook : ContentProvider() {
    var row: Map<String, Any> = emptyMap()
    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor =
        MatrixCursor(row.keys.toTypedArray()).apply { if (row.isNotEmpty()) addRow(row.values.toTypedArray()) }
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SharedFontTest {
    private val store = LookStore.get(RuntimeEnvironment.getApplication())
    private val dial = Robolectric.setupContentProvider(FakeLook::class.java, "com.centidial.centilook")
    private val later = System.currentTimeMillis() + 60_000

    @After fun tidy() { CentiFont.choice = FontChoice.THEME }

    private fun theirs(theme: ThemeMode, stamp: Long) =
        mapOf<String, Any>("theme" to theme.name, "accent" to "RED", "pure_black" to 0, "stamp" to stamp)

    @Test fun fontAndThemeAreSharedOnTheirOwn() = runBlocking {
        store.update { it.copy(theme = ThemeMode.OCEAN, font = FontChoice.LORA) }
        assertEquals(FontChoice.LORA, CentiFont.choice)

        // An older build without fonts changes the theme and leaves the font.
        dial.row = theirs(ThemeMode.JAZZ, later)
        store.sync()
        assertEquals(ThemeMode.JAZZ, store.current.theme)
        assertEquals(FontChoice.LORA, store.current.font)

        // A newer font arrives; CentiMusic takes only that and keeps its own theme.
        dial.row = theirs(ThemeMode.NEON, later + 1) + mapOf<String, Any>("font" to "NUNITO", "font_stamp" to later)
        store.sync(fontOnly = true)
        assertEquals(ThemeMode.JAZZ, store.current.theme)
        assertEquals(FontChoice.NUNITO, store.current.font)
        assertEquals(FontChoice.NUNITO, CentiFont.choice)

        // A font this build doesn't know falls back to the theme's own.
        dial.row = theirs(ThemeMode.NEON, later + 1) + mapOf<String, Any>("font" to "SOMETHING_NEW", "font_stamp" to later + 5)
        store.sync()
        assertEquals(ThemeMode.NEON, store.current.theme)
        assertEquals(FontChoice.THEME, store.current.font)
    }

    @Test fun dayAndNightTakeTurns() {
        val plan = DayNight(true, ThemeMode.ZEN, ThemeMode.GALAXY, 7 * 60, 19 * 60)
        assertEquals(ThemeMode.GALAXY, plan.themeAt(6 * 60 + 59))
        assertEquals(ThemeMode.ZEN, plan.themeAt(7 * 60))
        assertEquals(ThemeMode.GALAXY, plan.themeAt(19 * 60))
        assertEquals(1, plan.untilChange(6 * 60 + 59))
        assertEquals(12 * 60, plan.untilChange(7 * 60))
        assertEquals(12 * 60, plan.untilChange(19 * 60))
        assertEquals(8 * 60, plan.untilChange(23 * 60))
        assertEquals(ThemeMode.JAZZ, plan.with(ThemeMode.JAZZ, 0).night)
    }

    @Test fun dayAndNightAreSharedAndGiveTheOldThemeBack() = runBlocking {
        store.update { it.copy(theme = ThemeMode.OCEAN) }
        // The same theme for both halves, so the test works at any hour.
        dial.row = theirs(ThemeMode.OCEAN, 1) + mapOf<String, Any>(
            "auto" to 1, "day" to "KAWAII", "night" to "KAWAII", "day_from" to 420, "night_from" to 1140, "auto_stamp" to later,
        )
        store.sync(fontOnly = true)
        assertEquals(ThemeMode.KAWAII, store.current.theme)
        // Picking a theme changes this half of the day only.
        store.update { it.copy(theme = ThemeMode.JAZZ) }
        assertEquals(ThemeMode.JAZZ, store.current.theme)
        assertEquals(setOf(ThemeMode.JAZZ, ThemeMode.KAWAII), setOf(store.dayNight.value.day, store.dayNight.value.night))
        store.setDayNight { it.copy(on = false) }
        assertEquals(ThemeMode.OCEAN, store.current.theme)
    }
}
