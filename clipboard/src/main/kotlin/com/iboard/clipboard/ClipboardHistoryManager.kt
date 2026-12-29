package com.iboard.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.iboard.privacy.PrivacyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ClipboardItem(
    val id: String,
    val text: String,
    val timestampMs: Long,
    val isPinned: Boolean = false
)

/**
 * Local-only clipboard history manager with pinning, search, auto-cleanup,
 * and Android sensitive-clip protection.
 */
class ClipboardHistoryManager(
    context: Context,
    private val privacyPreferences: PrivacyPreferences
) {

    private val appContext = context.applicationContext
    private val clipboardManager =
        appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _items = MutableStateFlow<List<ClipboardItem>>(loadItems())
    val items: StateFlow<List<ClipboardItem>> = _items.asStateFlow()

    @Volatile
    var isSensitiveInputActive: Boolean = false

    private var listening = false

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureCurrentClip()
    }

    fun startListening() {
        if (listening) return
        listening = true
        clipboardManager.addPrimaryClipChangedListener(clipListener)
        pruneExpired()
    }

    fun stopListening() {
        if (!listening) return
        listening = false
        clipboardManager.removePrimaryClipChangedListener(clipListener)
    }

    fun captureCurrentClip() {
        val privacy = privacyPreferences.state.value
        if (!privacy.clipboardHistoryEnabled || privacy.incognitoMode || isSensitiveInputActive) {
            return
        }

        val clip: ClipData = clipboardManager.primaryClip ?: return
        if (clip.itemCount == 0) return

        val desc = clip.description
        if (privacy.excludeSensitiveClipboard && isMarkedSensitive(desc)) {
            return
        }

        val text = clip.getItemAt(0).coerceToText(appContext)?.toString()?.trim().orEmpty()
        if (text.isEmpty() || text.length > MAX_CLIP_CHARS) return

        addItem(text)
    }

    fun addItem(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return

        val now = System.currentTimeMillis()
        val existingPinned = _items.value.firstOrNull { it.text == clean }?.isPinned ?: false
        val updated = _items.value
            .filterNot { it.text == clean }
            .toMutableList()

        updated.add(
            0,
            ClipboardItem(
                id = UUID.randomUUID().toString(),
                text = clean,
                timestampMs = now,
                isPinned = existingPinned
            )
        )

        val sorted = sortPinnedFirst(updated).take(MAX_ITEMS)
        saveAndEmit(sorted)
    }

    fun togglePin(id: String) {
        val updated = _items.value.map {
            if (it.id == id) it.copy(isPinned = !it.isPinned) else it
        }
        saveAndEmit(sortPinnedFirst(updated))
    }

    fun deleteItem(id: String) {
        saveAndEmit(_items.value.filterNot { it.id == id })
    }

    fun clearUnpinned() {
        saveAndEmit(_items.value.filter { it.isPinned })
    }

    fun clearAll() {
        saveAndEmit(emptyList())
    }

    fun search(query: String): List<ClipboardItem> {
        pruneExpired()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return _items.value
        return _items.value.filter { it.text.lowercase().contains(q) }
    }

    fun pruneExpired() {
        val minutes = privacyPreferences.state.value.clipboardAutoClearMinutes
        if (minutes <= 0) return
        val cutoffMs = System.currentTimeMillis() - minutes * 60_000L
        val filtered = _items.value.filter { it.isPinned || it.timestampMs >= cutoffMs }
        if (filtered.size != _items.value.size) {
            saveAndEmit(filtered)
        }
    }

    private fun isMarkedSensitive(description: ClipDescription?): Boolean {
        if (description == null) return false
        val extras = description.extras ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)
        } else {
            extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
        }
    }

    private fun sortPinnedFirst(list: List<ClipboardItem>): List<ClipboardItem> {
        val pinned = list.filter { it.isPinned }.sortedByDescending { it.timestampMs }
        val unpinned = list.filterNot { it.isPinned }.sortedByDescending { it.timestampMs }
        return pinned + unpinned
    }

    private fun saveAndEmit(list: List<ClipboardItem>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("ts", item.timestampMs)
                    put("pin", item.isPinned)
                }
            )
        }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply()
        _items.value = list
    }

    private fun loadItems(): List<ClipboardItem> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableListOf<ClipboardItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result += ClipboardItem(
                    id = obj.getString("id"),
                    text = obj.getString("text"),
                    timestampMs = obj.getLong("ts"),
                    isPinned = obj.optBoolean("pin", false)
                )
            }
            sortPinnedFirst(result)
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "iboard_clipboard_history"
        private const val KEY_ITEMS = "items_json"
        private const val MAX_ITEMS = 40
        private const val MAX_CLIP_CHARS = 4000
    }
}
