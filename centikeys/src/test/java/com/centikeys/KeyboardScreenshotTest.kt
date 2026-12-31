package com.centikeys

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.KeyboardState
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.SuiteKeys
import com.centikeys.keyboard.ui.NothingKeyboard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** The keyboard in the CentiMusic theme, following a few of CentiMusic's themes, saved to build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xhdpi")
class KeyboardScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(id: KeyboardThemeId, follow: ThemeMode? = null, called: String? = null, words: List<String> = listOf("Hello", "there", "friend")) {
        follow?.let { SuiteKeys.follow(Look(theme = it), systemDark = true) }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFF808080)), contentAlignment = Alignment.BottomCenter) {
                NothingKeyboard(
                    palette = id.palette(KeyboardPalettes.CustomDefault),
                    state = KeyboardState(),
                    onKey = {},
                    suggestions = words,
                    theme = id,
                    bootAnimation = false,
                )
            }
        }
        rule.mainClock.advanceTimeBy(1500)
        var bitmap: Bitmap? = null
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(b))
            // Keep the lower part, where the keyboard is.
            bitmap = Bitmap.createBitmap(b, 0, b.height * 6 / 10, b.width, b.height * 4 / 10)
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        val name = called ?: follow?.let { "keys_match_${it.name.lowercase()}" } ?: "keys_${id.name.lowercase()}"
        FileOutputStream(File(dir, "$name.png")).use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @org.junit.After fun themeFont() { com.centi.kit.theme.CentiFont.choice = com.centi.kit.theme.FontChoice.THEME }
    @Test fun fontNunito() { com.centi.kit.theme.CentiFont.choice = com.centi.kit.theme.FontChoice.NUNITO; shot(KeyboardThemeId.CM_WALLPAPER, called = "keys_font_nunito") }
    @Test fun fontOrbitron() { com.centi.kit.theme.CentiFont.choice = com.centi.kit.theme.FontChoice.ORBITRON; shot(KeyboardThemeId.CM_IRON_MAN, called = "keys_font_orbitron") }
    @Test fun fontCaveat() { com.centi.kit.theme.CentiFont.choice = com.centi.kit.theme.FontChoice.CAVEAT; shot(KeyboardThemeId.CM_ZEN, called = "keys_font_caveat") }

    @Test fun emailSuggestions() = shot(KeyboardThemeId.CM_IRON_MAN, called = "keys_emails", words = listOf("maria.santos@example.com", "maria@gmail.com", "maria@yahoo.com"))

    // Every CentiMusic theme as its own keyboard theme.
    @Test fun cm_nothing_dark() = shot(KeyboardThemeId.CM_NOTHING_DARK)
    @Test fun cm_nothing_light() = shot(KeyboardThemeId.CM_NOTHING_LIGHT)
    @Test fun cm_emo() = shot(KeyboardThemeId.CM_EMO)
    @Test fun cm_zen() = shot(KeyboardThemeId.CM_ZEN)
    @Test fun cm_iron_man() = shot(KeyboardThemeId.CM_IRON_MAN)
    @Test fun cm_reggae() = shot(KeyboardThemeId.CM_REGGAE)
    @Test fun cm_neon() = shot(KeyboardThemeId.CM_NEON)
    @Test fun cm_cafe() = shot(KeyboardThemeId.CM_CAFE)
    @Test fun cm_galaxy() = shot(KeyboardThemeId.CM_GALAXY)
    @Test fun cm_jazz() = shot(KeyboardThemeId.CM_JAZZ)
    @Test fun cm_ocean() = shot(KeyboardThemeId.CM_OCEAN)
    @Test fun cm_arcade() = shot(KeyboardThemeId.CM_ARCADE)
    @Test fun cm_synth() = shot(KeyboardThemeId.CM_SYNTH)
    @Test fun cm_forest() = shot(KeyboardThemeId.CM_FOREST)
    @Test fun cm_winter() = shot(KeyboardThemeId.CM_WINTER)
    @Test fun cm_cassette() = shot(KeyboardThemeId.CM_CASSETTE)
    @Test fun cm_rock() = shot(KeyboardThemeId.CM_ROCK)
    @Test fun cm_graffiti() = shot(KeyboardThemeId.CM_GRAFFITI)
    @Test fun cm_kawaii() = shot(KeyboardThemeId.CM_KAWAII)
    @Test fun cm_western() = shot(KeyboardThemeId.CM_WESTERN)
    @Test fun cm_wallpaper() = shot(KeyboardThemeId.CM_WALLPAPER)
    @Test fun cm_clover() = shot(KeyboardThemeId.CM_CLOVER)
    @Test fun cm_classical() = shot(KeyboardThemeId.CM_CLASSICAL)

    // The keyboard's own themes.
    @Test fun own_dark() = shot(KeyboardThemeId.DARK)
    @Test fun own_red() = shot(KeyboardThemeId.RED)
    @Test fun own_light() = shot(KeyboardThemeId.LIGHT)
    @Test fun own_nothing() = shot(KeyboardThemeId.NOTHING)
    @Test fun own_bauhaus() = shot(KeyboardThemeId.BAUHAUS)
    @Test fun own_arc() = shot(KeyboardThemeId.ARC)
    @Test fun own_crimson_gold() = shot(KeyboardThemeId.CRIMSON_GOLD)
    @Test fun own_hologram() = shot(KeyboardThemeId.HOLOGRAM)
    @Test fun own_crimson_core() = shot(KeyboardThemeId.CRIMSON_CORE)
    @Test fun own_gold_core() = shot(KeyboardThemeId.GOLD_CORE)
    @Test fun own_titanium() = shot(KeyboardThemeId.TITANIUM)
    @Test fun own_crimson_plate() = shot(KeyboardThemeId.CRIMSON_PLATE)

    @Test fun matchCentiMusic() = shot(KeyboardThemeId.CENTIMUSIC, follow = ThemeMode.REGGAE)
}
