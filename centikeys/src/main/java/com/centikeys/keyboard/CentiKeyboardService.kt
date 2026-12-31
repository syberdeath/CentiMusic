package com.centikeys.keyboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.centikeys.BuildConfig
import com.centikeys.keyboard.gif.Gif
import com.centikeys.keyboard.gif.GifRepository
import com.centikeys.keyboard.gif.GifUi
import kotlinx.coroutines.CancellationException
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
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import kotlinx.coroutines.withContext
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.centikeys.keyboard.stickers.DotStickers
import com.centikeys.keyboard.stickers.GifEncoder
import com.centikeys.keyboard.ui.VoiceUi
import java.io.File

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
    private val gifs by lazy { GifRepository(applicationContext) }
    private var gif by mutableStateOf(GifUi())
    /** Typing a GIF search: keys go into [gifQuery] instead of the app. */
    private var gifTyping by mutableStateOf(false)
    private var gifQuery by mutableStateOf("")
    private var gifJob: Job? = null

    /** Text editing panel's Select mode: arrows extend the selection. */
    private var selecting by mutableStateOf(false)
    /** Off in password and other sensitive fields: no completions, nothing read back. */
    private var privateField = false
    /** Web addresses are never corrected. */
    private var addressField = false
    /** Expects an email address: only addresses are suggested. */
    private var emailField = false
    /** False in password fields and private tabs: addresses typed there are never remembered. */
    private var mayRememberEmail = false
    /** The complete address at the cursor, remembered once the user is done with it. */
    private var emailDraft: String? = null
    private var typedHere = false

    /** The last word replaced (corrected or a shortcut), so backspace can bring back what was typed. */
    private class Replaced(val typed: String, val shown: String, val correction: Boolean)
    private var replaced: Replaced? = null
    /** The word just typed by sliding, as committed, and the other words it could have been. */
    private var swiped: String? = null
    private var swipeChoices: List<String> = emptyList()
    private var autocorrect: Autocorrect? = null
    private var autocorrectLayout: LetterLayout? = null
    private var lastWasDelete = false
    /** Last settings seen, so a new input view draws in the right theme from its first frame. */
    private var lastSettings = KeyboardSettings()
    private var lastSpaceMs = 0L
    private val gestureNavigation by lazy { SystemNavigation.isGesture(this) }

    /** Text copied while the keyboard is running, newest first. Memory only: never written to disk. */
    private val clipboardHistory = mutableStateListOf<String>()
    private val clipboardManager by lazy { getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { rememberCurrentClip(fresh = true) }

    /** Smart clipboard chips for the latest copy, and when it was copied. */
    private var clipActions by mutableStateOf<List<ClipAction>>(emptyList())
    private var clipActionsAtMs = 0L

    /** The `/command` being typed, if any. */
    private var commandMatch by mutableStateOf<CommandMatch?>(null)

    /** Bumped each time the keyboard opens, to play the boot animation. */
    private var bootKey by mutableIntStateOf(0)

    /** GIF panel showing the dot stickers instead of GIPHY. */
    private var stickers by mutableStateOf(false)

    /** Voice typing: the panel's state, the recognizer, and how much the last phrase typed. */
    private var voice by mutableStateOf(VoiceUi())
    private var recognizer: SpeechRecognizer? = null
    private var voiceTyped = 0
    private var voiceJob: Job? = null

    private var sounds: KeySounds? = null
    private fun sounds(): KeySounds = sounds ?: KeySounds(this).also { sounds = it }

    /** Floating mode: the keyboard card's bounds in the window, so only it takes touches. */
    private var floatBounds: androidx.compose.ui.geometry.Rect? = null

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        lifecycleScope.launch {
            preferences.settings.collect {
                lastSettings = it
                // Load the chosen sound ahead of typing; turning sounds off frees them.
                if (it.keySound != KeySound.OFF || sounds != null) sounds().prepare(it.keySound)
            }
        }
        // The CentiMusic theme follows the look shared by the Centi apps.
        lifecycleScope.launch {
            com.centi.kit.look.LookStore.get(this@CentiKeyboardService).look.collect { look ->
                with(SuiteKeys) { follow(look, this@CentiKeyboardService.isNight()) }
            }
        }
        // Check which emoji the phone can draw now, off the main thread, so the panel opens instantly.
        lifecycleScope.launch(Dispatchers.Default) { warmUpEmoji() }
        clipboardManager.addPrimaryClipChangedListener(clipListener)
        // The word list for corrections, completions and swiping; typing works without it meanwhile.
        lifecycleScope.launch { runCatching { Lexicon.load(this@CentiKeyboardService) } }
    }

    override fun onDestroy() {
        clipboardManager.removePrimaryClipChangedListener(clipListener)
        stopVoice(backToKeys = false)
        sounds?.release()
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
                // Remembered once, so keys see the same callbacks and skip redrawing when nothing changed.
                val onKeyFn: (KeyAction) -> Unit = remember { { handleKey(it) } }
                val onSuggestionFn: (String) -> Unit = remember { { pickSuggestion(it) } }
                val onCommandFn: (CommandOption) -> Unit = remember { { runCommand(it) } }
                val photo = rememberKeyboardBackground(settings)
                val sound = settings.keySound
                val onKeySoundFn: ((Boolean) -> Unit)? = remember(sound) {
                    if (sound == KeySound.OFF) null else { low -> sounds().play(sound, low) }
                }
                NothingKeyboard(
                    palette = settings.palette,
                    state = keyboardState,
                    onKey = onKeyFn,
                    numberRow = settings.numberRow,
                    suggestions = if (settings.suggestions) suggestions else emptyList(),
                    onSuggestion = onSuggestionFn,
                    onToolbar = { handleToolbar(it, settings) },
                    enterKind = if (gifTyping) EnterKind.SEARCH else enterKind,
                    haptics = settings.haptics,
                    heightPercent = settings.heightPercent,
                    recentEmoji = settings.recentEmoji,
                    keyPopup = settings.keyPopup,
                    suggestionsOn = settings.suggestions,
                    clipboard = clipboardHistory,
                    theme = settings.theme,
                    customPalette = settings.custom,
                    fillNavigationBar = true,
                    bottomSpace = settings.effectiveBottomSpace(gestureNavigation),
                    backgroundImage = photo,
                    backgroundDim = settings.backgroundDim / 100f,
                    glyphLight = settings.glyphLight,
                    selecting = selecting,
                    toolbarText = settings.toolbarText,
                    clipActions = if (privateField) emptyList() else clipActions,
                    bootKey = bootKey,
                    bootAnimation = settings.bootAnimation,
                    // Of the HUD effects only the theme-switch glitch is kept; the rest are off for every theme.
                    hudEffects = HudEffects(
                        frame = false, reactor = false, shockwave = false, trail = false,
                        terminal = false, glitch = settings.hudEffects.glitch, curved = false,
                    ),
                    headerTitle = settings.headerTitle,
                    headerTag = settings.headerTag,
                    headerTagline = settings.headerTagline,
                    spaceLabel = settings.spaceLabel,
                    commandOptions = commandMatch?.options.orEmpty(),
                    onCommand = onCommandFn,
                    mode = settings.keyboardMode,
                    oneHandedRight = settings.oneHandedRight,
                    floatX = settings.floatX,
                    floatY = settings.floatY,
                    onFloatingBounds = { bounds ->
                        if (bounds != floatBounds) {
                            floatBounds = bounds
                            window.window?.decorView?.requestLayout()
                        }
                    },
                    layout = settings.layout,
                    glyphStyle = settings.glyphStyle,
                    gif = gif,
                    gifTyping = gifTyping,
                    gifQuery = gifQuery,
                    gifImageLoader = if (keyboardState.layer == KeyboardLayer.GIF) gifs.imageLoader else null,
                    voice = voice,
                    stickers = stickers,
                    pressStyle = settings.pressStyle,
                    keyFont = settings.keyFont,
                    onKeySound = onKeySoundFn,
                    swipeTyping = settings.swipeTyping,
                )
            }
        }
    }

    /** Boot animation: play it once the keyboard is actually on screen, not while it's being set up. */
    override fun onWindowShown() {
        super.onWindowShown()
        // Drives the boot animation and the terminal boot line (each checks its own switch).
        bootKey++
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        rememberEmailDraft()
        // Never keep the microphone on once the keyboard is gone.
        stopVoice(backToKeys = true)
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // Pick up a theme changed in CentiMusic (or another Centi app) since the keyboard last opened.
        if (!restarting) lifecycleScope.launch { SuiteKeys.refresh(this@CentiKeyboardService) }
        // Clip chips are for something copied just now, not long ago.
        if (SystemClock.uptimeMillis() - clipActionsAtMs > CLIP_CHIPS_MS) clipActions = emptyList()
        if (!restarting) {
            // Moving on to another field: the address left behind is finished.
            rememberEmailDraft()
            typedHere = false
            replaced = null
            swiped = null
        }
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        val password = (cls == InputType.TYPE_CLASS_TEXT && variation in PASSWORD_VARIATIONS) ||
            (cls == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        // Incognito tabs and similar ask keyboards not to learn from what is typed.
        val incognito = (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        privateField = password || incognito || (info.inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        // Login fields usually turn word suggestions off; addresses are still welcome there.
        emailField = !password && EmailMemory.isEmailField(info.inputType, info.imeOptions, info.hintText, info.fieldName)
        addressField = cls == InputType.TYPE_CLASS_TEXT && variation == InputType.TYPE_TEXT_VARIATION_URI
        mayRememberEmail = !password && !incognito && (emailField || !privateField)
        enterKind = enterKindFor(info)
        // A different field (or a password field) never inherits a running microphone.
        if (!restarting || privateField) stopVoice(backToKeys = true)
        selecting = false
        gifTyping = false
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

    /** Stands in for the app's text field in tests. */
    @androidx.annotation.VisibleForTesting
    internal var connectionForTest: InputConnection? = null

    internal fun handleKey(action: KeyAction) {
        if (action is KeyAction.Text || action == KeyAction.Space || action == KeyAction.Backspace) {
            val now = SystemClock.uptimeMillis()
            // Typing uses the chips' spot for suggestions; once the user types on, drop them.
            if (clipActions.isNotEmpty() && now - clipActionsAtMs > 1_500L) clipActions = emptyList()
        }
        if (gifTyping && typeGifSearch(action)) return
        val ic = connectionForTest ?: currentInputConnection ?: return
        val undo = replaced
        val slid = swiped
        // Only the very next key can undo a correction or take back a slid word.
        if (action != KeyAction.Shift && action !is KeyAction.Layer) {
            replaced = null
            swiped = null
        }
        when (action) {
            KeyAction.Backspace, is KeyAction.DeleteWords, is KeyAction.Edit -> lastWasDelete = true
            is KeyAction.Text, KeyAction.Space, KeyAction.Enter, is KeyAction.Swipe -> {
                lastWasDelete = false
                typedHere = true
            }
            else -> Unit
        }
        when (action) {
            is KeyAction.Text -> {
                val ends = action.text.length == 1 && action.text[0] in ".,!?;:"
                val window = if (ends) ic.getTextBeforeCursor(MAX_WORD, 0)?.toString().orEmpty() else ""
                if (!ends || slid != null || !replaceWord(ic, window, action.text)) {
                    if (ends) learnWordBefore(window)
                    // Tapping on after a slid word starts the next one.
                    val space = slid != null && action.text.firstOrNull()?.isLetterOrDigit() == true
                    ic.commitText(if (space) " " + action.text else action.text, 1)
                }
                keyboardState = keyboardState.afterCharacter()
                refresh(autoCaps = true)
            }
            KeyAction.Space -> {
                val now = SystemClock.uptimeMillis()
                val window = ic.getTextBeforeCursor(MAX_WORD, 0)?.toString().orEmpty()
                val before = window.takeLast(2)
                // Double-tap space ends the sentence: "word␣" + space → "word. ".
                if (now - lastSpaceMs < 400 && before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                    ic.beginBatchEdit()
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    ic.endBatchEdit()
                    lastSpaceMs = 0L
                } else {
                    if (slid != null || !replaceWord(ic, window, " ")) {
                        learnWordBefore(window)
                        ic.commitText(" ", 1)
                    }
                    lastSpaceMs = now
                }
                // Space keeps the current layer, so numbers can be typed with spaces between them;
                // ABC goes back to letters.
                refresh(autoCaps = true)
            }
            KeyAction.Backspace -> {
                val selected = ic.getSelectedText(0)
                when {
                    !selected.isNullOrEmpty() -> ic.commitText("", 1)
                    undo != null && bringBack(ic, undo) -> Unit
                    slid != null && ic.getTextBeforeCursor(slid.length, 0)?.toString() == slid -> ic.deleteSurroundingText(slid.length, 0)
                    else -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                }
                refresh(autoCaps = true)
            }
            KeyAction.Enter -> {
                // Read now: sending or moving on may empty the field.
                if (mayRememberEmail) {
                    trackEmail(ic.getTextBeforeCursor(TEXT_WINDOW, 0) ?: "", ic.getTextAfterCursor(TEXT_WINDOW, 0) ?: "")
                    rememberEmailDraft()
                }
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
            is KeyAction.Swipe -> typeSwipe(ic, action, afterSwipe = slid != null)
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
                if (keyboardState.layer == KeyboardLayer.VOICE && action.target != KeyboardLayer.VOICE) stopVoice(backToKeys = false)
                // Without a GIPHY key, the GIF button opens the dot stickers.
                if (action.target == KeyboardLayer.GIF && gifKey().isBlank()) stickers = true
                if (action.target == KeyboardLayer.CLIPBOARD) rememberCurrentClip()
                if (action.target != KeyboardLayer.EDIT) selecting = false
                if (action.target == KeyboardLayer.GIF && !stickers && (gif.items.isEmpty() || !gif.available)) loadGifs(gif.query)
                keyboardState = keyboardState.toLayer(action.target)
                if (action.target == KeyboardLayer.LETTERS) refresh(autoCaps = true)
            }
        }
    }

    /**
     * As a word ends: puts a shortcut's text or the corrected word in its place, followed by [tail].
     * Returns false, changing nothing, when the word stays as it was typed.
     */
    private fun replaceWord(ic: InputConnection, window: String, tail: String): Boolean {
        if (privateField || emailField || addressField) return false
        // Shortcuts may hold digits; a token cut off by the window is too long to be either.
        val token = window.takeLastWhile { !it.isWhitespace() }.trimStart('(', '"', '\'', '“', '‘')
        if (token.isEmpty() || token.length >= MAX_WORD - 1) return false
        val shortcut = if (token.all { it.isLetterOrDigit() }) Shortcuts.expand(this, token) else null
        val shown = shortcut ?: correctionOf(token, window) ?: return false
        // In the middle of a longer word there is nothing to finish yet.
        if (ic.getTextAfterCursor(1, 0)?.firstOrNull()?.isLetterOrDigit() == true) return false
        ic.beginBatchEdit()
        ic.deleteSurroundingText(token.length, 0)
        ic.commitText(shown + tail, 1)
        ic.endBatchEdit()
        replaced = Replaced(token, shown + tail, correction = shortcut == null)
        if (shortcut == null) learnWordBefore(shown)
        return true
    }

    private fun correctionOf(token: String, before: CharSequence): String? {
        if (!lastSettings.autocorrect) return null
        // Anything else in it (a digit, a slash, an @) means it is no plain word.
        if (token != Suggestions.currentWord(token)) return null
        val lexicon = Lexicon.current ?: return null
        val layout = lastSettings.layout
        val fixer = autocorrect?.takeIf { autocorrectLayout == layout } ?: Autocorrect(lexicon, layout).also {
            autocorrect = it
            autocorrectLayout = layout
        }
        val earlier = before.dropLast(token.length).trimEnd()
        val start = earlier.isEmpty() || earlier.last() in ".!?\n" || '\n' in before.dropLast(token.length).takeLastWhile { it.isWhitespace() }
        val kept = KeptWords.get(this)
        // A word used often is meant, except the well-known slips, which only an undo keeps.
        return fixer.fix(token, start, keep = { it in kept }, usual = { DictionaryStore.get(this).uses(it) >= USUAL_WORD })
    }

    /** Backspace right after a replacement: what was typed comes back, and stays from now on. */
    private fun bringBack(ic: InputConnection, undo: Replaced): Boolean {
        if (ic.getTextBeforeCursor(undo.shown.length, 0)?.toString() != undo.shown) return false
        ic.beginBatchEdit()
        ic.deleteSurroundingText(undo.shown.length, 0)
        ic.commitText(undo.typed, 1)
        ic.endBatchEdit()
        if (undo.correction) KeptWords.add(this, undo.typed)
        return true
    }

    private fun typeSwipe(ic: InputConnection, action: KeyAction.Swipe, afterSwipe: Boolean) {
        if (privateField || emailField || addressField) return
        val words = decodeSwipe(action)
        if (words.isEmpty()) return
        val cased = words.map {
            val word = if (it == "i" || it.startsWith("i'")) it.replaceFirstChar { c -> c.uppercase() } else it
            when (keyboardState.shift) {
                ShiftState.OFF -> word
                ShiftState.ONCE -> word.replaceFirstChar { c -> c.uppercase() }
                ShiftState.LOCKED -> word.uppercase()
            }
        }
        val window = ic.getTextBeforeCursor(MAX_WORD, 0)?.toString().orEmpty()
        if (afterSwipe) learnWordBefore(window)
        val last = window.lastOrNull()
        val space = last != null && (last.isLetterOrDigit() || last in ".,!?;:)'\"")
        ic.commitText((if (space) " " else "") + cased.first(), 1)
        swiped = cased.first()
        swipeChoices = cased
        keyboardState = keyboardState.afterCharacter()
        refresh(autoCaps = true)
    }

    private fun decodeSwipe(action: KeyAction.Swipe): List<String> {
        val lexicon = Lexicon.current ?: return emptyList()
        val own = if (lastSettings.learnWords) DictionaryStore.get(this).usual(2) else emptyList()
        return SwipeDecoder(lexicon).decode(action.path, action.keys, own)
    }

    private fun pickSuggestion(word: String) {
        val ic = currentInputConnection ?: return
        replaced = null
        swiped = null
        val email = '@' in word && word.none { it.isWhitespace() }
        val before = ic.getTextBeforeCursor(TEXT_WINDOW, 0)
        val token = before?.toString().orEmpty().takeLastWhile { !it.isWhitespace() }
        val current = when {
            // A shortcut's text takes the place of the shortcut, digits and all.
            Shortcuts.expand(this, token) == word -> token
            email -> EmailMemory.tokenBefore(before)
            else -> Suggestions.currentWord(before)
        }
        typedHere = true
        lastWasDelete = false
        ic.beginBatchEdit()
        if (current.isNotEmpty()) ic.deleteSurroundingText(current.length, 0)
        // An email field takes the address alone; a space after it would make it invalid.
        ic.commitText(if (email && emailField) word else "$word ", 1)
        ic.endBatchEdit()
        if (email) {
            // The space typed after it in ordinary text already ends it.
            if (mayRememberEmail && EmailMemory.isAddress(word)) emailDraft = word
        } else {
            if (word.none { it.isWhitespace() }) learnWordBefore(word)
        }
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
        if (emailField) {
            val before = ic.getTextBeforeCursor(TEXT_WINDOW, 0) ?: ""
            val after = ic.getTextAfterCursor(TEXT_WINDOW, 0) ?: ""
            trackEmail(before, after)
            commandMatch = null
            suggestions = if (EmailMemory.tokenAfter(after).isEmpty()) suggestEmails(EmailMemory.tokenBefore(before)) else emptyList()
            if (autoCaps && info != null) keyboardState = keyboardState.withAutoCaps(capsFlags != 0 && ic.getCursorCapsMode(info.inputType) != 0)
            return
        }
        if (privateField) {
            // Never read the text of sensitive fields; ask the editor for the caps state only.
            suggestions = emptyList()
            commandMatch = null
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
        commandMatch = Commands.match(
            before,
            time = android.text.format.DateFormat.getTimeFormat(this).format(java.util.Date()),
            date = android.text.format.DateFormat.getMediumDateFormat(this).format(java.util.Date()),
        )
        trackEmail(before, "")
        val word = Suggestions.currentWord(before)
        val token = EmailMemory.tokenBefore(before)
        suggestions = when {
            commandMatch != null -> emptyList()
            // Past the @ of an address: only addresses make sense.
            token.indexOf('@') > 0 -> suggestEmails(token)
            // Just slid: the other words it could have been.
            swiped != null && swiped == word -> swipeChoices
            Shortcuts.expand(this, before.toString().takeLastWhile { !it.isWhitespace() }) != null -> {
                val name = before.toString().takeLastWhile { !it.isWhitespace() }
                listOfNotNull(name, Shortcuts.expand(this, name))
            }
            word.isEmpty() -> emptyList()
            else -> {
                val words = Suggestions.suggest(
                    word,
                    personal = if (lastSettings.learnWords) DictionaryStore.get(this).complete(word) else emptyList(),
                    lexicon = Lexicon.current,
                    fix = if (addressField) null else correctionOf(before.toString().takeLastWhile { !it.isWhitespace() }, before),
                )
                val email = if (token.length >= 3) suggestEmails(token).firstOrNull() else null
                if (email != null) words.take(2) + email else words
            }
        }
    }

    // ---- Email addresses ----------------------------------------------------------------------

    private fun suggestEmails(token: String): List<String> =
        EmailMemory.suggest(token, if (lastSettings.rememberEmails) EmailStore.get(this) else null)

    /** Follows the address at the cursor. Leaving a finished one (not deleting it) remembers it. */
    private fun trackEmail(before: CharSequence, after: CharSequence) {
        if (!mayRememberEmail || !typedHere) return
        val here = (EmailMemory.tokenBefore(before) + EmailMemory.tokenAfter(after)).trimEnd('.')
        when {
            EmailMemory.isAddress(here) -> emailDraft = here
            here.isEmpty() && !lastWasDelete -> rememberEmailDraft()
            else -> emailDraft = null
        }
    }

    private fun rememberEmailDraft() {
        val address = emailDraft ?: return
        emailDraft = null
        if (lastSettings.rememberEmails) EmailStore.learn(this, address)
    }

    /** Personal dictionary: remembers the word that ends [textBefore] (never in private fields). */
    private fun learnWordBefore(textBefore: CharSequence?) {
        if (privateField || emailField || !lastSettings.learnWords) return
        val word = Suggestions.currentWord(textBefore)
        if (word.length >= 2) DictionaryStore.learn(this, word)
    }

    // ---- Voice typing -------------------------------------------------------------------------

    /** Opens the voice panel and starts listening (asks for the microphone first if needed). */
    private fun startVoice() {
        if (privateField) {
            Toast.makeText(this, "Voice typing is off in password fields", Toast.LENGTH_SHORT).show()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Allow the microphone for voice typing", Toast.LENGTH_SHORT).show()
            requestHideSelf(0)
            startActivity(
                Intent(this, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_ASK_MIC, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            // No speech service on this phone: hand over to a voice keyboard if there is one.
            startVoiceInput()
            return
        }
        gifTyping = false
        keyboardState = keyboardState.toLayer(KeyboardLayer.VOICE)
        voiceTyped = 0
        listen()
    }

    private fun listen() {
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also {
            it.setRecognitionListener(voiceListener)
            recognizer = it
        }
        voice = VoiceUi(listening = true, status = "STARTING")
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        runCatching {
            r.cancel()
            r.startListening(intent)
        }.onFailure { voice = VoiceUi(error = "MIC UNAVAILABLE") }
    }

    private fun stopVoice(backToKeys: Boolean) {
        voiceJob?.cancel()
        recognizer?.let { runCatching { it.cancel(); it.destroy() } }
        recognizer = null
        voice = VoiceUi()
        if (backToKeys && keyboardState.layer == KeyboardLayer.VOICE) {
            keyboardState = keyboardState.toLayer(KeyboardLayer.LETTERS)
            refresh(autoCaps = true)
        }
    }

    private val voiceListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            voice = voice.copy(listening = true, status = "LISTENING", error = null)
        }
        override fun onBeginningOfSpeech() {
            voice = voice.copy(status = "RECEIVING")
        }
        override fun onRmsChanged(rmsdB: Float) {
            // Roughly -2 (quiet) to 10 (loud).
            voice = voice.copy(level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() {
            voice = voice.copy(status = "PROCESSING", level = 0f)
        }
        override fun onError(error: Int) {
            val message = when (error) {
                // Nothing heard, or the recognizer was cancelled on purpose: just wait for a tap.
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT, SpeechRecognizer.ERROR_CLIENT -> null
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "MIC NOT ALLOWED"
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "NO CONNECTION"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "VOICE SERVICE BUSY"
                else -> "VOICE ERROR $error"
            }
            voice = VoiceUi(listening = false, error = message)
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!text.isNullOrBlank()) voice = voice.copy(partial = text)
        }
        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            voice = voice.copy(partial = "", level = 0f)
            // Keep listening for the next phrase until told to stop. Restarting from inside this
            // callback makes some recognizers report "busy", so give it a moment first.
            if (applyVoice(text)) {
                voiceJob?.cancel()
                voiceJob = lifecycleScope.launch {
                    delay(VOICE_RESTART_MS)
                    if (keyboardState.layer == KeyboardLayer.VOICE && recognizer != null) listen()
                }
            }
        }
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    /** Types a heard phrase or runs a spoken command. Returns false once voice typing should end. */
    private fun applyVoice(spoken: String): Boolean {
        val ic = currentInputConnection ?: return false
        when (val result = VoiceCommands.interpret(spoken)) {
            is VoiceResult.Type -> {
                if (result.text.isBlank()) return true
                val before = ic.getTextBeforeCursor(TEXT_WINDOW, 0)?.toString().orEmpty()
                val space = before.isNotEmpty() && !before.last().isWhitespace() && result.text.first().isLetterOrDigit()
                val sentence = TextUtils.getCapsMode(before, before.length, InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0
                val text = (if (space) " " else "") + if (sentence) result.text.replaceFirstChar { it.uppercase() } else result.text
                ic.commitText(text, 1)
                voiceTyped = text.length
            }
            VoiceResult.NewLine -> {
                ic.commitText("\n", 1)
                voiceTyped = 1
            }
            VoiceResult.DeleteThat -> {
                if (voiceTyped > 0) ic.deleteSurroundingText(voiceTyped, 0)
                voiceTyped = 0
            }
            VoiceResult.Send -> {
                stopVoice(backToKeys = true)
                handleKey(KeyAction.Enter)
                return false
            }
            VoiceResult.Stop -> {
                stopVoice(backToKeys = true)
                return false
            }
        }
        return true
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
            ToolbarAction.Voice -> startVoice()
            ToolbarAction.VoiceStop -> stopVoice(backToKeys = true)
            ToolbarAction.VoiceRetry -> listen()
            ToolbarAction.Stickers -> stickers = true
            is ToolbarAction.Sticker -> sendSticker(action.id, action.text)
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
            is ToolbarAction.GifQuery -> {
                stickers = false
                loadGifs(action.query)
            }
            ToolbarAction.GifSearch -> {
                gifQuery = ""
                gifTyping = true
                keyboardState = KeyboardState()
            }
            ToolbarAction.GifSearchCancel -> {
                gifTyping = false
                keyboardState = keyboardState.toLayer(KeyboardLayer.GIF)
            }
            is ToolbarAction.GifPick -> sendGif(action.gif)
            is ToolbarAction.SetMode -> lifecycleScope.launch { preferences.setKeyboardMode(action.mode) }
            ToolbarAction.SwapHand -> lifecycleScope.launch { preferences.setOneHandedRight(!settings.oneHandedRight) }
            is ToolbarAction.FloatMoved -> lifecycleScope.launch { preferences.setFloatPosition(action.x, action.y) }
            ToolbarAction.DismissClip -> clipActions = emptyList()
            is ToolbarAction.UseClip -> {
                clipActions = emptyList()
                useClip(action.action)
            }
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

    /** Keys while typing a GIF search. Returns false for keys handled the normal way (shift, layers). */
    private fun typeGifSearch(action: KeyAction): Boolean {
        when (action) {
            is KeyAction.Text -> {
                gifQuery = (gifQuery + action.text).take(MAX_GIF_QUERY)
                keyboardState = keyboardState.afterCharacter()
            }
            KeyAction.Space -> gifQuery = (gifQuery + " ").take(MAX_GIF_QUERY)
            KeyAction.Backspace -> gifQuery = gifQuery.dropLast(1)
            is KeyAction.DeleteWords -> gifQuery = gifQuery.dropLast(TextOps.deleteWordsLength(gifQuery, action.count))
            KeyAction.Enter -> {
                gifTyping = false
                keyboardState = keyboardState.toLayer(KeyboardLayer.GIF)
                // In stickers, the typed text becomes a scrolling dot sticker.
                if (stickers) {
                    if (gifQuery.isNotBlank()) sendSticker("scroll", gifQuery.trim())
                } else {
                    loadGifs(gifQuery.trim())
                }
            }
            KeyAction.Shift -> return false
            is KeyAction.Layer -> {
                // Letters/symbols keep the search going; anything else leaves it.
                if (action.target != KeyboardLayer.LETTERS && action.target != KeyboardLayer.SYMBOLS && action.target != KeyboardLayer.MORE_SYMBOLS) gifTyping = false
                return false
            }
            is KeyAction.Swipe -> decodeSwipe(action).firstOrNull()?.let { word ->
                val space = gifQuery.isNotEmpty() && !gifQuery.endsWith(' ')
                gifQuery = (gifQuery + (if (space) " " else "") + word).take(MAX_GIF_QUERY)
            }
            is KeyAction.MoveCursor, is KeyAction.Edit, is KeyAction.Emoji -> Unit
        }
        return true
    }

    /** The GIPHY key built in at compile time (CI secret GIPHY_API_KEY). */
    private fun gifKey(): String = BuildConfig.GIPHY_API_KEY

    /** Loads trending ("" query), a category or a search into the GIF panel. */
    private fun loadGifs(query: String) {
        val key = gifKey()
        gifJob?.cancel()
        if (key.isBlank()) {
            gif = GifUi(query = query, available = false)
            return
        }
        gif = GifUi(query = query, items = if (gif.query == query) gif.items else emptyList(), loading = true)
        gifJob = lifecycleScope.launch {
            gif = try {
                GifUi(query = query, items = gifs.load(key, query))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                gif.copy(loading = false, error = "Couldn't load GIFs. Check your connection.")
            }
        }
    }

    /** Sends a GIF as real content where the app accepts GIFs, otherwise as its link. */
    private fun sendGif(item: Gif) {
        lifecycleScope.launch {
            val info = currentInputEditorInfo ?: return@launch
            val accepts = EditorInfoCompat.getContentMimeTypes(info).any { ClipDescription.compareMimeTypes("image/gif", it) }
            if (!accepts) {
                currentInputConnection?.commitText(item.pageUrl, 1)
                return@launch
            }
            val file = try {
                gifs.download(item)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@CentiKeyboardService, "Couldn't download that GIF", Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (!commitGif(info, file, item.title, Uri.parse(item.pageUrl))) currentInputConnection?.commitText(item.pageUrl, 1)
        }
    }

    /** Hands a GIF file to the app as content. Returns false if it was refused. */
    private fun commitGif(info: EditorInfo, file: File, title: String, link: Uri?): Boolean {
        val ic = currentInputConnection ?: return false
        val uri = FileProvider.getUriForFile(this, "$packageName.gifs", file)
        val content = InputContentInfoCompat(uri, ClipDescription(title, arrayOf("image/gif")), link)
        val flags = if (Build.VERSION.SDK_INT >= 25) {
            InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        } else {
            grantUriPermission(info.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            0
        }
        return InputConnectionCompat.commitContent(ic, info, content, flags, null)
    }

    /** Makes a dot sticker as an animated GIF (in the theme's accent) and sends it. */
    private fun sendSticker(id: String, text: String) {
        lifecycleScope.launch {
            val info = currentInputEditorInfo ?: return@launch
            val accepts = EditorInfoCompat.getContentMimeTypes(info).any { ClipDescription.compareMimeTypes("image/gif", it) }
            if (!accepts) {
                Toast.makeText(this@CentiKeyboardService, "This app doesn't accept stickers here", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val accent = lastSettings.palette.accent
            val file = withContext(Dispatchers.Default) {
                val bytes = GifEncoder.encode(
                    DotStickers.SIZE,
                    DotStickers.SIZE,
                    DotStickers.frames(id, text),
                    DotStickers.palette(accent),
                    DotStickers.delay(id),
                )
                val dir = File(cacheDir, "gifs").apply { mkdirs() }
                val name = "dot_${id}_${Integer.toHexString(text.hashCode())}_${Integer.toHexString(accent)}.gif"
                File(dir, name).apply { writeBytes(bytes) }.also { gifs.trimCache(dir) }
            }
            if (!commitGif(info, file, "Dot sticker", null)) {
                Toast.makeText(this@CentiKeyboardService, "Couldn't send that sticker", Toast.LENGTH_SHORT).show()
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
    private fun rememberCurrentClip(fresh: Boolean = false) {
        val text = runCatching { clipboardManager.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull()
        if (text.isNullOrBlank()) return
        // Don't keep text the source app marked as sensitive (passwords, codes).
        val sensitive = Build.VERSION.SDK_INT >= 33 &&
            clipboardManager.primaryClipDescription?.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true
        if (sensitive) return
        clipboardHistory.remove(text)
        clipboardHistory.add(0, text)
        if (fresh) {
            clipActions = ClipSmarts.detect(text)
            clipActionsAtMs = SystemClock.uptimeMillis()
        }
        while (clipboardHistory.size > MAX_CLIPS) clipboardHistory.removeAt(clipboardHistory.lastIndex)
    }

    /** Replaces the typed `/command` with the chosen result (or the full command name). */
    private fun runCommand(option: CommandOption) {
        val ic = currentInputConnection ?: return
        val match = commandMatch ?: return
        ic.beginBatchEdit()
        ic.deleteSurroundingText(match.length, 0)
        ic.commitText(option.replacement, 1)
        ic.endBatchEdit()
        refresh(autoCaps = false)
    }

    private fun useClip(action: ClipAction) {
        val intent = when (action) {
            is ClipAction.Code -> {
                currentInputConnection?.commitText(action.code, 1)
                return
            }
            is ClipAction.Link -> Intent(Intent.ACTION_VIEW, Uri.parse(action.url))
            is ClipAction.Phone -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + action.number.filter { it.isDigit() || it == '+' }))
            is ClipAction.Email -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + action.address))
        }
        runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(this, "No app to open that", Toast.LENGTH_SHORT).show() }
    }

    override fun onComputeInsets(outInsets: InputMethodService.Insets) {
        super.onComputeInsets(outInsets)
        val bounds = floatBounds
        if (lastSettings.keyboardMode != KeyboardMode.FLOATING || bounds == null) return
        val height = window.window?.decorView?.height ?: return
        // The app keeps its full height; only the floating card takes touches.
        outInsets.contentTopInsets = height
        outInsets.visibleTopInsets = height
        outInsets.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt())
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
        /** Typed this often, a word that isn't in the list is no mistake. */
        private const val USUAL_WORD = 4
        private const val TEXT_WINDOW = 120
        private const val REFRESH_DELAY_MS = 20L
        private val CAPS_FLAGS = InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
            InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        private const val MAX_CLIPS = 20
        private const val CLIP_CHIPS_MS = 3 * 60_000L
        private const val MAX_GIF_QUERY = 60
        private const val MAX_DELETE = 400
        private const val VOICE_RESTART_MS = 250L
        private val PASSWORD_VARIATIONS = setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        )
    }
}
