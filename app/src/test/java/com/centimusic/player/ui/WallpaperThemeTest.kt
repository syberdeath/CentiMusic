package com.centimusic.player.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.centi.kit.theme.WallpaperColors
import com.centi.kit.theme.WallpaperPalette
import com.centimusic.player.ui.themes.WallpaperTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WallpaperThemeTest {
    private val context = RuntimeEnvironment.getApplication()

    private fun contrast(a: Color, b: Color): Float {
        val (x, y) = listOf(a.luminance(), b.luminance()).sorted()
        return (y + 0.05f) / (x + 0.05f)
    }

    private fun readable(name: String, c: WallpaperPalette) {
        listOf(
            "ink on card" to contrast(c.ink, c.card), "muted on page" to contrast(c.muted, c.page), "muted on card" to contrast(c.muted, c.card),
            "faint on page" to contrast(c.faint, c.page), "faint on card" to contrast(c.faint, c.card), "faint on raised" to contrast(c.faint, c.raised),
            "accent on page" to contrast(c.accent, c.page), "text on accent" to contrast(c.onAccent, c.accent),
        ).forEach { (what, ratio) -> assertTrue("$name: $what is $ratio", ratio >= 4.5f) }
    }

    @Test fun textStaysReadableWithAnyWallpaper() {
        for (hue in 0 until 360 step 30) for (dark in listOf(true, false)) {
            readable("hue $hue dark $dark", WallpaperColors.scheme(dark, WallpaperColors.shadesOf(Color.hsv(hue.toFloat(), 0.7f, 0.8f))))
        }
        for (dark in listOf(true, false)) readable("grey dark $dark", WallpaperColors.scheme(dark, WallpaperColors.shadesOf(Color.Gray)))
    }

    @Test @Config(qualifiers = "night") fun takesAndroidsWallpaperColorsInTheDark() {
        WallpaperColors.refresh(context)
        val c = WallpaperColors.palette
        assertTrue(c.isDark)
        assertEquals(Color(context.getColor(android.R.color.system_accent1_200)), c.accent)
        assertEquals(c.accent, WallpaperTheme.current.c.accent)
        assertEquals(Color(context.getColor(android.R.color.system_neutral1_900)), c.page)
        readable("system", c)
    }

    @Test @Config(qualifiers = "notnight") fun turnsLightWithThePhone() {
        WallpaperColors.refresh(context)
        assertFalse(WallpaperTheme.current.c.isDark)
        assertEquals(Color(context.getColor(android.R.color.system_accent1_600)), WallpaperTheme.current.c.accent)
    }

    @Test fun onlyANewPaletteCountsAsAChange() {
        WallpaperColors.use(WallpaperColors.scheme(true, WallpaperColors.shadesOf(Color.Red)))
        assertTrue(WallpaperColors.use(WallpaperColors.scheme(true, WallpaperColors.shadesOf(Color.Green))))
        assertFalse(WallpaperColors.use(WallpaperColors.scheme(true, WallpaperColors.shadesOf(Color.Green))))
    }

    /** The melting shapes never outgrow their space, or they would be cut off on the play button. */
    @Test fun shapesStayInsideTheirCircle() {
        for (k in 0..60) {
            val b = com.centimusic.player.ui.themes.morph(androidx.compose.ui.geometry.Offset(100f, 100f), 50f, k * 0.17f, k * 0.3f).getBounds()
            org.junit.Assert.assertTrue("step $k: $b", b.left >= 49.9f && b.top >= 49.9f && b.right <= 150.1f && b.bottom <= 150.1f)
        }
    }
}
