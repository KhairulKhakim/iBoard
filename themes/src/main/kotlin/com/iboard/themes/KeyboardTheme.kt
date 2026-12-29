package com.iboard.themes

import android.content.res.Configuration
import android.graphics.Color

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    CUSTOM
}

enum class ToolbarAction(val id: String, val label: String) {
    EMOJI("emoji", "Emoji"),
    CLIPBOARD("clipboard", "Clipboard"),
    VOICE("voice", "Voice"),
    TRANSLATE("translate", "Translate"),
    THEME("theme", "Theme"),
    CURSOR_EDIT("cursor_edit", "Edit"),
    SETTINGS("settings", "Settings");

    companion object {
        val DEFAULT_ORDER = listOf(EMOJI, CLIPBOARD, TRANSLATE, VOICE, THEME, SETTINGS)
        fun fromId(id: String): ToolbarAction? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Exact iOS-inspired color palette for the keyboard canvas and overlays.
 */
data class KeyboardPalette(
    val name: String,
    val isDark: Boolean,
    val backgroundColor: Int,
    val keyBackgroundColor: Int,
    val keyPressedColor: Int,
    val specialKeyColor: Int,
    val specialKeyPressedColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val keyShadowColor: Int,
    val keyBorderColor: Int,
    val actionKeyColor: Int,
    val actionKeyTextColor: Int,
    val popupBackgroundColor: Int,
    val popupTextColor: Int,
    val popupHighlightColor: Int,
    val toolbarBackgroundColor: Int,
    val suggestionDividerColor: Int,
    val gestureTrailColor: Int
)

object ThemePresets {

    val IosLight = KeyboardPalette(
        name = "iOS Light",
        isDark = false,
        backgroundColor = Color.parseColor("#D1D5DB"),
        keyBackgroundColor = Color.parseColor("#FFFFFF"),
        keyPressedColor = Color.parseColor("#E5E7EB"),
        specialKeyColor = Color.parseColor("#ADB5C0"),
        specialKeyPressedColor = Color.parseColor("#FFFFFF"),
        primaryTextColor = Color.parseColor("#202124"),
        secondaryTextColor = Color.parseColor("#5F6368"),
        keyShadowColor = Color.parseColor("#888E96"),
        keyBorderColor = Color.parseColor("#C2C7CF"),
        actionKeyColor = Color.parseColor("#007AFF"),
        actionKeyTextColor = Color.parseColor("#FFFFFF"),
        popupBackgroundColor = Color.parseColor("#FFFFFF"),
        popupTextColor = Color.parseColor("#202124"),
        popupHighlightColor = Color.parseColor("#007AFF"),
        toolbarBackgroundColor = Color.parseColor("#D1D5DB"),
        suggestionDividerColor = Color.parseColor("#B6BCC6"),
        gestureTrailColor = Color.parseColor("#007AFF")
    )

    val IosDark = KeyboardPalette(
        name = "iOS Dark",
        isDark = true,
        backgroundColor = Color.parseColor("#25262B"),
        keyBackgroundColor = Color.parseColor("#55565C"),
        keyPressedColor = Color.parseColor("#73747B"),
        specialKeyColor = Color.parseColor("#3A3B40"),
        specialKeyPressedColor = Color.parseColor("#55565C"),
        primaryTextColor = Color.parseColor("#FFFFFF"),
        secondaryTextColor = Color.parseColor("#C5C7CE"),
        keyShadowColor = Color.parseColor("#141518"),
        keyBorderColor = Color.parseColor("#44454B"),
        actionKeyColor = Color.parseColor("#0A84FF"),
        actionKeyTextColor = Color.parseColor("#FFFFFF"),
        popupBackgroundColor = Color.parseColor("#686970"),
        popupTextColor = Color.parseColor("#FFFFFF"),
        popupHighlightColor = Color.parseColor("#0A84FF"),
        toolbarBackgroundColor = Color.parseColor("#25262B"),
        suggestionDividerColor = Color.parseColor("#3F4046"),
        gestureTrailColor = Color.parseColor("#0A84FF")
    )

    val MidnightBlue = IosDark.copy(
        name = "Midnight Blue",
        backgroundColor = Color.parseColor("#161B26"),
        keyBackgroundColor = Color.parseColor("#283144"),
        keyPressedColor = Color.parseColor("#3A4761"),
        specialKeyColor = Color.parseColor("#1E2534"),
        specialKeyPressedColor = Color.parseColor("#2E384D"),
        keyShadowColor = Color.parseColor("#0C1018"),
        keyBorderColor = Color.parseColor("#323D52"),
        toolbarBackgroundColor = Color.parseColor("#161B26"),
        actionKeyColor = Color.parseColor("#3B82F6"),
        gestureTrailColor = Color.parseColor("#60A5FA")
    )

    val SoftRose = IosLight.copy(
        name = "Soft Ivory",
        backgroundColor = Color.parseColor("#E8E4DF"),
        keyBackgroundColor = Color.parseColor("#FFFCF8"),
        keyPressedColor = Color.parseColor("#EFE9E1"),
        specialKeyColor = Color.parseColor("#C9C2B8"),
        keyShadowColor = Color.parseColor("#A59E94"),
        keyBorderColor = Color.parseColor("#D9D3CA"),
        toolbarBackgroundColor = Color.parseColor("#E8E4DF"),
        actionKeyColor = Color.parseColor("#007AFF")
    )

    fun customPalette(
        backgroundColor: Int,
        keyBackgroundColor: Int,
        specialKeyColor: Int,
        primaryTextColor: Int,
        accentColor: Int
    ): KeyboardPalette {
        val isDark = isColorDark(backgroundColor)
        val base = if (isDark) IosDark else IosLight
        return base.copy(
            name = "Custom",
            isDark = isDark,
            backgroundColor = backgroundColor,
            keyBackgroundColor = keyBackgroundColor,
            keyPressedColor = adjustBrightness(keyBackgroundColor, if (isDark) 1.22f else 0.90f),
            specialKeyColor = specialKeyColor,
            specialKeyPressedColor = adjustBrightness(specialKeyColor, if (isDark) 1.25f else 1.12f),
            primaryTextColor = primaryTextColor,
            secondaryTextColor = adjustAlpha(primaryTextColor, 180),
            keyShadowColor = adjustBrightness(backgroundColor, 0.65f),
            keyBorderColor = adjustAlpha(primaryTextColor, 35),
            actionKeyColor = accentColor,
            popupBackgroundColor = keyBackgroundColor,
            popupTextColor = primaryTextColor,
            popupHighlightColor = accentColor,
            toolbarBackgroundColor = backgroundColor,
            gestureTrailColor = accentColor
        )
    }

    private fun isColorDark(color: Int): Boolean {
        val darkness = 1.0 - (
            0.299 * Color.red(color) +
                0.587 * Color.green(color) +
                0.114 * Color.blue(color)
            ) / 255.0
        return darkness >= 0.5
    }

    private fun adjustBrightness(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }

    private fun adjustAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}

object ThemeResolver {
    fun resolve(prefs: KeyboardPreferences, uiMode: Int): KeyboardPalette {
        return when (prefs.themeMode) {
            ThemeMode.LIGHT -> ThemePresets.IosLight
            ThemeMode.DARK -> ThemePresets.IosDark
            ThemeMode.SYSTEM -> {
                val nightMask = uiMode and Configuration.UI_MODE_NIGHT_MASK
                if (nightMask == Configuration.UI_MODE_NIGHT_YES) {
                    ThemePresets.IosDark
                } else {
                    ThemePresets.IosLight
                }
            }
            ThemeMode.CUSTOM -> ThemePresets.customPalette(
                backgroundColor = prefs.customBackgroundColor,
                keyBackgroundColor = prefs.customKeyColor,
                specialKeyColor = prefs.customSpecialKeyColor,
                primaryTextColor = prefs.customTextColor,
                accentColor = prefs.customAccentColor
            )
        }
    }
}
