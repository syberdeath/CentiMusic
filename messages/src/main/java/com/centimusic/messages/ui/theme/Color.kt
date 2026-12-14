package com.centimusic.messages.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.centimusic.messages.data.Accent

@Immutable
data class NmColors(
    val isDark: Boolean,
    /** Page behind the cards. */
    val background: Color,
    /** Cards, the search field, the composer, other people's bubbles. */
    val surface: Color,
    /** Inside a card: avatars, pressed states, segmented tracks. */
    val surfaceHigh: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
    /** Strongest fill: white on dark, black on light. Your own bubbles, primary buttons. */
    val inverse: Color,
    val onInverse: Color,
)

fun nmColors(dark: Boolean, pureBlack: Boolean, accent: Accent): NmColors {
    val base = if (dark) {
        NmColors(
            isDark = true,
            background = if (pureBlack) Color(0xFF000000) else Color(0xFF0E0E0E),
            surface = if (pureBlack) Color(0xFF131313) else Color(0xFF1A1A1A),
            surfaceHigh = if (pureBlack) Color(0xFF222222) else Color(0xFF282828),
            textPrimary = Color(0xFFF5F5F5),
            textSecondary = Color(0xFFA3A3A3),
            textTertiary = Color(0xFF7C7C7C),
            accent = Color.Unspecified,
            onAccent = Color.Unspecified,
            divider = Color(0xFF262626),
            inverse = Color(0xFFF5F5F5),
            onInverse = Color(0xFF000000),
        )
    } else {
        NmColors(
            isDark = false,
            background = Color(0xFFEFEFEF),
            surface = Color(0xFFFFFFFF),
            surfaceHigh = Color(0xFFEBEBEB),
            textPrimary = Color(0xFF0A0A0A),
            textSecondary = Color(0xFF5C5C5C),
            textTertiary = Color(0xFF707070),
            accent = Color.Unspecified,
            onAccent = Color.Unspecified,
            divider = Color(0xFFE6E6E6),
            inverse = Color(0xFF0A0A0A),
            onInverse = Color(0xFFFFFFFF),
        )
    }
    return if (accent == Accent.MONO) {
        base.copy(accent = base.inverse, onAccent = base.onInverse)
    } else {
        val tone = Color(if (dark) accent.argb else accent.lightArgb)
        // On light backgrounds the darker tone carries white text; on dark the bright tone may need black.
        val onTone = if (dark && accent.darkText) Color(0xFF041014) else Color.White
        base.copy(accent = tone, onAccent = onTone)
    }
}

val LocalNmColors = staticCompositionLocalOf { nmColors(dark = true, pureBlack = true, accent = Accent.ARC) }
