package com.iboard.suggestion

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local-only personalized dictionary storing user-learned words and frequencies.
 */
class PersonalizedDictionary(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _words = MutableStateFlow<Map<String, Int>>(load())
    val words: StateFlow<Map<String, Int>> = _words.asStateFlow()

    private fun load(): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        prefs.all.forEach { (key, value) ->
            if (value is Int) {
                result[key] = value
            }
        }
        return result
    }

    fun learnWord(rawWord: String) {
        val word = rawWord.trim().lowercase()
        if (word.length < 2 || word.length > 32) return
        if (!word.all { it.isLetter() || it == '\'' || it == '-' }) return

        val current = _words.value[word] ?: 0
        val nextFreq = (current + 25).coerceAtMost(2000)
        prefs.edit().putInt(word, nextFreq).apply()
        _words.value = _words.value + (word to nextFreq)
    }

    fun addCustomWord(rawWord: String) {
        val word = rawWord.trim().lowercase()
        if (word.isEmpty()) return
        prefs.edit().putInt(word, 600).apply()
        _words.value = _words.value + (word to 600)
    }

    fun removeWord(word: String) {
        val key = word.trim().lowercase()
        prefs.edit().remove(key).apply()
        _words.value = _words.value - key
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _words.value = emptyMap()
    }

    fun count(): Int = _words.value.size

    companion object {
        private const val PREFS_NAME = "iboard_personalized_dictionary"
    }
}
