package com.centikeys.keyboard

import com.centi.kit.look.ThemeMode

/**
 * The five colours a keyboard theme is made of, as ARGB ints so the model stays plain Kotlin
 * (stored in DataStore, unit-tested, and turned into Compose colours only at draw time).
 */
data class KeyboardPalette(
    val background: Int,
    val key: Int,
    val keyText: Int,
    val accent: Int,
    val border: Int,
    /** Borders get a soft accent-coloured glow (the Red theme). */
    val glow: Boolean = false,
    /** Faint dot lattice behind the keys and dotted details (the Nothing theme). */
    val dotted: Boolean = false,
    /** Keys in a mix of solid colours ([KeyboardPalettes.multicolorKeys]) instead of one (the Bauhaus theme). */
    val multicolor: Boolean = false,
    /** HUD extras (the ARC theme): a scan line on the space bar and a flicker on key press. */
    val hud: Boolean = false,
    /** See-through keys with scan lines and an occasional flicker (the Hologram theme). */
    val hologram: Boolean = false,
    /** Light gathers along each key's lower edge instead of a plain outline (the Core themes). */
    val edgeGlow: Boolean = false,
    /** Angled corner panels, side notches and a "///" accent around the keyboard. */
    val armorFrame: Boolean = false,
    /** Colour of the reactor core in the space bar; 0 = use the accent. */
    val coreColor: Int = 0,
    /**
     * Armour plating (Crimson Plate): header strip, beveled keys, an armour-panel space bar with a
     * hexagon core, and a corner emblem.
     */
    val plated: Boolean = false,
    /** Second frame colour for corner and notch glints; 0 = none. */
    val glint: Int = 0,
    /** Letter keys take their colour by row from this list, in turn (Reggae's red, gold and green); empty = [key]. */
    val rows: List<Int> = emptyList(),
    /** Outline colour of the Glow border, when it differs from the accent (Neon's cyan); 0 = the accent. */
    val glowLine: Int = 0,
    /** The key shape this theme is designed with (the user can change it per theme). */
    val shape: KeyShape = KeyShape.ROUNDED,
    /** The key borders this theme is designed with (the user can change them per theme). */
    val borders: BorderStyle = BorderStyle.THIN,
) {
    val isLight: Boolean get() = luminance(background) > 0.5f

    fun with(slot: ColorSlot, color: Int): KeyboardPalette = when (slot) {
        ColorSlot.BACKGROUND -> copy(background = color)
        ColorSlot.KEY -> copy(key = color)
        ColorSlot.TEXT -> copy(keyText = color)
        ColorSlot.ACCENT -> copy(accent = color)
        ColorSlot.BORDER -> copy(border = color)
    }

    operator fun get(slot: ColorSlot): Int = when (slot) {
        ColorSlot.BACKGROUND -> background
        ColorSlot.KEY -> key
        ColorSlot.TEXT -> keyText
        ColorSlot.ACCENT -> accent
        ColorSlot.BORDER -> border
    }

    companion object {
        /** Relative luminance (sRGB, WCAG) of an ARGB colour, 0..1. */
        fun luminance(argb: Int): Float {
            fun channel(shift: Int): Double {
                val c = ((argb shr shift) and 0xFF) / 255.0
                return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
            }
            return (0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)).toFloat()
        }

        /** Black or white, whichever reads better on [argb]. */
        fun contentOn(argb: Int): Int = if (luminance(argb) > 0.42f) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()

        /** "#RRGGBB" (alpha is always opaque in themes). */
        fun toHex(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)

        /** Parses "#RRGGBB", "RRGGBB", "#RGB" or "#AARRGGBB"; null when it isn't a colour. */
        fun parseHex(text: String): Int? {
            val raw = text.trim().removePrefix("#")
            if (raw.isEmpty() || raw.any { it.digitToIntOrNull(16) == null }) return null
            return when (raw.length) {
                3 -> {
                    val r = raw[0].digitToInt(16); val g = raw[1].digitToInt(16); val b = raw[2].digitToInt(16)
                    (0xFF shl 24) or ((r * 17) shl 16) or ((g * 17) shl 8) or (b * 17)
                }
                6 -> (0xFF000000 or raw.toLong(16)).toInt()
                8 -> raw.toLong(16).toInt()
                else -> null
            }
        }
    }
}

