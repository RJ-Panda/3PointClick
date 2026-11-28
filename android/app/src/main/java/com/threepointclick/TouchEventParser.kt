package com.threepointclick

import android.view.MotionEvent
import kotlin.math.roundToInt

enum class TouchState {
    IDLE,
    TRACKING
}

class TouchEventParser(
    private val sender: EventSender,
    var speedMultiplier: Float = 1.5f
) {
    var state: TouchState = TouchState.IDLE
        private set

    var pointerId: Int = -1
        private set

    var leftClickFingerId: Int = -1
        private set
    var rightClickFingerId: Int = -1
        private set

    val isLeftHeld: Boolean get() = leftClickFingerId != -1
    val isRightHeld: Boolean get() = rightClickFingerId != -1

    var lastPointerX: Float = 0f
        private set
    var lastPointerY: Float = 0f
        private set
    private var pointerDownTime: Long = 0L

    // Public finger roles for visual feedback
    var visualPointerId: Int = -1
        private set
    var visualLeftId: Int = -1
        private set
    var visualRightId: Int = -1
        private set

    fun handleTouchEvent(event: MotionEvent) {
        val action = event.actionMasked
        val actionIndex = event.actionIndex

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                // First finger touching down on the screen
                val id = event.getPointerId(0)
                pointerId = id
                visualPointerId = id
                leftClickFingerId = -1
                rightClickFingerId = -1
                visualLeftId = -1
                visualRightId = -1
                lastPointerX = event.getX(0)
                lastPointerY = event.getY(0)
                pointerDownTime = event.eventTime
                state = TouchState.TRACKING
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                val newId = event.getPointerId(actionIndex)
                val newX = event.getX(actionIndex)
                val newY = event.getY(actionIndex)

                // 1. If pointer was lifted during repositioning/clutching, this new finger reclaims the pointer
                // only if it lands on the valid side of any currently held click(s).
                if (pointerId == -1) {
                    if (isValidPointerPosition(event, newX)) {
                        pointerId = newId
                        visualPointerId = newId
                        lastPointerX = newX
                        lastPointerY = newY
                        state = TouchState.TRACKING
                    }
                    return
                }

                val pointerIdx = event.findPointerIndex(pointerId)
                if (pointerIdx == -1) {
                    // Pointer lost, promote this finger to pointer only if position is valid
                    if (isValidPointerPosition(event, newX)) {
                        pointerId = newId
                        visualPointerId = newId
                        lastPointerX = newX
                        lastPointerY = newY
                        state = TouchState.TRACKING
                    } else {
                        pointerId = -1
                        visualPointerId = -1
                    }
                    return
                }

                val curPointerX = event.getX(pointerIdx)

                // Simultaneous initial touches check within 25ms: center-most finger wins as pointer
                if (state == TouchState.TRACKING && leftClickFingerId == -1 && rightClickFingerId == -1 && (event.eventTime - pointerDownTime) < 25) {
                    if (event.pointerCount >= 3) {
                        val touches = (0 until 3).map { idx ->
                            Triple(event.getPointerId(idx), event.getX(idx), event.getY(idx))
                        }.sortedBy { it.second }

                        val centerTouch = touches[1]
                        pointerId = centerTouch.first
                        visualPointerId = pointerId
                        lastPointerX = centerTouch.second
                        lastPointerY = centerTouch.third
                        return
                    }
                }

                // Dual-slot independent click assignment
                if (newX < curPointerX) {
                    // Touch is on the LEFT of the pointer
                    if (leftClickFingerId == -1) {
                        leftClickFingerId = newId
                        visualLeftId = newId
                        sender.sendLeftClick("DOWN")
                    }
                } else {
                    // Touch is on the RIGHT of the pointer
                    if (rightClickFingerId == -1) {
                        rightClickFingerId = newId
                        visualRightId = newId
                        sender.sendRightClick("DOWN")
                    }
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (pointerId != -1) {
                    val pointerIdx = event.findPointerIndex(pointerId)
                    if (pointerIdx != -1) {
                        val currentX = event.getX(pointerIdx)
                        val currentY = event.getY(pointerIdx)

                        val rawDx = currentX - lastPointerX
                        val rawDy = currentY - lastPointerY

                        val dx = (rawDx * speedMultiplier).roundToInt()
                        val dy = (rawDy * speedMultiplier).roundToInt()

                        if (dx != 0 || dy != 0) {
                            sender.sendMove(dx, dy)
                            lastPointerX = currentX
                            lastPointerY = currentY
                        }
                    }
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val liftedId = event.getPointerId(actionIndex)

                if (liftedId == leftClickFingerId) {
                    // Left click finger released
                    sender.sendLeftClick("UP")
                    leftClickFingerId = -1
                    visualLeftId = -1
                    if (pointerId == -1 && rightClickFingerId == -1) {
                        resetState()
                    }
                } else if (liftedId == rightClickFingerId) {
                    // Right click finger released
                    sender.sendRightClick("UP")
                    rightClickFingerId = -1
                    visualRightId = -1
                    if (pointerId == -1 && leftClickFingerId == -1) {
                        resetState()
                    }
                } else if (liftedId == pointerId) {
                    // Pointer finger lifted!
                    if (leftClickFingerId != -1 || rightClickFingerId != -1) {
                        // CLUTCHING / REPOSITIONING: A click is currently held down!
                        // Do NOT release the click(s). Allow the user to reposition the pointer.
                        pointerId = -1
                        visualPointerId = -1
                    } else {
                        // No click was held, normal release
                        resetState()
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // All touches lifted from screen
                if (leftClickFingerId != -1) {
                    sender.sendLeftClick("UP")
                }
                if (rightClickFingerId != -1) {
                    sender.sendRightClick("UP")
                }
                resetState()
            }
        }
    }

    private fun isValidPointerPosition(event: MotionEvent, x: Float): Boolean {
        val leftIdx = if (leftClickFingerId != -1) event.findPointerIndex(leftClickFingerId) else -1
        val rightIdx = if (rightClickFingerId != -1) event.findPointerIndex(rightClickFingerId) else -1

        val validLeft = leftIdx == -1 || x > event.getX(leftIdx)
        val validRight = rightIdx == -1 || x < event.getX(rightIdx)
        return validLeft && validRight
    }

    private fun resetState() {
        state = TouchState.IDLE
        pointerId = -1
        leftClickFingerId = -1
        rightClickFingerId = -1
        visualPointerId = -1
        visualLeftId = -1
        visualRightId = -1
    }
}
