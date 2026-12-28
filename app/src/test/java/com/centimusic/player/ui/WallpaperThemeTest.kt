package com.centimusic.player.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.centimusic.player.ui.themes.SceneColors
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

    private fun readable(name: String, c: SceneColors) {
        listOf(
            "ink on card" to contrast(c.ink, c.card), "muted on page" to contrast(c.muted, c.bg), "muted on card" to contrast(c.muted, c.card),
            "faint on page" to contrast(c.faint, c.bg), "faint on card" to contrast(c.faint, c.card),
            "accent on page" to contrast(c.accent, c.bg), "text on accent" to contrast(c.onAccent, c.accent),
        ).forEach { (what, ratio) -> assertTrue("$name: $what is $ratio", ratio >= 4.5f) }
    }

    @Test fun textStaysReadableWithAnyWallpaper() {
        for (hue in 0 until 360 step 30) for (dark in listOf(true, false)) {
            readable("hue $hue dark $dark", WallpaperTheme.scheme(dark, WallpaperTheme.shadesOf(Color.hsv(hue.toFloat(), 0.7f, 0.8f))))
        }
        for (dark in listOf(true, false)) readable("grey dark $dark", WallpaperTheme.scheme(dark, WallpaperTheme.shadesOf(Color.Gray)))
    }

    @Test @Config(qualifiers = "night") fun takesAndroidsWallpaperColorsInTheDark() {
        WallpaperTheme.refresh(context)
        val c = WallpaperTheme.current.c
        assertTrue(c.isDark)
        assertEquals(Color(context.getColor(android.R.color.system_accent1_200)), c.accent)
        assertEquals(Color(context.getColor(android.R.color.system_neutral1_900)), c.bg)
        readable("system", c)
    }

    @Test @Config(qualifiers = "notnight") fun turnsLightWithThePhone() {
        WallpaperTheme.refresh(context)
        assertFalse(WallpaperTheme.current.c.isDark)
        assertEquals(Color(context.getColor(android.R.color.system_accent1_600)), WallpaperTheme.current.c.accent)
    }

    @Test fun onlyANewPaletteCountsAsAChange() {
        WallpaperTheme.use(WallpaperTheme.scheme(true, WallpaperTheme.shadesOf(Color.Red)))
        assertTrue(WallpaperTheme.use(WallpaperTheme.scheme(true, WallpaperTheme.shadesOf(Color.Green))))
        assertFalse(WallpaperTheme.use(WallpaperTheme.scheme(true, WallpaperTheme.shadesOf(Color.Green))))
    }
}
