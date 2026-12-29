package com.iboard.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.iboard.suggestion.SuggestionResult
import com.iboard.themes.KeyboardPalette
import kotlin.math.roundToInt

/**
 * Authentic iOS 3-slot predictive suggestion bar with vertical hairline dividers
 * and subtle highlight for autocorrect candidates.
 */
class SuggestionBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var onSuggestionClicked: ((SuggestionResult) -> Unit)? = null

    private val density = resources.displayMetrics.density

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(4))
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(40))
    }

    fun render(
        suggestions: List<SuggestionResult>,
        palette: KeyboardPalette,
        isSensitiveField: Boolean
    ) {
        setBackgroundColor(palette.backgroundColor)
        removeAllViews()

        if (isSensitiveField) {
            val notice = TextView(context).apply {
                text = "🔒 Private input — predictions & learning paused"
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(palette.secondaryTextColor)
            }
            addView(notice, LayoutParams(LayoutParams.MATCH_PARENT, dp(32)))
            return
        }

        val slots = listOf(
            suggestions.getOrNull(0),
            suggestions.getOrNull(1),
            suggestions.getOrNull(2)
        )

        slots.forEachIndexed { idx, item ->
            val tv = TextView(context).apply {
                text = item?.text ?: ""
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (item?.isEmoji == true) 20f else 15f)
                setTextColor(palette.primaryTextColor)
                if (item != null) {
                    if (item.isAutocorrectCandidate) {
                        background = GradientDrawable().apply {
                            cornerRadius = dp(7).toFloat()
                            setColor(palette.keyBackgroundColor)
                        }
                    }
                    setOnClickListener { onSuggestionClicked?.invoke(item) }
                }
            }
            addView(tv, LayoutParams(0, dp(32), 1f))

            if (idx < 2) {
                val divider = View(context).apply {
                    setBackgroundColor(palette.suggestionDividerColor)
                }
                val divLp = LayoutParams(dp(1), dp(18)).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                addView(divider, divLp)
            }
        }
    }

    private fun dp(v: Int): Int = (v * density).roundToInt()
}
