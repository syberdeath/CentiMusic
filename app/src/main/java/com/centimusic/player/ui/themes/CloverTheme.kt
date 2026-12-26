package com.centimusic.player.ui.themes

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.centi.kit.components.Clover
import com.centi.kit.components.clover
import com.centi.kit.components.cloverFrame
import com.centi.kit.components.cloverMascot
import com.centi.kit.components.cloverScene
import com.centimusic.player.R
import com.centimusic.player.data.preferences.ThemeMode
import kotlin.math.sin
import com.centi.kit.look.ThemeMode as KitThemeMode

/** Clover: a lucky clover in fine sage lines on a fade from night to leaf green. */
object CloverTheme : SceneTheme(
    mode = ThemeMode.CLOVER,
    kitTheme = KitThemeMode.CLOVER,
    c = SceneColors(
        isDark = true, bg = Clover.Bg, card = Clover.Card, raised = Clover.Raised, ink = Clover.Ink, muted = Clover.Muted, faint = Clover.Faint,
        line = Clover.Line, accent = Clover.Sage, onAccent = Color(0xFF17210F), accent2 = Clover.Butter, accent3 = Clover.Stem,
    ),
    display = FontFamily(Font(R.font.comfortaa_medium, FontWeight.Medium), Font(R.font.comfortaa_bold, FontWeight.Bold)),
    body = FontFamily(
        Font(R.font.poppins_regular, FontWeight.Normal), Font(R.font.poppins_medium, FontWeight.Medium),
        Font(R.font.poppins_semibold, FontWeight.SemiBold), Font(R.font.poppins_bold, FontWeight.Bold),
    ),
    cardCorner = 20.dp,
    thumbRatio = 0.3f,
) {
    override val tagline = "Get cozy, " to "you're in luck"
    override val npTitle = "Now playing"
    override val upNextLabel = "Up next"

    override val aboutTagline = "A little luck in every song."
    override val quote = "“To make a prairie it takes a clover and one bee.”"
    override val quoteBy = "EMILY DICKINSON"

    override fun DrawScope.backdrop() = cloverScene(0.55f)

    override fun DrawScope.hero(t: Float, level: Float) =
        cloverScene(0.95f, bottom = Clover.Deep, at = Offset(size.width * 0.8f, size.height * 0.5f), half = minOf(size.width * 0.16f, size.height * 0.3f), t = t, level = level)

    override fun DrawScope.mascot(t: Float) = cloverMascot(t)

    override fun DrawScope.token(center: Offset, r: Float, i: Int) {
        if (i % 4 == 3) drawPath(heartPath(center, r * 0.75f), Clover.Butter)
        else clover(center, r * 1.05f, if (i % 2 == 0) Clover.Sage else Clover.Stem, rotDeg = i * 27f)
    }

    override fun DrawScope.npBackground(t: Float, level: Float) = cloverScene(0.6f, bottom = Color(0xFF2F5228), at = null)

    // A round cover inside the double square frame, with the pulse between the two.
    override val artFraction = 0.58f
    override val artShape: Shape = CircleShape

    override fun DrawScope.artFrame(t: Float, level: Float, art: Rect) {
        cloverFrame(center, size.minDimension / 2f - 6f * density, Clover.Stem, 0.75f)
        drawCircle(Clover.Sage, art.width / 2f + 3f * density, art.center, 0.9f, Stroke(1.4f * density))
    }

    override fun DrawScope.playFace(t: Float, playing: Boolean) {
        val r = size.minDimension / 2f
        val beat = if (playing) 0.5f + 0.5f * sin(t * 4f) else 0f
        clover(center, r * (0.99f + 0.01f * beat), Clover.Stem, 0.35f + 0.2f * beat, rotDeg = if (playing) 6f * sin(t * 1.2f) else 0f)
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFC9E2B7), Color(0xFF9CC28A))), r * 0.72f)
    }

    override val seekPlayed: Brush = Brush.horizontalGradient(listOf(Clover.Stem, Clover.Sage, Clover.Butter))
    override val upNextShape: Shape = RoundedCornerShape(20.dp)
    override val heartOn = Clover.Butter

    override fun DrawScope.navMark(sel: Float) {
        drawRoundRect(Clover.Sage, alpha = sel, cornerRadius = CornerRadius(size.height / 2f))
    }

    override fun DrawScope.splashScene() = cloverScene(1f, bottom = Clover.Leaf, at = Offset(size.width * 0.5f, size.height * 0.3f), half = size.width * 0.24f)
    override fun DrawScope.aboutScene() = cloverScene(1f, bottom = Clover.Deep, at = Offset(size.width * 0.72f, size.height * 0.5f), half = size.height * 0.34f)
}