enum class ColorSlot(val label: String) {
    BACKGROUND("Keyboard background"),
    KEY("Key background"),
    TEXT("Key text"),
    ACCENT("Accent"),
    BORDER("Key border"),
}

/**
 * The built-in themes plus the user's own. [CENTIMUSIC] follows whatever CentiMusic is wearing; the
 * `CM_` themes are each of CentiMusic's themes on its own ([suite]), with its colours and scenery.
 */
enum class KeyboardThemeId(val label: String, val tagline: String, val suite: ThemeMode? = null) {
    CENTIMUSIC("Match CentiMusic", "Follows the theme CentiMusic is wearing"),
    CM_NOTHING_DARK("Nothing Dark", ThemeMode.NOTHING_DARK.description, ThemeMode.NOTHING_DARK),
    CM_NOTHING_LIGHT("Nothing Light", ThemeMode.NOTHING_LIGHT.description, ThemeMode.NOTHING_LIGHT),
    CM_CLOVER("Clover", ThemeMode.CLOVER.description, ThemeMode.CLOVER),
    CM_WALLPAPER("Wallpaper", ThemeMode.WALLPAPER.description, ThemeMode.WALLPAPER),
    CM_EMO("Emo", ThemeMode.EMO.description, ThemeMode.EMO),
    CM_ZEN("Zen", ThemeMode.ZEN.description, ThemeMode.ZEN),
    CM_IRON_MAN("JARVIS", ThemeMode.IRON_MAN.description, ThemeMode.IRON_MAN),
    CM_REGGAE("Reggae", ThemeMode.REGGAE.description, ThemeMode.REGGAE),
    CM_NEON("Neon", ThemeMode.NEON.description, ThemeMode.NEON),
    CM_CAFE("Lo-fi Café", ThemeMode.CAFE.description, ThemeMode.CAFE),
    CM_GALAXY("Galaxy", ThemeMode.GALAXY.description, ThemeMode.GALAXY),
    CM_JAZZ("Jazz Noir", ThemeMode.JAZZ.description, ThemeMode.JAZZ),
    CM_OCEAN("Ocean", ThemeMode.OCEAN.description, ThemeMode.OCEAN),
    CM_ARCADE("Retro Arcade", ThemeMode.ARCADE.description, ThemeMode.ARCADE),
    CM_SYNTH("Synthwave", ThemeMode.SYNTH.description, ThemeMode.SYNTH),
    CM_FOREST("Forest", ThemeMode.FOREST.description, ThemeMode.FOREST),
    CM_WINTER("Winter", ThemeMode.WINTER.description, ThemeMode.WINTER),
    CM_CASSETTE("Cassette", ThemeMode.CASSETTE.description, ThemeMode.CASSETTE),
    CM_ROCK("Rock Stage", ThemeMode.ROCK.description, ThemeMode.ROCK),
    CM_GRAFFITI("Graffiti", ThemeMode.GRAFFITI.description, ThemeMode.GRAFFITI),
    CM_KAWAII("Kawaii", ThemeMode.KAWAII.description, ThemeMode.KAWAII),
    CM_WESTERN("Western", ThemeMode.WESTERN.description, ThemeMode.WESTERN),
    CM_CLASSICAL("Concert Hall", ThemeMode.CLASSICAL.description, ThemeMode.CLASSICAL),
    DARK("Dark", "Charcoal and white"),
    RED("Red", "Deep black, red glow"),
    LIGHT("Light", "Off-white and soft gray"),
    NOTHING("Nothing", "Pure black, dotted, red accent"),
    BAUHAUS("Bauhaus", "Five bold colours"),
    ARC("ARC", "Navy HUD with cyan glow"),
    CRIMSON_GOLD("Crimson Gold", "Deep red keys, gold glow"),
    HOLOGRAM("Hologram", "See-through cyan, scan lines"),
    CRIMSON_CORE("Crimson Core", "Black armour, red edge glow"),
    GOLD_CORE("Gold Core", "Black and gold, gold glow"),
    TITANIUM("Titanium", "Gunmetal with white light"),
    CRIMSON_PLATE("Crimson Plate", "Armour plates, header, emblem"),
    CUSTOM("Custom", "Your own colours"),
    ;

    /** Draws a CentiMusic theme's scenery behind the keys (the matching theme or one of its own). */
    val hasScene: Boolean get() = this == CENTIMUSIC || suite != null

