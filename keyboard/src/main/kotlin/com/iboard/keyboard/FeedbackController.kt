package com.iboard.keyboard

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.iboard.engine.KeyAction
import com.iboard.engine.KeySpec
import com.iboard.themes.KeyboardPreferences

class FeedbackController(context: Context) {

    private val audioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun performKeyFeedback(view: View?, key: KeySpec, prefs: KeyboardPreferences) {
        if (prefs.hapticFeedbackEnabled && view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (prefs.soundFeedbackEnabled) {
            val fx = when (key.action) {
                is KeyAction.Backspace -> AudioManager.FX_KEYPRESS_DELETE
                is KeyAction.Space -> AudioManager.FX_KEYPRESS_SPACEBAR
                is KeyAction.Enter -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            audioManager.playSoundEffect(fx, 0.55f)
        }
    }

    fun performCursorTick(view: View?, prefs: KeyboardPreferences) {
        if (prefs.hapticFeedbackEnabled && view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
        }
    }
}
