package com.centimusic.calculator.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.Scene

/** Key outlines: the same shapes CentiKeys gives each theme. [corner] is a share of the key's height. */
enum class KeyShape(val corner: Float) {
    ROUNDED(0.28f), SOFT(0.4f), PILL(0.5f), SQUARE(0.08f), CHAMFER(0.2f), HEX(0f), LEAF(0.5f), ARCH(0.5f), PICK(0.5f), TICKET(0.16f), SLANT(0f)
}

enum class KeyBorder { NONE, THIN, DOTTED, BOLD, DOUBLE, RAISED, GLOW, EDGE }

/** How a theme's keys look. */
data class KeyLook(
    val shape: KeyShape,
    val border: KeyBorder,
    /** The line's own colour, where the theme has one; otherwise its card border. */
    val line: Color? = null,
    /** Row by row colours for the operators, from the top. */
    val operators: List<Color> = emptyList(),
)

fun keyLook(scene: Scene, isDark: Boolean): KeyLook = when (scene) {
    Scene.NOTHING -> KeyLook(KeyShape.PILL, if (isDark) KeyBorder.DOTTED else KeyBorder.NONE)
    Scene.SUITE -> KeyLook(KeyShape.CHAMFER, KeyBorder.EDGE, Color(0xFF5A1015))
    Scene.REGGAE -> KeyLook(KeyShape.ROUNDED, KeyBorder.RAISED, operators = listOf(Color(0xFFE02828), Color(0xFFFFD600), Color(0xFF00A344), Color(0xFFE02828)))
    Scene.EMO -> KeyLook(KeyShape.ARCH, KeyBorder.GLOW, Color(0xFF7A1F36))
    Scene.ZEN -> KeyLook(KeyShape.SOFT, KeyBorder.THIN, Color(0xFFDDB9B9))
    Scene.NEON -> KeyLook(KeyShape.ROUNDED, KeyBorder.GLOW, Color(0xFF21E6FF))
    Scene.CAFE -> KeyLook(KeyShape.SOFT, KeyBorder.RAISED)
    Scene.GALAXY -> KeyLook(KeyShape.PILL, KeyBorder.GLOW, Color(0xFF7F9BFF))
    Scene.JAZZ -> KeyLook(KeyShape.SQUARE, KeyBorder.DOUBLE, Color(0xFF8F7429))
    Scene.OCEAN -> KeyLook(KeyShape.PILL, KeyBorder.BOLD, Color(0xFF2A8C93))
    Scene.ARCADE -> KeyLook(KeyShape.SQUARE, KeyBorder.BOLD, Color(0xFF2BC46C), operators = List(4) { Color(0xFF6A45D6) })
    Scene.SYNTH -> KeyLook(KeyShape.SLANT, KeyBorder.GLOW, Color(0xFFFFA24C))
    Scene.FOREST -> KeyLook(KeyShape.LEAF, KeyBorder.BOLD, Color(0xFF4C7F4F))
    Scene.WINTER -> KeyLook(KeyShape.HEX, KeyBorder.THIN, Color(0xFF8DBBE3))
    Scene.CASSETTE -> KeyLook(KeyShape.SQUARE, KeyBorder.RAISED)
    Scene.ROCK -> KeyLook(KeyShape.PICK, KeyBorder.BOLD, Color(0xFFA8292C))
    Scene.GRAFFITI -> KeyLook(KeyShape.ROUNDED, KeyBorder.BOLD, Color(0xFF2EE6A6))
    Scene.KAWAII -> KeyLook(KeyShape.PILL, KeyBorder.RAISED, operators = listOf(Color(0xFFFFD3E5), Color(0xFFD3E9FF), Color(0xFFD5F5E3), Color(0xFFFFE9C7)))
    Scene.WESTERN -> KeyLook(KeyShape.TICKET, KeyBorder.BOLD, Color(0xFF9C7434))
    Scene.CLASSICAL -> KeyLook(KeyShape.TICKET, KeyBorder.DOUBLE, Color(0xFFB08F45))
    Scene.WALLPAPER -> KeyLook(KeyShape.SOFT, KeyBorder.NONE)
    Scene.CLOVER -> KeyLook(KeyShape.SOFT, KeyBorder.DOUBLE, Color(0xFF5F8A5C))
}

/** What a key is for, which decides its colour. */
enum class KeyRole { DIGIT, FUNCTION, OPERATOR, EQUALS, SCIENCE }

data class KeyColors(val fill: Color, val content: Color)

fun keyColors(role: KeyRole, c: NmColors, look: KeyLook, row: Int, active: Boolean = false): KeyColors {
    if (active) return KeyColors(c.accent, c.onAccent)
    return when (role) {
        // A little see-through, so the theme's scenery shows around and faintly behind the digits.
        KeyRole.DIGIT -> KeyColors((if (c.isDark) lerp(c.surface, c.surfaceHigh, 0.35f) else c.surface).copy(alpha = 0.92f), c.textPrimary)
        KeyRole.SCIENCE -> KeyColors(lerp(c.background, c.surface, 0.6f).copy(alpha = 0.9f), c.textPrimary)
        KeyRole.FUNCTION -> KeyColors(c.surfaceHigh, c.textPrimary)
        KeyRole.OPERATOR -> look.operators.getOrNull(row)?.let { KeyColors(it, if (it.luminance() > 0.3f) Color(0xFF1A1420) else Color.White) }
            ?: KeyColors(lerp(c.surfaceHigh, c.accent, if (c.isDark) 0.3f else 0.2f), c.textPrimary)
        KeyRole.EQUALS -> KeyColors(c.accent, c.onAccent)
    }
}

