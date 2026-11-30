package com.example.game.engine

import android.view.MotionEvent
import com.example.game.model.BladeTrailBuffer
import kotlin.math.hypot

/**
 * High-precision touch processor that consumes MotionEvent historical samples so fast
 * finger swipes never skip over geometric targets on 60Hz–120Hz displays.
 */
class TouchInputProcessor(
    private val trailBuffer: BladeTrailBuffer,
    private val minSegmentPx: Float,
) {
    interface Listener {
        fun onStrokeStarted()
        fun onSwipeSegment(x1: Float, y1: Float, x2: Float, y2: Float, speedPxPerSec: Float)
        fun onStrokeEnded()
    }

    private var activePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var lastX: Float = 0f
    private var lastY: Float = 0f
    private var lastTimeMs: Long = 0L

    fun reset() {
        activePointerId = MotionEvent.INVALID_POINTER_ID
        trailBuffer.clear()
    }

    fun onTouchEvent(event: MotionEvent, listener: Listener): Boolean {
        val action = event.actionMasked
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                lastX = event.x
                lastY = event.y
                lastTimeMs = event.eventTime
                trailBuffer.clear()
                trailBuffer.add(lastX, lastY, System.nanoTime())
                listener.onStrokeStarted()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0) return false

                val nowNs = System.nanoTime()
                val historySize = event.historySize
                for (h in 0 until historySize) {
                    val hx = event.getHistoricalX(pointerIndex, h)
                    val hy = event.getHistoricalY(pointerIndex, h)
                    val hTimeMs = event.getHistoricalEventTime(h)
                    processPoint(hx, hy, hTimeMs, nowNs, listener)
                }
                processPoint(
                    event.getX(pointerIndex),
                    event.getY(pointerIndex),
                    event.eventTime,
                    nowNs,
                    listener,
                )
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val upIndex = event.actionIndex
                if (event.getPointerId(upIndex) == activePointerId) {
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    listener.onStrokeEnded()
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (activePointerId != MotionEvent.INVALID_POINTER_ID) {
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    listener.onStrokeEnded()
                }
                return true
            }
        }
        return false
    }

    private fun processPoint(
        x: Float,
        y: Float,
        eventTimeMs: Long,
        nowNs: Long,
        listener: Listener,
    ) {
        val dist = hypot(x - lastX, y - lastY)
        if (dist >= minSegmentPx) {
            val dtSec = ((eventTimeMs - lastTimeMs).coerceAtLeast(1L)) / 1000f
            val speed = dist / dtSec
            trailBuffer.add(x, y, nowNs)
            listener.onSwipeSegment(lastX, lastY, x, y, speed)
            lastX = x
            lastY = y
            lastTimeMs = eventTimeMs
        }
    }
}
