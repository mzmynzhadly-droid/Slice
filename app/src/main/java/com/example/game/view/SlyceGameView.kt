package com.example.game.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.example.game.engine.GameEngine
import com.example.game.engine.TouchInputProcessor
import com.example.game.render.GameRenderer

/**
 * Hardware-accelerated Android Custom View driving SLYCE's 60 FPS game loop via Choreographer.
 * Properly cleans up callbacks on detach to prevent memory leaks.
 */
@SuppressLint("ViewConstructor")
class SlyceGameView(
    context: Context,
    private val engine: GameEngine,
) : View(context), Choreographer.FrameCallback {

    private val renderer = GameRenderer(context)
    private val touchProcessor = TouchInputProcessor(
        trailBuffer = engine.trailBuffer,
        minSegmentPx = 5f * context.resources.displayMetrics.density,
    )

    private var running = false
    private var lastFrameTimeNs = 0L

    init {
        isFocusable = true
        isFocusableInTouchMode = true
    }

    fun setHighContrast(enabled: Boolean) {
        if (renderer.highContrastEnabled != enabled) {
            renderer.highContrastEnabled = enabled
            invalidate()
        }
    }

    fun resetTouchState() {
        touchProcessor.reset()
    }

    fun startLoop() {
        if (running) return
        running = true
        lastFrameTimeNs = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stopLoop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startLoop()
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        engine.setViewport(w.toFloat(), h.toFloat(), resources.displayMetrics.density)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        if (lastFrameTimeNs != 0L) {
            val dt = (frameTimeNanos - lastFrameTimeNs) / 1_000_000_000f
            engine.update(dt)
        }
        lastFrameTimeNs = frameTimeNanos
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width > 0 && height > 0) {
            renderer.render(canvas, width.toFloat(), height.toFloat(), engine)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        return touchProcessor.onTouchEvent(event, engine) || super.onTouchEvent(event)
    }
}
