package com.iboard.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.iboard.themes.KeyboardPalette
import com.iboard.themes.ToolbarAction
import kotlin.math.roundToInt

class KeyboardToolbarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var onActionClicked: ((ToolbarAction) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val scrollView = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        isFillViewport = true
    }
    private val rowContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(2))
        scrollView.addView(rowContainer)
        addView(scrollView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun render(
        actions: List<ToolbarAction>,
        palette: KeyboardPalette,
        isIncognito: Boolean,
        activePanelAction: ToolbarAction?
    ) {
        setBackgroundColor(palette.toolbarBackgroundColor)
        rowContainer.removeAllViews()

        if (isIncognito) {
            val badge = TextView(context).apply {
                text = "🕵️ Private"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(Color.WHITE)
                setPadding(dp(8), dp(4), dp(8), dp(4))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(palette.actionKeyColor)
                }
            }
            val lp = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            rowContainer.addView(badge, lp)
        }

        actions.forEach { action ->
            val selected = action == activePanelAction
            val btn = TextView(context).apply {
                text = "${iconFor(action)} ${action.label}"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(6), dp(10), dp(6))
                setTextColor(if (selected) Color.WHITE else palette.primaryTextColor)
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(
                        if (selected) palette.actionKeyColor
                        else if (palette.isDark) Color.parseColor("#35363C")
                        else Color.parseColor("#E3E6EC")
                    )
                }
                setOnClickListener { onActionClicked?.invoke(action) }
            }
            val lp = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            rowContainer.addView(btn, lp)
        }
    }

    private fun iconFor(action: ToolbarAction): String = when (action) {
        ToolbarAction.EMOJI -> "😀"
        ToolbarAction.CLIPBOARD -> "📋"
        ToolbarAction.VOICE -> "🎤"
        ToolbarAction.TRANSLATE -> "🌐"
        ToolbarAction.THEME -> "🎨"
        ToolbarAction.CURSOR_EDIT -> "↔️"
        ToolbarAction.SETTINGS -> "⚙️"
    }

    private fun dp(v: Int): Int = (v * density).roundToInt()
}
