package com.centikeys.keyboard

/** What a key does when pressed. */
sealed interface KeyAction {
    data class Text(val text: String) : KeyAction
    data object Shift : KeyAction
    data object Backspace : KeyAction
    data object Space : KeyAction
    data object Enter : KeyAction
    data class Layer(val target: KeyboardLayer) : KeyAction
    /** An emoji picked from the emoji panel (remembered as recent). */
    data class Emoji(val text: String) : KeyAction
    /** Sliding on the space bar: move the cursor by [delta] characters (negative = left). */
    data class MoveCursor(val delta: Int) : KeyAction
    /** Swiping left from backspace: delete [count] words before the cursor. */
    data class DeleteWords(val count: Int) : KeyAction
    /** Sliding over the letters: the line drawn and where the letters are, in key widths. */
    data class Swipe(val path: List<SwipePoint>, val keys: Map<Char, SwipePoint>) : KeyAction
    /** A command from the text editing panel. */
    data class Edit(val command: EditCommand) : KeyAction
}

enum class KeyKind {
    /** Letters, digits and punctuation. */
    CHARACTER,
    /** Shift, backspace, layer switches: drawn slightly darker. */
    FUNCTION,
    SPACE,
    /** Enter: filled with the accent colour. */
    ACCENT,
    /** Empty space used to indent a row (the a–l row). */
    GAP,
}

data class KeySpec(
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
    val kind: KeyKind = KeyKind.CHARACTER,
    /** Small label in the corner, typed on long-press (the digits on the top letter row). */
    val hint: String? = null,
    /** Choices shown on long-press (accents, symbols); the first one is preselected. */
    val alternates: List<String> = emptyList(),
) {
    companion object {
        fun char(c: String) = KeySpec(c, KeyAction.Text(c))
        fun gap(weight: Float) = KeySpec("", KeyAction.Text(""), weight, KeyKind.GAP)
    }
}

/** Long-press choices for letters and the period key. */
object Accents {
    private val map = mapOf(
        'a' to "à á â ä æ ã å ā", 'c' to "ç ć č", 'd' to "ð ď", 'e' to "è é ê ë ē ė ę",
        'g' to "ğ", 'i' to "ì í î ï ī į", 'l' to "ł", 'n' to "ñ ń ň", 'o' to "ò ó ô ö õ ø œ ō",
        'r' to "ř", 's' to "ß ś š ş", 't' to "ť þ", 'u' to "ù ú û ü ū ů", 'y' to "ý ÿ", 'z' to "ž ź ż",
    ).mapValues { it.value.split(" ") }

    /** Period: the punctuation people reach for most. */
    val punctuation = listOf("!", "?", ",", "'", "\"", ":", ";", "-", "@")

    fun forKey(c: Char): List<String> = map[c.lowercaseChar()].orEmpty()
}

/** Letter arrangements. Symbols, numbers and the bottom row are the same for all of them. */
enum class LetterLayout(val label: String, val description: String, val top: String, val middle: String, val bottom: String) {
    QWERTY("QWERTY", "Standard English", "qwertyuiop", "asdfghjkl", "zxcvbnm"),
    QWERTZ("QWERTZ", "German, Central Europe", "qwertzuiop", "asdfghjkl", "yxcvbnm"),
    AZERTY("AZERTY", "French, Belgian", "azertyuiop", "qsdfghjklm", "wxcvbn'"),
    COLEMAK("Colemak", "Less finger travel", "qwfpgjluy'", "arstdhneio", "zxcvbkm"),
    DVORAK("Dvorak", "Vowels on the home row", "',.pyfgcrl", "aoeuidhtns", "qjkxbmwvz"),
}

/** How each key's outline is drawn. */
enum class BorderStyle(val label: String, val description: String) {
    NONE("None", "Flat keys, no outline"),
    THIN("Thin", "A fine hairline"),
    BOLD("Bold", "A strong outline"),
    DOTTED("Dotted", "Dot-matrix outline"),
    GLOW("Glow", "A lit outline with a soft halo"),
    DOUBLE("Double", "Two fine lines, like a frame"),
    RAISED("Raised", "Real keycaps with a front edge"),
    EDGE("Edge light", "Light along each key's lower edge"),
}

