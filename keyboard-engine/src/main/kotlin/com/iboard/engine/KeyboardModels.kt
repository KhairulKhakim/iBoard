package com.iboard.engine

enum class KeyboardMode {
    ALPHA,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMERIC,
    PHONE
}

enum class ShiftState {
    OFF,
    ON,
    CAPS_LOCK
}

enum class InputFieldType {
    STANDARD,
    EMAIL,
    URL,
    PASSWORD,
    NUMBER,
    PHONE,
    SEARCH,
    MULTILINE
}

enum class EnterActionType {
    RETURN,
    SEARCH,
    GO,
    SEND,
    NEXT,
    DONE
}

enum class KeyStyle {
    NORMAL,
    SPECIAL,
    ACTION,
    SPACE
}

sealed class KeyAction {
    data class Character(val char: String) : KeyAction()
    data class TextSnippet(val text: String) : KeyAction()
    data object Shift : KeyAction()
    data object Backspace : KeyAction()
    data object Space : KeyAction()
    data object Enter : KeyAction()
    data class SwitchMode(val targetMode: KeyboardMode) : KeyAction()
    data object SwitchLanguage : KeyAction()
    data object OpenEmoji : KeyAction()
    data object VoiceInput : KeyAction()
}

data class KeySpec(
    val id: String,
    val label: String,
    val subLabel: String? = null,
    val action: KeyAction,
    val widthWeight: Float = 1.0f,
    val style: KeyStyle = KeyStyle.NORMAL,
    val longPressAlternates: List<String> = emptyList(),
    val isSpacer: Boolean = false,
    val supportsPopup: Boolean = true,
    val repeatable: Boolean = false
)

data class KeyboardRow(
    val keys: List<KeySpec>
)

data class KeyboardLayout(
    val mode: KeyboardMode,
    val rows: List<KeyboardRow>,
    val totalUnitsPerRow: Float = 10f
)

data class InputFieldConfig(
    val fieldType: InputFieldType,
    val enterAction: EnterActionType,
    val enterLabel: String,
    val initialMode: KeyboardMode,
    val autoCapSentences: Boolean,
    val autoCapWords: Boolean,
    val autoCapAll: Boolean
)
