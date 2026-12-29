package com.iboard.privacy

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Classifies Android input fields for privacy and security enforcement.
 * Sensitive fields (passwords, PINs, OTPs, incognito requests) automatically disable
 * learning, prediction, clipboard suggestions, and history capture.
 */
data class FieldPrivacyPolicy(
    val isSensitiveField: Boolean,
    val isNoPersonalizedLearning: Boolean,
    val allowPrediction: Boolean,
    val allowAutocorrect: Boolean,
    val allowLearnedWords: Boolean,
    val allowClipboardSuggestions: Boolean
)

object InputSecurityClassifier {

    fun evaluate(
        editorInfo: EditorInfo?,
        incognitoModeEnabled: Boolean,
        personalizedLearningEnabled: Boolean
    ): FieldPrivacyPolicy {
        if (editorInfo == null) {
            return FieldPrivacyPolicy(
                isSensitiveField = false,
                isNoPersonalizedLearning = incognitoModeEnabled,
                allowPrediction = true,
                allowAutocorrect = true,
                allowLearnedWords = !incognitoModeEnabled && personalizedLearningEnabled,
                allowClipboardSuggestions = !incognitoModeEnabled
            )
        }

        val inputType = editorInfo.inputType
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val inputClass = inputType and InputType.TYPE_MASK_CLASS

        val isPasswordVariation = when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> {
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            }
            InputType.TYPE_CLASS_NUMBER -> {
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
            else -> false
        }

        val imeNoLearning =
            (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isSensitive = isPasswordVariation
        val noLearning = isSensitive || imeNoLearning || incognitoModeEnabled

        return FieldPrivacyPolicy(
            isSensitiveField = isSensitive,
            isNoPersonalizedLearning = noLearning,
            allowPrediction = !isSensitive,
            allowAutocorrect = !isSensitive,
            allowLearnedWords = !noLearning && personalizedLearningEnabled,
            allowClipboardSuggestions = !isSensitive && !incognitoModeEnabled
        )
    }
}
