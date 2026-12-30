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
import com.centikeys.settings.SettingsTab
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

    private fun shot(theme: KeyboardThemeId, tab: SettingsTab = SettingsTab.THEMES, name: String = "settings_${theme.name.lowercase()}") {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CentiKeysTheme(override = SettingsLook.colors(theme, KeyboardPalettes.CustomDefault)) {
                Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
                    SettingsScene(theme)
                    KeyboardSettingsScreen(tab)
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
        FileOutputStream(File(dir, "$name.png")).use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @org.junit.After fun themeFont() { com.centi.kit.theme.CentiFont.choice = com.centi.kit.theme.FontChoice.THEME }
    @Test @Config(qualifiers = "w411dp-h2400dp-night-xhdpi") fun fontPoppins() { com.centi.kit.theme.CentiFont.choice = com.centi.kit.theme.FontChoice.POPPINS; shot(KeyboardThemeId.CM_WALLPAPER, SettingsTab.TYPING, "settings_font_poppins") }
    @Test fun reggae() = shot(KeyboardThemeId.CM_REGGAE)
    @Test fun kawaii() = shot(KeyboardThemeId.CM_KAWAII)
    @Test fun jarvis() = shot(KeyboardThemeId.CM_IRON_MAN)
    @Test fun crimsonGold() = shot(KeyboardThemeId.CRIMSON_GOLD)

    // Every tab, on a tall window so the whole scroll shows.
    @Test @Config(qualifiers = "w411dp-h2400dp-night-xhdpi") fun styleTab() = shot(KeyboardThemeId.CM_REGGAE, SettingsTab.STYLE, "settings_tab_style")
    @Test @Config(qualifiers = "w411dp-h2400dp-night-xhdpi") fun typingTab() = shot(KeyboardThemeId.CM_REGGAE, SettingsTab.TYPING, "settings_tab_typing")
    @Test @Config(qualifiers = "w411dp-h2400dp-night-xhdpi") fun aboutTab() = shot(KeyboardThemeId.CM_REGGAE, SettingsTab.ABOUT, "settings_tab_about")
    @Test @Config(qualifiers = "w411dp-h2400dp-notnight-xhdpi") fun themesTall() = shot(KeyboardThemeId.CM_NOTHING_LIGHT, SettingsTab.THEMES, "settings_tab_themes")
    @Test fun stylePhone() = shot(KeyboardThemeId.CM_KAWAII, SettingsTab.STYLE, "settings_style_phone")
    @Test @Config(qualifiers = "w411dp-h2400dp-night-xhdpi") fun largeText() {
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        shot(KeyboardThemeId.CM_IRON_MAN, SettingsTab.STYLE, "settings_large_text")
    }
    // Small phone and tablet.
    @Test @Config(qualifiers = "w340dp-h720dp-night-xhdpi") fun smallPhone() = shot(KeyboardThemeId.CM_ZEN, SettingsTab.THEMES, "settings_small")
    @Test @Config(qualifiers = "w900dp-h1200dp-night-mdpi") fun tablet() = shot(KeyboardThemeId.CM_GALAXY, SettingsTab.THEMES, "settings_tablet")
    @Test @Config(qualifiers = "w900dp-h1200dp-night-mdpi") fun tabletStyle() = shot(KeyboardThemeId.CM_GALAXY, SettingsTab.STYLE, "settings_tablet_style")
}