/** Corner shape of every key. */
enum class KeyShape(val label: String) {
    ROUNDED("Rounded"), SOFT("Soft"), PILL("Pill"), SQUARE("Square"),
    /** Angled, cut corners: a HUD look. */
    CHAMFER("Chamfer"),
    /** Rounded keys drawn as lines only, no fill. */
    OUTLINE("Outline"),
    /** Six-sided, honeycomb keys. */
    HEX("Hexagon"),
    /** Two opposite corners round, the other two sharp. */
    LEAF("Leaf"),
    /** Rounded top, flat bottom. */
    ARCH("Arch"),
    /** Flat top, rounded bottom: a guitar pick. */
    PICK("Pick"),
    /** Scooped corners, like an old ticket or picture frame. */
    TICKET("Ticket"),
    /** Leaning sides. */
    SLANT("Slant"),
    ;

    /** Corner size for a key [h] tall (any unit). */
    fun corner(h: Float): Float = h * when (this) {
        ROUNDED, OUTLINE -> 0.3f
        SOFT -> 0.42f
        PILL, LEAF, ARCH, PICK -> 0.5f
        SQUARE -> 0.1f
        CHAMFER -> 0.22f
        TICKET -> 0.18f
        HEX, SLANT -> 0f
    }
}

/** How much of the screen the keyboard uses. */
enum class KeyboardMode(val label: String) {
    FULL("Full"),
    /** Narrower and pushed to one side, for thumbs on big phones. */
    ONE_HANDED("One-handed"),
    /** A smaller keyboard that can be dragged anywhere on screen. */
    FLOATING("Floating"),
}

/** How the Glyph light reacts to a key press. */
enum class GlyphStyle(val label: String, val description: String) {
    RIPPLE("Ripple", "Light spreads out from the key"),
    SWEEP("Sweep", "Light shoots to both edges"),
    SPARKLE("Sparkle", "Dots twinkle around the key"),
    PULSE("Pulse", "The whole bar flashes"),
    BLASTER("Blaster", "A tiny dot ship fires with every key"),
    WAVE("Wave", "A sound wave jumps as you type"),
}

enum class KeyboardLayer {
    LETTERS, SYMBOLS, MORE_SYMBOLS,
    /** Phone-style number pad: number fields, or "…" → Number pad. */
    NUMPAD,
    /** Panels opened from the toolbar; they replace the key rows. */
    EMOJI, CLIPBOARD, THEMES, MORE, EDIT, GIF,
    /** Voice typing: listening rings and the words as they're heard. */
    VOICE,
    ;

    val isPanel: Boolean get() = this != LETTERS && this != SYMBOLS && this != MORE_SYMBOLS && this != NUMPAD
}

/** Text editing panel commands. Arrows and Home/End extend the selection while Select is on. */
enum class EditCommand(val repeats: Boolean = false) {
    LEFT(true), RIGHT(true), UP(true), DOWN(true), HOME, END,
    SELECT, SELECT_ALL, COPY, CUT, PASTE, UNDO, REDO, FORWARD_DELETE(true),
}

/** Toolbar and panel actions that aren't typing. */
sealed interface ToolbarAction {
    data object OpenSettings : ToolbarAction
    data object Voice : ToolbarAction
    data object Hide : ToolbarAction
    data object SwitchKeyboard : ToolbarAction
    data class Paste(val text: String) : ToolbarAction
    data object ClearClipboard : ToolbarAction
    data class Theme(val theme: KeyboardThemeId) : ToolbarAction
    data class Toggle(val option: KeyboardOption) : ToolbarAction
    /** GIF panel: browse a category or trending (empty query). */
    data class GifQuery(val query: String) : ToolbarAction
    /** Start typing a GIF search with the keyboard. */
    data object GifSearch : ToolbarAction
    data object GifSearchCancel : ToolbarAction
    data class GifPick(val gif: com.centikeys.keyboard.gif.Gif) : ToolbarAction
    data class SetMode(val mode: KeyboardMode) : ToolbarAction
    /** One-handed: move the keys to the other side. */
    data object SwapHand : ToolbarAction
    /** Floating: the keyboard was dragged to a new spot (screen fractions). */
    data class FloatMoved(val x: Float, val y: Float) : ToolbarAction
    data class UseClip(val action: ClipAction) : ToolbarAction
    data object DismissClip : ToolbarAction
    /** Voice panel: stop listening (and go back to the keys), or listen again. */
    data object VoiceStop : ToolbarAction
    data object VoiceRetry : ToolbarAction
    /** GIF panel: show the dot stickers. */
    data object Stickers : ToolbarAction
    /** Send a dot sticker (made on the phone); [text] is for the scrolling one. */
    data class Sticker(val id: String, val text: String = "") : ToolbarAction
}