    /** Whose key shape and borders this theme uses: "Match CentiMusic" shares those of the theme it follows. */
    val styleId: KeyboardThemeId
        get() = if (this == CENTIMUSIC) entries.firstOrNull { it.suite != null && it.suite == SuiteKeys.theme } ?: this else this

    /** Colours for this theme; [custom] is used for [CUSTOM]. */
    fun palette(custom: KeyboardPalette): KeyboardPalette = suite?.let { SuiteKeys.paletteOf(it) } ?: when (this) {
        CENTIMUSIC -> SuiteKeys.palette
        DARK -> KeyboardPalettes.Dark
        RED -> KeyboardPalettes.Red
        LIGHT -> KeyboardPalettes.Light
        NOTHING -> KeyboardPalettes.Nothing
        BAUHAUS -> KeyboardPalettes.Bauhaus
        ARC -> KeyboardPalettes.Arc
        CRIMSON_GOLD -> KeyboardPalettes.CrimsonGold
        HOLOGRAM -> KeyboardPalettes.Hologram
        CRIMSON_CORE -> KeyboardPalettes.CrimsonCore
        GOLD_CORE -> KeyboardPalettes.GoldCore
        TITANIUM -> KeyboardPalettes.Titanium
        CRIMSON_PLATE -> KeyboardPalettes.CrimsonPlate
        CUSTOM -> custom
        else -> custom // CentiMusic themes, handled above.
    }
}

object KeyboardPalettes {
    val Dark = KeyboardPalette(
        background = 0xFF111113.toInt(),
        key = 0xFF2B2B2E.toInt(),
        keyText = 0xFFFFFFFF.toInt(),
        accent = 0xFFF2F2F2.toInt(),
        border = 0xFF46464A.toInt(),
    )
    val Red = KeyboardPalette(
        background = 0xFF060505.toInt(),
        key = 0xFF3B0B0E.toInt(),
        keyText = 0xFFFFFFFF.toInt(),
        accent = 0xFFFF2B2B.toInt(),
        border = 0xFFB3202A.toInt(),
        glow = true,
        borders = BorderStyle.GLOW,
    )
    val Light = KeyboardPalette(
        background = 0xFFF3F2EE.toInt(),
        key = 0xFFFFFFFF.toInt(),
        keyText = 0xFF111111.toInt(),
        accent = 0xFF151515.toInt(),
        border = 0xFFD5D4CF.toInt(),
        shape = KeyShape.SOFT,
        borders = BorderStyle.RAISED,
    )
    val Nothing = KeyboardPalette(
        background = 0xFF000000.toInt(),
        key = 0xFF1D1D1D.toInt(),
        keyText = 0xFFFFFFFF.toInt(),
        accent = 0xFFD71921.toInt(),
        border = 0xFF333333.toInt(),
        dotted = true,
        borders = BorderStyle.DOTTED,
    )

    val Arc = KeyboardPalette(
        background = 0xFF040A13.toInt(),
        key = 0xFF0A1826.toInt(),
        keyText = 0xFFCFF6FF.toInt(),
        accent = 0xFF22D3EE.toInt(),
        border = 0xFF1E5F73.toInt(),
        glow = true,
        shape = KeyShape.HEX,
        borders = BorderStyle.GLOW,
        hud = true,
    )

    val CrimsonGold = KeyboardPalette(
        background = 0xFF0A0505.toInt(),
        key = 0xFF5A0F14.toInt(),
        keyText = 0xFFF5C451.toInt(),
        accent = 0xFFF5C451.toInt(),
        border = 0xFFC9A13A.toInt(),
        glow = true,
        shape = KeyShape.CHAMFER,
        borders = BorderStyle.GLOW,
        hud = true,
    )

    val Hologram = KeyboardPalette(
        background = 0xFF02080C.toInt(),
        key = 0xFF0E3A46.toInt(),
        keyText = 0xFFA5F3FC.toInt(),
        accent = 0xFF22D3EE.toInt(),
        border = 0xFF22D3EE.toInt(),
        glow = true,
        hud = true,
        hologram = true,
        shape = KeyShape.SLANT,
        borders = BorderStyle.GLOW,
    )

