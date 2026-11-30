package com.example.game.engine

import com.example.game.model.GameObject
import com.example.game.model.TargetKind
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Zero-allocation segment-vs-target collision detector supporting normal hits,
 * center-precision Perfect Slices, and outer-halo Near Miss detection on danger shapes.
 */
class CollisionDetector {

    enum class Outcome {
        NONE,
        SLICE_NORMAL,
        SLICE_PERFECT,
        DANGER_HIT,
        NEAR_MISS,
    }

    class Result {
        var outcome: Outcome = Outcome.NONE
        var cutAngle: Float = 0f
        var hitX: Float = 0f
        var hitY: Float = 0f
    }

    fun checkSegment(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        swipeSpeedPxPerSec: Float,
        minPerfectSpeedPxPerSec: Float,
        minNearMissSpeedPxPerSec: Float,
        obj: GameObject,
        outResult: Result,
    ) {
        outResult.outcome = Outcome.NONE
        if (!obj.active) return

        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1f) return

        val t = (((obj.x - x1) * dx + (obj.y - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val closestX = x1 + t * dx
        val closestY = y1 + t * dy
        val distX = obj.x - closestX
        val distY = obj.y - closestY
        val dist = sqrt(distX * distX + distY * distY)

        if (obj.kind == TargetKind.DANGER) {
            // Fair slightly tighter danger hitbox so player never feels cheated by edge grazing
            val dangerHitRadius = obj.radius * 0.84f
            if (dist <= dangerHitRadius) {
                outResult.outcome = Outcome.DANGER_HIT
                outResult.cutAngle = atan2(dy, dx)
                outResult.hitX = closestX
                outResult.hitY = closestY
                return
            }
            // Near miss halo around danger object
            val nearMissRadius = obj.radius * 1.52f
            if (!obj.nearMissed && dist <= nearMissRadius && swipeSpeedPxPerSec >= minNearMissSpeedPxPerSec) {
                outResult.outcome = Outcome.NEAR_MISS
                outResult.cutAngle = atan2(dy, dx)
                outResult.hitX = closestX
                outResult.hitY = closestY
            }
            return
        }

        // Generous target hitbox for responsive slicing
        val hitRadius = obj.radius * 1.08f
        if (dist <= hitRadius) {
            val isCenterCut = dist <= obj.radius * 0.30f
            val isFastStroke = swipeSpeedPxPerSec >= minPerfectSpeedPxPerSec
            outResult.outcome = if (isCenterCut && isFastStroke) {
                Outcome.SLICE_PERFECT
            } else {
                Outcome.SLICE_NORMAL
            }
            outResult.cutAngle = atan2(dy, dx)
            outResult.hitX = closestX
            outResult.hitY = closestY
        }
    }
}
