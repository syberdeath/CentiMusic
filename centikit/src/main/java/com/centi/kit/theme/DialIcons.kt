package com.centi.kit.theme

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

    val Folder by lazy {
        icon("Folder") { stroke("M3.6,7.2a1.8,1.8 0 0,1 1.8,-1.8h3.6l2.2,2.8h7.4a1.8,1.8 0 0,1 1.8,1.8v7.2a1.8,1.8 0 0,1 -1.8,1.8h-13.2a1.8,1.8 0 0,1 -1.8,-1.8z") }
    }

    val Calculator by lazy {
        icon("Calculator") {
            stroke("M7.2,3.4h9.6a2,2 0 0,1 2,2v13.2a2,2 0 0,1 -2,2h-9.6a2,2 0 0,1 -2,-2v-13.2a2,2 0 0,1 2,-2z")
            stroke("M8.6,7.4h6.8")
            for (y in listOf(12f, 16.4f)) for (x in listOf(8.8f, 12f, 15.2f)) fill(circle(x, y, 0.55f))
        }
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

    val Settings by lazy {
        icon("Settings") {
            stroke("M18.47,9.32L19.04,10.50L21.48,10.50L21.48,13.50L19.04,13.50L18.47,14.68L18.04,15.92L19.77,17.64L17.64,19.77L15.92,18.04L14.68,18.47L13.50,19.04L13.50,21.48L10.50,21.48L10.50,19.04L9.32,18.47L8.08,18.04L6.36,19.77L4.23,17.64L5.96,15.92L5.53,14.68L4.96,13.50L2.52,13.50L2.52,10.50L4.96,10.50L5.53,9.32L5.96,8.08L4.23,6.36L6.36,4.23L8.08,5.96L9.32,5.53L10.50,4.96L10.50,2.52L13.50,2.52L13.50,4.96L14.68,5.53L15.92,5.96L17.64,4.23L19.77,6.36L18.04,8.08Z")
            stroke(circle(12f, 12f, 2.8f))
        }
    }

    val ChevronRight by lazy { icon("ChevronRight") { stroke("M9.5,6l6,6l-6,6") } }

    val Edit by lazy {
        icon("Edit") {
            stroke("M5,19l1,-4l9.5,-9.5a2.1,2.1 0 0,1 3,3l-9.5,9.5z")
            stroke("M14,7l3,3")
        }
    }

    val Trash by lazy {
        icon("Trash") {
            stroke("M4.5,7h15M9.5,7v-2h5v2M6.5,7l1,12.5h9l1,-12.5")
            stroke("M10.5,10.5v6M13.5,10.5v6")
        }
    }

    val Plus by lazy { icon("Plus") { stroke("M12,5v14M5,12h14") } }

    val Check by lazy { icon("Check") { stroke("M5,12.5l4.5,4.5l9.5,-10") } }

    val StarFilled by lazy { icon("StarFilled") { fill("M12,3.6l2.6,5.3l5.8,0.8l-4.2,4.1l1,5.8l-5.2,-2.7l-5.2,2.7l1,-5.8l-4.2,-4.1l5.8,-0.8z") } }

    val Appearance by lazy {
        icon("Appearance") {
            stroke(circle(12f, 12f, 8f))
            fill("M12,4a8,8 0 0,1 0,16z")
        }
    }

    val Info by lazy {
        icon("Info") {
            stroke(circle(12f, 12f, 8.5f))
            stroke("M12,11v5.5")
            fill(circle(12f, 7.8f, 0.6f))
        }
    }

    val Shield by lazy { icon("Shield") { stroke("M12,3.5l7,2.8v5.2c0,4.4 -3,7.6 -7,9c-4,-1.4 -7,-4.6 -7,-9v-5.2z") } }

    val Vibrate by lazy {
        icon("Vibrate") {
            stroke("M8.5,4.5h7a1,1 0 0,1 1,1v13a1,1 0 0,1 -1,1h-7a1,1 0 0,1 -1,-1v-13a1,1 0 0,1 1,-1z")
            stroke("M4.5,9v6M19.5,9v6")
        }
    }

    val BellOff by lazy {
        icon("BellOff") {
            stroke("M6.5,16.5v-5.5a5.5,5.5 0 0,1 9.2,-4M17.5,11v5.5h-11M5,16.5h14")
            stroke("M10,19.5a2,2 0 0,0 4,0")
            stroke("M4.5,4l15,16")
        }
    }

    val Flip by lazy {
        icon("Flip") {
            stroke("M7,4.5h10a1,1 0 0,1 1,1v4h-12v-4a1,1 0 0,1 1,-1z")
            stroke("M6,14.5h12v4a1,1 0 0,1 -1,1h-10a1,1 0 0,1 -1,-1z")
            stroke("M3.5,12h17", width = 1.2f)
        }
    }

    val Sim by lazy {
        icon("Sim") {
            stroke("M7,3.5h7l4,4v12a1,1 0 0,1 -1,1h-10a1,1 0 0,1 -1,-1v-15a1,1 0 0,1 1,-1z")
            stroke("M9,12h6v5h-6z")
        }
    }

    val Ear by lazy {
        icon("Ear") {
            stroke("M7,9a5,5 0 0,1 10,0c0,3 -3,4 -3,7a3,3 0 0,1 -5.5,1.5")
            stroke("M10,9.5a2,2 0 0,1 4,0")
        }
    }

    val Share by lazy {
        icon("Share") {
            stroke(circle(17.5f, 6f, 2.2f))
            stroke(circle(6.5f, 12f, 2.2f))
            stroke(circle(17.5f, 18f, 2.2f))
            stroke("M8.5,11l7,-4M8.5,13l7,4")
        }
    }

    val Mail by lazy {
        icon("Mail") {
            stroke("M4,6.5h16v11h-16z")
            stroke("M4.5,7l7.5,6l7.5,-6")
        }
    }

    val Pin by lazy {
        icon("Pin") {
            stroke("M12,21c-4,-4.5 -6.5,-8 -6.5,-11a6.5,6.5 0 0,1 13,0c0,3 -2.5,6.5 -6.5,11z")
            stroke(circle(12f, 10f, 2.3f))
        }
    }

    val Note by lazy {
        icon("Note") {
            stroke("M6,4h12v16h-12z")
            stroke("M9,9h6M9,12.5h6M9,16h3.5")
        }
    }

    /** Two beamed notes: CentiMusic's mark and the suite bar's Music tab. */
    val Music by lazy {
        icon("Music") {
            stroke("M9,17.5V6.5l10,-2.5v11")
            fill("M9,17.5a2.6,2.3 0 1,1 -5.2,0a2.6,2.3 0 1,1 5.2,0z")
            fill("M19,15a2.6,2.3 0 1,1 -5.2,0a2.6,2.3 0 1,1 5.2,0z")
        }
    }

    val Cake by lazy {
        icon("Cake") {
            stroke("M5,20v-8h14v8z")
            stroke("M4,20h16M5,15.5c2.3,1.5 4.7,1.5 7,0c2.3,1.5 4.7,1.5 7,0")
            stroke("M12,12v-3M12,5.5v0.5")
        }
    }

    val Work by lazy {
        icon("Work") {
            stroke("M4,8h16v11h-16z")
            stroke("M9,8v-2.5h6v2.5M4,13h16")
        }
    }

    val Account by lazy {
        icon("Account") {
            stroke(circle(9f, 9f, 3f))
            stroke("M3.5,19c0.8,-3.4 3,-5 5.5,-5s4.7,1.6 5.5,5")
            stroke("M15,6.5a2.6,2.6 0 0,1 0,5M17.5,14.5c1.5,0.7 2.6,2.2 3,4.5")
        }
    }

    /** A capital and a small "a", for fonts. */
    val Letters by lazy { icon("Letters") { stroke("M3.4,18.2l4.8,-12.4l4.8,12.4M5,14.2h6.4M20.4,11.6v6.6M20.4,14.9a2.6,3.1 0 1,1 -5.2,0a2.6,3.1 0 1,1 5.2,0z") } }

    val Sun by lazy { icon("Sun") { stroke("M8,12a4,4 0 1,0 8,0a4,4 0 1,0 -8,0z"); stroke("M12,3v2M12,19v2M3,12h2M19,12h2M5.6,5.6l1.4,1.4M17,17l1.4,1.4M5.6,18.4l1.4,-1.4M17,7l1.4,-1.4") } }
    val Moon by lazy { icon("Moon") { stroke("M19,14.5a7.5,7.5 0 1,1 -9.5,-9.5a6,6 0 0,0 9.5,9.5z") } }

    val Sync by lazy {
        icon("Sync") {
            stroke("M5,11a7,7 0 0,1 12.5,-4.2M19,13a7,7 0 0,1 -12.5,4.2")
            stroke("M17.8,3.5v3.5h-3.5M6.2,20.5v-3.5h3.5")
        }
    }

    val Drop by lazy { icon("Drop") { stroke("M12,3.5c3,4 6,7.2 6,10.5a6,6 0 0,1 -12,0c0,-3.3 3,-6.5 6,-10.5z") } }

    val Back by lazy { icon("Back") { stroke("M15,5l-7,7l7,7") } }
}
