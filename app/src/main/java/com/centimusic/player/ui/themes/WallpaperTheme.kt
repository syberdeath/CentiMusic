package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.centi.kit.components.cookie
import com.centi.kit.components.wallShape
import com.centi.kit.components.wallpaperMascot
import com.centi.kit.look.ThemeMode as KitThemeMode
import com.centi.kit.theme.WallpaperColors
import com.centi.kit.theme.WallpaperPalette
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import kotlin.math.sin

/**
 * Wallpaper: every colour comes from the phone's wallpaper, light or dark with the phone itself.
 * Soft rounded shapes and a scalloped cover; the colours come from [WallpaperColors].
 */
class WallpaperTheme internal constructor(private val p: WallpaperPalette) : SceneTheme(
    mode = ThemeMode.WALLPAPER,
    kitTheme = KitThemeMode.WALLPAPER,
    c = SceneColors(
        isDark = p.isDark, bg = p.page, card = p.card, raised = p.raised, ink = p.ink, muted = p.muted, faint = p.faint, line = p.line,
        accent = p.accent, onAccent = p.onAccent, accent2 = p.accent2, accent3 = p.accent3,
    ),
    display = FontFamily(Font(R.font.poppins_medium, FontWeight.Medium), Font(R.font.poppins_semibold, FontWeight.SemiBold)),
    body = FontFamily(Font(R.font.inter_regular, FontWeight.Normal), Font(R.font.inter_medium, FontWeight.Medium), Font(R.font.inter_semibold, FontWeight.SemiBold)),
    cardCorner = 24.dp,
    thumbRatio = 0.3f,
    displayWeight = FontWeight.SemiBold,
) {
    private val soft = p.soft
    private val soft2 = p.soft2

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
        val pill = at + Offset(-r * 1.1f, -r * 0.5f)
        rotate(-28f + 4f * sin(t * 0.25f), pill) {
            drawRoundRect(soft2, pill - Offset(r * 0.62f, r * 0.24f), Size(r * 1.24f, r * 0.48f), CornerRadius(r * 0.24f))
        }
        drawCircle(c.accent, r * 0.17f, at + Offset(r * 0.62f, r * 0.86f + 3f * density * sin(t * 0.5f)), 0.85f)
    }

    override fun DrawScope.mascot(t: Float) = wallpaperMascot(t, p)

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
        private var made: WallpaperTheme? = null

        /** The theme in the latest wallpaper colours. Reads snapshot state, so screens follow a change. */
        val current: WallpaperTheme
            get() {
                val p = WallpaperColors.palette
                return made?.takeIf { it.p === p } ?: WallpaperTheme(p).also { made = it }
            }
    }
}

private val CookieShape = GenericShape { size, _ -> addPath(cookie(Offset(size.width / 2f, size.height / 2f), size.minDimension / 2f, 12, 0f)) }