/** Sound when a key is pressed (made by the app; no recordings). */
enum class KeySound(val label: String, val description: String) {
    OFF("Off", "Silent"),
    TICK("Tick", "A soft, short tick"),
    CLICK("Mechanical", "A clicky switch"),
    POP("Pop", "A round, bubbly pop"),
}

/** How a key reacts while it's held. */
enum class PressStyle(val label: String, val description: String) {
    SINK("Sink", "Key presses in"),
    POP("Pop", "Key jumps up"),
    RIPPLE("Ripple", "A ring spreads from your finger"),
    GLOW("Glow", "Key lights up in the accent"),
}

/** Lettering on the keys. */
enum class KeyFont(val label: String) {
    DOT("Dot matrix"),
    CLEAN("Clean"),
    MONO("Mono"),
}

enum class KeyboardOption(val label: String) {
    NUMBER_ROW("Number row"),
    KEY_POPUP("Key popup"),
    HAPTICS("Vibration"),
    SUGGESTIONS("Suggestions"),
    GLYPH("Glyph light"),
}

enum class ShiftState { OFF, ONCE, LOCKED }

/** Which layer is showing and whether shift is on. Immutable, so transitions are easy to test. */
data class KeyboardState(
    val layer: KeyboardLayer = KeyboardLayer.LETTERS,
    val shift: ShiftState = ShiftState.OFF,
    /** Time of the last shift tap, for double-tap caps lock. */
    val lastShiftTapMs: Long = 0L,
) {
    val upperCase: Boolean get() = layer == KeyboardLayer.LETTERS && shift != ShiftState.OFF

    /** Tap shift: off → once → off; a quick second tap locks caps. Tap again to unlock. */
    fun onShift(nowMs: Long): KeyboardState {
        val doubleTap = nowMs - lastShiftTapMs in 0..DOUBLE_TAP_MS
        val next = when (shift) {
            ShiftState.OFF -> ShiftState.ONCE
            ShiftState.ONCE -> if (doubleTap) ShiftState.LOCKED else ShiftState.OFF
            ShiftState.LOCKED -> ShiftState.OFF
        }
        return copy(shift = next, lastShiftTapMs = nowMs)
    }

    /** After a character is typed, a one-shot shift turns itself off. */
    fun afterCharacter(): KeyboardState = if (shift == ShiftState.ONCE) copy(shift = ShiftState.OFF) else this

    /** Editor asks for a capital here (start of a sentence); caps lock is left alone. */
    fun withAutoCaps(capitalize: Boolean): KeyboardState = when {
        shift == ShiftState.LOCKED || layer != KeyboardLayer.LETTERS -> this
        capitalize -> copy(shift = ShiftState.ONCE)
        else -> copy(shift = ShiftState.OFF)
    }

    fun toLayer(target: KeyboardLayer): KeyboardState =
        copy(layer = target, shift = if (target == KeyboardLayer.LETTERS) shift else ShiftState.OFF)

    companion object {
        const val DOUBLE_TAP_MS = 350L
    }
}

object KeyboardLayouts {
    private val numbers = "1234567890".map { KeySpec.char(it.toString()) }

    private fun letters(row: String, upper: Boolean) =
        row.map { c ->
            val label = if (upper) c.uppercase() else c.toString()
            val accents = Accents.forKey(c).map { if (upper) it.uppercase() else it }
            KeySpec(label, KeyAction.Text(label), alternates = accents)
        }

    private val backspace = KeySpec("⌫", KeyAction.Backspace, 1.5f, KeyKind.FUNCTION)
    private val enter = KeySpec("⏎", KeyAction.Enter, 1.5f, KeyKind.ACCENT)
    private val space = KeySpec(" ", KeyAction.Space, 5f, KeyKind.SPACE)

    /** Opens the emoji panel. */
    private val emojiKey = KeySpec("☺", KeyAction.Layer(KeyboardLayer.EMOJI), 1f, KeyKind.FUNCTION)

    private val narrowSpace = space.copy(weight = 4f)

