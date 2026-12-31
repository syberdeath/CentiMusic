package com.centimusic.player.lockscreen

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.centi.kit.components.scenery
import com.centi.kit.look.palette
import com.centi.kit.theme.nmColors
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.data.preferences.kit
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.themes.themeUi
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The parts of the player for one [layout] in a box of [size]; the buttons are also where touches are taken. */
internal class LockPlaces(val layout: LockLayout, val size: Size) {
    private val w = size.width
    private val h = size.height

    /** The panel; on [LockLayout.STAGE] the cover rises out of the top of it. */
    val panel = Rect(0f, if (layout == LockLayout.STAGE) h * 0.2f else 0f, w, h)

    /** The square the pulse fills, with the cover in the middle of it. */
    val pulse: Rect = when (layout) {
        LockLayout.STAGE -> Rect(Offset(w / 2, h * 0.3f), h * 0.3f)
        LockLayout.CARD -> Rect(Offset(w * 0.21f, h * 0.33f), w * 0.2f)
        LockLayout.DECK -> Rect(Offset(w * 0.765f, h * 0.44f), h * 0.42f)
        LockLayout.DIAL -> Rect(Offset(w / 2, h * 0.56f), h * 0.345f)
    }
    val title: Offset
    val textWidth: Float
    val centred = layout == LockLayout.STAGE || layout == LockLayout.DIAL
    val seek: Rect
    val previous: Rect
    val play: Rect
    val next: Rect

    init {
        val pad = w * 0.07f
        val small = w * 0.075f
        val big = w * 0.08f
        when (layout) {
            LockLayout.STAGE -> {
                title = Offset(pad, h * 0.605f); textWidth = w - pad * 2
                seek = bar(pad, w - pad, h * 0.765f)
                previous = Rect(Offset(w * 0.28f, h * 0.888f), small); play = Rect(Offset(w / 2, h * 0.888f), big); next = Rect(Offset(w * 0.72f, h * 0.888f), small)
            }
            LockLayout.CARD -> {
                title = Offset(w * 0.43f, h * 0.19f); textWidth = w * 0.57f - pad
                seek = bar(pad, w - pad, h * 0.655f)
                previous = Rect(Offset(w * 0.28f, h * 0.835f), small); play = Rect(Offset(w / 2, h * 0.835f), big); next = Rect(Offset(w * 0.72f, h * 0.835f), small)
            }
            LockLayout.DECK -> {
                title = Offset(pad, h * 0.14f); textWidth = w * 0.5f - pad
                seek = bar(pad, w - pad, h * 0.885f)
                val y = h * 0.62f
                previous = Rect(Offset(w * 0.137f, y), w * 0.067f); play = Rect(Offset(w * 0.3f, y), w * 0.076f); next = Rect(Offset(w * 0.463f, y), w * 0.067f)
            }
            LockLayout.DIAL -> {
                title = Offset(pad, h * 0.06f); textWidth = w - pad * 2
                seek = bar(pad, w - pad, h * 0.93f)
                previous = Rect(Offset(w * 0.155f, pulse.center.y), small); play = Rect(pulse.center, w * 0.072f); next = Rect(Offset(w * 0.845f, pulse.center.y), small)
            }
        }
    }

    private fun bar(left: Float, right: Float, y: Float) = Rect(left, y - w * 0.012f, right, y + w * 0.012f)

    /** The part of the box that takes touches: just the three buttons. */
    val touch: Rect get() = Rect(previous.left, minOf(previous.top, play.top), next.right, maxOf(previous.bottom, play.bottom))
}

/** What the player shows at this moment. */
internal class LockFrameState(
    val cover: ImageBitmap?, val playing: Boolean, val progress: Float, val elapsed: String, val total: String,
    val level: Float, val history: FloatArray, val bands: FloatArray, val time: Float,
    val sensitivity: Float = 1f, val detail: Float = 1f,
    /** The button under the finger: 0 previous, 1 play, 2 next. */
    val pressed: Int = -1,
)

/** Draws the lock screen player of one theme. Scenery and text are prepared once and kept. */
internal class LockPlayer(private val mode: ThemeMode, private val density: Density, private val measurer: TextMeasurer, compact: Boolean = false) {
    val colors: NmColors = themeUi(mode).colors
    val look = lockLook(mode, colors)

