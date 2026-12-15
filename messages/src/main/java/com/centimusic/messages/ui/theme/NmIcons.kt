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

    val Phone by lazy {
        icon("Phone", 1.6f, {
            moveTo(8.2f, 4f); lineTo(5.6f, 4f)
            curveTo(4.7f, 4f, 4f, 4.8f, 4.1f, 5.7f)
            curveTo(4.9f, 13.3f, 10.7f, 19.1f, 18.3f, 19.9f)
            curveTo(19.2f, 20f, 20f, 19.3f, 20f, 18.4f); lineTo(20f, 15.8f)
            curveTo(20f, 15.2f, 19.6f, 14.7f, 19f, 14.6f); lineTo(16f, 14f)
            curveTo(15.5f, 13.9f, 15f, 14.1f, 14.7f, 14.5f); lineTo(13.6f, 15.9f)
            curveTo(11.2f, 14.7f, 9.3f, 12.8f, 8.1f, 10.4f); lineTo(9.5f, 9.3f)
            curveTo(9.9f, 9f, 10.1f, 8.5f, 10f, 8f); lineTo(9.4f, 5f)
            curveTo(9.3f, 4.4f, 8.8f, 4f, 8.2f, 4f); close()
        })
    }

    val Person by lazy {
        icon(
            "Person", 1.6f,
            { circle(12f, 8.5f, 3.6f) },
            { moveTo(5f, 19.5f); curveTo(5.6f, 15.9f, 8.5f, 14f, 12f, 14f); curveTo(15.5f, 14f, 18.4f, 15.9f, 19f, 19.5f) },
        )
    }

    val PersonAdd by lazy {
        icon(
            "PersonAdd", 1.6f,
            { circle(10f, 8.5f, 3.4f) },
            { moveTo(3.5f, 19.5f); curveTo(4.1f, 16f, 6.8f, 14f, 10f, 14f); curveTo(12.1f, 14f, 13.9f, 14.8f, 15f, 16.2f) },
            { moveTo(18.5f, 8.5f); lineTo(18.5f, 14.5f) },
            { moveTo(15.5f, 11.5f); lineTo(21.5f, 11.5f) },
        )
    }

    /** Three dots in a column: overflow menu. */
    val More by lazy {
        icon("More", 2.4f, { moveTo(12f, 5.5f); lineTo(12f, 5.6f) }, { moveTo(12f, 12f); lineTo(12f, 12.1f) }, { moveTo(12f, 18.5f); lineTo(12f, 18.6f) })
    }

    val ChevronRight by lazy { icon("ChevronRight", 1.6f, { moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f) }) }

    /** Paper plane: the send button. */
    val Plane by lazy {
        icon(
            "Plane", 1.7f,
            { moveTo(20.5f, 3.5f); lineTo(3.5f, 10.5f); lineTo(10.5f, 13.5f); lineTo(13.5f, 20.5f); close() },
            { moveTo(20.5f, 3.5f); lineTo(10.5f, 13.5f) },
        )
    }

    val Bell by lazy {
        icon(
            "Bell", 1.6f,
            { moveTo(6f, 16.5f); lineTo(6f, 11f); curveTo(6f, 7.7f, 8.7f, 5f, 12f, 5f); curveTo(15.3f, 5f, 18f, 7.7f, 18f, 11f); lineTo(18f, 16.5f); lineTo(19.5f, 18f); lineTo(4.5f, 18f); close() },
            { moveTo(10f, 20.5f); lineTo(14f, 20.5f) },
        )
    }

    val BellOff by lazy {
        icon(
            "BellOff", 1.6f,
            { moveTo(6f, 16.5f); lineTo(6f, 11f); curveTo(6f, 7.7f, 8.7f, 5f, 12f, 5f); curveTo(15.3f, 5f, 18f, 7.7f, 18f, 11f); lineTo(18f, 16.5f); lineTo(19.5f, 18f); lineTo(4.5f, 18f); close() },
            { moveTo(10f, 20.5f); lineTo(14f, 20.5f) },
            { moveTo(4f, 4f); lineTo(20f, 20f) },
        )
    }

    val Star by lazy {
        icon("Star", 1.6f, {
            moveTo(12f, 3.8f); lineTo(14.5f, 9f); lineTo(20.2f, 9.7f); lineTo(16f, 13.6f); lineTo(17.1f, 19.2f)
            lineTo(12f, 16.4f); lineTo(6.9f, 19.2f); lineTo(8f, 13.6f); lineTo(3.8f, 9.7f); lineTo(9.5f, 9f); close()
        })
    }

    val Link by lazy {
        icon(
            "Link", 1.6f,
            { moveTo(10.5f, 13.5f); curveTo(11.8f, 14.8f, 13.8f, 14.8f, 15.1f, 13.5f); lineTo(18.4f, 10.2f); curveTo(19.7f, 8.9f, 19.7f, 6.9f, 18.4f, 5.6f); curveTo(17.1f, 4.3f, 15.1f, 4.3f, 13.8f, 5.6f); lineTo(12.6f, 6.8f) },
            { moveTo(13.5f, 10.5f); curveTo(12.2f, 9.2f, 10.2f, 9.2f, 8.9f, 10.5f); lineTo(5.6f, 13.8f); curveTo(4.3f, 15.1f, 4.3f, 17.1f, 5.6f, 18.4f); curveTo(6.9f, 19.7f, 8.9f, 19.7f, 10.2f, 18.4f); lineTo(11.4f, 17.2f) },
        )
    }

    val Block by lazy { icon("Block", 1.6f, { circle(12f, 12f, 8f) }, { moveTo(6.4f, 6.4f); lineTo(17.6f, 17.6f) }) }

    /** A landscape in a frame: wallpaper and theme. */
    val Image by lazy {
        icon(
            "Image", 1.6f,
            { moveTo(4.5f, 5f); lineTo(19.5f, 5f); lineTo(19.5f, 19f); lineTo(4.5f, 19f); close() },
            { moveTo(4.5f, 16f); lineTo(9.5f, 11f); lineTo(14f, 15.5f); lineTo(16f, 13.5f); lineTo(19.5f, 17f) },
            { circle(15.5f, 8.8f, 1.3f) },
        )
    }

    val Users by lazy {
        icon(
            "Users", 1.6f,
            { circle(9f, 8.5f, 3.2f) },
            { moveTo(3f, 19f); curveTo(3.5f, 15.8f, 6f, 14f, 9f, 14f); curveTo(12f, 14f, 14.5f, 15.8f, 15f, 19f) },
            { moveTo(15f, 5.6f); curveTo(16.8f, 5.6f, 18.2f, 7f, 18.2f, 8.6f); curveTo(18.2f, 10.2f, 16.8f, 11.6f, 15f, 11.6f) },
            { moveTo(17f, 14.3f); curveTo(19.2f, 14.9f, 20.6f, 16.6f, 21f, 19f) },
        )
    }

    /** 3 × 4 keypad. */
    val Dialpad by lazy {
        icon("Dialpad", 2.4f, {
            moveTo(6f, 4.5f); lineTo(6f, 4.6f)
            moveTo(12f, 4.5f); lineTo(12f, 4.6f)
            moveTo(18f, 4.5f); lineTo(18f, 4.6f)
            moveTo(6f, 9.5f); lineTo(6f, 9.6f)
            moveTo(12f, 9.5f); lineTo(12f, 9.6f)
            moveTo(18f, 9.5f); lineTo(18f, 9.6f)
            moveTo(6f, 14.5f); lineTo(6f, 14.6f)
            moveTo(12f, 14.5f); lineTo(12f, 14.6f)
            moveTo(18f, 14.5f); lineTo(18f, 14.6f)
            moveTo(12f, 19.5f); lineTo(12f, 19.6f)
        })
    }
}
