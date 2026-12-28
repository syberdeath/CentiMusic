package com.centi.kit.theme

import android.app.WallpaperManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The five colour families Android makes from a wallpaper, by the names its resources use. */
enum class Tint(val res: String) { MAIN("accent1"), SECOND("accent2"), THIRD("accent3"), PLAIN("neutral1"), PLAIN_TINTED("neutral2") }

/**
 * A colour of one family at one shade. Shades use Android's numbers: 0 is white, 1000 is black, and
 * two shades 500 or more apart always have at least 4.5:1 contrast.
 */
typealias Shades = (Tint, Int) -> Color

/** The colours of the Wallpaper theme, by the job each one does. */
data class WallpaperPalette(
    val isDark: Boolean,
    val page: Color, val card: Color, val raised: Color,
    val ink: Color, val muted: Color, val faint: Color, val line: Color,
    val accent: Color, val onAccent: Color, val accent2: Color, val accent3: Color,
) {
    /** Quiet fills for large shapes: the page with some of an accent in it. */
    val soft: Color get() = lerp(page, accent, if (isDark) 0.22f else 0.20f)
    val soft2: Color get() = lerp(page, accent2, if (isDark) 0.24f else 0.22f)
}

/**
 * The Wallpaper theme's colours (Material You), the same in every Centi app: taken from the phone's
 * wallpaper, light or dark with the phone itself. [LookProvider][com.centi.kit.look.LookProvider]
 * reads them when an app starts and whenever the phone changes them.
 */
object WallpaperColors {
    /** The latest colours. Snapshot state, so screens follow a change. */
    var palette by mutableStateOf(scheme(true, shadesOf(Color(0xFFB7C4FF))))
        private set

    /** Reads the phone's wallpaper colours and its light or dark setting again. True when they changed. */
    fun refresh(context: Context): Boolean {
        val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        return use(scheme(dark, systemShades(context) ?: shadesOf(wallpaperColor(context) ?: return false)))
    }

    fun use(next: WallpaperPalette): Boolean {
        if (next == palette) return false
        palette = next
        return true
    }

    /** Which shade does which job. Text stays at 4.5:1 or better on the page, on cards and on raised parts. */
    fun scheme(dark: Boolean, s: Shades): WallpaperPalette = if (dark) WallpaperPalette(
        isDark = true,
        page = s(Tint.PLAIN, 900), card = s(Tint.PLAIN, 800), raised = s(Tint.PLAIN_TINTED, 700),
        ink = s(Tint.PLAIN, 50), muted = s(Tint.PLAIN_TINTED, 100), faint = s(Tint.PLAIN_TINTED, 200), line = s(Tint.PLAIN_TINTED, 700),
        accent = s(Tint.MAIN, 200), onAccent = s(Tint.MAIN, 800), accent2 = s(Tint.THIRD, 200), accent3 = s(Tint.SECOND, 200),
    ) else WallpaperPalette(
        isDark = false,
        page = s(Tint.PLAIN, 10), card = s(Tint.PLAIN, 50), raised = s(Tint.PLAIN_TINTED, 100),
        ink = s(Tint.PLAIN, 900), muted = s(Tint.PLAIN_TINTED, 700), faint = s(Tint.PLAIN_TINTED, 600), line = s(Tint.PLAIN_TINTED, 200),
        accent = s(Tint.MAIN, 600), onAccent = s(Tint.MAIN, 0), accent2 = s(Tint.THIRD, 600), accent3 = s(Tint.SECOND, 600),
    )

    /** Android 12 and later publish the palette itself, including the style picked in the wallpaper settings. */
    private fun systemShades(context: Context): Shades? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val res = context.resources
        fun id(tint: Tint, shade: Int) = res.getIdentifier("system_${tint.res}_$shade", "color", "android")
        if (id(Tint.MAIN, 200) == 0) return null
        return { tint, shade -> Color(context.getColor(id(tint, shade))) }
    }

    /** Before Android 12 only the wallpaper's main colour is known. */
    private fun wallpaperColor(context: Context): Color? =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) null
        else runCatching { WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb()?.let { Color(it) } }.getOrNull()

    /** Android's families worked out from one colour: the same hue in five strengths, at an even lightness. */
    fun shadesOf(seed: Color): Shades {
        val lab = seed.convert(ColorSpaces.CieLab)
        val hue = atan2(lab.blue, lab.green)
        val colorful = hypot(lab.green, lab.blue) > 6f
        return { tint, shade ->
            val strength = when (tint) { Tint.MAIN -> 44f; Tint.SECOND -> 16f; Tint.THIRD -> 26f; Tint.PLAIN -> 5f; Tint.PLAIN_TINTED -> 9f }
            val h = if (tint == Tint.THIRD) hue + PI.toFloat() / 3f else hue
            val s = if (colorful) strength else 0f
            Color(100f - shade / 10f, s * cos(h), s * sin(h), 1f, ColorSpaces.CieLab).convert(ColorSpaces.Srgb)
        }
    }
}

/** The Wallpaper theme for the apps that share the Centi kit. */
internal fun WallpaperPalette.toNmColors() = NmColors(
    isDark = isDark,
    background = page,
    surface = card,
    surfaceHigh = raised,
    textPrimary = ink,
    textSecondary = muted,
    textTertiary = faint,
    accent = accent,
    onAccent = onAccent,
    divider = line,
    inverse = accent,
    onInverse = onAccent,
    gold = accent2,
    cardBorder = line,
    hud = accent2,
    positive = accent2,
    accentDeep = lerp(page, accent, 0.4f),
    scene = Scene.WALLPAPER,
)
