package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Minimalist procedural audio engine using SoundPool + synthesized WAV buffers.
 * Zero external audio assets required; polyphonic and low-latency for rapid slicing.
 */
class SoundEngine(context: Context) {

    @Volatile
    var isEnabled: Boolean = true

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var soundPool: SoundPool? = null
    private var sliceId = 0
    private var perfectId = 0
    private var comboId = 0
    private var rareId = 0
    private var nearMissId = 0
    private var dangerId = 0
    private var clickId = 0

    @Volatile
    private var loaded = false

    init {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()

            scope.launch {
                prepareSounds()
            }
        } catch (_: Throwable) {
            soundPool = null
        }
    }

    private fun prepareSounds() {
        val pool = soundPool ?: return
        try {
            val cache = appContext.cacheDir
            sliceId = pool.load(writeWav(cache, "sfx_slice.wav", synthSlice()), 1)
            perfectId = pool.load(writeWav(cache, "sfx_perfect.wav", synthPerfectSlice()), 1)
            comboId = pool.load(writeWav(cache, "sfx_combo.wav", synthCombo()), 1)
            rareId = pool.load(writeWav(cache, "sfx_rare.wav", synthRare()), 1)
            nearMissId = pool.load(writeWav(cache, "sfx_nearmiss.wav", synthNearMiss()), 1)
            dangerId = pool.load(writeWav(cache, "sfx_danger.wav", synthDangerGameOver()), 1)
            clickId = pool.load(writeWav(cache, "sfx_click.wav", synthButtonClick()), 1)
            loaded = true
        } catch (_: Throwable) {
            loaded = false
        }
    }

    fun playSlice() {
        play(sliceId, volume = 0.65f, rate = 0.95f + Random.nextFloat() * 0.14f)
    }

    fun playPerfectSlice() {
        play(perfectId, volume = 0.85f, rate = 1.0f)
    }

    fun playCombo(comboCount: Int) {
        val pitchStep = (1.0f + ((comboCount - 2).coerceIn(0, 10) * 0.055f))
        play(comboId, volume = 0.72f, rate = pitchStep)
    }

    fun playRareSlice() {
        play(rareId, volume = 0.9f, rate = 1.0f)
    }

    fun playNearMiss() {
        play(nearMissId, volume = 0.5f, rate = 1.05f)
    }

    fun playDangerGameOver() {
        play(dangerId, volume = 0.95f, rate = 1.0f)
    }

    fun playButtonClick() {
        play(clickId, volume = 0.55f, rate = 1.0f)
    }

    private fun play(soundId: Int, volume: Float, rate: Float) {
        if (!isEnabled || !loaded || soundId == 0) return
        try {
            soundPool?.play(soundId, volume, volume, 1, 0, rate)
        } catch (_: Throwable) {
            // Audio failure must never crash gameplay
        }
    }

    fun release() {
        scope.cancel()
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
        soundPool = null
        loaded = false
    }

    private fun synthSlice(): ShortArray {
        val durationSec = 0.085f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        var prevNoise = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 9.5f)
            val freq = 920.0 - 520.0 * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val rawNoise = (Random.nextFloat() * 2f - 1f)
            val highPass = rawNoise - prevNoise * 0.72f
            prevNoise = rawNoise
            val value = (sin(phase).toFloat() * 0.45f + highPass * 0.48f) * env
            samples[i] = (value.coerceIn(-1f, 1f) * Short.MAX_VALUE * 0.85f).toInt().toShort()
        }
        return samples
    }

    private fun synthPerfectSlice(): ShortArray {
        val durationSec = 0.14f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 7.2f)
            val snapEnv = exp(-t * 36f)
            p1 += 2.0 * PI * 1046.5 / SAMPLE_RATE
            p2 += 2.0 * PI * 1567.98 / SAMPLE_RATE
            val transient = (Random.nextFloat() * 2f - 1f) * 0.45f * snapEnv
            val tone = (sin(p1).toFloat() * 0.55f + sin(p2).toFloat() * 0.4f) * env
            val value = tone + transient
            samples[i] = (value.coerceIn(-1f, 1f) * Short.MAX_VALUE * 0.9f).toInt().toShort()
        }
        return samples
    }

    private fun synthCombo(): ShortArray {
        val durationSec = 0.11f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var p = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 8.5f)
            val freq = 587.33 + 180.0 * t
            p += 2.0 * PI * freq / SAMPLE_RATE
            val value = sin(p).toFloat() * env * 0.8f
            samples[i] = (value.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return samples
    }

    private fun synthRare(): ShortArray {
        val durationSec = 0.22f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        val notes = doubleArrayOf(1174.66, 1567.98, 2093.0)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val noteIndex = (t * 3f).toInt().coerceIn(0, 2)
            val localT = (t * 3f) - noteIndex
            val env = exp(-localT * 6.5f) * (1f - t * 0.2f)
            phase += 2.0 * PI * notes[noteIndex] / SAMPLE_RATE
            val value = sin(phase).toFloat() * env * 0.85f
            samples[i] = (value.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return samples
    }

    private fun synthNearMiss(): ShortArray {
        val durationSec = 0.065f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(t * PI).toFloat() * 0.7f
            val freq = 320.0 + 260.0 * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val value = sin(phase).toFloat() * env
            samples[i] = (value.coerceIn(-1f, 1f) * Short.MAX_VALUE * 0.75f).toInt().toShort()
        }
        return samples
    }

    private fun synthDangerGameOver(): ShortArray {
        val durationSec = 0.30f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 4.5f)
            val freq = 190.0 * exp(-t * 2.4f) + 48.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val square = if (sin(phase) >= 0.0) 0.55f else -0.55f
            val crunch = if (t < 0.14f) (Random.nextFloat() * 2f - 1f) * 0.5f * (1f - t / 0.14f) else 0f
            val value = (square * 0.65f + crunch) * env
            samples[i] = (value.coerceIn(-1f, 1f) * Short.MAX_VALUE * 0.9f).toInt().toShort()
        }
        return samples
    }

    private fun synthButtonClick(): ShortArray {
        val durationSec = 0.022f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 14f)
            phase += 2.0 * PI * 1320.0 / SAMPLE_RATE
            val value = sin(phase).toFloat() * env * 0.65f
            samples[i] = (value.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return samples
    }

    private fun writeWav(dir: File, filename: String, samples: ShortArray): String {
        val file = File(dir, filename)
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteArray(dataSize)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBytes)
        }
        return file.absolutePath
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
