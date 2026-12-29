package com.iboard.privacy

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PrivacySettingsState(
    val incognitoMode: Boolean = false,
    val personalizedDictionaryEnabled: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val clipboardAutoClearMinutes: Int = 60,
    val excludeSensitiveClipboard: Boolean = true,
    val networkContentProvidersEnabled: Boolean = false
)

class PrivacyPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<PrivacySettingsState> = _state.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _state.value = load()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun load(): PrivacySettingsState = PrivacySettingsState(
        incognitoMode = prefs.getBoolean(KEY_INCOGNITO, false),
        personalizedDictionaryEnabled = prefs.getBoolean(KEY_PERSONALIZED_DICT, true),
        clipboardHistoryEnabled = prefs.getBoolean(KEY_CLIPBOARD_HISTORY, true),
        clipboardAutoClearMinutes = prefs.getInt(KEY_CLIPBOARD_AUTO_CLEAR_MIN, 60),
        excludeSensitiveClipboard = prefs.getBoolean(KEY_EXCLUDE_SENSITIVE_CLIP, true),
        networkContentProvidersEnabled = prefs.getBoolean(KEY_NETWORK_PROVIDERS, false)
    )

    fun setIncognitoMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INCOGNITO, enabled).apply()
        _state.value = load()
    }

    fun setPersonalizedDictionaryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PERSONALIZED_DICT, enabled).apply()
        _state.value = load()
    }

    fun setClipboardHistoryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLIPBOARD_HISTORY, enabled).apply()
        _state.value = load()
    }

    fun setClipboardAutoClearMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_CLIPBOARD_AUTO_CLEAR_MIN, minutes).apply()
        _state.value = load()
    }

    fun setExcludeSensitiveClipboard(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EXCLUDE_SENSITIVE_CLIP, enabled).apply()
        _state.value = load()
    }

    fun setNetworkContentProvidersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NETWORK_PROVIDERS, enabled).apply()
        _state.value = load()
    }

    fun resetAllPrivacyDefaults() {
        prefs.edit().clear().apply()
        _state.value = load()
    }

    companion object {
        private const val PREFS_NAME = "iboard_privacy_prefs"
        private const val KEY_INCOGNITO = "incognito_mode"
        private const val KEY_PERSONALIZED_DICT = "personalized_dict"
        private const val KEY_CLIPBOARD_HISTORY = "clipboard_history"
        private const val KEY_CLIPBOARD_AUTO_CLEAR_MIN = "clipboard_auto_clear_min"
        private const val KEY_EXCLUDE_SENSITIVE_CLIP = "exclude_sensitive_clip"
        private const val KEY_NETWORK_PROVIDERS = "network_providers"
    }
}
