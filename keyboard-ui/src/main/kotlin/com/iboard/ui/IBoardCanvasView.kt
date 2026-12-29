package com.iboard.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.iboard.engine.KeyAction
import com.iboard.engine.KeySpec
import com.iboard.engine.KeyStyle
import com.iboard.engine.KeyboardLayout
import com.iboard.engine.KeyboardMode
import com.iboard.engine.ShiftState
import com.iboard.gesture.KeyPoint
import com.iboard.gesture.TrailPoint
import com.iboard.themes.KeyboardPalette
import com.iboard.themes.KeyboardPreferences
import com.iboard.themes.ThemePresets
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

interface KeyboardCanvasListener {
    fun onKeyPressedFeedback(key: KeySpec)
    fun onKeyAction(key: KeySpec)
    fun onAlternateSelected(text: String)
    fun onGestureCompleted(rawPath: List<KeyPoint>, keyCenters: Map<Char, KeyPoint>, keyUnitWidth: Float)
    fun onSpacebarCursorMove(deltaSteps: Int)
    fun onSpacebarCursorModeChanged(active: Boolean)
    fun onSwipeDeleteWord()
}

/**
 * Low-latency Canvas-rendered iOS-authentic keyboard surface supporting:
 * - Authentic iPhone key proportions, shadows, rounded corners, and icons
 * - Enlarged iOS key preview popups and long-press accented character popups
 * - Continuous swipe typing with smooth fading trail
 * - Long-press / drag spacebar cursor trackpad mode
 * - Swipe-left from backspace word deletion
 * - Repeating backspace on hold
 */
class IBoardCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var listener: KeyboardCanvasListener? = null

    private data class KeySlot(
        val spec: KeySpec,
        val rect: RectF
    )

    private var layout: KeyboardLayout? = null
    private var shiftState: ShiftState = ShiftState.OFF
    private var palette: KeyboardPalette = ThemePresets.IosLight
    private var preferences: KeyboardPreferences = KeyboardPreferences()

    private val keySlots = mutableListOf<KeySlot>()
    private val keyCenters = mutableMapOf<Char, KeyPoint>()
    private var keyUnitWidthPx: Float = 80f

    private var activeSlot: KeySlot? = null
    private var isLongPressTriggered = false
    private var isSpaceCursorMode = false
    private var isSwipingText = false
    private var isSwipeDeleting = false

    private var downX = 0f
    private var downY = 0f
    private var lastCursorX = 0f
    private var lastSwipeDeleteX = 0f

    private val swipePath = mutableListOf<KeyPoint>()
    private val trailPoints = mutableListOf<TrailPoint>()

    private val popupOverlay by lazy { KeyPopupOverlay(this) }
    private val handler = Handler(Looper.getMainLooper())

    private var longPressRunnable: Runnable? = null
    private var backspaceRepeatRunnable: Runnable? = null
    private var trailFadeRunnable: Runnable? = null

    private val density = resources.displayMetrics.density

    private fun spToPx(sp: Float): Float = android.util.TypedValue.applyDimension(
        android.util.TypedValue.COMPLEX_UNIT_SP,
        sp,
        resources.displayMetrics
    )

    // Reusable paints for zero-allocation draw passes
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val tempRect = RectF()
    private val tempPath = Path()

    fun updateState(
        layout: KeyboardLayout,
        shiftState: ShiftState,
        palette: KeyboardPalette,
        preferences: KeyboardPreferences
    ) {
        this.layout = layout
        this.shiftState = shiftState
        this.palette = palette
        this.preferences = preferences
        recomputeKeyGeometry()
        requestLayout()
        invalidate()
    }

    fun dismissPopups() {
        cancelTimers()
        popupOverlay.dismissAll()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val rowCount = layout?.rows?.size ?: 4
        val baseRowHeightDp = if (rowCount >= 5) 45f else 53f
        val desiredHeight = (rowCount * baseRowHeightDp * preferences.heightScale * density).roundToInt()
        setMeasuredDimension(width, desiredHeight)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recomputeKeyGeometry()
    }

    private fun recomputeKeyGeometry() {
        keySlots.clear()
        keyCenters.clear()

        val currentLayout = layout ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val outerPadX = 3f * density
        val topPad = 6f * density
        val bottomPad = 6f * density
        val hGap = preferences.keyHorizontalSpacingDp * density
        val vGap = preferences.keyVerticalSpacingDp * density

        val rows = currentLayout.rows
        val rowCount = rows.size
        val usableWidth = w - outerPadX * 2f
        val usableHeight = h - topPad - bottomPad - vGap * (rowCount - 1)
        val rowHeight = (usableHeight / rowCount).coerceAtLeast(24f * density)

        val totalUnits = currentLayout.totalUnitsPerRow
        keyUnitWidthPx = usableWidth / totalUnits

        var y = topPad
        for (row in rows) {
            val rowWeightSum = row.keys.sumOf { it.widthWeight.toDouble() }.toFloat().coerceAtLeast(1f)
            var x = outerPadX
            for (key in row.keys) {
                val cellWidth = (key.widthWeight / rowWeightSum) * usableWidth
                if (!key.isSpacer) {
                    val rect = RectF(
                        x + hGap / 2f,
                        y,
                        x + cellWidth - hGap / 2f,
                        y + rowHeight
                    )
                    keySlots += KeySlot(key, rect)
                    val action = key.action
                    if (action is KeyAction.Character && action.char.length == 1) {
                        val c = action.char[0].lowercaseChar()
                        if (c in 'a'..'z') {
                            keyCenters[c] = KeyPoint(rect.centerX(), rect.centerY())
                        }
                    }
                }
                x += cellWidth
            }
            y += rowHeight + vGap
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bgPaint.color = palette.backgroundColor
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cornerRadius = preferences.keyCornerRadiusDp * density
        val shadowOffset = 1.2f * density

        for (slot in keySlots) {
            val key = slot.spec
            val rect = slot.rect
            val isPressed = activeSlot === slot && !isSwipingText

            // 1. iOS bottom drop bevel shadow
            shadowPaint.color = palette.keyShadowColor
            tempRect.set(rect.left, rect.top + shadowOffset, rect.right, rect.bottom + shadowOffset)
            canvas.drawRoundRect(tempRect, cornerRadius, cornerRadius, shadowPaint)

            // 2. Key body fill
            keyPaint.color = when {
                key.style == KeyStyle.ACTION -> palette.actionKeyColor
                key.style == KeyStyle.SPECIAL -> {
                    if (isPressed) palette.specialKeyPressedColor else palette.specialKeyColor
                }
                else -> {
                    if (isPressed) palette.keyPressedColor else palette.keyBackgroundColor
                }
            }
            if (isPressed && key.style == KeyStyle.ACTION) {
                keyPaint.alpha = 215
            } else {
                keyPaint.alpha = 255
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, keyPaint)

            if (preferences.showKeyBorder) {
                borderPaint.color = palette.keyBorderColor
                borderPaint.strokeWidth = 0.8f * density
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
            }

            if (isSpaceCursorMode && key.action !is KeyAction.Space) {
                // Authentic iOS trackpad dimming
                continue
            }

            drawKeyForeground(canvas, key, rect)
        }

        drawGestureTrail(canvas)
    }

    private fun drawKeyForeground(canvas: Canvas, key: KeySpec, rect: RectF) {
        val textColor = if (key.style == KeyStyle.ACTION) {
            palette.actionKeyTextColor
        } else {
            palette.primaryTextColor
        }

        when (key.action) {
            is KeyAction.Shift -> drawShiftIcon(canvas, rect, textColor)
            is KeyAction.Backspace -> drawBackspaceIcon(canvas, rect, textColor)
            is KeyAction.SwitchLanguage -> drawLanguageKey(canvas, key.label, rect, textColor)
            else -> {
                val isSpecial = key.style == KeyStyle.SPECIAL ||
                    key.style == KeyStyle.ACTION ||
                    key.style == KeyStyle.SPACE
                val baseSizeSp = if (isSpecial) {
                    (preferences.fontSizeSp * 0.68f).coerceIn(13f, 17f)
                } else if (key.subLabel != null) {
                    preferences.fontSizeSp * 0.92f
                } else {
                    preferences.fontSizeSp
                }

                textPaint.color = textColor
                textPaint.textSize = spToPx(baseSizeSp)
                textPaint.typeface = if (isSpecial) {
                    Typeface.create("sans-serif", Typeface.NORMAL)
                } else {
                    Typeface.create("sans-serif-light", Typeface.NORMAL)
                }

                if (key.subLabel != null) {
                    val mainY = rect.centerY() - 2f * density
                    canvas.drawText(key.label, rect.centerX(), mainY, textPaint)
                    subTextPaint.color = palette.secondaryTextColor
                    subTextPaint.textSize = spToPx(9.5f)
                    canvas.drawText(key.subLabel!!, rect.centerX(), rect.bottom - 6f * density, subTextPaint)
                } else {
                    val fm = textPaint.fontMetrics
                    val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
                    canvas.drawText(key.label, rect.centerX(), baseline, textPaint)
                }
            }
        }
    }

    private fun drawShiftIcon(canvas: Canvas, rect: RectF, color: Int) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = minOf(rect.width(), rect.height()) * 0.24f

        tempPath.reset()
        tempPath.moveTo(cx, cy - size)
        tempPath.lineTo(cx + size, cy)
        tempPath.lineTo(cx + size * 0.44f, cy)
        tempPath.lineTo(cx + size * 0.44f, cy + size * 0.78f)
        tempPath.lineTo(cx - size * 0.44f, cy + size * 0.78f)
        tempPath.lineTo(cx - size * 0.44f, cy)
        tempPath.lineTo(cx - size, cy)
        tempPath.close()

        iconPaint.color = color
        iconPaint.strokeWidth = 1.7f * density
        iconPaint.style = if (shiftState == ShiftState.OFF) Paint.Style.STROKE else Paint.Style.FILL_AND_STROKE
        canvas.drawPath(tempPath, iconPaint)

        if (shiftState == ShiftState.CAPS_LOCK) {
            iconPaint.style = Paint.Style.FILL
            canvas.drawRect(
                cx - size * 0.46f,
                cy + size * 0.98f,
                cx + size * 0.46f,
                cy + size * 1.18f,
                iconPaint
            )
        }
    }

    private fun drawBackspaceIcon(canvas: Canvas, rect: RectF, color: Int) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val w = minOf(rect.width(), rect.height()) * 0.34f
        val h = w * 0.72f

        tempPath.reset()
        tempPath.moveTo(cx - w * 1.0f, cy)
        tempPath.lineTo(cx - w * 0.45f, cy - h)
        tempPath.lineTo(cx + w * 0.95f, cy - h)
        tempPath.lineTo(cx + w * 0.95f, cy + h)
        tempPath.lineTo(cx - w * 0.45f, cy + h)
        tempPath.close()

        iconPaint.color = color
        iconPaint.strokeWidth = 1.6f * density
        iconPaint.style = Paint.Style.STROKE
        canvas.drawPath(tempPath, iconPaint)

        // X inside backspace badge
        val xr = h * 0.38f
        val xCenter = cx + w * 0.22f
        canvas.drawLine(xCenter - xr, cy - xr, xCenter + xr, cy + xr, iconPaint)
        canvas.drawLine(xCenter + xr, cy - xr, xCenter - xr, cy + xr, iconPaint)
    }

    private fun drawLanguageKey(canvas: Canvas, label: String, rect: RectF, color: Int) {
        val cx = rect.centerX() - 7f * density
        val cy = rect.centerY()
        val r = 7.5f * density

        iconPaint.color = color
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = 1.3f * density
        canvas.drawCircle(cx, cy, r, iconPaint)
        canvas.drawOval(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r, iconPaint)
        canvas.drawLine(cx - r, cy, cx + r, cy, iconPaint)

        subTextPaint.color = color
        subTextPaint.textSize = spToPx(10f)
        val fm = subTextPaint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, rect.centerX() + 10f * density, baseline, subTextPaint)
    }

    private fun drawGestureTrail(canvas: Canvas) {
        if (trailPoints.size < 2) return
        val now = System.currentTimeMillis()
        trailPoints.removeAll { now - it.timestampMs > 420L }
        if (trailPoints.size < 2) return

        for (i in 1 until trailPoints.size) {
            val p0 = trailPoints[i - 1]
            val p1 = trailPoints[i]
            val age = (now - p1.timestampMs).coerceIn(0L, 420L)
            val life = 1f - age / 420f
            trailPaint.color = palette.gestureTrailColor
            trailPaint.alpha = (life * 190).toInt().coerceIn(0, 255)
            trailPaint.strokeWidth = (2.5f + life * 5.5f) * density
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, trailPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                handleTouchDown(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                handleTouchMove(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_UP -> {
                handleTouchUp()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                resetTouchState()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleTouchDown(x: Float, y: Float) {
        cancelTimers()
        downX = x
        downY = y
        lastCursorX = x
        lastSwipeDeleteX = x
        isLongPressTriggered = false
        isSpaceCursorMode = false
        isSwipingText = false
        isSwipeDeleting = false
        swipePath.clear()

        val slot = findKeyAt(x, y)
        activeSlot = slot
        invalidate()

        if (slot == null) return
        val key = slot.spec
        listener?.onKeyPressedFeedback(key)

        if (key.supportsPopup && preferences.showKeyPopup) {
            popupOverlay.showKeyPreview(
                label = key.label,
                keyLeftInAnchor = slot.rect.left,
                keyTopInAnchor = slot.rect.top,
                keyWidth = slot.rect.width(),
                keyHeight = slot.rect.height(),
                palette = palette
            )
        }

        if (key.action is KeyAction.Character &&
            layout?.mode == KeyboardMode.ALPHA &&
            preferences.swipeTypingEnabled
        ) {
            swipePath += KeyPoint(x, y)
            trailPoints += TrailPoint(x, y, System.currentTimeMillis())
        }

        // Long-press handling (accents or spacebar trackpad)
        if (key.longPressAlternates.isNotEmpty() || key.action is KeyAction.Space) {
            val lp = Runnable {
                if (isSwipingText || isSwipeDeleting) return@Runnable
                isLongPressTriggered = true
                if (key.action is KeyAction.Space) {
                    isSpaceCursorMode = true
                    listener?.onSpacebarCursorModeChanged(true)
                    invalidate()
                } else if (key.longPressAlternates.isNotEmpty()) {
                    popupOverlay.showAlternates(
                        alternates = key.longPressAlternates,
                        keyLeftInAnchor = slot.rect.left,
                        keyTopInAnchor = slot.rect.top,
                        keyWidth = slot.rect.width(),
                        palette = palette
                    )
                }
            }
            longPressRunnable = lp
            handler.postDelayed(lp, LONG_PRESS_TIMEOUT_MS)
        }

        // Backspace auto-repeat on hold
        if (key.repeatable && key.action is KeyAction.Backspace) {
            val repeatTask = object : Runnable {
                override fun run() {
                    if (isSwipeDeleting || activeSlot?.spec?.action !is KeyAction.Backspace) return
                    listener?.onKeyAction(key)
                    handler.postDelayed(this, 65L)
                }
            }
            backspaceRepeatRunnable = repeatTask
            handler.postDelayed(repeatTask, 380L)
        }
    }

    private fun handleTouchMove(x: Float, y: Float) {
        val currentActive = activeSlot ?: return
        val dist = hypot(x - downX, y - downY)

        if (popupOverlay.isShowingAlternates()) {
            popupOverlay.updateAlternateSelection(x, palette)
            return
        }

        // Spacebar cursor trackpad movement (via long-press OR horizontal drag on spacebar)
        if (currentActive.spec.action is KeyAction.Space) {
            if (!isSpaceCursorMode && abs(x - downX) > 16f * density) {
                cancelLongPressTimer()
                isSpaceCursorMode = true
                listener?.onSpacebarCursorModeChanged(true)
                invalidate()
            }
            if (isSpaceCursorMode) {
                val stepPx = 11f * density
                val delta = x - lastCursorX
                val steps = (delta / stepPx).toInt()
                if (steps != 0) {
                    lastCursorX += steps * stepPx
                    listener?.onSpacebarCursorMove(steps)
                }
                return
            }
        }

        // Swipe-left from Backspace deletes whole words
        if (currentActive.spec.action is KeyAction.Backspace) {
            if (!isSwipeDeleting && (downX - x) > 28f * density) {
                isSwipeDeleting = true
                cancelTimers()
                lastSwipeDeleteX = x
                listener?.onSwipeDeleteWord()
                return
            }
            if (isSwipeDeleting) {
                val stepPx = 38f * density
                if ((lastSwipeDeleteX - x) >= stepPx) {
                    lastSwipeDeleteX = x
                    listener?.onSwipeDeleteWord()
                }
                return
            }
        }

        // Continuous gesture / swipe typing on ALPHA keyboard
        val canSwipeType = preferences.swipeTypingEnabled &&
            layout?.mode == KeyboardMode.ALPHA &&
            currentActive.spec.action is KeyAction.Character

        if (canSwipeType && dist > 22f * density && !isLongPressTriggered) {
            if (!isSwipingText) {
                isSwipingText = true
                cancelLongPressTimer()
                popupOverlay.dismissPreview()
            }
            swipePath += KeyPoint(x, y)
            trailPoints += TrailPoint(x, y, System.currentTimeMillis())
            scheduleTrailFade()
            invalidate()
            return
        }

        // Standard touch tracking across keys when not swiping
        if (!isSwipingText && !isLongPressTriggered) {
            val hovered = findKeyAt(x, y)
            if (hovered != null && hovered !== activeSlot) {
                activeSlot = hovered
                cancelLongPressTimer()
                cancelBackspaceRepeat()
                if (hovered.spec.supportsPopup && preferences.showKeyPopup) {
                    popupOverlay.showKeyPreview(
                        label = hovered.spec.label,
                        keyLeftInAnchor = hovered.rect.left,
                        keyTopInAnchor = hovered.rect.top,
                        keyWidth = hovered.rect.width(),
                        keyHeight = hovered.rect.height(),
                        palette = palette
                    )
                } else {
                    popupOverlay.dismissPreview()
                }
                invalidate()
            }
        }
    }

    private fun handleTouchUp() {
        cancelTimers()

        when {
            popupOverlay.isShowingAlternates() -> {
                val chosen = popupOverlay.getSelectedAlternate()
                popupOverlay.dismissAlternates()
                if (chosen != null) {
                    listener?.onAlternateSelected(chosen)
                }
            }
            isSpaceCursorMode -> {
                listener?.onSpacebarCursorModeChanged(false)
            }
            isSwipeDeleting -> {
                // Word deletions already performed progressively
            }
            isSwipingText -> {
                if (swipePath.size >= 3) {
                    listener?.onGestureCompleted(
                        rawPath = swipePath.toList(),
                        keyCenters = keyCenters.toMap(),
                        keyUnitWidth = keyUnitWidthPx
                    )
                }
                scheduleTrailFade()
            }
            else -> {
                activeSlot?.let { listener?.onKeyAction(it.spec) }
            }
        }

        resetTouchState()
    }

    private fun resetTouchState() {
        cancelTimers()
        popupOverlay.dismissAll()
        if (isSpaceCursorMode) {
            listener?.onSpacebarCursorModeChanged(false)
        }
        activeSlot = null
        isLongPressTriggered = false
        isSpaceCursorMode = false
        isSwipingText = false
        isSwipeDeleting = false
        swipePath.clear()
        invalidate()
    }

    private fun findKeyAt(x: Float, y: Float): KeySlot? {
        keySlots.firstOrNull { it.rect.contains(x, y) }?.let { return it }
        // Nearest key fallback within row gaps so rapid typing never drops touches
        var best: KeySlot? = null
        var bestDist = Float.MAX_VALUE
        for (slot in keySlots) {
            val dx = when {
                x < slot.rect.left -> slot.rect.left - x
                x > slot.rect.right -> x - slot.rect.right
                else -> 0f
            }
            val dy = when {
                y < slot.rect.top -> slot.rect.top - y
                y > slot.rect.bottom -> y - slot.rect.bottom
                else -> 0f
            }
            val d = dx * dx + dy * dy
            if (d < bestDist) {
                bestDist = d
                best = slot
            }
        }
        return if (bestDist <= (26f * density) * (26f * density)) best else null
    }

    private fun scheduleTrailFade() {
        trailFadeRunnable?.let { handler.removeCallbacks(it) }
        val r = object : Runnable {
            override fun run() {
                invalidate()
                if (trailPoints.isNotEmpty()) {
                    handler.postDelayed(this, 32L)
                }
            }
        }
        trailFadeRunnable = r
        handler.postDelayed(r, 32L)
    }

    private fun cancelLongPressTimer() {
        longPressRunnable?.let { handler.removeCallbacks(it) }
        longPressRunnable = null
    }

    private fun cancelBackspaceRepeat() {
        backspaceRepeatRunnable?.let { handler.removeCallbacks(it) }
        backspaceRepeatRunnable = null
    }

    private fun cancelTimers() {
        cancelLongPressTimer()
        cancelBackspaceRepeat()
    }

    companion object {
        private const val LONG_PRESS_TIMEOUT_MS = 380L
    }
}
