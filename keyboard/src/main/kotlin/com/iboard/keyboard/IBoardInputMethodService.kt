package com.iboard.keyboard

import android.content.ClipDescription
import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.iboard.clipboard.ClipboardHistoryManager
import com.iboard.clipboard.ClipboardItem
import com.iboard.emoji.EmojiRepository
import com.iboard.emoji.LocalMediaCatalog
import com.iboard.emoji.RichMediaItem
import com.iboard.engine.EnterActionType
import com.iboard.engine.InputFieldClassifier
import com.iboard.engine.InputFieldConfig
import com.iboard.engine.InputFieldType
import com.iboard.engine.KeyAction
import com.iboard.engine.KeySpec
import com.iboard.engine.KeyboardLayouts
import com.iboard.engine.KeyboardMode
import com.iboard.engine.KeyboardStateMachine
import com.iboard.gesture.GestureTypingEngine
import com.iboard.gesture.KeyPoint
import com.iboard.privacy.FieldPrivacyPolicy
import com.iboard.privacy.InputSecurityClassifier
import com.iboard.privacy.PrivacyPreferences
import com.iboard.suggestion.PersonalizedDictionary
import com.iboard.suggestion.QuickTranslator
import com.iboard.suggestion.SuggestionEngine
import com.iboard.suggestion.SuggestionResult
import com.iboard.themes.KeyboardPalette
import com.iboard.themes.KeyboardPreferences
import com.iboard.themes.KeyboardSettingsRepository
import com.iboard.themes.ThemeMode
import com.iboard.themes.ThemeResolver
import com.iboard.themes.ToolbarAction
import com.iboard.ui.ActivePanel
import com.iboard.ui.EditCommand
import com.iboard.ui.IBoardRootView
import com.iboard.ui.KeyboardCanvasListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Real Android InputMethodService powering iBoard.
 * Separates IME lifecycle/InputConnection orchestration from layout state, predictions,
 * gestures, clipboard, emoji, theming, and privacy enforcement.
 */