/** Draws one key: its fill in the theme's shape, then the theme's border. */
fun DrawScope.drawKey(look: KeyLook, colors: NmColors, fill: Color, role: KeyRole, press: Float) {
    val r = size.height * look.shape.corner
    val solid = role == KeyRole.EQUALS || (role == KeyRole.OPERATOR && look.operators.isNotEmpty())
    val line = look.line ?: (if (colors.cardBorder.alpha > 0.05f) colors.cardBorder else colors.divider).copy(alpha = 1f)
    val thin = 1.dp.toPx()

    if (look.border == KeyBorder.RAISED) {
        // The face sinks onto its front edge while it's pressed.
        val lip = 4.dp.toPx()
        val sink = lip * 0.75f * press
        drawPath(keyPath(0f, sink, size.width, size.height, r, look.shape), lerp(fill.copy(alpha = 1f), Color.Black, if (colors.isDark) 0.42f else 0.2f))
        drawPath(keyPath(0f, sink, size.width, size.height - lip + sink, r, look.shape), fill.copy(alpha = 1f))
        return
    }
    val body = keyPath(0f, 0f, size.width, size.height, r, look.shape)
    if (look.border == KeyBorder.GLOW) {
        val g = 2.5.dp.toPx()
        drawPath(
            keyPath(-g / 2, -g / 2, size.width + g / 2, size.height + g / 2, r + g / 2, look.shape),
            colors.accent.copy(alpha = 0.16f + 0.4f * press), style = Stroke(g),
        )
    }
    drawPath(body, fill)
    when (look.border) {
        KeyBorder.NONE, KeyBorder.RAISED -> Unit
        KeyBorder.EDGE -> if (!solid) {
            drawPath(body, Brush.verticalGradient(0.55f to Color.Transparent, 1f to colors.accent.copy(alpha = 0.2f + 0.2f * press)))
            drawPath(inset(thin * 0.7f, r, look.shape), Brush.verticalGradient(0f to line.copy(alpha = 0.6f), 1f to colors.accent), style = Stroke(thin * 1.4f))
        }
        KeyBorder.DOTTED -> if (!solid) drawPath(
            inset(thin, r, look.shape), lerp(line, colors.textPrimary, 0.3f),
            style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, 4.4.dp.toPx()))),
        )
        KeyBorder.DOUBLE -> {
            val ink = if (solid) colors.onAccent.copy(alpha = 0.5f) else line
            drawPath(inset(thin / 2, r, look.shape), ink, style = Stroke(thin))
            drawPath(inset(4.dp.toPx(), r, look.shape), ink.copy(alpha = ink.alpha * 0.6f), style = Stroke(thin * 0.8f))
        }
        KeyBorder.BOLD -> if (!solid) drawPath(inset(thin * 0.9f, r, look.shape), line, style = Stroke(thin * 1.8f))
        KeyBorder.THIN, KeyBorder.GLOW -> if (!solid) drawPath(inset(thin / 2, r, look.shape), line.copy(alpha = 0.8f), style = Stroke(thin))
    }
}

private fun DrawScope.inset(by: Float, radius: Float, shape: KeyShape) =
    keyPath(by, by, size.width - by, size.height - by, radius - by / 2, shape)

private fun keyPath(left: Float, top: Float, right: Float, bottom: Float, radius: Float, shape: KeyShape): Path {
    val r = radius.coerceIn(0f, minOf(right - left, bottom - top) / 2)
    val path = Path()
    fun lines(vararg p: Pair<Float, Float>) {
        p.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        path.close()
    }
    when (shape) {
        KeyShape.HEX -> {
            val c = minOf(bottom - top, right - left) * 0.24f
            val mid = (top + bottom) / 2
            lines(left to mid, left + c to top, right - c to top, right to mid, right - c to bottom, left + c to bottom)
        }
        KeyShape.SLANT -> {
            val s = minOf(bottom - top, right - left) * 0.16f
            lines(left + s to top, right to top, right - s to bottom, left to bottom)
        }
        KeyShape.CHAMFER -> lines(
            left + r to top, right - r to top, right to top + r, right to bottom - r,
            right - r to bottom, left + r to bottom, left to bottom - r, left to top + r,
        )
        KeyShape.TICKET -> {
            fun scoop(x: Float, y: Float, start: Float) = path.arcTo(Rect(Offset(x, y), r), start, -90f, false)
            path.moveTo(left + r, top)
            path.lineTo(right - r, top); scoop(right, top, 180f)
            path.lineTo(right, bottom - r); scoop(right, bottom, 270f)
            path.lineTo(left + r, bottom); scoop(left, bottom, 360f)
            path.lineTo(left, top + r); scoop(left, top, 90f)
            path.close()
        }
        else -> {
            val big = CornerRadius(r)
            val small = CornerRadius(r * 0.24f)
            path.addRoundRect(
                RoundRect(
                    left, top, right, bottom,
                    topLeftCornerRadius = if (shape == KeyShape.PICK) small else big,
                    topRightCornerRadius = if (shape == KeyShape.LEAF || shape == KeyShape.PICK) small else big,
                    bottomRightCornerRadius = if (shape == KeyShape.ARCH) small else big,
                    bottomLeftCornerRadius = if (shape == KeyShape.LEAF || shape == KeyShape.ARCH) small else big,
                ),
            )
        }
    }
    return path
}
