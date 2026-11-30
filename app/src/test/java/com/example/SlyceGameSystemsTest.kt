package com.example

import com.example.game.engine.CollisionDetector
import com.example.game.engine.ComboSystem
import com.example.game.engine.DifficultySystem
import com.example.game.engine.ScoringSystem
import com.example.game.model.FruitType
import com.example.game.model.GameObject
import com.example.game.model.TargetKind
import com.example.util.PersianText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlyceGameSystemsTest {

    @Test
    fun `persian numerals and combo formatting work properly`() {
        assertEquals("۰", PersianText.toPersianDigits(0))
        assertEquals("۱۲٬۳۴۵", PersianText.formatScore(12345))
        assertEquals("کمبو ×۴", PersianText.comboLabel(4))
    }

    @Test
    fun `collision detector identifies normal slice, perfect slice, near miss, and danger hit`() {
        val detector = CollisionDetector()
        val result = CollisionDetector.Result()

        val fruitTarget = GameObject().apply {
            reset(TargetKind.NORMAL, FruitType.WATERMELON, 200f, 300f, 0f, 0f, 60f, 0f, 0f, 0f)
        }

        // Fast center cut -> Perfect slice
        detector.checkSegment(100f, 300f, 300f, 300f, 2200f, 1500f, 700f, fruitTarget, result)
        assertEquals(CollisionDetector.Outcome.SLICE_PERFECT, result.outcome)

        // Edge cut -> Normal slice
        detector.checkSegment(100f, 345f, 300f, 345f, 2200f, 1500f, 700f, fruitTarget, result)
        assertEquals(CollisionDetector.Outcome.SLICE_NORMAL, result.outcome)

        val dangerTarget = GameObject().apply {
            reset(TargetKind.DANGER, FruitType.ORANGE, 200f, 300f, 0f, 0f, 60f, 0f, 0f, 0f)
        }

        // Grazing outer halo -> Near Miss
        detector.checkSegment(100f, 375f, 300f, 375f, 1600f, 1500f, 700f, dangerTarget, result)
        assertEquals(CollisionDetector.Outcome.NEAR_MISS, result.outcome)

        // Direct hit -> Danger Hit
        detector.checkSegment(100f, 300f, 300f, 300f, 1600f, 1500f, 700f, dangerTarget, result)
        assertEquals(CollisionDetector.Outcome.DANGER_HIT, result.outcome)
    }

    @Test
    fun `combo and scoring systems reward streaks and perfect slices`() {
        val combo = ComboSystem()
        val scoring = ScoringSystem()

        val c1 = combo.registerSlice()
        val p1 = scoring.awardSlice(TargetKind.NORMAL, c1, isPerfect = false)
        assertEquals(1, c1)
        assertEquals(10, p1)

        val c2 = combo.registerSlice()
        val p2 = scoring.awardSlice(TargetKind.NORMAL, c2, isPerfect = true)
        assertEquals(2, c2)
        assertEquals(25, p2)

        val c3 = combo.registerSlice()
        val p3 = scoring.awardSlice(TargetKind.RARE_BONUS, c3, isPerfect = false)
        assertEquals(3, c3)
        assertEquals(41, p3)
        assertEquals(76, scoring.score)
        assertEquals(3, combo.maxCombo)
    }

    @Test
    fun `difficulty scales fairly from 0s to 60s plus`() {
        val difficulty = DifficultySystem()
        val early = difficulty.evaluate(2f)
        val mid = difficulty.evaluate(30f)
        val late = difficulty.evaluate(65f)

        assertEquals(0, early.maxDangerPerWave)
        assertTrue(mid.speedMultiplier > early.speedMultiplier)
        assertTrue(late.speedMultiplier > mid.speedMultiplier)
        assertTrue(late.spawnIntervalSec < early.spawnIntervalSec)
        assertTrue(late.dangerProbability < 0.45f)
    }
}
