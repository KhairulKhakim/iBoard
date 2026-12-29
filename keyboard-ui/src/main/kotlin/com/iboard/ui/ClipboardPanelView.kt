package com.iboard.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.iboard.clipboard.ClipboardItem
import com.iboard.themes.KeyboardPalette
import com.iboard.themes.ThemePresets
import kotlin.math.roundToInt

class ClipboardPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var onPasteItem: ((ClipboardItem) -> Unit)? = null
    var onTogglePin: ((String) -> Unit)? = null
    var onDeleteItem: ((String) -> Unit)? = null
    var onClearUnpinned: (() -> Unit)? = null
    var onSearchModeToggled: ((Boolean) -> Unit)? = null
    var onClosePanel: (() -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val headerBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val searchBanner = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val scrollBody = ScrollView(context)
    private val listContainer = LinearLayout(context).apply {
        orientation = VERTICAL
    }

    private var palette: KeyboardPalette = ThemePresets.IosLight

    init {
        orientation = VERTICAL
        scrollBody.addView(listContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(headerBar, LayoutParams(LayoutParams.MATCH_PARENT, dp(38)))
        addView(searchBanner, LayoutParams(LayoutParams.MATCH_PARENT, dp(34)))
        addView(scrollBody, LayoutParams(LayoutParams.MATCH_PARENT, dp(200)))
    }

    fun render(
        items: List<ClipboardItem>,
        palette: KeyboardPalette,
        clipboardEnabled: Boolean,
        searchQuery: String,
        isSearchActive: Boolean
    ) {
        this.palette = palette
        setBackgroundColor(palette.backgroundColor)

        headerBar.removeAllViews()
        headerBar.setPadding(dp(8), dp(4), dp(8), dp(2))

        val title = TextView(context).apply {
            text = "Clipboard History"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.primaryTextColor)
        }
        headerBar.addView(title, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val clearBtn = TextView(context).apply {
            text = "Clear"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.actionKeyColor)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setOnClickListener { onClearUnpinned?.invoke() }
        }
        headerBar.addView(clearBtn)

        val closeBtn = TextView(context).apply {
            text = "Done"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(palette.actionKeyColor)
            setPadding(dp(8), dp(4), dp(4), dp(4))
            setOnClickListener { onClosePanel?.invoke() }
        }
        headerBar.addView(closeBtn)

        searchBanner.removeAllViews()
        searchBanner.setPadding(dp(8), dp(2), dp(8), dp(4))
        val searchBox = TextView(context).apply {
            text = when {
                isSearchActive && searchQuery.isEmpty() -> "🔍 Type below to filter clipboard… (tap to close)"
                isSearchActive -> "🔍 Filter: \"$searchQuery\" (tap to clear)"
                else -> "🔍 Search clipboard…"
            }
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(if (isSearchActive) palette.primaryTextColor else palette.secondaryTextColor)
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(palette.keyBackgroundColor)
                if (isSearchActive) setStroke(dp(1), palette.actionKeyColor)
            }
            setOnClickListener { onSearchModeToggled?.invoke(!isSearchActive) }
        }
        searchBanner.addView(searchBox, LayoutParams(LayoutParams.MATCH_PARENT, dp(28)))
        (scrollBody.layoutParams as LayoutParams).height = if (isSearchActive) dp(105) else dp(200)

        listContainer.removeAllViews()
        listContainer.setPadding(dp(8), dp(4), dp(8), dp(8))

        if (!clipboardEnabled) {
            val disabledMsg = TextView(context).apply {
                text = "Clipboard history is paused in Privacy Settings."
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(24), dp(12), dp(24))
                setTextColor(palette.secondaryTextColor)
            }
            listContainer.addView(disabledMsg)
            return
        }

        if (items.isEmpty()) {
            val emptyMsg = TextView(context).apply {
                text = if (searchQuery.isBlank()) "Copied items will appear here." else "No matches for \"$searchQuery\"."
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(24), dp(12), dp(24))
                setTextColor(palette.secondaryTextColor)
            }
            listContainer.addView(emptyMsg)
            return
        }

        items.forEach { item ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(8), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(palette.keyBackgroundColor)
                }
            }

            val textPreview = TextView(context).apply {
                text = item.text
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(palette.primaryTextColor)
                setOnClickListener { onPasteItem?.invoke(item) }
            }
            row.addView(textPreview, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

            val pinBtn = TextView(context).apply {
                text = if (item.isPinned) "📌" else "📍"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(dp(8), dp(4), dp(6), dp(4))
                alpha = if (item.isPinned) 1f else 0.45f
                setOnClickListener { onTogglePin?.invoke(item.id) }
            }
            row.addView(pinBtn)

            val delBtn = TextView(context).apply {
                text = "🗑️"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(dp(6), dp(4), dp(4), dp(4))
                setOnClickListener { onDeleteItem?.invoke(item.id) }
            }
            row.addView(delBtn)

            val lp = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            listContainer.addView(row, lp)
        }
    }

    private fun dp(v: Int): Int = (v * density).roundToInt()
}