    val CrimsonCore = KeyboardPalette(
        background = 0xFF070606.toInt(),
        key = 0xFF141215.toInt(),
        keyText = 0xFFFFFFFF.toInt(),
        accent = 0xFFE11D2E.toInt(),
        border = 0xFF3A1A1E.toInt(),
        edgeGlow = true,
        armorFrame = true,
        coreColor = 0xFFBFF4FF.toInt(),
        shape = KeyShape.CHAMFER,
        borders = BorderStyle.EDGE,
    )

    val GoldCore = KeyboardPalette(
        background = 0xFF080705.toInt(),
        key = 0xFF15120B.toInt(),
        keyText = 0xFFF3C969.toInt(),
        accent = 0xFFE8B04A.toInt(),
        border = 0xFF4A3A1A.toInt(),
        edgeGlow = true,
        armorFrame = true,
        coreColor = 0xFFFFE6A3.toInt(),
        shape = KeyShape.TICKET,
        borders = BorderStyle.EDGE,
    )

    val Titanium = KeyboardPalette(
        background = 0xFF0B0C0E.toInt(),
        key = 0xFF1B1D21.toInt(),
        keyText = 0xFFF2F4F7.toInt(),
        accent = 0xFFE9ECF1.toInt(),
        border = 0xFF4A4E55.toInt(),
        edgeGlow = true,
        armorFrame = true,
        coreColor = 0xFFFFFFFF.toInt(),
        shape = KeyShape.SQUARE,
        borders = BorderStyle.EDGE,
    )

    val CrimsonPlate = CrimsonCore.copy(
        key = 0xFF161316.toInt(),
        plated = true,
        glint = 0xFFF5A524.toInt(),
    )

    val Bauhaus = KeyboardPalette(
        background = 0xFF000000.toInt(),
        key = 0xFF1F2023.toInt(),
        keyText = 0xFFFFFFFF.toInt(),
        accent = 0xFFC63A36.toInt(),
        border = 0xFF000000.toInt(),
        multicolor = true,
        shape = KeyShape.SQUARE,
        borders = BorderStyle.NONE,
    )

    /** Bauhaus key colours: mustard, blue, charcoal, cream, brick red. */
    val multicolorKeys = listOf(0xFFE5B53A, 0xFF2D5592, 0xFF1F2023, 0xFFEAE6DE, 0xFFC63A36).map { it.toInt() }

    /**
     * Colour for the key at [row], [column]: a diagonal pattern, so keys next to each other (sideways
     * or above) never share a colour.
     */
    fun multicolorKey(row: Int, column: Int): Int = multicolorKeys[Math.floorMod(row * 3 + column, multicolorKeys.size)]

    /** Starting point for the custom theme. */
    val CustomDefault = Dark.copy(accent = 0xFFD71921.toInt())
}

/** HUD visual effects. Only the theme-switch glitch is still offered; the others are off. */
data class HudEffects(
    /** Corner brackets, tick marks and a faint grid around the keyboard. */
    val frame: Boolean = false,
    /** A glowing core in the space bar that spins up with typing speed. */
    val reactor: Boolean = false,
    /** A ring ripples out from each press, with a reticle on the key. */
    val shockwave: Boolean = false,
    /** A fading line joins the last few keys pressed. */
    val trail: Boolean = false,
    /** The toolbar types "SYSTEMS ONLINE" when the keyboard opens. */
    val terminal: Boolean = false,
    /** A quick glitch when the theme changes. */
    val glitch: Boolean = true,
    /** One-handed rows bend in an arc that follows the thumb. */
    val curved: Boolean = false,
)

