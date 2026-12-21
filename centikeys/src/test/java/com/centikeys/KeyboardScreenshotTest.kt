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

    private fun shot(theme: ThemeMode) {
        SuiteKeys.follow(Look(theme = theme), systemDark = true)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFF808080)), contentAlignment = Alignment.BottomCenter) {
                NothingKeyboard(
                    palette = KeyboardThemeId.CENTIMUSIC.palette(SuiteKeys.palette),
                    state = KeyboardState(),
                    onKey = {},
                    suggestions = listOf("Hello", "there", "friend"),
                    theme = KeyboardThemeId.CENTIMUSIC,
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
            // Keep the lower half, where the keyboard is.
            bitmap = Bitmap.createBitmap(b, 0, b.height / 2, b.width, b.height / 2)
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "keys_${theme.name.lowercase()}.png")).use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun nothingDark() = shot(ThemeMode.NOTHING_DARK)
    @Test fun jarvis() = shot(ThemeMode.IRON_MAN)
    @Test fun emo() = shot(ThemeMode.EMO)
    @Test fun zen() = shot(ThemeMode.ZEN)
    @Test fun reggae() = shot(ThemeMode.REGGAE)
    @Test fun neon() = shot(ThemeMode.NEON)
    @Test fun ocean() = shot(ThemeMode.OCEAN)
    @Test fun arcade() = shot(ThemeMode.ARCADE)
    @Test fun synth() = shot(ThemeMode.SYNTH)
    @Test fun forest() = shot(ThemeMode.FOREST)
    @Test fun winter() = shot(ThemeMode.WINTER)
    @Test fun kawaii() = shot(ThemeMode.KAWAII)
    @Test fun western() = shot(ThemeMode.WESTERN)
    @Test fun classical() = shot(ThemeMode.CLASSICAL)
}