    /** Letters add the emoji key next to the comma (with a slightly narrower space bar). */
    private fun bottomRow(switchLabel: String, switchTo: KeyboardLayer, emoji: Boolean = false) = listOfNotNull(
        KeySpec(switchLabel, KeyAction.Layer(switchTo), 1.5f, KeyKind.FUNCTION),
        if (emoji) emojiKey else null,
        KeySpec.char(","),
        if (emoji) narrowSpace else space,
        KeySpec(".", KeyAction.Text("."), alternates = Accents.punctuation),
        enter,
    )

    private fun digit(d: Char) = KeySpec.char(d.toString())

    /** 1–9 in a phone grid, a column of − / space / ⌫, and ABC · 0 · . · enter along the bottom. */
    private val numpad: List<List<KeySpec>> = listOf(
        "123".map(::digit) + KeySpec("-", KeyAction.Text("-"), 1f, KeyKind.FUNCTION, hint = "+"),
        "456".map(::digit) + KeySpec("space", KeyAction.Space, 1f, KeyKind.FUNCTION),
        "789".map(::digit) + KeySpec("⌫", KeyAction.Backspace, 1f, KeyKind.FUNCTION),
        listOf(
            KeySpec("ABC", KeyAction.Layer(KeyboardLayer.LETTERS), 1f, KeyKind.FUNCTION),
            digit('0'),
            KeySpec(".", KeyAction.Text("."), 1f, KeyKind.CHARACTER, hint = ","),
            KeySpec("⏎", KeyAction.Enter, 1f, KeyKind.ACCENT),
        ),
    )

    /** Number of key rows the letters layer shows; the emoji panel takes the same height. */
    fun letterRowCount(numberRow: Boolean): Int = if (numberRow) 5 else 4

    /** Rows for [state]; [numberRow] adds 1–0 above the letters. The emoji layer has no key rows. */
    fun rows(state: KeyboardState, numberRow: Boolean, layout: LetterLayout = LetterLayout.QWERTY): List<List<KeySpec>> {
        val upper = state.upperCase
        return when (state.layer) {
            KeyboardLayer.LETTERS -> buildList {
                if (numberRow) add(numbers)
                // Without a number row, the top row carries the digits as long-press hints.
                // The digit comes first in the long-press choices, so a plain long-press still types it.
                add(
                    letters(layout.top, upper).mapIndexed { i, k ->
                        if (numberRow || i > 9) k else "1234567890"[i].toString().let { d -> k.copy(hint = d, alternates = listOf(d) + k.alternates) }
                    },
                )
                // A shorter middle row is centred with half-key gaps, like on a phone keyboard.
                val inset = (layout.top.length - layout.middle.length) / 2f
                val middle = letters(layout.middle, upper)
                add(if (inset > 0f) listOf(KeySpec.gap(inset)) + middle + KeySpec.gap(inset) else middle)
                add(listOf(KeySpec("⇧", KeyAction.Shift, 1.5f, KeyKind.FUNCTION)) + letters(layout.bottom, upper) + backspace)
                add(bottomRow("?123", KeyboardLayer.SYMBOLS, emoji = true))
            }
            KeyboardLayer.SYMBOLS -> listOf(
                numbers,
                "@#\$_&-+()/".map { KeySpec.char(it.toString()) },
                listOf(KeySpec("=\\<", KeyAction.Layer(KeyboardLayer.MORE_SYMBOLS), 1.5f, KeyKind.FUNCTION)) +
                    "*\"':;!?".map { KeySpec.char(it.toString()) } + backspace,
                bottomRow("ABC", KeyboardLayer.LETTERS),
            )
            KeyboardLayer.MORE_SYMBOLS -> listOf(
                "~`|•√π÷×¶∆".map { KeySpec.char(it.toString()) },
                "£¢€¥^°={}\\".map { KeySpec.char(it.toString()) },
                listOf(KeySpec("?123", KeyAction.Layer(KeyboardLayer.SYMBOLS), 1.5f, KeyKind.FUNCTION)) +
                    "%©®™✓[]".map { KeySpec.char(it.toString()) } + backspace,
                bottomRow("ABC", KeyboardLayer.LETTERS),
            )
            KeyboardLayer.NUMPAD -> numpad
            KeyboardLayer.EMOJI, KeyboardLayer.CLIPBOARD, KeyboardLayer.THEMES, KeyboardLayer.MORE,
            KeyboardLayer.EDIT, KeyboardLayer.GIF, KeyboardLayer.VOICE -> emptyList()
        }
    }
}
