package com.iboard.engine

/**
 * Coordinates Shift/CapsLock state transitions, double-tap Shift -> Caps Lock,
 * auto-capitalization, double-space period insertion, and smart punctuation.
 */
class KeyboardStateMachine {

    var mode: KeyboardMode = KeyboardMode.ALPHA
        private set

    var shiftState: ShiftState = ShiftState.OFF
        private set

    private var lastShiftTapTimeMs: Long = 0L
    private var lastSpaceTapTimeMs: Long = 0L
    private var manualShiftOverride: Boolean = false

    fun onStartInput(config: InputFieldConfig, textBeforeCursor: String, autoCapEnabled: Boolean) {
        mode = config.initialMode
        manualShiftOverride = false
        shiftState = computeAutoShift(config, textBeforeCursor, autoCapEnabled)
    }

    fun onShiftTap(nowMs: Long = System.currentTimeMillis()): ShiftState {
        val isDoubleTap = (nowMs - lastShiftTapTimeMs) <= DOUBLE_TAP_WINDOW_MS
        lastShiftTapTimeMs = nowMs
        manualShiftOverride = true

        shiftState = when {
            shiftState == ShiftState.CAPS_LOCK -> ShiftState.OFF
            shiftState == ShiftState.ON && isDoubleTap -> ShiftState.CAPS_LOCK
            shiftState == ShiftState.ON -> ShiftState.OFF
            else -> ShiftState.ON
        }
        return shiftState
    }

    fun onCharacterCommitted(
        char: String,
        config: InputFieldConfig,
        textBeforeCursorAfterCommit: String,
        autoCapEnabled: Boolean
    ) {
        manualShiftOverride = false
        if (shiftState == ShiftState.CAPS_LOCK) return

        shiftState = if (char.all { it.isLetter() } && shiftState == ShiftState.ON) {
            if (config.autoCapAll) ShiftState.ON else ShiftState.OFF
        } else {
            computeAutoShift(config, textBeforeCursorAfterCommit, autoCapEnabled)
        }
    }

    fun onModeSwitch(target: KeyboardMode, config: InputFieldConfig, textBeforeCursor: String, autoCapEnabled: Boolean) {
        mode = target
        if (target == KeyboardMode.ALPHA && shiftState != ShiftState.CAPS_LOCK && !manualShiftOverride) {
            shiftState = computeAutoShift(config, textBeforeCursor, autoCapEnabled)
        }
    }

    fun onCursorOrTextUpdated(
        config: InputFieldConfig,
        textBeforeCursor: String,
        autoCapEnabled: Boolean
    ) {
        if (mode != KeyboardMode.ALPHA) return
        if (shiftState == ShiftState.CAPS_LOCK || manualShiftOverride) return
        shiftState = computeAutoShift(config, textBeforeCursor, autoCapEnabled)
    }

    /**
     * Checks if a space press qualifies for iOS/Gboard double-space-to-period replacement.
     * Returns true if textBeforeCursor ends with a word character followed by a single space
     * and the tap happened within [DOUBLE_SPACE_WINDOW_MS].
     */
    fun shouldInsertDoubleSpacePeriod(
        nowMs: Long,
        textBeforeCursor: String,
        doubleSpaceEnabled: Boolean
    ): Boolean {
        val elapsed = nowMs - lastSpaceTapTimeMs
        lastSpaceTapTimeMs = nowMs
        if (!doubleSpaceEnabled || elapsed > DOUBLE_SPACE_WINDOW_MS) return false
        if (textBeforeCursor.length < 2) return false
        val last = textBeforeCursor.last()
        val prev = textBeforeCursor[textBeforeCursor.length - 2]
        return last == ' ' && prev.isLetterOrDigit()
    }

    fun resetSpaceTapTimer() {
        lastSpaceTapTimeMs = 0L
    }

    /**
     * Applies smart punctuation spacing (e.g. trims trailing space before `. , ? ! : ;`
     * when inserted immediately after an auto-spaced word).
     */
    fun shouldTrimSpaceBeforePunctuation(
        punctuation: String,
        textBeforeCursor: String,
        smartPunctuationEnabled: Boolean
    ): Boolean {
        if (!smartPunctuationEnabled) return false
        if (punctuation !in SMART_PUNCTUATION_CHARS) return false
        if (textBeforeCursor.length < 2) return false
        return textBeforeCursor.last() == ' ' && textBeforeCursor[textBeforeCursor.length - 2].isLetterOrDigit()
    }

    private fun computeAutoShift(
        config: InputFieldConfig,
        textBeforeCursor: String,
        autoCapEnabled: Boolean
    ): ShiftState {
        if (config.autoCapAll) return ShiftState.CAPS_LOCK
        if (!autoCapEnabled) return ShiftState.OFF
        if (config.fieldType == InputFieldType.PASSWORD ||
            config.fieldType == InputFieldType.EMAIL ||
            config.fieldType == InputFieldType.URL
        ) {
            return ShiftState.OFF
        }

        if (config.autoCapWords) {
            if (textBeforeCursor.isEmpty() || textBeforeCursor.last().isWhitespace()) {
                return ShiftState.ON
            }
        }

        if (config.autoCapSentences) {
            if (textBeforeCursor.isEmpty()) return ShiftState.ON
            val trimmed = textBeforeCursor.trimEnd { it == ' ' || it == '\t' }
            if (trimmed.isEmpty()) return ShiftState.ON
            val lastNonSpace = trimmed.last()
            val hasTrailingWhitespace = textBeforeCursor.length > trimmed.length
            if (lastNonSpace == '\n') return ShiftState.ON
            if (hasTrailingWhitespace && (lastNonSpace == '.' || lastNonSpace == '!' || lastNonSpace == '?')) {
                return ShiftState.ON
            }
        }
        return ShiftState.OFF
    }

    companion object {
        private const val DOUBLE_TAP_WINDOW_MS = 400L
        private const val DOUBLE_SPACE_WINDOW_MS = 550L
        private val SMART_PUNCTUATION_CHARS = setOf(".", ",", "?", "!", ";", ":")
    }
}
