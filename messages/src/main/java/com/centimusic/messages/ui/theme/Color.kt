package com.centimusic.messages.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.centimusic.messages.data.Accent

/** The three palettes the app can wear. */
enum class Palette { IRON_MAN, NOTHING_DARK, NOTHING_LIGHT }

@Immutable
data class NmColors(
    val isDark: Boolean,
    /** Page behind everything. */
    val background: Color,
    /** Second level: search field, composer, bottom bar, your bubbles. */
    val surface: Color,
    /** Cards, incoming bubbles, avatars, inactive pills. */
    val surfaceHigh: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Red: active buttons, unread, important actions. */
    val accent: Color,
    val onAccent: Color,
    /** Hairlines and card edges. */
    val divider: Color,
    /** Metallic gold, used sparingly for decorative lines. Grey outside the Iron Man theme. */
    val gold: Color,
    /** Strongest fill: white on dark, black on light. */
    val inverse: Color,
    val onInverse: Color,
    /** Green, only for "on" signals. */
    val positive: Color,
)

fun nmColors(palette: Palette, pureBlack: Boolean, accent: Accent): NmColors {
    val base = when (palette) {
        Palette.IRON_MAN -> NmColors(
            isDark = true,
            background = if (pureBlack) Color(0xFF000000) else Color(0xFF080808),
            surface = Color(0xFF151515),
            surfaceHigh = Color(0xFF202020),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF929292),
            textTertiary = Color(0xFF6E6E6E),
            accent = Color.Unspecified,
            onAccent = Color.Unspecified,
            divider = Color(0xFF303030),
            gold = Color(0xFFD6A343),
            inverse = Color(0xFFFFFFFF),
            onInverse = Color(0xFF000000),
            positive = Color(0xFF2BD46F),
        )
        Palette.NOTHING_DARK -> NmColors(
            isDark = true,
            background = Color(0xFF000000).takeIf { pureBlack } ?: Color(0xFF0A0A0A),
            surface = Color(0xFF141414),
            surfaceHigh = Color(0xFF1F1F1F),
            textPrimary = Color(0xFFF5F5F5),
            textSecondary = Color(0xFF9A9A9A),
            textTertiary = Color(0xFF6E6E6E),
            accent = Color.Unspecified,
            onAccent = Color.Unspecified,
            divider = Color(0xFF2C2C2C),
            gold = Color(0xFF5A5A5A),
            inverse = Color(0xFFF5F5F5),
            onInverse = Color(0xFF000000),
            positive = Color(0xFF2BD46F),
        )
        Palette.NOTHING_LIGHT -> NmColors(
            isDark = false,
            background = Color(0xFFF3F3F3),
            surface = Color(0xFFFFFFFF),
            surfaceHigh = Color(0xFFE9E9E9),
            textPrimary = Color(0xFF0A0A0A),
            textSecondary = Color(0xFF5E5E5E),
            textTertiary = Color(0xFF7A7A7A),
            accent = Color.Unspecified,
            onAccent = Color.Unspecified,
            divider = Color(0xFFDADADA),
            gold = Color(0xFFB9B9B9),
            inverse = Color(0xFF0A0A0A),
            onInverse = Color(0xFFFFFFFF),
            positive = Color(0xFF128A43),
        )
    }
    return if (accent == Accent.MONO) {
        base.copy(accent = base.inverse, onAccent = base.onInverse)
    } else {
        val tone = Color(if (base.isDark) accent.argb else accent.lightArgb)
        val onTone = if (base.isDark && accent.darkText) Color(0xFF041014) else Color.White
        base.copy(accent = tone, onAccent = onTone)
    }
}

val LocalNmColors = staticCompositionLocalOf { nmColors(Palette.IRON_MAN, pureBlack = false, accent = Accent.RED) }
