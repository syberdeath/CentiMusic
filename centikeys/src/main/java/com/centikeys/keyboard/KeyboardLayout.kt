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
) {
    companion object {
        fun char(c: String) = KeySpec(c, KeyAction.Text(c))
        fun gap(weight: Float) = KeySpec("", KeyAction.Text(""), weight, KeyKind.GAP)
    }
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
    GLOW("Glow", "Accent-coloured glow"),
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
        row.map { KeySpec.char(if (upper) it.uppercase() else it.toString()) }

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
        KeySpec.char("."),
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
                add(letters(layout.top, upper).mapIndexed { i, k -> if (numberRow || i > 9) k else k.copy(hint = "1234567890"[i].toString()) })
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
            KeyboardLayer.EDIT, KeyboardLayer.GIF -> emptyList()
        }
    }
}
