package com.centimusic.player.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.pulse.LocalPulseSettings
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.isWideScreen
import com.centimusic.player.ui.themes.Em
import com.centimusic.player.ui.themes.Rg
import com.centimusic.player.ui.themes.Zn
import kotlin.math.abs

/** The colours of the bars: [tip] and [foot] by place across the screen (0..1), [cap] on loud ones. */
internal class SpectrumLook(val cap: Color, val square: Boolean = false, val tip: (Float) -> Color, val foot: (Float) -> Color)

internal fun spectrumLook(mode: ThemeMode, c: NmColors): SpectrumLook = when (mode) {
    ThemeMode.DARK -> SpectrumLook(Em.White, tip = { Em.Red }, foot = { Em.Blood })
    ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT ->
        SpectrumLook(c.accent, tip = { c.textPrimary }, foot = { lerp(c.textPrimary, c.background, 0.6f) })
    ThemeMode.LIGHT -> SpectrumLook(Zn.Ink, tip = { Zn.Sakura }, foot = { lerp(Zn.Sakura, Color.White, 0.5f) })
    ThemeMode.REGGAE -> {
        val across = { x: Float -> if (x < 0.5f) lerp(Rg.Red, Rg.Yellow, x * 2f) else lerp(Rg.Yellow, Rg.Green, x * 2f - 1f) }
        SpectrumLook(Rg.White, tip = across, foot = { lerp(across(it), Color.Black, 0.45f) })
    }
    else -> {
        val second = if (c.accent2 == c.accent) lerp(c.accent, c.background, 0.5f) else c.accent2
        SpectrumLook(c.textPrimary, square = mode == ThemeMode.ARCADE, tip = { c.accent }, foot = { lerp(second, c.background, 0.25f) })
    }
}

/**
 * The spectrum under the controls: bars mirrored about the centre with the bass in the middle, a
 * glint on the loud ones and a dim reflection, in the theme's own colours. The bands are measured
 * in the player's audio sink. Redraws per audio frame only.
 */
@Composable
fun ThemeSpectrum(pulse: ArtworkPulse, modifier: Modifier, bars: Int = 52) {
    val sens = LocalPulseSettings.current.sensitivity
    val look = spectrumLook(NmTheme.mode, NmTheme.colors)
    Canvas(modifier) {
        pulse.level // per-frame tick
        spectrumBars(look, pulse.bands, pulse.activity, sens, bars)
    }
}

/**
 * The bars of [ThemeSpectrum], also drawn on the lock screen. [a] is 1 while playing and eases to 0 on pause.
 * [backing] adds a soft edge of that colour that follows the bars, so they read on any wallpaper. [grounded] stands them on the lower edge, with no reflection.
 */
internal fun DrawScope.spectrumBars(look: SpectrumLook, bands: FloatArray, a: Float, sens: Float, bars: Int = 52, backing: Color? = null, grounded: Boolean = false) {
    val step = size.width / bars
    val w = step * 0.5f
    val base = if (grounded) size.height else size.height * 0.8f
    val round = if (look.square) CornerRadius.Zero else CornerRadius(w / 2f)
    fun away(i: Int) = abs(i - (bars - 1) / 2f) / ((bars - 1) / 2f)
    fun loud(i: Int): Float {
        if (bands.isEmpty()) return 0f
        val x = away(i) * (bands.size - 1)
        val lo = x.toInt().coerceIn(0, bands.size - 1)
        val hi = (lo + 1).coerceAtMost(bands.size - 1)
        return ((bands[lo] + (bands[hi] - bands[lo]) * (x - lo)) * sens).coerceIn(0f, 1f)
    }
    fun tall(i: Int) = 2.dp.toPx() + base * 0.95f * loud(i) * a * (1f - 0.35f * away(i))
    if (backing != null) for (k in 0 until 6) {
        // One path a layer, so neighbours that overlap don't add up to darker stripes.
        val grow = step * (0.3f + 0.25f * k)
        val edge = Path()
        for (i in 0 until bars) {
            val x = step * (i + 0.5f)
            edge.addRoundRect(RoundRect(x - w / 2f - grow, base - tall(i) - grow, x + w / 2f + grow, base + grow, CornerRadius(w / 2f + grow)))
        }
        drawPath(edge, backing, alpha = 0.14f * a)
    }
    for (i in 0 until bars) {
        val v = loud(i)
        val h = tall(i)
        val x = step * i + (step - w) / 2f
        val x01 = i / (bars - 1f)
        val tip = look.tip(x01)
        drawRoundRect(tip, topLeft = Offset(x - w, base - h), size = Size(w * 3f, h), cornerRadius = if (look.square) round else CornerRadius(w), alpha = 0.08f * a)
        drawRoundRect(Brush.verticalGradient(listOf(tip, look.foot(x01)), startY = base - h, endY = base), topLeft = Offset(x, base - h), size = Size(w, h), cornerRadius = round, alpha = 0.6f + 0.4f * a)
        if (v > 0.55f) {
            val glint = (a * (v - 0.4f)).coerceIn(0f, 1f)
            if (look.square) drawRect(look.cap, Offset(x, base - h - w * 0.5f), Size(w, w * 0.8f), alpha = glint)
            else drawCircle(look.cap, radius = w * 0.45f, center = Offset(x + w / 2f, base - h), alpha = glint)
        }
        if (!grounded) drawRoundRect(tip, topLeft = Offset(x, base + 2.dp.toPx()), size = Size(w, h * 0.2f), cornerRadius = round, alpha = 0.14f * a)
    }
}

/**
 * [ThemeSpectrum] as the last row of an upright Now Playing. Tall phones give it more room and short
 * ones less, so the cover keeps its size. Sideways there is no row for it, so it is left out.
 */
@Composable
internal fun SpectrumFooter(pulse: ArtworkPulse) {
    if (isWideScreen) return
    val height = ((LocalConfiguration.current.screenHeightDp - 560) * 0.3f).coerceIn(48f, 120f).dp
    ThemeSpectrum(pulse, Modifier.fillMaxWidth().height(height).padding(horizontal = Spacing.s))
}
