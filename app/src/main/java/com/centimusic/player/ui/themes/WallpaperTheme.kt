package com.centimusic.player.ui.themes

import android.app.WallpaperManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** The five colour families Android makes from a wallpaper, by the names its resources use. */
internal enum class Tint(val res: String) { MAIN("accent1"), SECOND("accent2"), THIRD("accent3"), PLAIN("neutral1"), PLAIN_TINTED("neutral2") }

/**
 * A colour of one family at one shade. Shades use Android's numbers: 0 is white, 1000 is black, and
 * two shades 500 or more apart always have at least 4.5:1 contrast.
 */
internal typealias Shades = (Tint, Int) -> Color

/**
 * Wallpaper: every colour comes from the phone's wallpaper, light or dark with the phone itself.
 * Soft rounded shapes and a scalloped cover; the palette is replaced by [refresh].
 */
class WallpaperTheme internal constructor(c: SceneColors) : SceneTheme(
    mode = ThemeMode.WALLPAPER,
    // The other Centi apps have no wallpaper theme; the plainest one stands in.
    kitTheme = if (c.isDark) KitThemeMode.NOTHING_DARK else KitThemeMode.NOTHING_LIGHT,
    c = c,
    display = FontFamily(Font(R.font.poppins_medium, FontWeight.Medium), Font(R.font.poppins_semibold, FontWeight.SemiBold)),
    body = FontFamily(Font(R.font.inter_regular, FontWeight.Normal), Font(R.font.inter_medium, FontWeight.Medium), Font(R.font.inter_semibold, FontWeight.SemiBold)),
    cardCorner = 24.dp,
    thumbRatio = 0.3f,
    displayWeight = FontWeight.SemiBold,
) {
    /** Quiet fills for large shapes: the page colour with some of an accent in it. */
    private val soft = lerp(c.bg, c.accent, if (c.isDark) 0.22f else 0.20f)
    private val soft2 = lerp(c.bg, c.accent2, if (c.isDark) 0.24f else 0.22f)

    override val tagline = "Colors from " to "your wallpaper"
    override val npTitle = "Now playing"
    override val upNextLabel = "Up next"

    override val aboutTagline = "Your music, in your colors."
    override val quote = "“Color is a power which directly influences the soul.”"
    override val quoteBy = "WASSILY KANDINSKY"

    override fun DrawScope.backdrop() {
        drawPath(cookie(Offset(size.width * 0.98f, size.height * 0.1f), size.width * 0.36f, 12, 0.3f), soft, 0.35f)
        drawPath(cookie(Offset(0f, size.height * 0.86f), size.width * 0.42f, 8, 0.1f), soft2, 0.30f)
    }

    override fun DrawScope.hero(t: Float, level: Float) = shapes(Offset(size.width * 0.82f, size.height * 0.46f), size.height * 0.27f, t, level)

    /** One large scalloped shape with a pill and a dot, turning slowly. */
    private fun DrawScope.shapes(at: Offset, r: Float, t: Float, level: Float) {
        drawPath(cookie(at, r * (1f + 0.06f * level), 12, t * 0.05f), soft)
        val pill = at + Offset(-r * 1.15f, r * 0.62f)
        rotate(-28f + 4f * sin(t * 0.25f), pill) {
            drawRoundRect(soft2, pill - Offset(r * 0.62f, r * 0.24f), Size(r * 1.24f, r * 0.48f), CornerRadius(r * 0.24f))
        }
        drawCircle(c.accent, r * 0.17f, at + Offset(r * 0.62f, r * 0.86f + 3f * density * sin(t * 0.5f)), 0.85f)
    }

    /** A little scalloped fellow that sways and blinks. */
    override fun DrawScope.mascot(t: Float) {
        val r = size.minDimension * 0.42f
        val at = center + Offset(0f, r * 0.06f * sin(t * 4f))
        drawPath(cookie(at, r, 8, 0.25f * sin(t * 2f)), c.accent)
        val eye = if (t % 3.2f < 0.14f) 0.2f else 1f
        for (s in listOf(-1f, 1f)) drawOval(c.onAccent, at + Offset(s * r * 0.22f - r * 0.07f, -r * 0.14f - r * 0.09f * eye), Size(r * 0.14f, r * 0.18f * eye))
        drawArc(c.onAccent, 20f, 140f, false, at + Offset(-r * 0.2f, -r * 0.1f), Size(r * 0.4f, r * 0.34f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
    }

    override fun DrawScope.token(center: Offset, r: Float, i: Int) = wallShape(center, r, i, if (i % 3 == 1) c.accent2 else c.accent)

    override fun DrawScope.npBackground(t: Float, level: Float) {
        drawRect(Brush.verticalGradient(listOf(lerp(c.bg, soft, 0.9f), c.bg)))
        drawPath(cookie(Offset(size.width * 0.02f, size.height * 0.08f), size.width * 0.30f, 8, t * 0.03f), soft2, 0.5f)
        drawPath(cookie(Offset(size.width * 1.0f, size.height * 0.60f), size.width * 0.26f, 12, -t * 0.03f), soft, 0.6f)
    }

    // The cover is cut to a scalloped circle, with the pulse round it.
    override val artFraction = 0.62f
    override val artShape: Shape = CookieShape
    override fun artCorner(size: DpSize): Dp = 0.dp

    /** The play button is a soft square while playing and a scalloped circle when paused. */
    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension / 2f * 0.94f
        if (playing) drawRoundRect(c.accent, center - Offset(r, r), Size(r * 2f, r * 2f), CornerRadius(r * 0.62f))
        else drawPath(cookie(center, r, 12, 0f), c.accent)
    }

    override val seekThickness: Dp = 6.dp
    override val upNextShape: Shape = RoundedCornerShape(24.dp)
    override fun DrawScope.navBack() = drawRect(c.card)
    override fun DrawScope.splashScene() = shapes(Offset(size.width * 0.62f, size.height * 0.26f), size.width * 0.3f, 1.2f, 0f)
    override fun DrawScope.aboutScene() = shapes(Offset(size.width * 0.78f, size.height * 0.46f), size.height * 0.34f, 1.2f, 0f)

    companion object {
        private var palette: List<Color> = emptyList()

        /** The theme in the latest wallpaper colours. Snapshot state, so screens follow a change. */
        var current by mutableStateOf(WallpaperTheme(scheme(true, shadesOf(Color(0xFFB7C4FF)))))
            private set

        /** Reads the phone's wallpaper colours and its light or dark setting again. True when they changed. */
        fun refresh(context: Context): Boolean {
            val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            return use(scheme(dark, systemShades(context) ?: shadesOf(wallpaperColor(context) ?: return false)))
        }

        internal fun use(c: SceneColors): Boolean {
            val next = listOf(c.bg, c.card, c.raised, c.ink, c.muted, c.accent, c.accent2, c.accent3)
            if (next == palette) return false
            palette = next
            current = WallpaperTheme(c)
            return true
        }

        /** Which shade does which job. Text stays at 4.5:1 or better on the page and on cards. */
        internal fun scheme(dark: Boolean, s: Shades): SceneColors = if (dark) SceneColors(
            isDark = true,
            bg = s(Tint.PLAIN, 900), card = s(Tint.PLAIN, 800), raised = s(Tint.PLAIN_TINTED, 700),
            ink = s(Tint.PLAIN, 100), muted = s(Tint.PLAIN_TINTED, 200), faint = s(Tint.PLAIN_TINTED, 300), line = s(Tint.PLAIN_TINTED, 700),
            accent = s(Tint.MAIN, 200), onAccent = s(Tint.MAIN, 800), accent2 = s(Tint.THIRD, 200), accent3 = s(Tint.SECOND, 200),
        ) else SceneColors(
            isDark = false,
            bg = s(Tint.PLAIN, 10), card = s(Tint.PLAIN, 50), raised = s(Tint.PLAIN_TINTED, 100),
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
        internal fun shadesOf(seed: Color): Shades {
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
}

/** A circle with [lobes] soft scallops; it reaches [r] at the tip of each. */
internal fun cookie(c: Offset, r: Float, lobes: Int, turn: Float, depth: Float = 0.055f * 8f / lobes + 0.015f): Path = Path().apply {
    val n = lobes * 14
    for (i in 0 until n) {
        val a = i * 2f * PI.toFloat() / n
        val d = r * (1f - depth + depth * cos(a * lobes))
        val x = c.x + d * cos(a + turn)
        val y = c.y + d * sin(a + turn)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val CookieShape = GenericShape { size, _ -> addPath(cookie(Offset(size.width / 2f, size.height / 2f), size.minDimension / 2f, 12, 0f)) }

/** One of four small shapes: a scalloped circle, a dot, a soft square and a four-leaf blob. */
internal fun DrawScope.wallShape(at: Offset, r: Float, i: Int, color: Color, alpha: Float = 1f, turn: Float = i * 0.7f) {
    when (abs(i) % 4) {
        0 -> drawPath(cookie(at, r, 8, turn, 0.1f), color, alpha)
        1 -> drawCircle(color, r * 0.72f, at, alpha)
        2 -> rotate(turn * 57.3f, at) { drawRoundRect(color, at - Offset(r * 0.75f, r * 0.75f), Size(r * 1.5f, r * 1.5f), CornerRadius(r * 0.45f), alpha = alpha) }
        else -> drawPath(cookie(at, r, 4, turn, 0.17f), color, alpha)
    }
}
