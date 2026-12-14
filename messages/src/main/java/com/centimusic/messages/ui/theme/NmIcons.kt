package com.centimusic.messages.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Line icons on a 24-unit grid with one 1.6 stroke weight and round caps, tinted by Icon. */
object NmIcons {
    private fun icon(name: String, width: Float = 1.6f, vararg paths: PathBuilder.() -> Unit): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach {
            b.path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = it,
            )
        }
        return b.build()
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx + r, y1 = cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx - r, y1 = cy)
        close()
    }

    val Back by lazy { icon("Back", 1.6f, { moveTo(14.5f, 5.5f); lineTo(8f, 12f); lineTo(14.5f, 18.5f) }) }

    val Search by lazy {
        icon("Search", 1.6f, { circle(10.6f, 10.6f, 6.1f) }, { moveTo(15.2f, 15.2f); lineTo(19.8f, 19.8f) })
    }

    val Close by lazy {
        icon("Close", 1.6f, { moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f) }, { moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f) })
    }

    val Compose by lazy {
        icon(
            "Compose", 1.6f,
            { moveTo(12f, 5f); lineTo(12f, 19f) },
            { moveTo(5f, 12f); lineTo(19f, 12f) },
        )
    }

    /** Arrow pointing up: the send button. */
    val Send by lazy {
        icon("Send", 2f, { moveTo(12f, 19f); lineTo(12f, 5.5f) }, { moveTo(6.5f, 11f); lineTo(12f, 5.5f); lineTo(17.5f, 11f) })
    }

    val Check by lazy { icon("Check", 1.6f, { moveTo(4.5f, 12.5f); lineTo(9f, 17f); lineTo(19f, 7f) }) }

    /** Two ticks: read. */
    val DoubleCheck by lazy {
        icon(
            "DoubleCheck", 1.6f,
            { moveTo(2.5f, 12.5f); lineTo(7f, 17f); lineTo(16f, 7f) },
            { moveTo(11.5f, 15.5f); lineTo(13f, 17f); lineTo(22f, 7f) },
        )
    }

    val Pin by lazy {
        icon(
            "Pin", 1.6f,
            { moveTo(9f, 4.5f); lineTo(15f, 4.5f); moveTo(10f, 4.5f); lineTo(9.2f, 10.5f); lineTo(6.5f, 14.5f); lineTo(17.5f, 14.5f); lineTo(14.8f, 10.5f); lineTo(14f, 4.5f) },
            { moveTo(12f, 14.5f); lineTo(12f, 20f) },
        )
    }

    val Attach by lazy {
        icon("Attach", 1.6f, {
            moveTo(17.5f, 11.5f); lineTo(11.2f, 17.8f)
            curveTo(9.5f, 19.5f, 6.8f, 19.5f, 5.1f, 17.8f)
            curveTo(3.4f, 16.1f, 3.4f, 13.4f, 5.1f, 11.7f)
            lineTo(11.9f, 4.9f)
            curveTo(13f, 3.8f, 14.9f, 3.8f, 16f, 4.9f)
            curveTo(17.1f, 6f, 17.1f, 7.9f, 16f, 9f)
            lineTo(9.6f, 15.4f)
            curveTo(9f, 16f, 8.1f, 16f, 7.5f, 15.4f)
            curveTo(6.9f, 14.8f, 6.9f, 13.9f, 7.5f, 13.3f)
            lineTo(13.2f, 7.6f)
        })
    }

    /** Two overlapping rounded squares. */
    val Copy by lazy {
        icon(
            "Copy", 1.6f,
            {
                moveTo(9.5f, 8f); lineTo(17f, 8f)
                curveTo(18.1f, 8f, 19f, 8.9f, 19f, 10f); lineTo(19f, 17.5f)
                curveTo(19f, 18.6f, 18.1f, 19.5f, 17f, 19.5f); lineTo(9.5f, 19.5f)
                curveTo(8.4f, 19.5f, 7.5f, 18.6f, 7.5f, 17.5f); lineTo(7.5f, 10f)
                curveTo(7.5f, 8.9f, 8.4f, 8f, 9.5f, 8f); close()
            },
            { moveTo(4.5f, 14.5f); lineTo(4.5f, 6.5f); curveTo(4.5f, 5.4f, 5.4f, 4.5f, 6.5f, 4.5f); lineTo(14.5f, 4.5f) },
        )
    }

    /** Two sliders. */
    val Settings by lazy {
        icon(
            "Settings", 1.6f,
            { moveTo(4f, 7.5f); lineTo(7f, 7.5f) },
            { moveTo(11f, 7.5f); lineTo(20f, 7.5f) },
            { circle(9f, 7.5f, 2f) },
            { moveTo(4f, 16.5f); lineTo(13f, 16.5f) },
            { moveTo(17f, 16.5f); lineTo(20f, 16.5f) },
            { circle(15f, 16.5f, 2f) },
        )
    }

    /** Speech bubble: start a chat. */
    val Chat by lazy {
        icon(
            "Chat", 1.7f,
            {
                moveTo(7f, 5f); lineTo(17f, 5f)
                curveTo(18.7f, 5f, 20f, 6.3f, 20f, 8f); lineTo(20f, 14f)
                curveTo(20f, 15.7f, 18.7f, 17f, 17f, 17f); lineTo(10f, 17f)
                lineTo(6f, 20f); lineTo(6f, 17f)
                curveTo(4.9f, 16.8f, 4f, 15.6f, 4f, 14f); lineTo(4f, 8f)
                curveTo(4f, 6.3f, 5.3f, 5f, 7f, 5f); close()
            },
            { moveTo(8.5f, 11f); lineTo(15.5f, 11f) },
        )
    }
}
