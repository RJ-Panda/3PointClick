package com.threepointclick

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class TouchSurface @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    companion object {
        const val STYLE_CLASSIC = 0
        const val STYLE_TACTICAL_SCOPE = 1
        const val STYLE_CYBER_HUD = 2
        const val STYLE_MINIMAL_AURA = 3
        const val STYLE_FLIGHT_COCKPIT = 4
    }

    var eventParser: TouchEventParser? = null
    var reticleStyle: Int = STYLE_CLASSIC

    // --- PAINTS FOR CLASSIC STYLE ---
    private val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAA2196F3.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val pointerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x332196F3.toInt()
        style = Paint.Style.FILL
    }
    private val leftClickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAA00E676.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val leftClickFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x3300E676.toInt()
        style = Paint.Style.FILL
    }
    private val rightClickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAAFF9100.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val rightClickFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33FF9100.toInt()
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 32f
        textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 0f, 2f, Color.BLACK)
    }

    // --- PAINTS FOR RETICLE STYLES ---
    private val reticleBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF64B5F6.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
    }
    private val reticleCenterDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF90CAF9.toInt()
        style = Paint.Style.FILL
    }
    private val arcInactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x554A5D78.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 14f
        strokeCap = Paint.Cap.ROUND
    }
    private val leftActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF00E676.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 18f
        strokeCap = Paint.Cap.ROUND
        setShadowLayer(16f, 0f, 0f, 0xFF00E676.toInt())
    }
    private val rightActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF9100.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 18f
        strokeCap = Paint.Cap.ROUND
        setShadowLayer(16f, 0f, 0f, 0xFFFF9100.toInt())
    }
    private val auraLeftActiveFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x4400E676.toInt()
        style = Paint.Style.FILL
    }
    private val auraRightActiveFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x44FF9100.toInt()
        style = Paint.Style.FILL
    }
    private val auraInactiveFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x12FFFFFF.toInt()
        style = Paint.Style.FILL
    }

    private val arcBounds = RectF()
    private val wingPath = Path()

    // Active touch coordinates for classic drawing
    private class TouchIndicator(val x: Float, val y: Float, val label: String, val role: Int)
    private val currentTouches = mutableListOf<TouchIndicator>()

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val parser = eventParser ?: return super.onTouchEvent(event)

        parser.handleTouchEvent(event)
        updateVisuals(event, parser)
        return true
    }

    private fun updateVisuals(event: MotionEvent, parser: TouchEventParser) {
        currentTouches.clear()
        if (event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL) {
            for (i in 0 until event.pointerCount) {
                val pid = event.getPointerId(i)
                val px = event.getX(i)
                val py = event.getY(i)

                val (label, role) = when (pid) {
                    parser.visualPointerId -> Pair("POINTER", 1)
                    parser.visualLeftId -> Pair("LEFT CLICK", 2)
                    parser.visualRightId -> Pair("RIGHT CLICK", 3)
                    else -> Pair("FINGER", 0)
                }
                currentTouches.add(TouchIndicator(px, py, label, role))
            }
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val parser = eventParser

        if (reticleStyle == STYLE_CLASSIC || parser == null) {
            drawClassicCircles(canvas)
        } else {
            drawCustomReticle(canvas, parser)
        }
    }

    private fun drawClassicCircles(canvas: Canvas) {
        for (touch in currentTouches) {
            val (stroke, fill) = when (touch.role) {
                1 -> Pair(pointerPaint, pointerFill)
                2 -> Pair(leftClickPaint, leftClickFill)
                3 -> Pair(rightClickPaint, rightClickFill)
                else -> Pair(pointerPaint, pointerFill)
            }

            canvas.drawCircle(touch.x, touch.y, 65f, fill)
            canvas.drawCircle(touch.x, touch.y, 65f, stroke)
            canvas.drawText(touch.label, touch.x, touch.y - 85f, textPaint)
        }
    }

    private fun drawCustomReticle(canvas: Canvas, parser: TouchEventParser) {
        // Find current pointer coordinates
        var cx = parser.lastPointerX
        var cy = parser.lastPointerY

        val pointerDown = parser.pointerId != -1
        if (!pointerDown && !parser.isLeftHeld && !parser.isRightHeld) {
            return
        }

        val isLeft = parser.isLeftHeld
        val isRight = parser.isRightHeld

        when (reticleStyle) {
            STYLE_TACTICAL_SCOPE -> {
                // Option 1: Split Tactical Scope
                val r = 75f
                arcBounds.set(cx - r, cy - r, cx + r, cy + r)

                // Central Crosshair & Guide marks
                canvas.drawCircle(cx, cy, 6f, reticleCenterDot)
                canvas.drawLine(cx - 45f, cy, cx - 22f, cy, reticleBasePaint)
                canvas.drawLine(cx + 22f, cy, cx + 45f, cy, reticleBasePaint)
                canvas.drawLine(cx, cy - 45f, cx, cy - 22f, reticleBasePaint)
                canvas.drawLine(cx, cy + 22f, cx, cy + 45f, reticleBasePaint)

                // Left Hemisphere (90° to 270°, covering left side)
                val leftP = if (isLeft) leftActivePaint else arcInactivePaint
                canvas.drawArc(arcBounds, 94f, 172f, false, leftP)

                // Right Hemisphere (270° to 90°, covering right side)
                val rightP = if (isRight) rightActivePaint else arcInactivePaint
                canvas.drawArc(arcBounds, 274f, 172f, false, rightP)
            }

            STYLE_CYBER_HUD -> {
                // Option 2: Cyber HUD with chevron brackets
                val r = 72f
                arcBounds.set(cx - r, cy - r, cx + r, cy + r)

                // Center Target Dot & Tick lines
                canvas.drawCircle(cx, cy, 5f, reticleCenterDot)
                canvas.drawLine(cx, cy - 42f, cx, cy - 26f, reticleBasePaint)
                canvas.drawLine(cx, cy + 26f, cx, cy + 42f, reticleBasePaint)

                // Left Arc + Chevron
                val leftP = if (isLeft) leftActivePaint else arcInactivePaint
                canvas.drawArc(arcBounds, 120f, 120f, false, leftP)
                val leftChevFill = if (isLeft) leftClickPaint else arcInactivePaint
                canvas.drawCircle(cx - r - 12f, cy, if (isLeft) 10f else 6f, leftChevFill)

                // Right Arc + Chevron
                val rightP = if (isRight) rightActivePaint else arcInactivePaint
                canvas.drawArc(arcBounds, 300f, 120f, false, rightP)
                val rightChevFill = if (isRight) rightClickPaint else arcInactivePaint
                canvas.drawCircle(cx + r + 12f, cy, if (isRight) 10f else 6f, rightChevFill)
            }

            STYLE_MINIMAL_AURA -> {
                // Option 3: Minimalist Dual Aura Wings
                val r = 65f
                arcBounds.set(cx - r, cy - r, cx + r, cy + r)

                // Thin center ring & dot
                canvas.drawCircle(cx, cy, 22f, reticleBasePaint)
                canvas.drawCircle(cx, cy, 5f, reticleCenterDot)

                // Left wing aura
                val leftFill = if (isLeft) auraLeftActiveFill else auraInactiveFill
                val leftStroke = if (isLeft) leftClickPaint else arcInactivePaint
                canvas.drawArc(arcBounds, 90f, 180f, true, leftFill)
                canvas.drawArc(arcBounds, 90f, 180f, false, leftStroke)

                // Right wing aura
                val rightFill = if (isRight) auraRightActiveFill else auraInactiveFill
                val rightStroke = if (isRight) rightClickPaint else arcInactivePaint
                canvas.drawArc(arcBounds, 270f, 180f, true, rightFill)
                canvas.drawArc(arcBounds, 270f, 180f, false, rightStroke)
            }

            STYLE_FLIGHT_COCKPIT -> {
                // Option 5: Flight Cockpit Brackets
                // Horizon center crosshair
                canvas.drawCircle(cx, cy, 18f, reticleBasePaint)
                canvas.drawCircle(cx, cy, 5f, reticleCenterDot)
                canvas.drawLine(cx - 35f, cy, cx - 18f, cy, reticleBasePaint)
                canvas.drawLine(cx + 18f, cy, cx + 35f, cy, reticleBasePaint)
                canvas.drawLine(cx, cy - 35f, cx, cy - 18f, reticleBasePaint)

                // Left Wing Bracket [
                wingPath.reset()
                wingPath.moveTo(cx - 48f, cy - 55f)
                wingPath.lineTo(cx - 72f, cy - 40f)
                wingPath.lineTo(cx - 72f, cy + 40f)
                wingPath.lineTo(cx - 48f, cy + 55f)
                val leftP = if (isLeft) leftActivePaint else arcInactivePaint
                canvas.drawPath(wingPath, leftP)

                // Right Wing Bracket ]
                wingPath.reset()
                wingPath.moveTo(cx + 48f, cy - 55f)
                wingPath.lineTo(cx + 72f, cy - 40f)
                wingPath.lineTo(cx + 72f, cy + 40f)
                wingPath.lineTo(cx + 48f, cy + 55f)
                val rightP = if (isRight) rightActivePaint else arcInactivePaint
                canvas.drawPath(wingPath, rightP)
            }
        }
    }
}