class IBoardInputMethodService : InputMethodService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var settingsRepo: KeyboardSettingsRepository
    private lateinit var privacyPrefs: PrivacyPreferences
    private lateinit var personalizedDict: PersonalizedDictionary
    private lateinit var suggestionEngine: SuggestionEngine
    private lateinit var gestureEngine: GestureTypingEngine
    private lateinit var emojiRepo: EmojiRepository
    private lateinit var clipboardManager: ClipboardHistoryManager
    private lateinit var feedbackController: FeedbackController
    private lateinit var voiceController: VoiceInputController

    private val stateMachine = KeyboardStateMachine()

    private var rootView: IBoardRootView? = null
    private var currentPrefs: KeyboardPreferences = KeyboardPreferences()
    private var fieldConfig: InputFieldConfig = InputFieldClassifier.classify(null)
    private var privacyPolicy: FieldPrivacyPolicy = InputSecurityClassifier.evaluate(null, false, true)
    private var currentPalette: KeyboardPalette = ThemeResolver.resolve(currentPrefs, Configuration.UI_MODE_NIGHT_NO)

    private var activePanel: ActivePanel = ActivePanel.KEYBOARD_ONLY
    private var isPanelSearchActive: Boolean = false
    private var panelSearchQuery: String = ""
    private var recentMediaIds: List<String> = emptyList()

    private var composingWord = StringBuilder()
    private var lastCommittedSwipeLength: Int = 0
    private var currentSuggestions: List<SuggestionResult> = emptyList()
    private var suggestionJob: Job? = null
    private var gestureJob: Job? = null

    private var voiceStatusMessage: String = "Tap microphone to speak"
    private var voiceIsListening: Boolean = false

    override fun onCreate() {
        super.onCreate()
        settingsRepo = KeyboardSettingsRepository(this)
        privacyPrefs = PrivacyPreferences(this)
        personalizedDict = PersonalizedDictionary(this)
        suggestionEngine = SuggestionEngine(personalizedDict)
        gestureEngine = GestureTypingEngine(suggestionEngine)
        emojiRepo = EmojiRepository(this)
        clipboardManager = ClipboardHistoryManager(this, privacyPrefs).apply { startListening() }
        feedbackController = FeedbackController(this)
        voiceController = VoiceInputController(
            this,
            object : VoiceInputListener {
                override fun onVoiceStatusChanged(isListening: Boolean, message: String) {
                    voiceIsListening = isListening
                    voiceStatusMessage = message
                    if (activePanel == ActivePanel.VOICE) {
                        renderCurrentState()
                    }
                }

                override fun onVoiceResult(text: String, isFinal: Boolean) {
                    val ic = currentInputConnection ?: return
                    if (isFinal) {
                        commitPlainText(ic, "$text ", learnWord = false)
                    }
                }

                override fun onMicrophonePermissionRequired() {
                    openSettingsActivity(ACTION_REQUEST_MIC_PERMISSION)
                }
            }
        )

        currentPrefs = settingsRepo.preferences.value
        updatePalette()

        serviceScope.launch {
            settingsRepo.preferences.collectLatest { prefs ->
                currentPrefs = prefs
                updatePalette()
                renderCurrentState()
            }
        }
        serviceScope.launch {
            privacyPrefs.state.collectLatest {
                evaluatePrivacy(currentInputEditorInfo)
                renderCurrentState()
            }
        }
        serviceScope.launch {
            clipboardManager.items.collectLatest {
                if (activePanel == ActivePanel.CLIPBOARD) {
                    renderCurrentState()
                }
            }
        }
        serviceScope.launch {
            emojiRepo.recentEmojis.collectLatest {
                if (activePanel == ActivePanel.EMOJI_MEDIA) {
                    renderCurrentState()
                }
            }
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean {
        // Keep the underlying app visible in portrait like iOS; allow compact view in landscape too
        return false
    }

    override fun onCreateInputView(): View {
        val view = IBoardRootView(this)
        rootView = view
        wireRootViewListeners(view)
        renderCurrentState()
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        composingWord.clear()
        lastCommittedSwipeLength = 0
        fieldConfig = InputFieldClassifier.classify(attribute)
        evaluatePrivacy(attribute)

        val before = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onStartInput(fieldConfig, before, currentPrefs.autoCapitalizationEnabled)
        stateMachine.resetSpaceTapTimer()
        activePanel = ActivePanel.KEYBOARD_ONLY
        isPanelSearchActive = false
        panelSearchQuery = ""
        refreshSuggestionsAsync()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        updatePalette()
        clipboardManager.captureCurrentClip()
        clipboardManager.pruneExpired()
        renderCurrentState()
        refreshSuggestionsAsync()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        rootView?.canvasView?.dismissPopups()
        voiceController.stop()
        voiceIsListening = false
        composingWord.clear()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // If the user tapped elsewhere in the text field, reset composing buffer safely
        if (composingWord.isNotEmpty() && (candidatesStart == -1 || newSelStart != candidatesEnd)) {
            composingWord.clear()
            refreshSuggestionsAsync()
        }
        val before = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onCursorOrTextUpdated(fieldConfig, before, currentPrefs.autoCapitalizationEnabled)
        renderCurrentState()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        rootView?.canvasView?.dismissPopups()
        updatePalette(newConfig.uiMode)
        renderCurrentState()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // Hardware keyboard compatibility: pass physical events cleanly while closing popups
        if (event.deviceId > 0) {
            rootView?.canvasView?.dismissPopups()
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        super.onDestroy()
        clipboardManager.stopListening()
        voiceController.stop()
        serviceScope.cancel()
    }

    private fun wireRootViewListeners(view: IBoardRootView) {
        view.toolbarView.onActionClicked = { action ->
            handleToolbarAction(action)
        }

        view.suggestionBarView.onSuggestionClicked = { suggestion ->
            handleSuggestionSelected(suggestion)
        }

        view.emojiPanelView.onEmojiSelected = { emoji ->
            val ic = currentInputConnection
            if (ic != null) {
                finishComposingIfNeeded(ic)
                ic.commitText(emoji, 1)
            }
            emojiRepo.recordUsage(emoji)
        }

        view.emojiPanelView.onRichMediaSelected = { item ->
            commitRichMediaItem(item)
        }

        view.emojiPanelView.onBackToKeyboard = {
            activePanel = ActivePanel.KEYBOARD_ONLY
            isPanelSearchActive = false
            panelSearchQuery = ""
            renderCurrentState()
        }

        view.emojiPanelView.onBackspaceClicked = {
            currentInputConnection?.let { performBackspace(it) }
        }

        view.emojiPanelView.onSearchModeToggled = { enabled ->
            isPanelSearchActive = enabled
            if (!enabled) panelSearchQuery = ""
            renderCurrentState()
        }

        view.clipboardPanelView.onPasteItem = { item ->
            val ic = currentInputConnection
            if (ic != null) {
                finishComposingIfNeeded(ic)
                ic.commitText(item.text, 1)
            }
            activePanel = ActivePanel.KEYBOARD_ONLY
            isPanelSearchActive = false
            panelSearchQuery = ""
            renderCurrentState()
        }

        view.clipboardPanelView.onTogglePin = { id ->
            clipboardManager.togglePin(id)
            renderCurrentState()
        }

        view.clipboardPanelView.onDeleteItem = { id ->
            clipboardManager.deleteItem(id)
            renderCurrentState()
        }

        view.clipboardPanelView.onClearUnpinned = {
            clipboardManager.clearUnpinned()
            renderCurrentState()
        }

        view.clipboardPanelView.onSearchModeToggled = { enabled ->
            isPanelSearchActive = enabled
            if (!enabled) panelSearchQuery = ""
            renderCurrentState()
        }

        view.clipboardPanelView.onClosePanel = {
            activePanel = ActivePanel.KEYBOARD_ONLY
            isPanelSearchActive = false
            panelSearchQuery = ""
            renderCurrentState()
        }

        view.quickUtilityPanelView.onEditCommand = { cmd ->
            handleEditCommand(cmd)
        }

        view.quickUtilityPanelView.onInsertTranslation = { translated ->
            val ic = currentInputConnection
            if (ic != null) {
                if (composingWord.isNotEmpty()) {
                    ic.setComposingText(translated, 1)
                    ic.finishComposingText()
                    composingWord.clear()
                } else {
                    val selected = ic.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) {
                        ic.commitText(translated, 1)
                    } else {
                        val before = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
                        val phrase = extractLastPhrase(before)
                        if (phrase.isNotEmpty()) {
                            ic.deleteSurroundingText(phrase.length, 0)
                        }
                        ic.commitText(translated, 1)
                    }
                }
            }
            activePanel = ActivePanel.KEYBOARD_ONLY
            renderCurrentState()
        }

        view.quickUtilityPanelView.onVoiceToggle = {
            voiceController.toggleListening(currentPrefs.activeLanguage)
        }

        view.quickUtilityPanelView.onVoiceSwitchLanguage = {
            val nextLang = if (currentPrefs.activeLanguage == "id") "en" else "id"
            settingsRepo.setActiveLanguage(nextLang)
            if (voiceController.isCurrentlyListening()) {
                voiceController.start(nextLang)
            } else {
                renderCurrentState()
            }
        }

        view.quickUtilityPanelView.onClose = {
            voiceController.stop()
            voiceIsListening = false
            activePanel = ActivePanel.KEYBOARD_ONLY
            renderCurrentState()
        }

        view.canvasView.listener = object : KeyboardCanvasListener {
            override fun onKeyPressedFeedback(key: KeySpec) {
                feedbackController.performKeyFeedback(rootView?.canvasView, key, currentPrefs)
            }

            override fun onKeyAction(key: KeySpec) {
                handleCanvasKeyAction(key)
            }

            override fun onAlternateSelected(text: String) {
                handleCharacterText(text)
            }

            override fun onGestureCompleted(
                rawPath: List<KeyPoint>,
                keyCenters: Map<Char, KeyPoint>,
                keyUnitWidth: Float
            ) {
                handleGestureSwipe(rawPath, keyCenters, keyUnitWidth)
            }

            override fun onSpacebarCursorMove(deltaSteps: Int) {
                moveCursorBy(deltaSteps)
                feedbackController.performCursorTick(rootView?.canvasView, currentPrefs)
            }

            override fun onSpacebarCursorModeChanged(active: Boolean) {
                if (active) {
                    currentInputConnection?.let { finishComposingIfNeeded(it) }
                    feedbackController.performCursorTick(rootView?.canvasView, currentPrefs)
                }
            }

            override fun onSwipeDeleteWord() {
                currentInputConnection?.let { deletePreviousWord(it) }
                feedbackController.performCursorTick(rootView?.canvasView, currentPrefs)
            }
        }
    }

    private fun handleToolbarAction(action: ToolbarAction) {
        when (action) {
            ToolbarAction.EMOJI -> {
                voiceController.stop()
                isPanelSearchActive = false
                panelSearchQuery = ""
                activePanel = if (activePanel == ActivePanel.EMOJI_MEDIA) {
                    ActivePanel.KEYBOARD_ONLY
                } else {
                    ActivePanel.EMOJI_MEDIA
                }
                renderCurrentState()
            }
            ToolbarAction.CLIPBOARD -> {
                voiceController.stop()
                isPanelSearchActive = false
                panelSearchQuery = ""
                clipboardManager.captureCurrentClip()
                clipboardManager.pruneExpired()
                activePanel = if (activePanel == ActivePanel.CLIPBOARD) {
                    ActivePanel.KEYBOARD_ONLY
                } else {
                    ActivePanel.CLIPBOARD
                }
                renderCurrentState()
            }
            ToolbarAction.VOICE -> {
                isPanelSearchActive = false
                if (activePanel == ActivePanel.VOICE) {
                    voiceController.stop()
                    voiceIsListening = false
                    activePanel = ActivePanel.KEYBOARD_ONLY
                    renderCurrentState()
                } else {
                    activePanel = ActivePanel.VOICE
                    voiceStatusMessage = "Listening…"
                    renderCurrentState()
                    voiceController.start(currentPrefs.activeLanguage)
                }
            }
            ToolbarAction.TRANSLATE -> {
                voiceController.stop()
                isPanelSearchActive = false
                activePanel = if (activePanel == ActivePanel.TRANSLATE) {
                    ActivePanel.KEYBOARD_ONLY
                } else {
                    ActivePanel.TRANSLATE
                }
                renderCurrentState()
            }
            ToolbarAction.CURSOR_EDIT -> {
                voiceController.stop()
                isPanelSearchActive = false
                activePanel = if (activePanel == ActivePanel.EDIT_TOOLS) {
                    ActivePanel.KEYBOARD_ONLY
                } else {
                    ActivePanel.EDIT_TOOLS
                }
                renderCurrentState()
            }
            ToolbarAction.THEME -> {
                val nextMode = when (currentPrefs.themeMode) {
                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                    ThemeMode.LIGHT -> ThemeMode.DARK
                    ThemeMode.DARK -> ThemeMode.SYSTEM
                    ThemeMode.CUSTOM -> ThemeMode.LIGHT
                }
                settingsRepo.setThemeMode(nextMode)
            }
            ToolbarAction.SETTINGS -> {
                openSettingsActivity(null)
            }
        }
    }

    private fun handleCanvasKeyAction(key: KeySpec) {
        // Intercept typing when filtering inside Emoji or Clipboard search mode
        if (isPanelSearchActive &&
            (activePanel == ActivePanel.EMOJI_MEDIA || activePanel == ActivePanel.CLIPBOARD)
        ) {
            when (val act = key.action) {
                is KeyAction.Character -> {
                    panelSearchQuery += act.char.lowercase()
                    renderCurrentState()
                    return
                }
                is KeyAction.Backspace -> {
                    if (panelSearchQuery.isNotEmpty()) {
                        panelSearchQuery = panelSearchQuery.dropLast(1)
                        renderCurrentState()
                    }
                    return
                }
                is KeyAction.Space -> {
                    panelSearchQuery += " "
                    renderCurrentState()
                    return
                }
                is KeyAction.Enter -> {
                    isPanelSearchActive = false
                    renderCurrentState()
                    return
                }
                else -> Unit
            }
        }

        val ic = currentInputConnection ?: return

        when (val action = key.action) {
            is KeyAction.Character -> handleCharacterText(action.char)
            is KeyAction.TextSnippet -> {
                lastCommittedSwipeLength = 0
                finishComposingIfNeeded(ic)
                ic.commitText(action.text, 1)
                refreshSuggestionsAsync()
            }
            is KeyAction.Shift -> {
                stateMachine.onShiftTap()
                renderCurrentState()
            }
            is KeyAction.Backspace -> performBackspace(ic)
            is KeyAction.Space -> handleSpace(ic)
            is KeyAction.Enter -> handleEnter(ic)
            is KeyAction.SwitchMode -> {
                val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
                stateMachine.onModeSwitch(
                    action.targetMode,
                    fieldConfig,
                    before,
                    currentPrefs.autoCapitalizationEnabled
                )
                renderCurrentState()
            }
            is KeyAction.SwitchLanguage -> {
                val next = if (currentPrefs.activeLanguage == "id") "en" else "id"
                settingsRepo.setActiveLanguage(next)
                refreshSuggestionsAsync()
            }
            is KeyAction.OpenEmoji -> handleToolbarAction(ToolbarAction.EMOJI)
            is KeyAction.VoiceInput -> handleToolbarAction(ToolbarAction.VOICE)
        }
    }

    private fun handleCharacterText(text: String) {
        val ic = currentInputConnection ?: return
        lastCommittedSwipeLength = 0

        if (text.length == 1 && (text[0].isLetter() || text[0] == '\'')) {
            if (privacyPolicy.allowPrediction && fieldConfig.fieldType != InputFieldType.EMAIL &&
                fieldConfig.fieldType != InputFieldType.URL
            ) {
                composingWord.append(text)
                ic.setComposingText(composingWord.toString(), 1)
            } else {
                ic.commitText(text, 1)
            }
        } else {
            val beforeRaw = ic.getTextBeforeCursor(12, 0)?.toString().orEmpty()
            // Autocorrect before punctuation if composing
            commitComposingWithOptionalAutocorrect(ic)

            val beforeAfter = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()
            if (stateMachine.shouldTrimSpaceBeforePunctuation(
                    text,
                    beforeAfter.ifEmpty { beforeRaw },
                    currentPrefs.smartPunctuationEnabled
                )
            ) {
                ic.deleteSurroundingText(1, 0)
            }
            ic.commitText(text, 1)
        }

        val beforeAfter = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onCharacterCommitted(
            char = text,
            config = fieldConfig,
            textBeforeCursorAfterCommit = beforeAfter,
            autoCapEnabled = currentPrefs.autoCapitalizationEnabled
        )
        renderCurrentState()
        refreshSuggestionsAsync()
    }

    private fun handleSpace(ic: InputConnection) {
        lastCommittedSwipeLength = 0
        val hadComposing = composingWord.isNotEmpty()
        commitComposingWithOptionalAutocorrect(ic)

        val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        if (!hadComposing && stateMachine.shouldInsertDoubleSpacePeriod(
                nowMs = System.currentTimeMillis(),
                textBeforeCursor = before,
                doubleSpaceEnabled = currentPrefs.doubleSpacePeriodEnabled
            )
        ) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(". ", 1)
        } else {
            ic.commitText(" ", 1)
        }

        val after = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onCharacterCommitted(" ", fieldConfig, after, currentPrefs.autoCapitalizationEnabled)
        renderCurrentState()
        refreshSuggestionsAsync()
    }

    private fun handleEnter(ic: InputConnection) {
        lastCommittedSwipeLength = 0
        commitComposingWithOptionalAutocorrect(ic)
        stateMachine.resetSpaceTapTimer()

        val actionId = when (fieldConfig.enterAction) {
            EnterActionType.SEARCH -> EditorInfo.IME_ACTION_SEARCH
            EnterActionType.GO -> EditorInfo.IME_ACTION_GO
            EnterActionType.SEND -> EditorInfo.IME_ACTION_SEND
            EnterActionType.NEXT -> EditorInfo.IME_ACTION_NEXT
            EnterActionType.DONE -> EditorInfo.IME_ACTION_DONE
            EnterActionType.RETURN -> EditorInfo.IME_ACTION_NONE
        }

        if (actionId != EditorInfo.IME_ACTION_NONE &&
            fieldConfig.fieldType != InputFieldType.MULTILINE
        ) {
            val handled = ic.performEditorAction(actionId)
            if (!handled) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        } else {
            ic.commitText("\n", 1)
        }

        val after = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onCharacterCommitted("\n", fieldConfig, after, currentPrefs.autoCapitalizationEnabled)
        renderCurrentState()
        refreshSuggestionsAsync()
    }

    private fun performBackspace(ic: InputConnection) {
        stateMachine.resetSpaceTapTimer()
        if (composingWord.isNotEmpty()) {
            composingWord.deleteCharAt(composingWord.length - 1)
            if (composingWord.isEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.setComposingText(composingWord.toString(), 1)
            }
        } else {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                val before = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()
                if (before.isNotEmpty()) {
                    // Delete full grapheme cluster / surrogate pair (e.g., emojis) safely
                    val lastCpLen = Character.charCount(before.codePointBefore(before.length))
                    ic.deleteSurroundingText(lastCpLen, 0)
                } else {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
                }
            }
        }

        lastCommittedSwipeLength = 0
        val after = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onCursorOrTextUpdated(fieldConfig, after, currentPrefs.autoCapitalizationEnabled)
        renderCurrentState()
        refreshSuggestionsAsync()
    }

    private fun deletePreviousWord(ic: InputConnection) {
        if (composingWord.isNotEmpty()) {
            composingWord.clear()
            ic.commitText("", 1)
            refreshSuggestionsAsync()
            return
        }
        val before = ic.getTextBeforeCursor(48, 0)?.toString().orEmpty()
        if (before.isEmpty()) return

        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = before.length - idx
        if (deleteCount > 0) {
            ic.deleteSurroundingText(deleteCount, 0)
        }
        val after = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onCursorOrTextUpdated(fieldConfig, after, currentPrefs.autoCapitalizationEnabled)
        renderCurrentState()
        refreshSuggestionsAsync()
    }

    private fun handleSuggestionSelected(suggestion: SuggestionResult) {
        val ic = currentInputConnection ?: return
        if (suggestion.isEmoji) {
            finishComposingIfNeeded(ic)
            ic.commitText(" ${suggestion.text}", 1)
            emojiRepo.recordUsage(suggestion.text)
            refreshSuggestionsAsync()
            return
        }

        if (composingWord.isNotEmpty()) {
            ic.setComposingText("${suggestion.text} ", 1)
            ic.finishComposingText()
            composingWord.clear()
        } else if (lastCommittedSwipeLength > 0) {
            ic.deleteSurroundingText(lastCommittedSwipeLength, 0)
            val committed = "${suggestion.text} "
            ic.commitText(committed, 1)
            lastCommittedSwipeLength = committed.length
        } else {
            ic.commitText("${suggestion.text} ", 1)
        }

        if (privacyPolicy.allowLearnedWords) {
            personalizedDict.learnWord(suggestion.text)
        }
        val after = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        stateMachine.onCharacterCommitted(" ", fieldConfig, after, currentPrefs.autoCapitalizationEnabled)
        renderCurrentState()
        refreshSuggestionsAsync()
    }

    private fun handleGestureSwipe(
        rawPath: List<KeyPoint>,
        keyCenters: Map<Char, KeyPoint>,
        keyUnitWidth: Float
    ) {
        if (!privacyPolicy.allowPrediction) return
        gestureJob?.cancel()
        gestureJob = serviceScope.launch {
            val candidates = withContext(Dispatchers.Default) {
                gestureEngine.decodeGesture(
                    rawPath = rawPath,
                    keyCenters = keyCenters,
                    keyUnitWidth = keyUnitWidth,
                    activeLanguage = currentPrefs.activeLanguage,
                    multilingualEnabled = currentPrefs.multilingualEnabled
                )
            }
            val top = candidates.firstOrNull() ?: return@launch
            val ic = currentInputConnection ?: return@launch
            finishComposingIfNeeded(ic)

            val formatted = when (stateMachine.shiftState) {
                com.iboard.engine.ShiftState.CAPS_LOCK -> top.uppercase()
                com.iboard.engine.ShiftState.ON -> top.replaceFirstChar { it.uppercase() }
                com.iboard.engine.ShiftState.OFF -> top
            }
            val textToCommit = "$formatted "
            ic.commitText(textToCommit, 1)
            lastCommittedSwipeLength = textToCommit.length

            if (privacyPolicy.allowLearnedWords) {
                personalizedDict.learnWord(formatted)
            }
            currentSuggestions = candidates.mapIndexed { index, w ->
                val c = when (stateMachine.shiftState) {
                    com.iboard.engine.ShiftState.CAPS_LOCK -> w.uppercase()
                    com.iboard.engine.ShiftState.ON -> w.replaceFirstChar { it.uppercase() }
                    com.iboard.engine.ShiftState.OFF -> w
                }
                SuggestionResult(c, isAutocorrectCandidate = index == 0)
            }
            val after = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
            stateMachine.onCharacterCommitted(" ", fieldConfig, after, currentPrefs.autoCapitalizationEnabled)
            renderCurrentState()
        }
    }

    private fun commitComposingWithOptionalAutocorrect(ic: InputConnection) {
        if (composingWord.isEmpty()) return
        val rawWord = composingWord.toString()
        val replacement = if (currentPrefs.autocorrectEnabled && privacyPolicy.allowAutocorrect) {
            suggestionEngine.findAutocorrectReplacement(
                word = rawWord,
                activeLanguage = currentPrefs.activeLanguage,
                multilingualEnabled = currentPrefs.multilingualEnabled
            )
        } else null

        val finalWord = replacement ?: rawWord
        ic.setComposingText(finalWord, 1)
        ic.finishComposingText()
        composingWord.clear()

        if (privacyPolicy.allowLearnedWords) {
            personalizedDict.learnWord(finalWord)
        }
    }

    private fun finishComposingIfNeeded(ic: InputConnection) {
        if (composingWord.isNotEmpty()) {
            ic.finishComposingText()
            composingWord.clear()
        }
    }

    private fun commitPlainText(ic: InputConnection, text: String, learnWord: Boolean) {
        finishComposingIfNeeded(ic)
        ic.commitText(text, 1)
        if (learnWord && privacyPolicy.allowLearnedWords) {
            personalizedDict.learnWord(text.trim())
        }
    }

    private fun commitRichMediaItem(item: RichMediaItem) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo
        recentMediaIds = (listOf(item.id) + recentMediaIds.filterNot { it == item.id }).take(12)

        val mimeTypes = if (editorInfo != null) {
            EditorInfoCompat.getContentMimeTypes(editorInfo)
        } else emptyArray()

        val supportsPng = mimeTypes.any { ClipDescription.compareMimeTypes(it, "image/png") }

        if (supportsPng && editorInfo != null) {
            val file = LocalMediaCatalog.renderStickerPng(this, item)
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
            val contentInfo = InputContentInfoCompat(
                uri,
                ClipDescription(item.title, arrayOf("image/png")),
                null
            )
            val flags = InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
            val committed = InputConnectionCompat.commitContent(ic, editorInfo, contentInfo, flags, null)
            if (committed) {
                renderCurrentState()
                return
            }
        }

        // Clean fallback for standard text fields
        finishComposingIfNeeded(ic)
        ic.commitText(item.fallbackText, 1)
        renderCurrentState()
    }

    private fun moveCursorBy(delta: Int) {
        val ic = currentInputConnection ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        if (extracted != null && extracted.selectionStart >= 0) {
            val target = (extracted.selectionStart + delta).coerceIn(0, extracted.text.length)
            ic.setSelection(target, target)
            return
        }
        val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        repeat(kotlin.math.abs(delta).coerceAtMost(10)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun handleEditCommand(cmd: EditCommand) {
        val ic = currentInputConnection ?: return
        when (cmd) {
            EditCommand.MOVE_LEFT -> moveCursorBy(-1)
            EditCommand.MOVE_RIGHT -> moveCursorBy(1)
            EditCommand.MOVE_UP -> {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP))
            }
            EditCommand.MOVE_DOWN -> {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN))
            }
            EditCommand.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            EditCommand.COPY -> ic.performContextMenuAction(android.R.id.copy)
            EditCommand.CUT -> ic.performContextMenuAction(android.R.id.cut)
            EditCommand.PASTE -> ic.performContextMenuAction(android.R.id.paste)
        }
    }

    private fun refreshSuggestionsAsync() {
        if (!privacyPolicy.allowPrediction || !currentPrefs.suggestionBarEnabled) {
            currentSuggestions = emptyList()
            renderCurrentState()
            return
        }

        val current = composingWord.toString()
        val before = currentInputConnection?.getTextBeforeCursor(48, 0)?.toString().orEmpty()
        val prevWord = extractPreviousWord(before, current)
        val lang = currentPrefs.activeLanguage
        val multi = currentPrefs.multilingualEnabled
        val autocorrect = currentPrefs.autocorrectEnabled

        suggestionJob?.cancel()
        suggestionJob = serviceScope.launch {
            val hits = withContext(Dispatchers.Default) {
                suggestionEngine.suggest(
                    currentWord = current,
                    previousWord = prevWord,
                    activeLanguage = lang,
                    multilingualEnabled = multi,
                    autocorrectEnabled = autocorrect
                )
            }
            currentSuggestions = hits
            renderCurrentState()
        }
    }

    private fun extractPreviousWord(before: String, currentComposing: String): String? {
        val withoutCurrent = if (currentComposing.isNotEmpty() && before.endsWith(currentComposing)) {
            before.dropLast(currentComposing.length)
        } else {
            before
        }
        val trimmed = withoutCurrent.trimEnd()
        if (trimmed.isEmpty()) return null
        val idx = trimmed.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
        val word = if (idx >= 0) trimmed.substring(idx + 1) else trimmed
        return word.trim('.', ',', '!', '?', ';', ':').ifEmpty { null }
    }

    private fun extractLastPhrase(before: String): String {
        val trimmed = before.trimEnd()
        if (trimmed.isEmpty()) return ""
        val sentenceIdx = trimmed.lastIndexOfAny(charArrayOf('\n', '.', '!', '?'))
        return if (sentenceIdx >= 0) trimmed.substring(sentenceIdx + 1).trim() else trimmed.takeLast(32).trim()
    }

    private fun evaluatePrivacy(editorInfo: EditorInfo?) {
        val pState = privacyPrefs.state.value
        privacyPolicy = InputSecurityClassifier.evaluate(
            editorInfo = editorInfo,
            incognitoModeEnabled = pState.incognitoMode,
            personalizedLearningEnabled = pState.personalizedDictionaryEnabled
        )
        clipboardManager.isSensitiveInputActive = privacyPolicy.isSensitiveField
    }

    private fun updatePalette(uiMode: Int = resources.configuration.uiMode) {
        currentPalette = ThemeResolver.resolve(currentPrefs, uiMode)
    }

    private fun renderCurrentState() {
        val view = rootView ?: return
        val layout = KeyboardLayouts.buildLayout(
            mode = stateMachine.mode,
            shiftState = stateMachine.shiftState,
            fieldConfig = fieldConfig,
            activeLanguage = currentPrefs.activeLanguage,
            showNumberRow = currentPrefs.showNumberRow
        )

        view.renderShell(
            activePanel = activePanel,
            isPanelSearchActive = isPanelSearchActive,
            prefs = currentPrefs,
            palette = currentPalette,
            isIncognito = privacyPrefs.state.value.incognitoMode,
            isSensitiveField = privacyPolicy.isSensitiveField,
            suggestions = currentSuggestions,
            layout = layout,
            shiftState = stateMachine.shiftState
        )

        when (activePanel) {
            ActivePanel.EMOJI_MEDIA -> {
                view.emojiPanelView.update(
                    palette = currentPalette,
                    recentEmojis = emojiRepo.recentEmojis.value,
                    recentMediaIds = recentMediaIds,
                    searchQuery = panelSearchQuery,
                    isSearchActive = isPanelSearchActive
                )
            }
            ActivePanel.CLIPBOARD -> {
                view.renderClipboard(
                    items = clipboardManager.search(panelSearchQuery),
                    palette = currentPalette,
                    clipboardEnabled = privacyPrefs.state.value.clipboardHistoryEnabled &&
                        !privacyPolicy.isSensitiveField,
                    searchQuery = panelSearchQuery,
                    isSearchActive = isPanelSearchActive
                )
            }
            ActivePanel.EDIT_TOOLS -> {
                view.quickUtilityPanelView.showTextEditTools(currentPalette)
            }
            ActivePanel.TRANSLATE -> {
                val ic = currentInputConnection
                val selected = ic?.getSelectedText(0)?.toString().orEmpty()
                val source = when {
                    selected.isNotBlank() -> selected
                    composingWord.isNotEmpty() -> composingWord.toString()
                    else -> extractLastPhrase(ic?.getTextBeforeCursor(48, 0)?.toString().orEmpty())
                }
                val fromLang = currentPrefs.activeLanguage
                val toLang = if (fromLang == "id") "en" else "id"
                val translated = QuickTranslator.translate(source, fromLang, toLang)
                view.quickUtilityPanelView.showTranslateHelper(
                    palette = currentPalette,
                    sourceText = source,
                    translatedText = translated,
                    directionLabel = "${fromLang.uppercase()} → ${toLang.uppercase()}"
                )
            }
            ActivePanel.VOICE -> {
                view.quickUtilityPanelView.showVoiceOverlay(
                    palette = currentPalette,
                    isListening = voiceIsListening,
                    languageCode = currentPrefs.activeLanguage,
                    statusText = voiceStatusMessage
                )
            }
            ActivePanel.KEYBOARD_ONLY -> Unit
        }
    }

    private fun openSettingsActivity(extraAction: String?) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (extraAction != null) putExtra(EXTRA_ACTION, extraAction)
        } ?: return
        startActivity(launchIntent)
    }

    companion object {
        const val EXTRA_ACTION = "iboard_extra_action"
        const val ACTION_REQUEST_MIC_PERMISSION = "request_mic_permission"
    }
}
