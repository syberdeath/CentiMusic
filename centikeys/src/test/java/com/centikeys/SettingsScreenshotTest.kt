package com.centikeys

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.settings.KeyboardSettingsScreen
import com.centikeys.settings.SettingsLook
import com.centikeys.settings.SettingsScene
import com.centikeys.ui.theme.CentiKeysTheme
import com.centikeys.ui.theme.NmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** The settings screen wearing a few keyboard themes, saved to build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xhdpi")
class SettingsScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(theme: KeyboardThemeId) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CentiKeysTheme(override = SettingsLook.colors(theme, KeyboardPalettes.CustomDefault)) {
                Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
                    SettingsScene(theme)
                    KeyboardSettingsScreen()
                }
            }
        }
        rule.mainClock.advanceTimeBy(1500)
        var bitmap: Bitmap? = null
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "settings_${theme.name.lowercase()}.png")).use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun reggae() = shot(KeyboardThemeId.CM_REGGAE)
    @Test fun kawaii() = shot(KeyboardThemeId.CM_KAWAII)
    @Test fun jarvis() = shot(KeyboardThemeId.CM_IRON_MAN)
    @Test fun crimsonGold() = shot(KeyboardThemeId.CRIMSON_GOLD)
}
