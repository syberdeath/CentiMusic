package com.centikeys

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.centi.kit.look.SuiteThemes
import com.centi.kit.mascot.ThemeMascot
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.ui.KeycapMascot
import com.centikeys.settings.SettingsLook
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Every theme card mascot on one sheet: CentiMusic's 21, then the keycap in CentiKeys' own themes. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xhdpi")
class MascotScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun allMascots() {
        rule.mainClock.autoAdvance = false
        val own = KeyboardThemeId.entries.filter { !it.hasScene }
        rule.setContent {
            Column(Modifier.fillMaxSize().background(Color(0xFF808080)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SuiteThemes.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { t ->
                            Box(Modifier.background(SettingsLook.colors(KeyboardThemeId.entries.first { it.suite == t }, KeyboardPalettes.CustomDefault).background)) {
                                ThemeMascot(t, size = 60.dp, animate = false)
                            }
                        }
                    }
                }
                own.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { id ->
                            val p = id.palette(KeyboardPalettes.CustomDefault)
                            Box(Modifier.background(Color(p.background))) { KeycapMascot(p, size = 60.dp, animate = false) }
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(500)
        var bitmap: Bitmap? = null
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "mascots.png")).use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
