package com.iboard.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import com.iboard.themes.KeyboardPalette
import kotlin.math.roundToInt

/**
 * Renders the authentic iOS enlarged character popup above a pressed key
 * and the horizontal accented-character chooser on long press.
 */
class KeyPopupOverlay(private val anchorView: View) {

    private val context: Context = anchorView.context
    private val density = context.resources.displayMetrics.density

    private var previewPopup: PopupWindow? = null
    private var previewLabel: TextView? = null

    private var alternatesPopup: PopupWindow? = null
    private var alternatesContainer: LinearLayout? = null
    private var alternateViews: List<TextView> = emptyList()
    private var currentAlternates: List<String> = emptyList()
    private var selectedAlternateIndex: Int = 0
    private var alternatesAnchorScreenX: Int = 0
    private var alternateItemWidthPx: Int = 0

    fun showKeyPreview(
        label: String,
        keyLeftInAnchor: Float,
        keyTopInAnchor: Float,
        keyWidth: Float,
        keyHeight: Float,
        palette: KeyboardPalette
    ) {
        if (label.isBlank()) return
        dismissAlternates()

        val popupWidth = (keyWidth * 1.45f).roundToInt().coerceAtLeast(dp(46))
        val popupHeight = (keyHeight * 1.25f).roundToInt().coerceAtLeast(dp(56))

        val tv = previewLabel ?: TextView(context).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
        }.also { previewLabel = it }

        tv.text = label
        tv.setTextColor(palette.popupTextColor)
        tv.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(palette.popupBackgroundColor)
            setStroke(dp(1), palette.keyBorderColor)
        }
        tv.elevation = dp(6).toFloat()

        val popup = previewPopup ?: PopupWindow(
            tv,
            popupWidth,
            popupHeight,
            false
        ).apply {
            isTouchable = false
            isClippingEnabled = false
        }.also { previewPopup = it }

        popup.width = popupWidth
        popup.height = popupHeight

        val anchorLoc = IntArray(2)
        anchorView.getLocationInWindow(anchorLoc)
        val screenX = anchorLoc[0] + (keyLeftInAnchor + keyWidth / 2f - popupWidth / 2f).roundToInt()
        val screenY = anchorLoc[1] + (keyTopInAnchor - popupHeight - dp(6)).roundToInt()

        if (popup.isShowing) {
            popup.update(screenX, screenY, popupWidth, popupHeight)
        } else if (anchorView.windowToken != null) {
            popup.showAtLocation(anchorView, Gravity.NO_GRAVITY, screenX, screenY)
        }
    }

    fun showAlternates(
        alternates: List<String>,
        keyLeftInAnchor: Float,
        keyTopInAnchor: Float,
        keyWidth: Float,
        palette: KeyboardPalette
    ) {
        if (alternates.isEmpty()) return
        dismissPreview()

        currentAlternates = alternates
        selectedAlternateIndex = 0
        alternateItemWidthPx = dp(38)
        val itemHeight = dp(46)
        val pad = dp(4)

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(palette.popupBackgroundColor)
                setStroke(dp(1), palette.keyBorderColor)
            }
            elevation = dp(8).toFloat()
        }

        val items = alternates.mapIndexed { index, ch ->
            TextView(context).apply {
                text = ch
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                layoutParams = LinearLayout.LayoutParams(alternateItemWidthPx, itemHeight)
                styleAlternateItem(this, index == 0, palette)
            }
        }
        items.forEach { container.addView(it) }

        alternatesContainer = container
        alternateViews = items

        val totalWidth = alternateItemWidthPx * alternates.size + pad * 2
        val totalHeight = itemHeight + pad * 2

        val popup = PopupWindow(container, totalWidth, totalHeight, false).apply {
            isTouchable = false
            isClippingEnabled = false
        }
        alternatesPopup = popup

        val anchorLoc = IntArray(2)
        anchorView.getLocationInWindow(anchorLoc)
        val screenWidth = context.resources.displayMetrics.widthPixels
        val preferredX = anchorLoc[0] + (keyLeftInAnchor + keyWidth / 2f - totalWidth / 2f).roundToInt()
        val clampedX = preferredX.coerceIn(dp(6), (screenWidth - totalWidth - dp(6)).coerceAtLeast(dp(6)))
        val screenY = anchorLoc[1] + (keyTopInAnchor - totalHeight - dp(8)).roundToInt()

        alternatesAnchorScreenX = clampedX + pad

        if (anchorView.windowToken != null) {
            popup.showAtLocation(anchorView, Gravity.NO_GRAVITY, clampedX, screenY)
        }
    }

    fun updateAlternateSelection(touchXInAnchor: Float, palette: KeyboardPalette) {
        if (currentAlternates.isEmpty() || alternateViews.isEmpty()) return
        val anchorLoc = IntArray(2)
        anchorView.getLocationInWindow(anchorLoc)
        val touchScreenX = anchorLoc[0] + touchXInAnchor
        val relX = touchScreenX - alternatesAnchorScreenX
        val index = (relX / alternateItemWidthPx).toInt().coerceIn(0, currentAlternates.lastIndex)
        if (index != selectedAlternateIndex) {
            selectedAlternateIndex = index
            alternateViews.forEachIndexed { idx, tv ->
                styleAlternateItem(tv, idx == selectedAlternateIndex, palette)
            }
        }
    }

    fun getSelectedAlternate(): String? {
        return currentAlternates.getOrNull(selectedAlternateIndex)
    }

    fun isShowingAlternates(): Boolean = alternatesPopup?.isShowing == true

    fun dismissPreview() {
        previewPopup?.dismiss()
    }

    fun dismissAlternates() {
        alternatesPopup?.dismiss()
        alternatesPopup = null
        currentAlternates = emptyList()
        alternateViews = emptyList()
    }

    fun dismissAll() {
        dismissPreview()
        dismissAlternates()
    }

    private fun styleAlternateItem(tv: TextView, selected: Boolean, palette: KeyboardPalette) {
        if (selected) {
            tv.setTextColor(Color.WHITE)
            tv.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(7).toFloat()
                setColor(palette.popupHighlightColor)
            }
        } else {
            tv.setTextColor(palette.popupTextColor)
            tv.background = null
        }
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()
}
