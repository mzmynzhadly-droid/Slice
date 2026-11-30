package com.example.feedback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Low-overhead Android haptic feedback controller with API-level safe VibrationEffect fallback.
 */
class HapticEngine(context: Context) {

    @Volatile
    var isEnabled: Boolean = true

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    fun lightSlice() = pulse(durationMs = 14L, amplitude = 75)

    fun mediumPerfect() = pulse(durationMs = 28L, amplitude = 175)

    fun strongDanger() = pulse(durationMs = 72L, amplitude = 255)

    fun subtleTap() = pulse(durationMs = 9L, amplitude = 50)

    private fun pulse(durationMs: Long, amplitude: Int) {
        if (!isEnabled) return
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255))
                } else {
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Haptics failure must never affect gameplay
        }
    }
}
