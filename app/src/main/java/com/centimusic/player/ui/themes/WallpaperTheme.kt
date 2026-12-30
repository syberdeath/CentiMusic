package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.centi.kit.components.cookie
import com.centi.kit.components.wallFloaters
import com.centi.kit.components.wallShape
import com.centi.kit.components.wallpaperMascot
import com.centi.kit.look.ThemeMode as KitThemeMode
import com.centi.kit.theme.WallpaperColors
import com.centi.kit.theme.WallpaperPalette
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.ui.player.rememberArtworkMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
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
        corner(first = true)
        corner(first = false)
    }

    private fun DrawScope.corner(first: Boolean) {
        val r = size.minDimension
        if (first) drawPath(cookie(Offset(size.width * 0.98f, size.height * 0.1f), r * 0.36f, 12, 0.3f), soft, 0.35f)
        else drawPath(cookie(Offset(0f, size.height * 0.86f), r * 0.42f, 8, 0.1f), soft2, 0.30f)
    }

    /**
     * The two corner shapes turn and swell while music plays and rest when it doesn't. Each is drawn
     * once and only its layer is moved, so lists on top stay as smooth as before.
     */
    @Composable
    override fun Backdrop() {
        // A still picture (preview, screenshot test) has no player behind it.
        if (LocalInspectionMode.current) {
            Canvas(Modifier.fillMaxSize()) { backdrop() }
            return
        }
        val playback by LocalAppContainer.current.player.state.collectAsStateWithLifecycle()
        val motion = rememberArtworkMotion(playback.isPlaying)
        for (first in listOf(true, false)) {
            Canvas(
                Modifier.fillMaxSize().graphicsLayer {
                    val t = motion.phase
                    transformOrigin = if (first) TransformOrigin(0.98f, 0.1f) else TransformOrigin(0f, 0.86f)
                    rotationZ = t * (if (first) 9f else -7f) % 360f
                    val s = 1f + 0.10f * sin(t * (if (first) 0.7f else 0.55f))
                    scaleX = s
                    scaleY = s
                },
            ) { corner(first) }
        }
    }

    override fun DrawScope.hero(t: Float, level: Float) {
        wallFloaters(c.accent, c.accent2, Rect(size.width * 0.48f, 0f, size.width, size.height * 0.54f), 8, t * 1.6f, level, 0.5f)
        shapes(Offset(size.width * 0.82f, size.height * 0.46f), size.height * 0.25f, t * 1.6f, level)
    }

    private fun DrawScope.shapes(at: Offset, r: Float, t: Float, level: Float) = wallScene(c, soft, soft2, at, r, t, level)

    /** The scalloped fellow hops, squashes as it lands and leans from side to side, with two shapes circling. */
    override fun DrawScope.mascot(t: Float) {
        val hop = abs(sin(t * 3.2f))
        val squash = (1f - hop).pow(4) * 0.12f
        val foot = Offset(center.x, size.height * 0.92f)
        for (i in 0 until 2) {
            val a = t * 1.7f + i * PI.toFloat()
            wallShape(center + Offset(cos(a) * size.width * 0.44f, sin(a) * size.height * 0.36f), size.minDimension * 0.07f, i * 2, if (i == 0) c.accent2 else c.accent, 0.9f, t * 2f)
        }
        translate(top = -hop * size.height * 0.10f) {
            rotate(9f * sin(t * 1.6f), foot) {
                scale(0.84f * (1f + squash), 0.84f * (1f - squash), foot) { wallpaperMascot(t, p) }
            }
        }
    }

    override fun DrawScope.token(center: Offset, r: Float, i: Int) = wallShape(center, r, i, if (i % 3 == 1) c.accent2 else c.accent)

    override fun DrawScope.npBackground(t: Float, level: Float) = wallPlayer(c, soft, soft2, t, level)
    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) = wallRim(c, art, t, level)
    override fun DrawScope.transition(p: Float) = wallIris(c, p)

    // The cover is cut to a scalloped circle, with the pulse round it.
    override val artFraction = 0.62f
    override val artShape: Shape = CookieShape
    override fun artCorner(size: DpSize): Dp = 0.dp

    override fun DrawScope.playFace(t: Float, playing: Boolean) = wallPlay(c, t, playing)

    override val seekWave = true
    override val seekThickness: Dp = 6.dp
    override val upNextShape: Shape = RoundedCornerShape(24.dp)
    override fun DrawScope.navBack() = drawRect(c.card)

    /** The pill springs open from the middle, throwing off a few shapes. */
    override fun DrawScope.navMark(sel: Float) {
        if (sel <= 0f) return
        val w = size.width * (0.45f + 0.55f * sel)
        val pop = sin(sel * PI.toFloat())
        for (i in 0 until 4) {
            val side = if (i % 2 == 0) -1f else 1f
            wallShape(center + Offset(side * size.width * (0.35f + 0.3f * sel), (if (i < 2) -1f else 1f) * size.height * 0.42f * sel), 4f * density * pop, i, if (i % 3 == 1) c.accent2 else c.accent, pop)
        }
        drawRoundRect(c.accent, Offset(center.x - w / 2f, 0f), Size(w, size.height), CornerRadius(size.height / 2f), alpha = sel)
    }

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