/** Everything the keyboard reads from settings. */
data class KeyboardSettings(
    val theme: KeyboardThemeId = KeyboardThemeId.CENTIMUSIC,
    val custom: KeyboardPalette = KeyboardPalettes.CustomDefault,
    val haptics: Boolean = true,
    val numberRow: Boolean = false,
    val suggestions: Boolean = true,
    /** Show the pressed letter in a bubble above the key. */
    val keyPopup: Boolean = true,
    /** Key height as a percentage of the default for this screen. */
    val heightPercent: Int = DEFAULT_HEIGHT,
    /** Extra space (dp) under the bottom row, keeping it clear of the system's hide-keyboard button. */
    val bottomSpace: Int = AUTO_BOTTOM_SPACE,
    /** Most recent first. */
    val recentEmoji: List<String> = emptyList(),
    /** Dot-matrix light along the top that ripples from each key press. */
    val glyphLight: Boolean = true,
    /** A photo behind the keys (stored in the app's files; see KeyboardBackground). */
    val backgroundImage: Boolean = false,
    /** Changes whenever a new photo is chosen, so it's reloaded. */
    val backgroundVersion: Long = 0L,
    /** How much the theme's background colour covers the photo, in percent. */
    val backgroundDim: Int = 45,
    val backgroundBlur: Boolean = true,
    /** The label at the left of the toolbar; any text the user likes (may be empty). */
    val toolbarText: String = DEFAULT_TOOLBAR_TEXT,
    val layout: LetterLayout = LetterLayout.QWERTY,
    /** Number and phone fields open the number pad instead of the symbols layer. */
    val numberPad: Boolean = true,
    /** Key shapes and borders the user picked, by theme; a theme not listed keeps its own design. */
    val shapes: Map<KeyboardThemeId, KeyShape> = emptyMap(),
    val borders: Map<KeyboardThemeId, BorderStyle> = emptyMap(),
    val glyphStyle: GlyphStyle = GlyphStyle.RIPPLE,
    /** Short power-on animation when the keyboard opens. */
    val bootAnimation: Boolean = true,
    val hudEffects: HudEffects = HudEffects(),
    /** How many "What's new" entries the user has seen (a dot shows on About until they look). */
    val seenUpdates: Int = 0,
    /** Crimson Plate header: TITLE then TAG (in the accent) on the left, a tagline on the right. */
    val headerTitle: String = "CENTI",
    val headerTag: String = "CORE",
    val headerTagline: String = "BUILT DIFFERENT. TYPED FASTER.",
    val spaceLabel: String = "CENTI SYSTEMS",
    val keyboardMode: KeyboardMode = KeyboardMode.FULL,
    val keySound: KeySound = KeySound.OFF,
    val pressStyle: PressStyle = PressStyle.SINK,
    val keyFont: KeyFont = KeyFont.DOT,
    /** Remember new words typed (on the phone only) and suggest them. */
    val learnWords: Boolean = true,
    /** Fix typos when a word ends; backspace brings back what was typed. */
    val autocorrect: Boolean = true,
    /** Type a word by sliding over its letters. */
    val swipeTyping: Boolean = true,
    /** Remember email addresses that were typed and suggest them. */
    val rememberEmails: Boolean = true,
    /** One-handed: true = keys on the right. */
    val oneHandedRight: Boolean = true,
    /** Floating keyboard position: left edge and distance up from the bottom, as screen fractions. */
    val floatX: Float = 0.08f,
    val floatY: Float = 0.25f,
) {
    companion object {
        const val DEFAULT_HEIGHT = 100
        const val MIN_HEIGHT = 75
        const val MAX_HEIGHT = 130
        const val DEFAULT_TOOLBAR_TEXT = "CENTIKEYS"
        const val MAX_TOOLBAR_TEXT = 16
        /** [bottomSpace] value meaning "pick for this phone" (see [effectiveBottomSpace]). */
        const val AUTO_BOTTOM_SPACE = -1
        const val NORMAL_BOTTOM_SPACE = 12
        /** With gesture navigation, many phones draw system buttons over the keyboard's bottom edge. */
        const val GESTURE_BOTTOM_SPACE = 28
        const val MAX_BOTTOM_SPACE = 40
    }

    val palette: KeyboardPalette get() = paletteOf(theme)

    /** [theme]'s keys, with the shape and borders the user picked for that theme. */
    fun paletteOf(theme: KeyboardThemeId, custom: KeyboardPalette = this.custom): KeyboardPalette {
        val p = theme.palette(custom)
        // The custom theme carries its own shape and borders.
        if (theme == KeyboardThemeId.CUSTOM) return p
        val id = theme.styleId
        return p.copy(shape = shapes[id] ?: p.shape, borders = borders[id] ?: p.borders)
    }

    /** The user changed [theme]'s key shape or borders. */
    fun isRestyled(theme: KeyboardThemeId): Boolean = theme.styleId.let { it in shapes || it in borders }

    /** The space under the bottom row: the user's own value, or Auto's pick for the navigation mode. */
    fun effectiveBottomSpace(gestureNavigation: Boolean): Int = when {
        bottomSpace >= 0 -> bottomSpace
        gestureNavigation -> GESTURE_BOTTOM_SPACE
        else -> NORMAL_BOTTOM_SPACE
    }
}
