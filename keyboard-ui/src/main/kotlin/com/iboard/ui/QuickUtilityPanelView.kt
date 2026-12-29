package com.iboard.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.iboard.themes.KeyboardPalette
import kotlin.math.roundToInt

enum class EditCommand {
    MOVE_LEFT,
    MOVE_RIGHT,
    MOVE_UP,
    MOVE_DOWN,
    SELECT_ALL,
    COPY,
    CUT,
    PASTE
}

class QuickUtilityPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var onEditCommand: ((EditCommand) -> Unit)? = null
    var onInsertTranslation: ((String) -> Unit)? = null
    var onVoiceToggle: (() -> Unit)? = null
    var onVoiceSwitchLanguage: (() -> Unit)? = null
    var onClose: (() -> Unit)? = null

    private val density = resources.displayMetrics.density

    init {
        orientation = VERTICAL
        setPadding(dp(10), dp(8), dp(10), dp(10))
    }

    fun showTextEditTools(palette: KeyboardPalette) {
        setBackgroundColor(palette.backgroundColor)
        removeAllViews()

        val header = buildHeader("Text Editing Shortcuts", palette)
        addView(header)

        val row1 = LinearLayout(context).apply { orientation = HORIZONTAL }
        listOf(
            "◀" to EditCommand.MOVE_LEFT,
            "▲" to EditCommand.MOVE_UP,
            "▼" to EditCommand.MOVE_DOWN,
            "▶" to EditCommand.MOVE_RIGHT
        ).forEach { (label, cmd) ->
            row1.addView(buildToolButton(label, palette) { onEditCommand?.invoke(cmd) }, equalLp())
        }
        addView(row1, LayoutParams(LayoutParams.MATCH_PARENT, dp(48)).apply { bottomMargin = dp(8) })

        val row2 = LinearLayout(context).apply { orientation = HORIZONTAL }
        listOf(
            "Select All" to EditCommand.SELECT_ALL,
            "Copy" to EditCommand.COPY,
            "Cut" to EditCommand.CUT,
            "Paste" to EditCommand.PASTE
        ).forEach { (label, cmd) ->
            row2.addView(buildToolButton(label, palette) { onEditCommand?.invoke(cmd) }, equalLp())
        }
        addView(row2, LayoutParams(LayoutParams.MATCH_PARENT, dp(46)))
    }

    fun showTranslateHelper(
        palette: KeyboardPalette,
        sourceText: String,
        translatedText: String?,
        directionLabel: String
    ) {
        setBackgroundColor(palette.backgroundColor)
        removeAllViews()

        addView(buildHeader("Quick Translate ($directionLabel)", palette))

        val infoCard = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(palette.keyBackgroundColor)
            }
        }
        val srcView = TextView(context).apply {
            text = if (sourceText.isBlank()) "Type a phrase in the text field, then tap Translate." else "Source: $sourceText"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(palette.secondaryTextColor)
        }
        val dstView = TextView(context).apply {
            text = when {
                sourceText.isBlank() -> "Offline EN ↔ ID dictionary ready"
                translatedText != null -> "Translation: $translatedText"
                else -> "No offline match for \"$sourceText\""
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.primaryTextColor)
            setPadding(0, dp(4), 0, 0)
        }
        infoCard.addView(srcView)
        infoCard.addView(dstView)
        addView(infoCard, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        })

        if (translatedText != null) {
            val insertBtn = TextView(context).apply {
                text = "Replace / Insert \"$translatedText\""
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(palette.actionKeyColor)
                }
                setOnClickListener { onInsertTranslation?.invoke(translatedText) }
            }
            addView(insertBtn, LayoutParams(LayoutParams.MATCH_PARENT, dp(38)))
        }
    }

    fun showVoiceOverlay(
        palette: KeyboardPalette,
        isListening: Boolean,
        languageCode: String,
        statusText: String
    ) {
        setBackgroundColor(palette.backgroundColor)
        removeAllViews()

        addView(buildHeader("Voice Typing (${languageCode.uppercase()})", palette))

        val status = TextView(context).apply {
            text = statusText
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.primaryTextColor)
            setPadding(dp(8), dp(12), dp(8), dp(12))
        }
        addView(status, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val controls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        val langBtn = buildToolButton("Lang: ${languageCode.uppercase()}", palette) {
            onVoiceSwitchLanguage?.invoke()
        }
        controls.addView(langBtn, equalLp())

        val micBtn = TextView(context).apply {
            text = if (isListening) "⏹ Stop Listening" else "🎤 Tap to Speak"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(if (isListening) Color.parseColor("#FF3B30") else palette.actionKeyColor)
            }
            setOnClickListener { onVoiceToggle?.invoke() }
        }
        controls.addView(micBtn, LayoutParams(0, dp(44), 1.6f))
        addView(controls, LayoutParams(LayoutParams.MATCH_PARENT, dp(48)))
    }

    private fun buildHeader(titleText: String, palette: KeyboardPalette): LinearLayout {
        return LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
            val tv = TextView(context).apply {
                text = titleText
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(palette.primaryTextColor)
            }
            addView(tv, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            val close = TextView(context).apply {
                text = "Done"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(palette.actionKeyColor)
                setPadding(dp(8), dp(2), dp(4), dp(2))
                setOnClickListener { onClose?.invoke() }
            }
            addView(close)
        }
    }

    private fun buildToolButton(label: String, palette: KeyboardPalette, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(palette.primaryTextColor)
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(palette.keyBackgroundColor)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun equalLp(): LayoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
        marginEnd = dp(6)
    }

    private fun dp(v: Int): Int = (v * density).roundToInt()
}
