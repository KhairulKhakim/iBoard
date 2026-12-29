package com.iboard.emoji

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks recently used and frequently used emojis locally.
 */
class EmojiRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _recentEmojis = MutableStateFlow(loadRecent())
    val recentEmojis: StateFlow<List<String>> = _recentEmojis.asStateFlow()

    private fun loadRecent(): List<String> {
        val raw = prefs.getString(KEY_RECENT, null)
        if (raw.isNullOrBlank()) {
            return listOf("😂", "❤️", "👍", "🙏", "😊", "🔥", "😭", "🥰", "👌", "✨", "🎉", "☕")
        }
        return raw.split("|").filter { it.isNotBlank() }
    }

    fun recordUsage(emoji: String) {
        val current = _recentEmojis.value.toMutableList()
        current.remove(emoji)
        current.add(0, emoji)
        val trimmed = current.take(36)

        val freq = prefs.getInt(FREQ_PREFIX + emoji, 0) + 1
        prefs.edit()
            .putString(KEY_RECENT, trimmed.joinToString("|"))
            .putInt(FREQ_PREFIX + emoji, freq)
            .apply()
        _recentEmojis.value = trimmed
    }

    fun getFrequentlyUsed(limit: Int = 12): List<String> {
        val counts = prefs.all.entries
            .filter { it.key.startsWith(FREQ_PREFIX) && it.value is Int }
            .sortedByDescending { it.value as Int }
            .map { it.key.removePrefix(FREQ_PREFIX) }
        return if (counts.isEmpty()) _recentEmojis.value.take(limit) else counts.take(limit)
    }

    companion object {
        private const val PREFS_NAME = "iboard_emoji_prefs"
        private const val KEY_RECENT = "recent_emojis"
        private const val FREQ_PREFIX = "freq_"
    }
}
