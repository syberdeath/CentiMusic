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

enum class KeyboardLayer {
    LETTERS, SYMBOLS, MORE_SYMBOLS,
    /** Panels opened from the toolbar; they replace the key rows. */
    EMOJI, CLIPBOARD, THEMES, MORE, EDIT,
    ;

    val isPanel: Boolean get() = this != LETTERS && this != SYMBOLS && this != MORE_SYMBOLS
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

    private fun bottomRow(switchLabel: String, switchTo: KeyboardLayer) = listOf(
        KeySpec(switchLabel, KeyAction.Layer(switchTo), 1.5f, KeyKind.FUNCTION),
        KeySpec.char(","),
        space,
        KeySpec.char("."),
        enter,
    )

    /** Number of key rows the letters layer shows; the emoji panel takes the same height. */
    fun letterRowCount(numberRow: Boolean): Int = if (numberRow) 5 else 4

    /** Rows for [state]; [numberRow] adds 1–0 above the letters. The emoji layer has no key rows. */
    fun rows(state: KeyboardState, numberRow: Boolean): List<List<KeySpec>> {
        val upper = state.upperCase
        return when (state.layer) {
            KeyboardLayer.LETTERS -> buildList {
                if (numberRow) add(numbers)
                // Without a number row, the top row carries the digits as long-press hints.
                add(letters("qwertyuiop", upper).mapIndexed { i, k -> if (numberRow) k else k.copy(hint = "1234567890"[i].toString()) })
                add(listOf(KeySpec.gap(0.5f)) + letters("asdfghjkl", upper) + KeySpec.gap(0.5f))
                add(listOf(KeySpec("⇧", KeyAction.Shift, 1.5f, KeyKind.FUNCTION)) + letters("zxcvbnm", upper) + backspace)
                add(bottomRow("?123", KeyboardLayer.SYMBOLS))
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
            KeyboardLayer.EMOJI, KeyboardLayer.CLIPBOARD, KeyboardLayer.THEMES, KeyboardLayer.MORE, KeyboardLayer.EDIT -> emptyList()
        }
    }
}
