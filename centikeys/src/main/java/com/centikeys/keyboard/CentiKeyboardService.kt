package com.centikeys.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.text.InputType
import android.text.TextUtils
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.centikeys.keyboard.ui.EnterKind
import com.centikeys.keyboard.ui.NothingKeyboard
import com.centikeys.keyboard.ui.warmUpEmoji
import com.centikeys.settings.SettingsActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * CentiKeys: the Nothing-inspired input method. The UI is Compose ([NothingKeyboard]); this service
 * owns the typing logic and follows the saved theme live, so changes made in settings show at once.
 */
class CentiKeyboardService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    private val preferences by lazy { KeyboardPreferencesRepository(applicationContext) }

    private var keyboardState by mutableStateOf(KeyboardState())
    private var suggestions by mutableStateOf<List<String>>(emptyList())
    private var enterKind by mutableStateOf(EnterKind.RETURN)
    /** Text editing panel's Select mode: arrows extend the selection. */
    private var selecting by mutableStateOf(false)
    /** Off in password and other sensitive fields: no completions, nothing read back. */
    private var privateField = false
    /** Last settings seen, so a new input view draws in the right theme from its first frame. */
    private var lastSettings = KeyboardSettings()
    private var lastSpaceMs = 0L

    /** Text copied while the keyboard is running, newest first. Memory only: never written to disk. */
    private val clipboardHistory = mutableStateListOf<String>()
    private val clipboardManager by lazy { getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { rememberCurrentClip() }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        lifecycleScope.launch { preferences.settings.collect { lastSettings = it } }
        // Check which emoji the phone can draw now, off the main thread, so the panel opens instantly.
        lifecycleScope.launch(Dispatchers.Default) { warmUpEmoji() }
        clipboardManager.addPrimaryClipChangedListener(clipListener)
    }

    override fun onDestroy() {
        clipboardManager.removePrimaryClipChangedListener(clipListener)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    /** A floating fullscreen editor in landscape would hide the themed keyboard; keep it inline. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        window.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
        }
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@CentiKeyboardService)
            setViewTreeSavedStateRegistryOwner(this@CentiKeyboardService)
            setViewTreeViewModelStoreOwner(this@CentiKeyboardService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setContent {
                val settings by preferences.settings.collectAsState(initial = lastSettings)
                val photo = rememberKeyboardBackground(settings)
                NothingKeyboard(
                    palette = settings.palette,
                    state = keyboardState,
                    onKey = ::handleKey,
                    numberRow = settings.numberRow,
                    suggestions = if (settings.suggestions) suggestions else emptyList(),
                    onSuggestion = ::pickSuggestion,
                    onToolbar = { handleToolbar(it, settings) },
                    enterKind = enterKind,
                    haptics = settings.haptics,
                    heightPercent = settings.heightPercent,
                    recentEmoji = settings.recentEmoji,
                    keyPopup = settings.keyPopup,
                    suggestionsOn = settings.suggestions,
                    clipboard = clipboardHistory,
                    theme = settings.theme,
                    customPalette = settings.custom,
                    fillNavigationBar = true,
                    bottomSpace = settings.bottomSpace,
                    backgroundImage = photo,
                    backgroundDim = settings.backgroundDim / 100f,
                    glyphLight = settings.glyphLight,
                    selecting = selecting,
                    toolbarText = settings.toolbarText,
                    layout = settings.layout,
                    borderStyle = settings.borderStyle,
                )
            }
        }
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        privateField = (cls == InputType.TYPE_CLASS_TEXT && variation in PASSWORD_VARIATIONS) ||
            (cls == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) ||
            (info.inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0 ||
            // Incognito tabs and similar ask keyboards not to look at what is typed.
            (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        enterKind = enterKindFor(info)
        selecting = false
        if (!restarting) {
            val numeric = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME
            keyboardState = KeyboardState(
                layer = when {
                    !numeric -> KeyboardLayer.LETTERS
                    lastSettings.numberPad && cls != InputType.TYPE_CLASS_DATETIME -> KeyboardLayer.NUMPAD
                    else -> KeyboardLayer.SYMBOLS
                },
            )
        }
        refresh(autoCaps = true)
    }

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        updateSuggestions()
    }

    private fun handleKey(action: KeyAction) {
        val ic = currentInputConnection ?: return
        when (action) {
            is KeyAction.Text -> {
                ic.commitText(action.text, 1)
                keyboardState = keyboardState.afterCharacter()
                refresh(autoCaps = true)
            }
            KeyAction.Space -> {
                val now = SystemClock.uptimeMillis()
                val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                // Double-tap space ends the sentence: "word␣" + space → "word. ".
                if (now - lastSpaceMs < 400 && before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                    ic.beginBatchEdit()
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    ic.endBatchEdit()
                    lastSpaceMs = 0L
                } else {
                    ic.commitText(" ", 1)
                    lastSpaceMs = now
                }
                // After a space, symbols go back to letters; the number pad stays.
                if (keyboardState.layer == KeyboardLayer.SYMBOLS || keyboardState.layer == KeyboardLayer.MORE_SYMBOLS) {
                    keyboardState = keyboardState.toLayer(KeyboardLayer.LETTERS)
                }
                refresh(autoCaps = true)
            }
            KeyAction.Backspace -> {
                val selected = ic.getSelectedText(0)
                if (!selected.isNullOrEmpty()) ic.commitText("", 1) else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                refresh(autoCaps = true)
            }
            KeyAction.Enter -> {
                val info = currentInputEditorInfo
                val imeAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                val noEnterAction = info != null && (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                val multiLine = info != null && (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
                if (!noEnterAction && !multiLine && imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    ic.performEditorAction(imeAction)
                } else {
                    sendKeyChar('\n')
                }
                refresh(autoCaps = true)
            }
            is KeyAction.MoveCursor -> {
                val code = if (action.delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
                repeat(kotlin.math.abs(action.delta)) { sendDownUpKeyEvents(code) }
                updateSuggestions()
            }
            is KeyAction.DeleteWords -> {
                val before = ic.getTextBeforeCursor(MAX_DELETE, 0) ?: ""
                val length = TextOps.deleteWordsLength(before, action.count)
                if (length > 0) ic.deleteSurroundingText(length, 0)
                refresh(autoCaps = true)
            }
            is KeyAction.Edit -> edit(action.command)
            is KeyAction.Emoji -> {
                ic.commitText(action.text, 1)
                lifecycleScope.launch { preferences.addRecentEmoji(action.text) }
                updateSuggestions()
            }
            KeyAction.Shift -> {
                // A pending auto-capitals update mustn't undo the shift the user just tapped.
                pendingAutoCaps = false
                keyboardState = keyboardState.onShift(SystemClock.uptimeMillis())
            }
            is KeyAction.Layer -> {
                if (action.target == KeyboardLayer.CLIPBOARD) rememberCurrentClip()
                if (action.target != KeyboardLayer.EDIT) selecting = false
                keyboardState = keyboardState.toLayer(action.target)
                if (action.target == KeyboardLayer.LETTERS) refresh(autoCaps = true)
            }
        }
    }

    private fun pickSuggestion(word: String) {
        val ic = currentInputConnection ?: return
        val current = Suggestions.currentWord(ic.getTextBeforeCursor(MAX_WORD, 0))
        ic.beginBatchEdit()
        if (current.isNotEmpty()) ic.deleteSurroundingText(current.length, 0)
        ic.commitText("$word ", 1)
        ic.endBatchEdit()
        keyboardState = keyboardState.afterCharacter()
        refresh(autoCaps = true)
    }

    private var refreshJob: Job? = null
    private var pendingAutoCaps = false

    /**
     * Updates suggestions (and auto-capitals) a moment after the last change, so a burst of typing
     * asks the app for its text once instead of after every key. Those lookups wait on the app, and
     * doing them per key made the keyboard feel stuck in slow apps.
     */
    private fun refresh(autoCaps: Boolean) {
        pendingAutoCaps = pendingAutoCaps || autoCaps
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            delay(REFRESH_DELAY_MS)
            val caps = pendingAutoCaps
            pendingAutoCaps = false
            refreshNow(caps)
        }
    }

    private fun refreshNow(autoCaps: Boolean) {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val capsFlags = (info?.inputType ?: 0) and CAPS_FLAGS
        if (privateField) {
            // Never read the text of sensitive fields; ask the editor for the caps state only.
            suggestions = emptyList()
            if (autoCaps && info != null) keyboardState = keyboardState.withAutoCaps(capsFlags != 0 && ic.getCursorCapsMode(info.inputType) != 0)
            return
        }
        // One lookup serves both suggestions and auto-capitals.
        val before = ic.getTextBeforeCursor(TEXT_WINDOW, 0) ?: ""
        if (autoCaps) {
            // A full window may start mid-sentence; a leading letter stops it counting as the start.
            val text = if (before.length >= TEXT_WINDOW) "a$before" else before
            keyboardState = keyboardState.withAutoCaps(capsFlags != 0 && TextUtils.getCapsMode(text, text.length, capsFlags) != 0)
        }
        val word = Suggestions.currentWord(before)
        suggestions = if (word.isEmpty()) emptyList() else Suggestions.suggest(word)
    }

    private fun updateSuggestions() = refresh(autoCaps = false)

    /** Hands over to an installed voice-typing keyboard (for example Google voice typing). */
    private fun startVoiceInput() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        for (imi in imm.enabledInputMethodList) {
            if (imi.packageName == packageName) continue
            val voice = imm.getEnabledInputMethodSubtypeList(imi, true).firstOrNull { it.mode == "voice" } ?: continue
            switchTo(imm, imi.id, voice)
            return
        }
        Toast.makeText(this, "Turn on a voice typing keyboard in system settings to dictate", Toast.LENGTH_LONG).show()
    }

    private fun switchTo(imm: InputMethodManager, id: String, subtype: InputMethodSubtype) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            switchInputMethod(id, subtype)
        } else {
            val token = window.window?.attributes?.token ?: return
            @Suppress("DEPRECATION")
            imm.setInputMethodAndSubtype(token, id, subtype)
        }
    }

    private fun handleToolbar(action: ToolbarAction, settings: KeyboardSettings) {
        when (action) {
            ToolbarAction.OpenSettings -> openSettings()
            ToolbarAction.Voice -> startVoiceInput()
            ToolbarAction.Hide -> requestHideSelf(0)
            // Straight to the next keyboard; the system picker only if there's no other one to go to.
            ToolbarAction.SwitchKeyboard -> {
                val switched = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && switchToNextInputMethod(false)
                if (!switched) (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            }
            is ToolbarAction.Paste -> {
                currentInputConnection?.commitText(action.text, 1)
                keyboardState = keyboardState.toLayer(KeyboardLayer.LETTERS)
                refresh(autoCaps = true)
            }
            ToolbarAction.ClearClipboard -> {
                clipboardHistory.clear()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) runCatching { clipboardManager.clearPrimaryClip() }
            }
            is ToolbarAction.Theme -> lifecycleScope.launch { preferences.applyTheme(action.theme, settings.custom) }
            is ToolbarAction.Toggle -> lifecycleScope.launch {
                when (action.option) {
                    KeyboardOption.NUMBER_ROW -> preferences.setNumberRow(!settings.numberRow)
                    KeyboardOption.KEY_POPUP -> preferences.setKeyPopup(!settings.keyPopup)
                    KeyboardOption.HAPTICS -> preferences.setHaptics(!settings.haptics)
                    KeyboardOption.SUGGESTIONS -> preferences.setSuggestions(!settings.suggestions)
                    KeyboardOption.GLYPH -> preferences.setGlyphLight(!settings.glyphLight)
                }
            }
        }
    }

    private fun edit(command: EditCommand) {
        val ic = currentInputConnection ?: return
        val shift = if (selecting) KeyEvent.META_SHIFT_ON else 0
        when (command) {
            EditCommand.LEFT -> sendKey(KeyEvent.KEYCODE_DPAD_LEFT, shift)
            EditCommand.RIGHT -> sendKey(KeyEvent.KEYCODE_DPAD_RIGHT, shift)
            EditCommand.UP -> sendKey(KeyEvent.KEYCODE_DPAD_UP, shift)
            EditCommand.DOWN -> sendKey(KeyEvent.KEYCODE_DPAD_DOWN, shift)
            EditCommand.HOME -> sendKey(KeyEvent.KEYCODE_MOVE_HOME, shift)
            EditCommand.END -> sendKey(KeyEvent.KEYCODE_MOVE_END, shift)
            EditCommand.SELECT -> selecting = !selecting
            EditCommand.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            EditCommand.COPY -> ic.performContextMenuAction(android.R.id.copy)
            EditCommand.CUT -> ic.performContextMenuAction(android.R.id.cut)
            EditCommand.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            EditCommand.UNDO -> sendKey(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON)
            EditCommand.REDO -> sendKey(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON)
            EditCommand.FORWARD_DELETE -> sendKey(KeyEvent.KEYCODE_FORWARD_DEL, 0)
        }
        updateSuggestions()
    }

    private fun sendKey(code: Int, meta: Int) {
        val ic = currentInputConnection ?: return
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0, meta))
    }

    /** Adds the current clipboard text to the history (the keyboard in use may read the clipboard). */
    private fun rememberCurrentClip() {
        val text = runCatching { clipboardManager.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull()
        if (text.isNullOrBlank()) return
        // Don't keep text the source app marked as sensitive (passwords, codes).
        val sensitive = Build.VERSION.SDK_INT >= 33 &&
            clipboardManager.primaryClipDescription?.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true
        if (sensitive) return
        clipboardHistory.remove(text)
        clipboardHistory.add(0, text)
        while (clipboardHistory.size > MAX_CLIPS) clipboardHistory.removeAt(clipboardHistory.lastIndex)
    }

    private fun openSettings() {
        requestHideSelf(0)
        startActivity(
            Intent(this, SettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
    }

    private fun enterKindFor(info: EditorInfo): EnterKind {
        if ((info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return EnterKind.RETURN
        if ((info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) return EnterKind.RETURN
        return when (info.imeOptions and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_SEARCH -> EnterKind.SEARCH
            EditorInfo.IME_ACTION_SEND -> EnterKind.SEND
            EditorInfo.IME_ACTION_GO -> EnterKind.GO
            EditorInfo.IME_ACTION_NEXT -> EnterKind.NEXT
            EditorInfo.IME_ACTION_DONE -> EnterKind.DONE
            else -> EnterKind.RETURN
        }
    }

    companion object {
        private const val MAX_WORD = 48
        private const val TEXT_WINDOW = 120
        private const val REFRESH_DELAY_MS = 20L
        private val CAPS_FLAGS = InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
            InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        private const val MAX_CLIPS = 20
        private const val MAX_DELETE = 400
        private val PASSWORD_VARIATIONS = setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        )
    }
}
