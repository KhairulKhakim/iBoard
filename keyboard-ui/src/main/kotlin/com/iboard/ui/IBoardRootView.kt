package com.iboard.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import com.iboard.clipboard.ClipboardItem
import com.iboard.engine.KeyboardLayout
import com.iboard.engine.ShiftState
import com.iboard.suggestion.SuggestionResult
import com.iboard.themes.KeyboardPalette
import com.iboard.themes.KeyboardPreferences
import com.iboard.themes.ToolbarAction

enum class ActivePanel {
    KEYBOARD_ONLY,
    EMOJI_MEDIA,
    CLIPBOARD,
    EDIT_TOOLS,
    TRANSLATE,
    VOICE
}

class IBoardRootView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    val toolbarView = KeyboardToolbarView(context)
    val suggestionBarView = SuggestionBarView(context)
    val emojiPanelView = EmojiMediaPanelView(context)
    val clipboardPanelView = ClipboardPanelView(context)
    val quickUtilityPanelView = QuickUtilityPanelView(context)
    val canvasView = IBoardCanvasView(context)

    init {
        orientation = VERTICAL
        addView(toolbarView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(suggestionBarView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(emojiPanelView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(clipboardPanelView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(quickUtilityPanelView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(canvasView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun renderShell(
        activePanel: ActivePanel,
        isPanelSearchActive: Boolean,
        prefs: KeyboardPreferences,
        palette: KeyboardPalette,
        isIncognito: Boolean,
        isSensitiveField: Boolean,
        suggestions: List<SuggestionResult>,
        layout: KeyboardLayout,
        shiftState: ShiftState
    ) {
        setBackgroundColor(palette.backgroundColor)

        toolbarView.visibility = if (prefs.showToolbar) View.VISIBLE else View.GONE
        if (prefs.showToolbar) {
            val activeAction = when (activePanel) {
                ActivePanel.EMOJI_MEDIA -> ToolbarAction.EMOJI
                ActivePanel.CLIPBOARD -> ToolbarAction.CLIPBOARD
                ActivePanel.EDIT_TOOLS -> ToolbarAction.CURSOR_EDIT
                ActivePanel.TRANSLATE -> ToolbarAction.TRANSLATE
                ActivePanel.VOICE -> ToolbarAction.VOICE
                ActivePanel.KEYBOARD_ONLY -> null
            }
            toolbarView.render(prefs.toolbarActions, palette, isIncognito, activeAction)
        }

        val showSuggestions = prefs.suggestionBarEnabled && activePanel == ActivePanel.KEYBOARD_ONLY
        suggestionBarView.visibility = if (showSuggestions) View.VISIBLE else View.GONE
        if (showSuggestions) {
            suggestionBarView.render(suggestions, palette, isSensitiveField)
        }

        emojiPanelView.visibility = if (activePanel == ActivePanel.EMOJI_MEDIA) View.VISIBLE else View.GONE
        clipboardPanelView.visibility = if (activePanel == ActivePanel.CLIPBOARD) View.VISIBLE else View.GONE
        quickUtilityPanelView.visibility = if (
            activePanel == ActivePanel.EDIT_TOOLS ||
            activePanel == ActivePanel.TRANSLATE ||
            activePanel == ActivePanel.VOICE
        ) View.VISIBLE else View.GONE

        val showCanvas = activePanel == ActivePanel.KEYBOARD_ONLY ||
            activePanel == ActivePanel.EDIT_TOOLS ||
            activePanel == ActivePanel.TRANSLATE ||
            ((activePanel == ActivePanel.EMOJI_MEDIA || activePanel == ActivePanel.CLIPBOARD) && isPanelSearchActive)

        canvasView.visibility = if (showCanvas) View.VISIBLE else View.GONE
        canvasView.updateState(layout, shiftState, palette, prefs)
    }

    fun renderClipboard(
        items: List<ClipboardItem>,
        palette: KeyboardPalette,
        clipboardEnabled: Boolean,
        searchQuery: String,
        isSearchActive: Boolean
    ) {
        clipboardPanelView.render(items, palette, clipboardEnabled, searchQuery, isSearchActive)
    }
}
