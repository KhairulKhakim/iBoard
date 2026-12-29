package com.iboard.privacy

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputSecurityClassifierTest {

    @Test
    fun `password field disables prediction autocorrect learning and clipboard`() {
        val info = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val policy = InputSecurityClassifier.evaluate(
            editorInfo = info,
            incognitoModeEnabled = false,
            personalizedLearningEnabled = true
        )
        assertTrue(policy.isSensitiveField)
        assertFalse(policy.allowPrediction)
        assertFalse(policy.allowAutocorrect)
        assertFalse(policy.allowLearnedWords)
        assertFalse(policy.allowClipboardSuggestions)
    }

    @Test
    fun `incognito flag on editor disables learning while allowing local prediction`() {
        val info = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        val policy = InputSecurityClassifier.evaluate(
            editorInfo = info,
            incognitoModeEnabled = false,
            personalizedLearningEnabled = true
        )
        assertFalse(policy.isSensitiveField)
        assertTrue(policy.isNoPersonalizedLearning)
        assertTrue(policy.allowPrediction)
        assertFalse(policy.allowLearnedWords)
    }
}
