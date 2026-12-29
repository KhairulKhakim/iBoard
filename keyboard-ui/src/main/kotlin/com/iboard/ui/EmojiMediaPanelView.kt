package com.iboard.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.iboard.emoji.EmojiCatalog
import com.iboard.emoji.EmojiCategory
import com.iboard.emoji.LocalMediaCatalog
import com.iboard.emoji.RichMediaItem
import com.iboard.emoji.RichMediaType
import com.iboard.themes.KeyboardPalette
import com.iboard.themes.ThemePresets
import kotlin.math.roundToInt

enum class MediaTab {
    EMOJI,
    STICKERS,
    GIFS
}

class EmojiMediaPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var onEmojiSelected: ((String) -> Unit)? = null
    var onRichMediaSelected: ((RichMediaItem) -> Unit)? = null
    var onBackToKeyboard: (() -> Unit)? = null
    var onBackspaceClicked: (() -> Unit)? = null
    var onSearchModeToggled: ((Boolean) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private var currentTab: MediaTab = MediaTab.EMOJI
    private var currentCategory: EmojiCategory = EmojiCategory.SMILEYS
    private var searchQuery: String = ""
    private var isSearchActive: Boolean = false
    private var palette: KeyboardPalette = ThemePresets.IosLight
    private var recentEmojis: List<String> = emptyList()
    private var recentMediaIds: List<String> = emptyList()

    private val topTabBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val searchBanner = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val categoryBar = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
    }
    private val categoryContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val scrollBody = ScrollView(context)
    private val gridContainer = GridLayout(context)
    private val bottomBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    init {
        orientation = VERTICAL
        categoryBar.addView(categoryContainer)
        scrollBody.addView(
            gridContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        addView(topTabBar, LayoutParams(LayoutParams.MATCH_PARENT, dp(38)))
        addView(searchBanner, LayoutParams(LayoutParams.MATCH_PARENT, dp(34)))
        addView(categoryBar, LayoutParams(LayoutParams.MATCH_PARENT, dp(34)))
        addView(scrollBody, LayoutParams(LayoutParams.MATCH_PARENT, dp(170)))
        addView(bottomBar, LayoutParams(LayoutParams.MATCH_PARENT, dp(42)))
    }

    fun update(
        palette: KeyboardPalette,
        recentEmojis: List<String>,
        recentMediaIds: List<String>,
        searchQuery: String,
        isSearchActive: Boolean
    ) {
        this.palette = palette
        this.recentEmojis = recentEmojis
        this.recentMediaIds = recentMediaIds
        this.searchQuery = searchQuery
        this.isSearchActive = isSearchActive
        renderAll()
    }

    private fun renderAll() {
        setBackgroundColor(palette.backgroundColor)
        renderTopTabs()
        renderSearchBanner()
        renderCategories()
        renderGrid()
        renderBottomBar()
    }

    private fun renderTopTabs() {
        topTabBar.removeAllViews()
        topTabBar.setPadding(dp(8), dp(4), dp(8), dp(2))

        val tabs = listOf(
            MediaTab.EMOJI to "Emoji",
            MediaTab.STICKERS to "Stickers",
            MediaTab.GIFS to "GIFs"
        )
        tabs.forEach { (tab, label) ->
            val selected = tab == currentTab
            val tv = TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(if (selected) Color.WHITE else palette.primaryTextColor)
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(if (selected) palette.actionKeyColor else palette.specialKeyColor)
                }
                setOnClickListener {
                    currentTab = tab
                    renderAll()
                }
            }
            val lp = LayoutParams(0, dp(28), 1f).apply { marginEnd = dp(6) }
            topTabBar.addView(tv, lp)
        }
    }

    private fun renderSearchBanner() {
        searchBanner.removeAllViews()
        searchBanner.setPadding(dp(8), dp(2), dp(8), dp(2))

        val searchBox = TextView(context).apply {
            text = when {
                isSearchActive && searchQuery.isEmpty() -> "🔍 Type below to filter… (tap to close)"
                isSearchActive -> "🔍 Filter: \"$searchQuery\" (tap to clear)"
                else -> "🔍 Search ${currentTab.name.lowercase()}…"
            }
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(if (isSearchActive) palette.primaryTextColor else palette.secondaryTextColor)
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(palette.keyBackgroundColor)
                if (isSearchActive) setStroke(dp(1), palette.actionKeyColor)
            }
            setOnClickListener {
                onSearchModeToggled?.invoke(!isSearchActive)
            }
        }
        searchBanner.addView(searchBox, LayoutParams(0, dp(28), 1f))

        if (isSearchActive) {
            // Compact scroll height so user can type on keyboard below
            (scrollBody.layoutParams as LayoutParams).height = dp(92)
        } else {
            (scrollBody.layoutParams as LayoutParams).height = dp(170)
        }
    }

    private fun renderCategories() {
        categoryContainer.removeAllViews()
        if (currentTab != MediaTab.EMOJI || searchQuery.isNotBlank()) {
            categoryBar.visibility = GONE
            return
        }
        categoryBar.visibility = VISIBLE
        categoryBar.setPadding(dp(6), 0, dp(6), 0)

        EmojiCategory.entries.forEach { cat ->
            val selected = cat == currentCategory
            val tv = TextView(context).apply {
                text = cat.icon
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = if (selected) {
                    GradientDrawable().apply {
                        cornerRadius = dp(8).toFloat()
                        setColor(palette.keyBackgroundColor)
                    }
                } else null
                setOnClickListener {
                    currentCategory = cat
                    renderCategories()
                    renderGrid()
                }
            }
            categoryContainer.addView(tv, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)))
        }
    }

    private fun renderGrid() {
        gridContainer.removeAllViews()
        val pad = dp(6)
        gridContainer.setPadding(pad, pad, pad, pad)

        when (currentTab) {
            MediaTab.EMOJI -> {
                gridContainer.columnCount = 8
                val items: List<String> = when {
                    searchQuery.isNotBlank() -> EmojiCatalog.search(searchQuery).map { it.unicode }
                    currentCategory == EmojiCategory.RECENT -> recentEmojis
                    else -> EmojiCatalog.byCategory(currentCategory).map { it.unicode }
                }
                if (items.isEmpty()) {
                    addEmptyMessage("No matching emojis")
                    return
                }
                items.forEach { emoji ->
                    val tv = TextView(context).apply {
                        text = emoji
                        gravity = Gravity.CENTER
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)
                        setPadding(dp(4), dp(6), dp(4), dp(6))
                        setOnClickListener { onEmojiSelected?.invoke(emoji) }
                    }
                    val glp = GridLayout.LayoutParams().apply {
                        width = 0
                        height = ViewGroup.LayoutParams.WRAP_CONTENT
                        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    }
                    gridContainer.addView(tv, glp)
                }
            }
            MediaTab.STICKERS, MediaTab.GIFS -> {
                gridContainer.columnCount = 2
                val type = if (currentTab == MediaTab.STICKERS) RichMediaType.STICKER else RichMediaType.GIF_EXPRESSION
                val items = LocalMediaCatalog.search(type, searchQuery)
                    .sortedByDescending { recentMediaIds.contains(it.id) }
                if (items.isEmpty()) {
                    addEmptyMessage("No matching items")
                    return
                }
                items.forEach { item ->
                    val card = LinearLayout(context).apply {
                        orientation = HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(10), dp(10), dp(10), dp(10))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat()
                            setColor(palette.keyBackgroundColor)
                        }
                        setOnClickListener { onRichMediaSelected?.invoke(item) }
                    }
                    val icon = TextView(context).apply {
                        text = item.badgeText
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                        setPadding(0, 0, dp(8), 0)
                    }
                    val labels = LinearLayout(context).apply { orientation = VERTICAL }
                    val title = TextView(context).apply {
                        text = item.title
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTextColor(palette.primaryTextColor)
                    }
                    val sub = TextView(context).apply {
                        text = if (recentMediaIds.contains(item.id)) "Recent • ${item.subtitle}" else item.subtitle
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                        setTextColor(palette.secondaryTextColor)
                    }
                    labels.addView(title)
                    labels.addView(sub)
                    card.addView(icon)
                    card.addView(labels)

                    val glp = GridLayout.LayoutParams().apply {
                        width = 0
                        height = ViewGroup.LayoutParams.WRAP_CONTENT
                        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                        setMargins(dp(4), dp(4), dp(4), dp(4))
                    }
                    gridContainer.addView(card, glp)
                }
            }
        }
    }

    private fun renderBottomBar() {
        bottomBar.removeAllViews()
        bottomBar.setPadding(dp(8), dp(2), dp(8), dp(6))

        val abcBtn = TextView(context).apply {
            text = "ABC"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.primaryTextColor)
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(palette.specialKeyColor)
            }
            setOnClickListener { onBackToKeyboard?.invoke() }
        }
        bottomBar.addView(abcBtn, LayoutParams(dp(64), dp(34)))

        val spacer = android.view.View(context)
        bottomBar.addView(spacer, LayoutParams(0, dp(1), 1f))

        val delBtn = TextView(context).apply {
            text = "⌫"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(palette.primaryTextColor)
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(palette.specialKeyColor)
            }
            setOnClickListener { onBackspaceClicked?.invoke() }
        }
        bottomBar.addView(delBtn, LayoutParams(dp(56), dp(34)))
    }

    private fun addEmptyMessage(msg: String) {
        gridContainer.columnCount = 1
        val tv = TextView(context).apply {
            text = msg
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(18), dp(12), dp(18))
            setTextColor(palette.secondaryTextColor)
        }
        gridContainer.addView(tv)
    }

    private fun dp(v: Int): Int = (v * density).roundToInt()
}