    /** Short of room under Android's own player, the tall layouts become a [LockLayout.CARD]. */
    val layout = if (compact && look.layout.height > LockLayout.CARD.height) LockLayout.CARD else look.layout
    private val type = themeUi(mode).type
    private val sweep = look.colors.ifEmpty { listOf(colors.accent, colors.accent) }

    private var places: LockPlaces? = null
    private var scene: ImageBitmap? = null
    private var shape = Path()
    private var words: Pair<String, String> = "" to ""
    private var title: TextLayoutResult? = null
    private var artist: TextLayoutResult? = null
    private val small = HashMap<String, TextLayoutResult>()

    fun setSong(title: String, artist: String) {
        if (words == title to artist) return
        words = title to artist
        this.title = null
    }

    private fun placesFor(size: Size): LockPlaces {
        places?.takeIf { it.size == size }?.let { return it }
        return LockPlaces(layout, size).also {
            places = it
            shape = outline(it.panel, look.corner * size.width)
            scene = null
            title = null
            small.clear()
        }
    }

    private fun outline(r: Rect, corner: Float, inset: Float = 0f) = Path().apply {
        val b = r.deflate(inset)
        val k = (corner - inset).coerceAtLeast(0f)
        if (look.cut) {
            moveTo(b.left + k, b.top); lineTo(b.right - k, b.top); lineTo(b.right, b.top + k); lineTo(b.right, b.bottom - k)
            lineTo(b.right - k, b.bottom); lineTo(b.left + k, b.bottom); lineTo(b.left, b.bottom - k); lineTo(b.left, b.top + k); close()
        } else addRoundRect(RoundRect(b, CornerRadius(k)))
    }

