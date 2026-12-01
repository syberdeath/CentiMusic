package com.centi.contacts.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.centi.contacts.R
import com.centi.contacts.data.ThemeMode

/*
 * CentiContacts design: Nothing-style hardware minimalism. Pure black or paper grey, white cards,
 * dot-matrix display type for names and numbers, monospaced spec-sheet labels, and a single red
 * used as a signal: the call button, a live indicator, the dot in the mark.
 */

val SignalRed = Color(0xFFD71921)

@Immutable
data class CColors(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val cardHigh: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val red: Color,
    val onRed: Color,
    val line: Color,
)

val DarkColors = CColors(
    isDark = true,
    bg = Color(0xFF000000),
    card = Color(0xFF111111),
    cardHigh = Color(0xFF1E1E1E),
    text = Color(0xFFFFFFFF),
    textDim = Color(0xFFA6A6A6),
    textFaint = Color(0xFF7A7A7A),
    red = SignalRed,
    onRed = Color.White,
    line = Color(0xFF2A2A2A),
)

val LightColors = CColors(
    isDark = false,
    bg = Color(0xFFF2F2F2),
    card = Color(0xFFFFFFFF),
    cardHigh = Color(0xFFE6E6E6),
    text = Color(0xFF000000),
    textDim = Color(0xFF555555),
    textFaint = Color(0xFF6B6B6B),
    red = SignalRed,
    onRed = Color.White,
    line = Color(0xFFDDDDDD),
)

/** Doto (SIL OFL): a dot-matrix display face. */
val DotFamily = FontFamily(
    Font(R.font.doto_semibold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
)

@Immutable
data class CType(
    /** Big dot-matrix: the wordmark, a contact's name, the dialled number. */
    val display: TextStyle,
    /** Medium dot-matrix: section letters, favourite names, keypad digits. */
    val dot: TextStyle,
    /** Small dot-matrix accents. */
    val dotSmall: TextStyle,
    /** Spec-sheet labels, always uppercase: MOBILE, 248 PEOPLE, STARRED. */
    val mono: TextStyle,
    val monoSmall: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
)

val DefaultType = CType(
    display = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = 0.02.em),
    dot = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 26.sp, letterSpacing = 0.03.em),
    dotSmall = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 18.sp, letterSpacing = 0.04.em),
    mono = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.14.em),
    monoSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 9.sp, lineHeight = 11.sp, letterSpacing = 0.14.em),
    body = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
)

val LocalCColors = staticCompositionLocalOf { DarkColors }
val LocalCType = staticCompositionLocalOf { DefaultType }

/** Off when the user turns haptic feedback off in Settings. */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

object C {
    val colors: CColors
        @Composable get() = LocalCColors.current
    val type: CType
        @Composable get() = LocalCType.current

    val gutter = 16.dp
    val cardRadius = 28.dp
}

@Composable
fun CentiTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = if (dark) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = colors.red, onPrimary = colors.onRed,
        background = colors.bg, onBackground = colors.text,
        surface = colors.card, onSurface = colors.text,
        surfaceVariant = colors.cardHigh, onSurfaceVariant = colors.textDim,
        outline = colors.line, outlineVariant = colors.line,
        error = colors.red,
    )

    CompositionLocalProvider(LocalCColors provides colors, LocalCType provides DefaultType) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
