package com.iboard.themes

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class KeyboardPreferences(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val customBackgroundColor: Int = Color.parseColor("#D1D5DB"),
    val customKeyColor: Int = Color.parseColor("#FFFFFF"),
    val customSpecialKeyColor: Int = Color.parseColor("#ADB5C0"),
    val customTextColor: Int = Color.parseColor("#202124"),
    val customAccentColor: Int = Color.parseColor("#007AFF"),
    val heightScale: Float = 1.0f,
    val keyHorizontalSpacingDp: Float = 6f,
    val keyVerticalSpacingDp: Float = 10f,
    val fontSizeSp: Float = 22f,
    val keyCornerRadiusDp: Float = 5.5f,
    val showKeyBorder: Boolean = false,
    val showKeyPopup: Boolean = true,
    val showNumberRow: Boolean = false,
    val showToolbar: Boolean = true,
    val toolbarActions: List<ToolbarAction> = ToolbarAction.DEFAULT_ORDER,

    // Typing
    val autocorrectEnabled: Boolean = true,
    val suggestionBarEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val soundFeedbackEnabled: Boolean = false,
    val swipeTypingEnabled: Boolean = true,
    val autoCapitalizationEnabled: Boolean = true,
    val doubleSpacePeriodEnabled: Boolean = true,
    val smartPunctuationEnabled: Boolean = true,

    // Languages
    val activeLanguage: String = "en", // "en" or "id"
    val multilingualEnabled: Boolean = true,

    // Onboarding
    val onboardingCompleted: Boolean = false
)

class KeyboardSettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(load())
    val preferences: StateFlow<KeyboardPreferences> = _preferences.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _preferences.value = load()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun load(): KeyboardPreferences {
        val themeStr = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        val toolbarRaw = prefs.getString(KEY_TOOLBAR_ACTIONS, null)
        val toolbarActions = if (toolbarRaw.isNullOrBlank()) {
            ToolbarAction.DEFAULT_ORDER
        } else {
            toolbarRaw.split(",").mapNotNull { ToolbarAction.fromId(it.trim()) }
                .ifEmpty { ToolbarAction.DEFAULT_ORDER }
        }

        return KeyboardPreferences(
            themeMode = themeMode,
            customBackgroundColor = prefs.getInt(KEY_CUSTOM_BG, Color.parseColor("#D1D5DB")),
            customKeyColor = prefs.getInt(KEY_CUSTOM_KEY, Color.parseColor("#FFFFFF")),
            customSpecialKeyColor = prefs.getInt(KEY_CUSTOM_SPECIAL, Color.parseColor("#ADB5C0")),
            customTextColor = prefs.getInt(KEY_CUSTOM_TEXT, Color.parseColor("#202124")),
            customAccentColor = prefs.getInt(KEY_CUSTOM_ACCENT, Color.parseColor("#007AFF")),
            heightScale = prefs.getFloat(KEY_HEIGHT_SCALE, 1.0f).coerceIn(0.80f, 1.30f),
            keyHorizontalSpacingDp = prefs.getFloat(KEY_H_SPACING, 6f).coerceIn(2f, 12f),
            keyVerticalSpacingDp = prefs.getFloat(KEY_V_SPACING, 10f).coerceIn(4f, 16f),
            fontSizeSp = prefs.getFloat(KEY_FONT_SIZE, 22f).coerceIn(16f, 28f),
            keyCornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, 5.5f).coerceIn(2f, 14f),
            showKeyBorder = prefs.getBoolean(KEY_SHOW_BORDER, false),
            showKeyPopup = prefs.getBoolean(KEY_SHOW_POPUP, true),
            showNumberRow = prefs.getBoolean(KEY_SHOW_NUMBER_ROW, false),
            showToolbar = prefs.getBoolean(KEY_SHOW_TOOLBAR, true),
            toolbarActions = toolbarActions,
            autocorrectEnabled = prefs.getBoolean(KEY_AUTOCORRECT, true),
            suggestionBarEnabled = prefs.getBoolean(KEY_SUGGESTION_BAR, true),
            hapticFeedbackEnabled = prefs.getBoolean(KEY_HAPTIC, true),
            soundFeedbackEnabled = prefs.getBoolean(KEY_SOUND, false),
            swipeTypingEnabled = prefs.getBoolean(KEY_SWIPE, true),
            autoCapitalizationEnabled = prefs.getBoolean(KEY_AUTO_CAP, true),
            doubleSpacePeriodEnabled = prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true),
            smartPunctuationEnabled = prefs.getBoolean(KEY_SMART_PUNCTUATION, true),
            activeLanguage = prefs.getString(KEY_ACTIVE_LANG, "en") ?: "en",
            multilingualEnabled = prefs.getBoolean(KEY_MULTILINGUAL, true),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        )
    }

    fun update(transform: (KeyboardPreferences) -> KeyboardPreferences) {
        val next = transform(_preferences.value)
        save(next)
        _preferences.value = next
    }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setHeightScale(scale: Float) = update { it.copy(heightScale = scale.coerceIn(0.80f, 1.30f)) }
    fun setKeyHorizontalSpacingDp(dp: Float) = update { it.copy(keyHorizontalSpacingDp = dp.coerceIn(2f, 12f)) }
    fun setKeyVerticalSpacingDp(dp: Float) = update { it.copy(keyVerticalSpacingDp = dp.coerceIn(4f, 16f)) }
    fun setFontSizeSp(sp: Float) = update { it.copy(fontSizeSp = sp.coerceIn(16f, 28f)) }
    fun setKeyCornerRadiusDp(dp: Float) = update { it.copy(keyCornerRadiusDp = dp.coerceIn(2f, 14f)) }
    fun setShowKeyBorder(show: Boolean) = update { it.copy(showKeyBorder = show) }
    fun setShowKeyPopup(show: Boolean) = update { it.copy(showKeyPopup = show) }
    fun setShowNumberRow(show: Boolean) = update { it.copy(showNumberRow = show) }
    fun setShowToolbar(show: Boolean) = update { it.copy(showToolbar = show) }
    fun setToolbarActions(actions: List<ToolbarAction>) = update {
        it.copy(toolbarActions = actions.ifEmpty { listOf(ToolbarAction.SETTINGS) })
    }
    fun setAutocorrectEnabled(enabled: Boolean) = update { it.copy(autocorrectEnabled = enabled) }
    fun setSuggestionBarEnabled(enabled: Boolean) = update { it.copy(suggestionBarEnabled = enabled) }
    fun setHapticFeedbackEnabled(enabled: Boolean) = update { it.copy(hapticFeedbackEnabled = enabled) }
    fun setSoundFeedbackEnabled(enabled: Boolean) = update { it.copy(soundFeedbackEnabled = enabled) }
    fun setSwipeTypingEnabled(enabled: Boolean) = update { it.copy(swipeTypingEnabled = enabled) }
    fun setAutoCapitalizationEnabled(enabled: Boolean) = update { it.copy(autoCapitalizationEnabled = enabled) }
    fun setDoubleSpacePeriodEnabled(enabled: Boolean) = update { it.copy(doubleSpacePeriodEnabled = enabled) }
    fun setSmartPunctuationEnabled(enabled: Boolean) = update { it.copy(smartPunctuationEnabled = enabled) }
    fun setActiveLanguage(lang: String) = update { it.copy(activeLanguage = lang) }
    fun setMultilingualEnabled(enabled: Boolean) = update { it.copy(multilingualEnabled = enabled) }
    fun setOnboardingCompleted(done: Boolean) = update { it.copy(onboardingCompleted = done) }

    fun applyCustomPalette(
        bg: Int,
        key: Int,
        special: Int,
        text: Int,
        accent: Int
    ) = update {
        it.copy(
            themeMode = ThemeMode.CUSTOM,
            customBackgroundColor = bg,
            customKeyColor = key,
            customSpecialKeyColor = special,
            customTextColor = text,
            customAccentColor = accent
        )
    }

    private fun save(p: KeyboardPreferences) {
        prefs.edit()
            .putString(KEY_THEME_MODE, p.themeMode.name)
            .putInt(KEY_CUSTOM_BG, p.customBackgroundColor)
            .putInt(KEY_CUSTOM_KEY, p.customKeyColor)
            .putInt(KEY_CUSTOM_SPECIAL, p.customSpecialKeyColor)
            .putInt(KEY_CUSTOM_TEXT, p.customTextColor)
            .putInt(KEY_CUSTOM_ACCENT, p.customAccentColor)
            .putFloat(KEY_HEIGHT_SCALE, p.heightScale)
            .putFloat(KEY_H_SPACING, p.keyHorizontalSpacingDp)
            .putFloat(KEY_V_SPACING, p.keyVerticalSpacingDp)
            .putFloat(KEY_FONT_SIZE, p.fontSizeSp)
            .putFloat(KEY_CORNER_RADIUS, p.keyCornerRadiusDp)
            .putBoolean(KEY_SHOW_BORDER, p.showKeyBorder)
            .putBoolean(KEY_SHOW_POPUP, p.showKeyPopup)
            .putBoolean(KEY_SHOW_NUMBER_ROW, p.showNumberRow)
            .putBoolean(KEY_SHOW_TOOLBAR, p.showToolbar)
            .putString(KEY_TOOLBAR_ACTIONS, p.toolbarActions.joinToString(",") { it.id })
            .putBoolean(KEY_AUTOCORRECT, p.autocorrectEnabled)
            .putBoolean(KEY_SUGGESTION_BAR, p.suggestionBarEnabled)
            .putBoolean(KEY_HAPTIC, p.hapticFeedbackEnabled)
            .putBoolean(KEY_SOUND, p.soundFeedbackEnabled)
            .putBoolean(KEY_SWIPE, p.swipeTypingEnabled)
            .putBoolean(KEY_AUTO_CAP, p.autoCapitalizationEnabled)
            .putBoolean(KEY_DOUBLE_SPACE_PERIOD, p.doubleSpacePeriodEnabled)
            .putBoolean(KEY_SMART_PUNCTUATION, p.smartPunctuationEnabled)
            .putString(KEY_ACTIVE_LANG, p.activeLanguage)
            .putBoolean(KEY_MULTILINGUAL, p.multilingualEnabled)
            .putBoolean(KEY_ONBOARDING_DONE, p.onboardingCompleted)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "iboard_keyboard_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_CUSTOM_BG = "custom_bg"
        private const val KEY_CUSTOM_KEY = "custom_key"
        private const val KEY_CUSTOM_SPECIAL = "custom_special"
        private const val KEY_CUSTOM_TEXT = "custom_text"
        private const val KEY_CUSTOM_ACCENT = "custom_accent"
        private const val KEY_HEIGHT_SCALE = "height_scale"
        private const val KEY_H_SPACING = "h_spacing"
        private const val KEY_V_SPACING = "v_spacing"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_CORNER_RADIUS = "corner_radius"
        private const val KEY_SHOW_BORDER = "show_border"
        private const val KEY_SHOW_POPUP = "show_popup"
        private const val KEY_SHOW_NUMBER_ROW = "show_number_row"
        private const val KEY_SHOW_TOOLBAR = "show_toolbar"
        private const val KEY_TOOLBAR_ACTIONS = "toolbar_actions"
        private const val KEY_AUTOCORRECT = "autocorrect"
        private const val KEY_SUGGESTION_BAR = "suggestion_bar"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_SOUND = "sound"
        private const val KEY_SWIPE = "swipe"
        private const val KEY_AUTO_CAP = "auto_cap"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
        private const val KEY_SMART_PUNCTUATION = "smart_punctuation"
        private const val KEY_ACTIVE_LANG = "active_lang"
        private const val KEY_MULTILINGUAL = "multilingual"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
    }
}
