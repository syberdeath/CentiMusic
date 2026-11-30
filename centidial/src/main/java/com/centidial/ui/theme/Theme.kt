package com.centidial.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.centidial.R

/** Monochrome surfaces with red kept for hanging up and missed calls. */
object Dial {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111111)
    val Button = Color(0xFF1A1A1A)
    val ButtonPressed = Color(0xFF2A2A2A)
    val Divider = Color(0xFF222222)
    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB4B4B4)
    val TextTertiary = Color(0xFF7A7A7A)
    val Red = Color(0xFFD71921)
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF000000)
}

/** Doto (SIL OFL): a dot-matrix display face. */
val DotFamily = FontFamily(
    Font(R.font.doto_semibold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
)

/** Clean grotesk for labels; the system sans keeps the APK small. */
val SansFamily: FontFamily = FontFamily.SansSerif

object DialType {
    val callerName = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 52.sp, lineHeight = 56.sp, letterSpacing = 0.02.em, color = Dial.Text)
    val status = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = 0.04.em, color = Dial.Text)
    val screenTitle = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = 0.02.em, color = Dial.Text)
    val number = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = 0.04.em, color = Dial.Text)
    val keyDigit = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 34.sp, color = Dial.Text)
    val keyLetters = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 0.12.em, color = Dial.TextTertiary)
    val dotLabel = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp, letterSpacing = 0.06.em, color = Dial.Text)
    val section = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp, letterSpacing = 0.06.em, color = Dial.TextTertiary)
    val buttonLabel = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 19.sp, letterSpacing = 0.02.em, color = Dial.TextSecondary)
    val title = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 22.sp, color = Dial.Text)
    val body = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp, color = Dial.TextSecondary)
    val caption = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, color = Dial.TextTertiary)
}

@Composable
fun DialTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Dial.White,
            onPrimary = Dial.Black,
            background = Dial.Background,
            onBackground = Dial.Text,
            surface = Color(0xFF161616),
            onSurface = Dial.Text,
            surfaceContainer = Color(0xFF161616),
            onSurfaceVariant = Dial.TextSecondary,
            error = Dial.Red,
        ),
        content = content,
    )
}
