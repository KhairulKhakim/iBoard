package com.iboard.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

interface VoiceInputListener {
    fun onVoiceStatusChanged(isListening: Boolean, message: String)
    fun onVoiceResult(text: String, isFinal: Boolean)
    fun onMicrophonePermissionRequired()
}

/**
 * Manages on-device / system SpeechRecognizer for English (en-US) and Indonesian (id-ID)
 * voice typing with explicit permission verification.
 */
class VoiceInputController(
    private val context: Context,
    private val listener: VoiceInputListener
) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun toggleListening(languageCode: String) {
        if (isListening) {
            stop()
        } else {
            start(languageCode)
        }
    }

    fun start(languageCode: String) {
        if (!hasRecordAudioPermission()) {
            listener.onVoiceStatusChanged(false, "Microphone permission required. Opening settings…")
            listener.onMicrophonePermissionRequired()
            return
        }
        if (!isAvailable()) {
            listener.onVoiceStatusChanged(false, "Speech recognition service unavailable on this device.")
            return
        }

        stop()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
            speechRecognizer = it
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                listener.onVoiceStatusChanged(true, "Listening… Speak now")
            }

            override fun onBeginningOfSpeech() {
                listener.onVoiceStatusChanged(true, "Hearing speech…")
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isListening = false
                listener.onVoiceStatusChanged(false, "Processing…")
            }

            override fun onError(error: Int) {
                isListening = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network unavailable for speech service"
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap to try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap to speak."
                    else -> "Voice input stopped (code $error)"
                }
                listener.onVoiceStatusChanged(false, msg)
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val top = matches?.firstOrNull().orEmpty().trim()
                if (top.isNotEmpty()) {
                    listener.onVoiceResult(top, isFinal = true)
                    listener.onVoiceStatusChanged(false, "Inserted: \"$top\"")
                } else {
                    listener.onVoiceStatusChanged(false, "Tap to speak")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull().orEmpty().trim()
                if (partial.isNotEmpty()) {
                    listener.onVoiceResult(partial, isFinal = false)
                    listener.onVoiceStatusChanged(true, "\"$partial\"")
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val localeTag = if (languageCode == "id") "id-ID" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        isListening = true
        listener.onVoiceStatusChanged(true, "Starting microphone ($localeTag)…")
        recognizer.startListening(intent)
    }

    fun stop() {
        isListening = false
        speechRecognizer?.run {
            runCatching { stopListening() }
            runCatching { cancel() }
            runCatching { destroy() }
        }
        speechRecognizer = null
    }

    fun isCurrentlyListening(): Boolean = isListening
}
