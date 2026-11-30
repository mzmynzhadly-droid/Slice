package com.example.game.engine

/**
 * Tracks active slicing combo chains, timed decay window, single-stroke multi-slices,
 * and session maximum combo.
 */
class ComboSystem {

    var combo: Int = 0
        private set

    var maxCombo: Int = 0
        private set

    var strokeSlices: Int = 0
        private set

    private var timerSec: Float = 0f

    val progressFraction: Float
        get() = if (combo > 0) (timerSec / COMBO_WINDOW_SEC).coerceIn(0f, 1f) else 0f

    fun reset() {
        combo = 0
        maxCombo = 0
        strokeSlices = 0
        timerSec = 0f
    }

    fun startStroke() {
        strokeSlices = 0
    }

    fun endStroke() {
        strokeSlices = 0
    }

    fun registerSlice(): Int {
        combo += 1
        strokeSlices += 1
        timerSec = COMBO_WINDOW_SEC
        if (combo > maxCombo) {
            maxCombo = combo
        }
        return combo
    }

    fun breakCombo() {
        combo = 0
        timerSec = 0f
    }

    /**
     * Returns true if combo expired on this frame.
     */
    fun update(dt: Float): Boolean {
        if (combo <= 0) return false
        timerSec -= dt
        if (timerSec <= 0f) {
            combo = 0
            timerSec = 0f
            return true
        }
        return false
    }

    companion object {
        const val COMBO_WINDOW_SEC = 1.45f
    }
}