    /** The theme's scenery behind the player, drawn once. */
    private fun sceneFor(p: Rect): ImageBitmap = scene ?: ImageBitmap(p.width.toInt().coerceAtLeast(1), p.height.toInt().coerceAtLeast(1)).also { made ->
        val kit = nmColors(mode.kit().palette(systemDark = true))
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(made), Size(p.width, p.height)) {
            drawRect(colors.background)
            scenery(kit)
            // Steps back so the words stay easy to read.
            drawRect(colors.background, alpha = 0.5f)
        }
        scene = made
    }

    private fun DrawScope.text(value: String, style: TextStyle, px: Float) =
        measurer.measure(value, style.copy(fontSize = px.toSp(), lineHeight = (px * 1.25f).toSp()), softWrap = false, maxLines = 1)

    fun draw(scope: DrawScope, style: PulseStyle, s: LockFrameState) = with(scope) {
        val at = placesFor(size)
        val w = size.width
        clipPath(shape) { drawImage(sceneFor(at.panel), at.panel.topLeft) }
        frame(at, s)

        // The cover, with the theme's own pulse round it.
        translate(at.pulse.left, at.pulse.top) {
            val inner = CanvasDrawScope()
            inner.draw(this, layoutDirection, drawContext.canvas, at.pulse.size) {
                lockPulse(style, colors, s.cover, s.level, s.history, s.bands, s.time, s.sensitivity, s.detail, patch = layout == LockLayout.STAGE)
            }
        }

        val name = title ?: text(words.first, type.trackTitle, w * 0.052f).also {
            title = it
            artist = text(words.second, type.body, w * 0.036f)
        }
        line(name, at.title, at.textWidth, at.centred, colors.textPrimary, s.time)
        artist?.let { line(it, at.title + Offset(0f, w * 0.072f), at.textWidth, at.centred, colors.textSecondary, s.time) }

        seek(at, s)
        button(at.previous, 0, s)
        button(at.play, 1, s)
        button(at.next, 2, s)
    }

    /** One line of text. A line that is too long slides to its end and back. */
    private fun DrawScope.line(t: TextLayoutResult, at: Offset, room: Float, centred: Boolean, color: Color, time: Float) {
        val over = t.size.width - room
        if (over <= 0f) {
            drawText(t, color, at + Offset(if (centred) -over / 2f else 0f, 0f))
            return
        }
        // Two seconds still at each end.
        val travel = over / (24f * density)
        val lap = (time % ((travel + 2f) * 2f))
        val x = when {
            lap < 2f -> 0f
            lap < 2f + travel -> (lap - 2f) / travel
            lap < 4f + travel -> 1f
            else -> 1f - (lap - 4f - travel) / travel
        }
        clipRect(at.x, at.y, at.x + room, at.y + t.size.height) { drawText(t, color, at - Offset(over * x, 0f)) }
    }

    private fun DrawScope.frame(at: LockPlaces, s: LockFrameState) {
        val p = at.panel
        val px = density
        val corner = look.corner * size.width
        val brush = Brush.horizontalGradient(if (sweep.size > 1) sweep else sweep + sweep, p.left, p.right)
        fun edge(width: Float, alpha: Float = 1f, inset: Float = width / 2f, effect: PathEffect? = null) =
            drawPath(outline(p, corner, inset), brush, alpha, Stroke(width, pathEffect = effect, join = StrokeJoin.Round))
        when (look.frame) {
            LockFrame.NONE -> Unit
            LockFrame.LINE -> drawPath(outline(p, corner, px / 2), colors.textPrimary, 0.22f, Stroke(px))
            LockFrame.GLOW -> {
                // Breathes with the music.
                for (k in 3 downTo 1) edge(k * 3f * px, 0.10f + 0.10f * s.level)
                edge(1.5f * px)
            }
            LockFrame.BANDS -> edge(3f * px)
            LockFrame.DOUBLE -> { edge(1.5f * px); edge(px, 0.6f, inset = 5f * px) }
            LockFrame.DASHES -> edge(1.5f * px, 0.8f, inset = 5f * px, effect = PathEffect.dashPathEffect(floatArrayOf(7f * px, 5f * px)))
            LockFrame.PIXELS -> {
                val b = 4f * px
                drawRect(brush, p.topLeft + Offset(b, 0f), Size(p.width - b * 2, b)); drawRect(brush, Offset(p.left + b, p.bottom - b), Size(p.width - b * 2, b))
                drawRect(colors.accent, p.topLeft + Offset(0f, b), Size(b, p.height - b * 2)); drawRect(sweep.last(), Offset(p.right - b, p.top + b), Size(b, p.height - b * 2))
            }
            LockFrame.BRACKETS -> {
                drawPath(outline(p, corner, px / 2), colors.accent, 0.3f, Stroke(px))
                val arm = size.width * 0.09f
                // Only the corners of the outline, drawn thicker.
                for (x in listOf(p.left, p.right - corner - arm)) for (y in listOf(p.top, p.bottom - corner - arm)) {
                    clipRect(x, y, x + corner + arm, y + corner + arm) { edge(2.5f * px) }
                }
            }
        }
    }

    private fun DrawScope.seek(at: LockPlaces, s: LockFrameState) {
        val px = density
        val b = at.seek
        // The times sit at both ends of the line.
        val from = small.getOrPut(s.elapsed) { if (small.size > 40) small.clear(); text(s.elapsed, type.caption, size.width * 0.031f) }
        val to = small.getOrPut(s.total) { text(s.total, type.caption, size.width * 0.031f) }
        // Room for "00:00" on both sides, so the line doesn't move as the time counts up.
        val room = maxOf(to.size.width.toFloat(), from.size.width.toFloat(), size.width * 0.085f) + size.width * 0.02f
        drawText(from, colors.textSecondary, Offset(b.left, b.center.y - from.size.height / 2f))
        drawText(to, colors.textSecondary, Offset(b.right - to.size.width, b.center.y - to.size.height / 2f))
        val left = b.left + room
        val right = b.right - room
        val y = b.center.y
        val x = left + (right - left) * s.progress.coerceIn(0f, 1f)
        val rest = colors.textPrimary.copy(alpha = 0.25f)
        val done = Brush.horizontalGradient(sweep, left, right)
        when (look.seek) {
            LockSeek.LINE -> {
                drawLine(rest, Offset(left, y), Offset(right, y), 3f * px, StrokeCap.Round)
                drawLine(done, Offset(left, y), Offset(x, y), 3f * px, StrokeCap.Round)
                drawCircle(colors.textPrimary, 5f * px, Offset(x, y))
            }
            LockSeek.WAVE -> {
                drawLine(rest, Offset(x, y), Offset(right, y), 3f * px, StrokeCap.Round)
                val wave = Path().apply {
                    moveTo(left, y)
                    var i = left
                    while (i < x) {
                        i = minOf(i + 2f * px, x)
                        val ends = (minOf(i - left, x - i) / (12f * px)).coerceIn(0f, 1f)
                        lineTo(i, y + sin(i / (6f * px) - s.time * 4f) * 3.5f * px * ends * if (s.playing) 1f else 0f)
                    }
                }
                drawPath(wave, done, style = Stroke(3f * px, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(colors.accent, 5f * px, Offset(x, y))
            }
            LockSeek.DOTS -> {
                val n = ((right - left) / (7f * px)).toInt().coerceAtLeast(2)
                for (i in 0 until n) {
                    val f = i / (n - 1f)
                    val dot = Offset(left + (right - left) * f, y)
                    if (f <= s.progress) drawCircle(done, 2f * px, dot) else drawCircle(rest, 1.5f * px, dot)
                }
                drawCircle(colors.accent, 4.5f * px, Offset(x, y))
            }
            LockSeek.BLOCKS -> {
                val n = 28
                val step = (right - left) / n
                for (i in 0 until n) {
                    val box = Offset(left + step * i, y - 4f * px)
                    if ((i + 0.5f) / n <= s.progress) drawRect(done, box, Size(step * 0.7f, 8f * px)) else drawRect(rest, box, Size(step * 0.7f, 8f * px))
                }
            }
        }
    }

    private fun hex(c: Offset, r: Float) = Path().apply {
        for (i in 0 until 6) {
            val a = (PI / 3 * i).toFloat()
            if (i == 0) moveTo(c.x + r * cos(a), c.y + r * sin(a)) else lineTo(c.x + r * cos(a), c.y + r * sin(a))
        }
        close()
    }

    private fun DrawScope.button(box: Rect, which: Int, s: LockFrameState) {
        val px = density
        val c = box.center
        val r = box.width / 2f * if (s.pressed == which) 0.88f else 1f
        val main = which == 1
        // Play sits on the cover here: give it its own ground so it reads on any picture.
        val onCover = main && layout == LockLayout.DIAL
        val fill = if (main) colors.accent else colors.textPrimary.copy(alpha = if (s.pressed == which) 0.2f else 0.1f)
        val ring = main && look.button == LockButton.RING
        fun shaped(color: Color, radius: Float, stroke: Stroke? = null) {
            val style = stroke ?: androidx.compose.ui.graphics.drawscope.Fill
            when (look.button) {
                LockButton.FILLED, LockButton.RING -> drawCircle(color, radius, c, style = style)
                LockButton.SOFT_SQUARE -> drawRoundRect(color, c - Offset(radius, radius) * 0.92f, Size(radius, radius) * 1.84f, CornerRadius(radius * 0.5f), style = style)
                LockButton.SQUARE -> drawRect(color, c - Offset(radius, radius) * 0.88f, Size(radius, radius) * 1.76f, style = style)
                LockButton.HEX -> drawPath(hex(c, radius), color, style = style)
            }
        }
        if (ring) {
            shaped(colors.background.copy(alpha = if (onCover) 0.78f else 0.4f), r)
            shaped(colors.accent, r - px, Stroke(2f * px))
        } else shaped(fill, r)
        val ink = if (main && !ring) colors.onAccent else colors.textPrimary
        val g = r * if (main) 0.42f else 0.36f
        when (which) {
            1 -> if (s.playing) {
                for (x in listOf(-0.95f, 0.25f)) drawRoundRect(ink, c + Offset(g * x, -g), Size(g * 0.7f, g * 2f), CornerRadius(g * 0.18f))
            } else drawPath(triangle(c + Offset(g * 0.15f, 0f), g * 1.1f, 1f), ink)
            else -> {
                val way = if (which == 0) -1f else 1f
                drawPath(triangle(c - Offset(g * 0.2f * way, 0f), g, way), ink)
                drawRoundRect(ink, Offset(c.x + g * way * 0.95f - g * 0.16f, c.y - g), Size(g * 0.32f, g * 2f), CornerRadius(g * 0.12f))
            }
        }
    }

    private fun triangle(c: Offset, r: Float, way: Float) = Path().apply {
        moveTo(c.x - r * 0.8f * way, c.y - r); lineTo(c.x + r * way, c.y); lineTo(c.x - r * 0.8f * way, c.y + r); close()
    }
}
