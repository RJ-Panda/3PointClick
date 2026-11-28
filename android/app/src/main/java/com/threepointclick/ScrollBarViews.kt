package com.threepointclick

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/**
 * Vertical Scroll Bar: Edge-to-edge touch activation zone with an inset floating pill design.
 */
class VerticalScrollBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onScrollListener: ((dy: Int) -> Unit)? = null
    var isRightSide: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private var isPressedState = false
    private var lastY = 0f
    private var accumulatedDelta = 0f
    private val scrollThresholdPx = 16f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xDD1E232E.toInt()
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = 0x33FFFFFF.toInt()
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        color = 0xCCFFFFFF.toInt()
    }

    private val pillRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        // Visual pill width = 42dp equivalent
        val pillWidth = dpToPx(38f)
        val edgeInset = dpToPx(10f)

        // Keep aesthetic floating margin from the bezel, while hitbox covers full w
        val pillLeft = if (isRightSide) w - pillWidth - edgeInset else edgeInset
        val pillRight = pillLeft + pillWidth
        val pillTop = dpToPx(8f)
        val pillBottom = h - dpToPx(8f)
        val radius = pillWidth / 2f

        pillRect.set(pillLeft, pillTop, pillRight, pillBottom)

        bgPaint.color = if (isPressedState) 0xEE2E384D.toInt() else 0xDD1E232E.toInt()
        canvas.drawRoundRect(pillRect, radius, radius, bgPaint)
        canvas.drawRoundRect(pillRect, radius, radius, strokePaint)

        // Center white line
        val lineX = pillRect.centerX()
        val lineStartY = pillTop + radius + 10f
        val lineEndY = pillBottom - radius - 10f
        if (lineEndY > lineStartY) {
            canvas.drawLine(lineX, lineStartY, lineX, lineEndY, linePaint)
        }
    }

    private fun dpToPx(dp: Float): Float = dp * resources.displayMetrics.density

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isPressedState = true
                lastY = event.y
                accumulatedDelta = 0f
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = event.y - lastY
                lastY = event.y
                accumulatedDelta += dy

                // Invert dy: dragging finger DOWN scrolls page DOWN
                val steps = (-accumulatedDelta / scrollThresholdPx).toInt()
                if (steps != 0) {
                    onScrollListener?.invoke(steps)
                    accumulatedDelta -= (-steps * scrollThresholdPx)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isPressedState = false
                accumulatedDelta = 0f
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

/**
 * Horizontal Scroll Bar: Edge-to-edge touch activation zone with an inset floating pill design.
 */
class HorizontalScrollBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onScrollListener: ((dx: Int) -> Unit)? = null
    var isBottom: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private var isPressedState = false
    private var lastX = 0f
    private var accumulatedDelta = 0f
    private val scrollThresholdPx = 16f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xDD1E232E.toInt()
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = 0x33FFFFFF.toInt()
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        color = 0xCCFFFFFF.toInt()
    }

    private val pillRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        val pillHeight = dpToPx(38f)
        val edgeInset = dpToPx(10f)

        val pillTop = if (isBottom) h - pillHeight - edgeInset else edgeInset
        val pillBottom = pillTop + pillHeight
        val pillLeft = dpToPx(12f)
        val pillRight = w - dpToPx(12f)
        val radius = pillHeight / 2f

        pillRect.set(pillLeft, pillTop, pillRight, pillBottom)

        bgPaint.color = if (isPressedState) 0xEE2E384D.toInt() else 0xDD1E232E.toInt()
        canvas.drawRoundRect(pillRect, radius, radius, bgPaint)
        canvas.drawRoundRect(pillRect, radius, radius, strokePaint)

        // Center white line
        val lineY = pillRect.centerY()
        val lineStartX = pillLeft + radius + 10f
        val lineEndX = pillRight - radius - 10f
        if (lineEndX > lineStartX) {
            canvas.drawLine(lineStartX, lineY, lineEndX, lineY, linePaint)
        }
    }

    private fun dpToPx(dp: Float): Float = dp * resources.displayMetrics.density

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isPressedState = true
                lastX = event.x
                accumulatedDelta = 0f
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX
                lastX = event.x
                accumulatedDelta += dx

                val steps = (accumulatedDelta / scrollThresholdPx).toInt()
                if (steps != 0) {
                    onScrollListener?.invoke(steps)
                    accumulatedDelta -= (steps * scrollThresholdPx)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isPressedState = false
                accumulatedDelta = 0f
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

/**
 * 3rd Click (Middle Click) Button: Perfectly round, no label, tactile feedback.
 */
class MiddleClickButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onMiddleClickListener: ((action: String) -> Unit)? = null
    var isRightSide: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private var isPressedState = false

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = 0x44FFFFFF.toInt()
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xAAFFFFFF.toInt()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        val btnSize = dpToPx(38f)
        val edgeInset = dpToPx(10f)

        val cx = if (isRightSide) w - (btnSize / 2f) - edgeInset else edgeInset + (btnSize / 2f)
        val cy = h / 2f
        val radius = (btnSize / 2f) - 2f

        bgPaint.color = if (isPressedState) 0xFF1976D2.toInt() else 0xDD1E232E.toInt()
        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, strokePaint)

        // Subtle center dot indicator
        dotPaint.color = if (isPressedState) Color.WHITE else 0x88FFFFFF.toInt()
        canvas.drawCircle(cx, cy, 5f, dotPaint)
    }

    private fun dpToPx(dp: Float): Float = dp * resources.displayMetrics.density

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isPressedState = true
                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                onMiddleClickListener?.invoke("DOWN")
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isPressedState) {
                    isPressedState = false
                    onMiddleClickListener?.invoke("UP")
                    invalidate()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
