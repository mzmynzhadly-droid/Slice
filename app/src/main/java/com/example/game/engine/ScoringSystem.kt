package com.example.game.engine

import com.example.game.model.TargetKind

/**
 * Computes score awards for normal targets, rare bonus targets, combos, perfect slices, and near misses.
 */
class ScoringSystem {

    var score: Int = 0
        private set

    var totalSlices: Int = 0
        private set

    var perfectSlices: Int = 0
        private set

    fun reset() {
        score = 0
        totalSlices = 0
        perfectSlices = 0
    }

    fun awardSlice(kind: TargetKind, combo: Int, isPerfect: Boolean): Int {
        totalSlices += 1
        if (isPerfect) {
            perfectSlices += 1
        }
        val base = if (kind == TargetKind.RARE_BONUS) 35 else 10
        val comboBonus = if (combo >= 2) (combo - 1) * 3 else 0
        val perfectBonus = if (isPerfect) 12 else 0
        val earned = base + comboBonus + perfectBonus
        score += earned
        return earned
    }

    fun awardNearMiss(): Int {
        val earned = 5
        score += earned
        return earned
    }
}
