package com.centidial.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * CentiDial's icon set: a 24-unit grid, one 1.6 stroke weight, round caps. Original drawings,
 * tinted by the caller.
 */
object DialIcons {
    private const val STROKE = 1.6f

    private class B(name: String) {
        val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)

        fun stroke(d: String, width: Float = STROKE) {
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }

        fun fill(d: String) {
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1f,
                strokeLineJoin = StrokeJoin.Round,
            )
        }

        fun rotated(degrees: Float, block: B.() -> Unit) {
            builder.addGroup(rotate = degrees, pivotX = 12f, pivotY = 12f)
            block()
            builder.clearGroup()
        }
    }

    private fun icon(name: String, block: B.() -> Unit): ImageVector = B(name).apply(block).builder.build()

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0 z"

    private const val HANDSET =
        "M5.2,3.5h3.1l1.6,4.2l-2.2,1.4a11,11 0,0 0,7.2,7.2l1.4,-2.2l4.2,1.6v3.1a2,2 0,0 1,-2,2A16.3,16.3 0,0 1,3.2,5.5a2,2 0,0 1,2,-2z"

    val Phone by lazy { icon("Phone") { fill(HANDSET) } }

    val PhoneOutline by lazy { icon("PhoneOutline") { stroke(HANDSET) } }

    /** The handset turned on its back: hang up / decline. */
    val HangUp by lazy { icon("HangUp") { rotated(135f) { fill(HANDSET) } } }

    val MicOff by lazy {
        icon("MicOff") {
            stroke("M9,6.5a3,3 0 0,1 6,0v4.5a3,3 0 0,1 -6,0z")
            stroke("M5.5,11a6.5,6.5 0 0,0 13,0")
            stroke("M12,17.5v3")
            stroke("M4.5,4l15,16")
        }
    }

    val Dialpad by lazy {
        icon("Dialpad") {
            for (y in listOf(4.5f, 9.5f, 14.5f)) for (x in listOf(6.5f, 12f, 17.5f)) fill(circle(x, y, 1.25f))
            fill(circle(12f, 19.5f, 1.25f))
        }
    }

    val Speaker by lazy {
        icon("Speaker") {
            stroke("M3.5,9.5h3.5l5,-4.5v14l-5,-4.5h-3.5z")
            stroke("M15.5,9a4.2,4.2 0 0,1 0,6")
            stroke("M18.2,6.3a8,8 0 0,1 0,11.4")
        }
    }

    val Bluetooth by lazy {
        icon("Bluetooth") { stroke("M7,7.5l10,9l-5,4.5v-18l5,4.5l-10,9") }
    }

    val PersonAdd by lazy {
        icon("PersonAdd") {
            stroke(circle(10f, 8f, 3.6f))
            stroke("M3.5,20a6.5,6.5 0 0,1 13,0")
            stroke("M19,8.5v6M16,11.5h6")
        }
    }

    val Video by lazy {
        icon("Video") {
            stroke("M3.5,7h10a1.5,1.5 0 0,1 1.5,1.5v7a1.5,1.5 0 0,1 -1.5,1.5h-10a1.5,1.5 0 0,1 -1.5,-1.5v-7a1.5,1.5 0 0,1 1.5,-1.5z")
            stroke("M15,10.5l6,-3.5v10l-6,-3.5")
        }
    }

    val More by lazy {
        icon("More") {
            fill(circle(12f, 5.5f, 1.4f))
            fill(circle(12f, 12f, 1.4f))
            fill(circle(12f, 18.5f, 1.4f))
        }
    }

    val Backspace by lazy {
        icon("Backspace") {
            stroke("M8.5,5h11a1.5,1.5 0 0,1 1.5,1.5v11a1.5,1.5 0 0,1 -1.5,1.5h-11l-6,-7z")
            stroke("M11.5,9l6,6M17.5,9l-6,6")
        }
    }

    val Search by lazy {
        icon("Search") {
            stroke(circle(10.5f, 10.5f, 6.2f))
            stroke("M15.2,15.2l5,5")
        }
    }

    val Star by lazy {
        icon("Star") { stroke("M12,3.6l2.6,5.3l5.8,0.8l-4.2,4.1l1,5.8l-5.2,-2.7l-5.2,2.7l1,-5.8l-4.2,-4.1l5.8,-0.8z") }
    }

    val Clock by lazy {
        icon("Clock") {
            stroke(circle(12f, 12f, 8.5f))
            stroke("M12,7.5v4.5l3,2")
        }
    }

    val Person by lazy {
        icon("Person") {
            stroke(circle(12f, 8f, 3.8f))
            stroke("M4.5,20.5a7.5,7.5 0 0,1 15,0")
        }
    }

    val Pause by lazy { icon("Pause") { stroke("M9,6v12M15,6v12") } }

    val Close by lazy { icon("Close") { stroke("M6,6l12,12M18,6l-12,12") } }

    val Swap by lazy { icon("Swap") { stroke("M7.5,4v15M4.5,16l3,3l3,-3M16.5,20v-15M13.5,8l3,-3l3,3") } }

    val Merge by lazy { icon("Merge") { stroke("M6,4v4c0,4 6,4 6,8v4M18,4v4c0,4 -6,4 -6,8") } }

    val Message by lazy { icon("Message") { stroke("M4,5h16v11h-10l-6,4z") } }

    val Incoming by lazy { icon("Incoming") { stroke("M17.5,6.5l-11,11M6.5,9v8.5h8.5") } }

    val Outgoing by lazy { icon("Outgoing") { stroke("M6.5,17.5l11,-11M9,6.5h8.5v8.5") } }

    val Missed by lazy { icon("Missed") { stroke("M4,8l7,7l5,-5M12.5,10h3.5v3.5") } }

    val Blocked by lazy {
        icon("Blocked") {
            stroke(circle(12f, 12f, 8f))
            stroke("M6.4,6.4l11.2,11.2")
        }
    }

    val Voicemail by lazy {
        icon("Voicemail") {
            stroke(circle(6.5f, 12f, 3.5f))
            stroke(circle(17.5f, 12f, 3.5f))
            stroke("M6.5,15.5h11")
        }
    }

    val Back by lazy { icon("Back") { stroke("M15,5l-7,7l7,7") } }
}
