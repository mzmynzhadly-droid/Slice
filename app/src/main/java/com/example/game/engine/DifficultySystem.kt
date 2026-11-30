package com.example.game.engine

/**
 * Progressive, fair difficulty curve:
 * - 0–10s: Very easy, slow single/pair targets, minimal/no danger early
 * - 10–20s: More objects, gentle multi-target waves
 * - 20–40s: Faster movement, rotating geometric targets, rare bonus targets
 * - 40–60s: More dangerous black objects requiring precision
 * - 60s+: Intense but always humanly solvable waves
 */
class DifficultySystem {

    data class WaveParams(
        val spawnIntervalSec: Float,
        val minObjects: Int,
        val maxObjects: Int,
        val speedMultiplier: Float,
        val dangerProbability: Float,
        val rareProbability: Float,
        val maxDangerPerWave: Int,
    )

    fun evaluate(elapsedSec: Float): WaveParams {
        return when {
            elapsedSec < 10f -> {
                val t = (elapsedSec / 10f).coerceIn(0f, 1f)
                WaveParams(
                    spawnIntervalSec = lerp(1.45f, 1.15f, t),
                    minObjects = 1,
                    maxObjects = if (elapsedSec < 4.5f) 1 else 2,
                    speedMultiplier = lerp(0.84f, 0.98f, t),
                    dangerProbability = if (elapsedSec < 4.2f) 0f else 0.12f,
                    rareProbability = 0.04f,
                    maxDangerPerWave = if (elapsedSec < 4.2f) 0 else 1,
                )
            }
            elapsedSec < 20f -> {
                val t = ((elapsedSec - 10f) / 10f).coerceIn(0f, 1f)
                WaveParams(
                    spawnIntervalSec = lerp(1.15f, 0.92f, t),
                    minObjects = 2,
                    maxObjects = 3,
                    speedMultiplier = lerp(0.98f, 1.14f, t),
                    dangerProbability = lerp(0.14f, 0.21f, t),
                    rareProbability = 0.09f,
                    maxDangerPerWave = 1,
                )
            }
            elapsedSec < 40f -> {
                val t = ((elapsedSec - 20f) / 20f).coerceIn(0f, 1f)
                WaveParams(
                    spawnIntervalSec = lerp(0.92f, 0.72f, t),
                    minObjects = 2,
                    maxObjects = 4,
                    speedMultiplier = lerp(1.14f, 1.34f, t),
                    dangerProbability = lerp(0.21f, 0.27f, t),
                    rareProbability = 0.11f,
                    maxDangerPerWave = 2,
                )
            }
            elapsedSec < 60f -> {
                val t = ((elapsedSec - 40f) / 20f).coerceIn(0f, 1f)
                WaveParams(
                    spawnIntervalSec = lerp(0.72f, 0.56f, t),
                    minObjects = 3,
                    maxObjects = 4,
                    speedMultiplier = lerp(1.34f, 1.52f, t),
                    dangerProbability = lerp(0.27f, 0.34f, t),
                    rareProbability = 0.13f,
                    maxDangerPerWave = 2,
                )
            }
            else -> {
                val t = ((elapsedSec - 60f) / 45f).coerceIn(0f, 1f)
                WaveParams(
                    spawnIntervalSec = lerp(0.56f, 0.44f, t),
                    minObjects = 3,
                    maxObjects = 5,
                    speedMultiplier = lerp(1.52f, 1.76f, t),
                    dangerProbability = lerp(0.34f, 0.38f, t),
                    rareProbability = 0.14f,
                    maxDangerPerWave = 2,
                )
            }
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
