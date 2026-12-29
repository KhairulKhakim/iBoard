package com.iboard.engine

import android.text.InputType
import android.view.inputmethod.EditorInfo

object InputFieldClassifier {

    fun classify(editorInfo: EditorInfo?): InputFieldConfig {
        if (editorInfo == null) {
            return InputFieldConfig(
                fieldType = InputFieldType.STANDARD,
                enterAction = EnterActionType.RETURN,
                enterLabel = "return",
                initialMode = KeyboardMode.ALPHA,
                autoCapSentences = true,
                autoCapWords = false,
                autoCapAll = false
            )
        }

        val inputType = editorInfo.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val fieldType = when (inputClass) {
            InputType.TYPE_CLASS_PHONE -> InputFieldType.PHONE
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_DATETIME -> InputFieldType.NUMBER
            InputType.TYPE_CLASS_TEXT -> when (variation) {
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> InputFieldType.EMAIL
                InputType.TYPE_TEXT_VARIATION_URI -> InputFieldType.URL
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD -> InputFieldType.PASSWORD
                InputType.TYPE_TEXT_VARIATION_SHORT_MESSAGE,
                InputType.TYPE_TEXT_VARIATION_LONG_MESSAGE -> InputFieldType.MULTILINE
                else -> {
                    val imeAction = editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
                    if (imeAction == EditorInfo.IME_ACTION_SEARCH) {
                        InputFieldType.SEARCH
                    } else if ((inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) {
                        InputFieldType.MULTILINE
                    } else {
                        InputFieldType.STANDARD
                    }
                }
            }
            else -> InputFieldType.STANDARD
        }

        val initialMode = when (fieldType) {
            InputFieldType.PHONE -> KeyboardMode.PHONE
            InputFieldType.NUMBER -> KeyboardMode.NUMERIC
            else -> KeyboardMode.ALPHA
        }

        val imeAction = editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
        val isNoEnterAction = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val enterAction = if (isNoEnterAction) {
            EnterActionType.RETURN
        } else {
            when (imeAction) {
                EditorInfo.IME_ACTION_SEARCH -> EnterActionType.SEARCH
                EditorInfo.IME_ACTION_GO -> EnterActionType.GO
                EditorInfo.IME_ACTION_SEND -> EnterActionType.SEND
                EditorInfo.IME_ACTION_NEXT -> EnterActionType.NEXT
                EditorInfo.IME_ACTION_DONE -> EnterActionType.DONE
                else -> EnterActionType.RETURN
            }
        }

        val enterLabel = when (enterAction) {
            EnterActionType.SEARCH -> "search"
            EnterActionType.GO -> "go"
            EnterActionType.SEND -> "send"
            EnterActionType.NEXT -> "next"
            EnterActionType.DONE -> "done"
            EnterActionType.RETURN -> "return"
        }

        val disableAutoCap = fieldType == InputFieldType.PASSWORD ||
            fieldType == InputFieldType.EMAIL ||
            fieldType == InputFieldType.URL

        val autoCapAll = !disableAutoCap && (inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0
        val autoCapWords = !disableAutoCap && (inputType and InputType.TYPE_TEXT_FLAG_CAP_WORDS) != 0
        val autoCapSentences = !disableAutoCap &&
            ((inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0 ||
                fieldType == InputFieldType.STANDARD ||
                fieldType == InputFieldType.MULTILINE ||
                fieldType == InputFieldType.SEARCH)

        return InputFieldConfig(
            fieldType = fieldType,
            enterAction = enterAction,
            enterLabel = enterLabel,
            initialMode = initialMode,
            autoCapSentences = autoCapSentences,
            autoCapWords = autoCapWords,
            autoCapAll = autoCapAll
        )
    }
}
