package com.centimusic.contacts.ui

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
import com.centimusic.contacts.R

// The CentiMusic design language: near-black / off-white, one red accent, Doto dot-matrix display type.

val AccentRed = Color(0xFFFF3030)

@Immutable
data class NmColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
    val inverse: Color,
    val onInverse: Color,
)

val DarkNmColors = NmColors(
    isDark = true,
    background = Color(0xFF080808),
    surface = Color(0xFF121212),
    surfaceHigh = Color(0xFF1B1B1B),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA0A0A0),
    textTertiary = Color(0xFF7E7E7E),
    accent = AccentRed,
    onAccent = Color.White,
    divider = Color(0xFF252525),
    inverse = Color(0xFFFFFFFF),
    onInverse = Color(0xFF080808),
)

val LightNmColors = NmColors(
    isDark = false,
    background = Color(0xFFFAFAF8),
    surface = Color(0xFFF1F1EE),
    surfaceHigh = Color(0xFFE9E9E5),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF686868),
    textTertiary = Color(0xFF72726E),
    accent = AccentRed,
    onAccent = Color.White,
    divider = Color(0xFFE5E5E2),
    inverse = Color(0xFF111111),
    onInverse = Color(0xFFFAFAF8),
)

val LocalNmColors = staticCompositionLocalOf { DarkNmColors }

/** Doto (SIL OFL) — a dot-matrix display face. */
val DotFamily = FontFamily(
    Font(R.font.doto_semibold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
)
val SansFamily: FontFamily = FontFamily.SansSerif

@Immutable
data class NmType(
    val hero: TextStyle,
    val screenTitle: TextStyle,
    val brand: TextStyle,
    val sectionTitle: TextStyle,
    val dotCaption: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

val DefaultNmType = NmType(
    hero = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp, letterSpacing = 0.02.em),
    screenTitle = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = 0.02.em),
    brand = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 21.sp, letterSpacing = 0.06.em),
    sectionTitle = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = 0.03.em),
    dotCaption = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.05.em),
    title = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp),
    body = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
    label = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.04.em),
    caption = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
)

val LocalNmType = staticCompositionLocalOf { DefaultNmType }

object NmTheme {
    val colors: NmColors
        @Composable get() = LocalNmColors.current
    val type: NmType
        @Composable get() = LocalNmType.current
}

/** 4dp spacing scale shared by every screen. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val gutter = 20.dp
    val touchTarget = 48.dp
}

@Composable
fun ContactsTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkNmColors else LightNmColors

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

    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent,
            secondary = colors.textPrimary, onSecondary = colors.background,
            background = colors.background, onBackground = colors.textPrimary,
            surface = colors.background, onSurface = colors.textPrimary,
            surfaceVariant = colors.surface, onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surface, surfaceContainerHigh = colors.surface,
            surfaceContainerHighest = colors.surfaceHigh, surfaceContainerLow = colors.surface,
            outline = colors.divider, outlineVariant = colors.divider,
            error = colors.accent,
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent,
            secondary = colors.textPrimary, onSecondary = colors.background,
            background = colors.background, onBackground = colors.textPrimary,
            surface = colors.background, onSurface = colors.textPrimary,
            surfaceVariant = colors.surface, onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surface, surfaceContainerHigh = colors.surface,
            surfaceContainerHighest = colors.surfaceHigh, surfaceContainerLow = colors.surface,
            outline = colors.divider, outlineVariant = colors.divider,
            error = colors.accent,
        )
    }

    CompositionLocalProvider(LocalNmColors provides colors, LocalNmType provides DefaultNmType) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
