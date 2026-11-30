package com.example.game.engine

import com.example.feedback.HapticEngine
import com.example.feedback.SoundEngine
import com.example.game.model.BladeTrailBuffer
import com.example.game.model.FloatingText
import com.example.game.model.FruitType
import com.example.game.model.GameObject
import com.example.game.model.GamePhase
import com.example.game.model.HudSnapshot
import com.example.game.model.ImpactParticle
import com.example.game.model.JuiceSplatter
import com.example.game.model.ParticleKind
import com.example.game.model.SlicedPiece
import com.example.game.model.TargetKind
import com.example.util.PersianText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Allocation-free 60 FPS game engine coordinating fruit launches, fair wave spawning,
 * collision evaluation, combo & scoring rules, juice splatters, and game-over transitions.
 */
class GameEngine(
    private val soundEngine: SoundEngine,
    private val hapticEngine: HapticEngine,
    private val onGameFinished: (score: Int, maxCombo: Int, totalSlices: Int, perfectSlices: Int) -> Boolean,
    private val onHudChanged: (HudSnapshot) -> Unit,
) : TouchInputProcessor.Listener {

    val objects = Array(MAX_OBJECTS) { GameObject() }
    val pieces = Array(MAX_PIECES) { SlicedPiece() }
    val splatters = Array(MAX_SPLATTERS) { JuiceSplatter() }
    val particles = Array(MAX_PARTICLES) { ImpactParticle() }
    val popups = Array(MAX_POPUPS) { FloatingText() }
    val trailBuffer = BladeTrailBuffer(capacity = 22)

    private val difficultySystem = DifficultySystem()
    private val collisionDetector = CollisionDetector()
    private val comboSystem = ComboSystem()
    private val scoringSystem = ScoringSystem()
    private val hitResult = CollisionDetector.Result()

    var phase: GamePhase = GamePhase.PLAYING
        private set

    var elapsedTimeSec: Float = 0f
        private set

    var shakeIntensity: Float = 0f
        private set

    var glitchTimer: Float = 0f
        private set

    var flashAlpha: Float = 0f
        private set

    var flashColor: Int = COLOR_WHITE
        private set

    var currentComboCount: Int = 0
        private set

    private var width: Float = 1080f
    private var height: Float = 1920f
    private var density: Float = 2.5f

    private var spawnTimerSec: Float = 0.25f
    private var dyingTimerSec: Float = 0f
    private var bestScore: Int = 0
    private var isNewRecordThisRun: Boolean = false
    private var showHint: Boolean = true

    private var lastEmittedScore: Int = -1
    private var lastEmittedCombo: Int = -1
    private var lastEmittedPhase: GamePhase? = null
    private var lastEmittedComboProgress: Float = -1f
    private var lastEmittedHint: Boolean = true

    private val fruitTypes = FruitType.entries.toTypedArray()

    fun setViewport(w: Float, h: Float, displayDensity: Float) {
        if (w > 0f && h > 0f) {
            width = w
            height = h
            density = displayDensity.coerceAtLeast(1f)
        }
    }

    fun setBestScore(best: Int) {
        bestScore = best
        emitHudSnapshot(force = true)
    }

    fun startNewGame(currentBestScore: Int) {
        bestScore = currentBestScore
        phase = GamePhase.PLAYING
        elapsedTimeSec = 0f
        spawnTimerSec = 0.18f
        dyingTimerSec = 0f
        shakeIntensity = 0f
        glitchTimer = 0f
        flashAlpha = 0f
        flashColor = COLOR_WHITE
        currentComboCount = 0
        isNewRecordThisRun = false
        showHint = true

        comboSystem.reset()
        scoringSystem.reset()
        trailBuffer.clear()

        for (i in objects.indices) objects[i].active = false
        for (i in pieces.indices) pieces[i].active = false
        for (i in splatters.indices) splatters[i].active = false
        for (i in particles.indices) particles[i].active = false
        for (i in popups.indices) popups[i].active = false

        emitHudSnapshot(force = true)
    }

    fun pauseGame() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            trailBuffer.clear()
            emitHudSnapshot(force = true)
        }
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
            emitHudSnapshot(force = true)
        }
    }

    fun update(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.045f)
        val nowNs = System.nanoTime()
        trailBuffer.pruneOlderThan(nowNs, TRAIL_MAX_AGE_NS)

        if (phase == GamePhase.PAUSED || phase == GamePhase.GAME_OVER) {
            return
        }

        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - dt * 2.8f).coerceAtLeast(0f)
        }
        if (glitchTimer > 0f) {
            glitchTimer = (glitchTimer - dt).coerceAtLeast(0f)
        }
        if (flashAlpha > 0f) {
            flashAlpha = (flashAlpha - dt * 4.5f).coerceAtLeast(0f)
        }

        updateSplatters(dt)
        updatePieces(dt)
        updateParticles(dt)
        updatePopups(dt)

        if (phase == GamePhase.DYING) {
            dyingTimerSec -= dt
            if (dyingTimerSec <= 0f) {
                phase = GamePhase.GAME_OVER
                emitHudSnapshot(force = true)
            }
            return
        }

        elapsedTimeSec += dt
        if (elapsedTimeSec > 5.5f && showHint) {
            showHint = false
        }

        val comboExpired = comboSystem.update(dt)
        currentComboCount = comboSystem.combo
        updateObjects(dt)

        spawnTimerSec -= dt
        if (spawnTimerSec <= 0f) {
            spawnWave()
        }

        emitHudSnapshot(force = comboExpired)
    }

    override fun onStrokeStarted() {
        if (phase == GamePhase.PLAYING) {
            comboSystem.startStroke()
        }
    }

    override fun onSwipeSegment(x1: Float, y1: Float, x2: Float, y2: Float, speedPxPerSec: Float) {
        if (phase != GamePhase.PLAYING) return

        val perfectSpeedThreshold = 680f * density
        val nearMissSpeedThreshold = 340f * density

        for (i in objects.indices) {
            val obj = objects[i]
            if (!obj.active) continue

            collisionDetector.checkSegment(
                x1 = x1,
                y1 = y1,
                x2 = x2,
                y2 = y2,
                swipeSpeedPxPerSec = speedPxPerSec,
                minPerfectSpeedPxPerSec = perfectSpeedThreshold,
                minNearMissSpeedPxPerSec = nearMissSpeedThreshold,
                obj = obj,
                outResult = hitResult,
            )

            when (hitResult.outcome) {
                CollisionDetector.Outcome.NONE -> Unit
                CollisionDetector.Outcome.DANGER_HIT -> {
                    triggerDangerGameOver(obj, hitResult.cutAngle)
                    return
                }
                CollisionDetector.Outcome.NEAR_MISS -> {
                    obj.nearMissed = true
                    val pts = scoringSystem.awardNearMiss()
                    soundEngine.playNearMiss()
                    hapticEngine.subtleTap()
                    spawnFloatingText(
                        text = "نزدیک بود! +${PersianText.toPersianDigits(pts)}",
                        color = COLOR_TEXT_CORAL,
                        x = obj.x,
                        y = obj.y - obj.radius * 0.9f,
                        textSizeSp = 17f,
                        bold = false,
                        maxLife = 0.65f,
                    )
                    emitHudSnapshot(force = true)
                }
                CollisionDetector.Outcome.SLICE_NORMAL -> {
                    handleTargetSliced(obj, hitResult.cutAngle, isPerfect = false)
                }
                CollisionDetector.Outcome.SLICE_PERFECT -> {
                    handleTargetSliced(obj, hitResult.cutAngle, isPerfect = true)
                }
            }
        }
    }

    override fun onStrokeEnded() {
        comboSystem.endStroke()
    }

    private fun handleTargetSliced(obj: GameObject, cutAngle: Float, isPerfect: Boolean) {
        obj.active = false
        if (showHint) showHint = false

        val combo = comboSystem.registerSlice()
        currentComboCount = combo
        val pointsEarned = scoringSystem.awardSlice(obj.kind, combo, isPerfect)

        val juiceColor = if (obj.kind == TargetKind.RARE_BONUS) {
            COLOR_GOLDEN_FRUIT
        } else {
            obj.fruit.juiceColor
        }

        // Background juice splatter + flying fruit halves + colorful droplets
        acquireSplatter()?.reset(
            x = obj.x,
            y = obj.y,
            radius = obj.radius * (if (isPerfect) 1.35f else 1.05f),
            color = juiceColor,
            rotation = Random.nextFloat() * 360f,
            maxLife = 2.4f,
        )
        spawnSlicedHalves(obj, cutAngle, isPerfect)
        spawnImpactEffects(
            x = obj.x,
            y = obj.y,
            radius = obj.radius,
            cutAngle = cutAngle,
            color = juiceColor,
            isPerfect = isPerfect,
            isRare = obj.kind == TargetKind.RARE_BONUS,
        )

        when {
            obj.kind == TargetKind.RARE_BONUS -> {
                soundEngine.playRareSlice()
                hapticEngine.mediumPerfect()
                flashColor = COLOR_GOLDEN_FRUIT
                flashAlpha = 0.24f
                shakeIntensity = maxOf(shakeIntensity, 0.35f)
                spawnFloatingText(
                    text = "فوق‌العاده! +${PersianText.toPersianDigits(pointsEarned)}",
                    color = COLOR_GOLDEN_FRUIT,
                    x = obj.x,
                    y = obj.y - obj.radius * 0.5f,
                    textSizeSp = 24f,
                    bold = true,
                    maxLife = 0.85f,
                )
            }
            isPerfect -> {
                soundEngine.playPerfectSlice()
                hapticEngine.mediumPerfect()
                flashColor = juiceColor
                flashAlpha = maxOf(flashAlpha, 0.14f)
                shakeIntensity = maxOf(shakeIntensity, 0.28f)
                spawnFloatingText(
                    text = "بی‌نقص!",
                    color = COLOR_GOLDEN_FRUIT,
                    x = obj.x,
                    y = obj.y - obj.radius * 0.45f,
                    textSizeSp = 26f,
                    bold = true,
                    maxLife = 0.8f,
                )
            }
            else -> {
                soundEngine.playSlice()
                hapticEngine.lightSlice()
                if (comboSystem.strokeSlices >= 2) {
                    spawnFloatingText(
                        text = "عالی!",
                        color = COLOR_TEXT_MINT,
                        x = obj.x,
                        y = obj.y - obj.radius * 0.4f,
                        textSizeSp = 22f,
                        bold = true,
                        maxLife = 0.7f,
                    )
                }
            }
        }

        if (combo >= 3) {
            soundEngine.playCombo(combo)
            val comboOffsetY = if (isPerfect || obj.kind == TargetKind.RARE_BONUS) 52f * density else 18f * density
            spawnFloatingText(
                text = PersianText.comboLabel(combo),
                color = COLOR_TEXT_CYAN,
                x = obj.x,
                y = (obj.y - obj.radius * 0.5f - comboOffsetY).coerceAtLeast(120f * density),
                textSizeSp = 22f,
                bold = true,
                maxLife = 0.75f,
            )
        }

        emitHudSnapshot(force = true)
    }

    private fun triggerDangerGameOver(obj: GameObject, cutAngle: Float) {
        obj.active = false
        phase = GamePhase.DYING
        dyingTimerSec = 0.36f
        shakeIntensity = 1.0f
        glitchTimer = 0.36f
        flashColor = COLOR_DANGER_CRIMSON
        flashAlpha = 0.52f

        trailBuffer.clear()
        soundEngine.playDangerGameOver()
        hapticEngine.strongDanger()

        spawnSlicedHalves(obj, cutAngle, isPerfect = false)
        spawnImpactEffects(
            x = obj.x,
            y = obj.y,
            radius = obj.radius * 1.25f,
            cutAngle = cutAngle,
            color = COLOR_DANGER_CRIMSON,
            isPerfect = true,
            isRare = false,
        )

        isNewRecordThisRun = onGameFinished(
            scoringSystem.score,
            comboSystem.maxCombo,
            scoringSystem.totalSlices,
            scoringSystem.perfectSlices,
        )
        if (scoringSystem.score > bestScore) {
            bestScore = scoringSystem.score
        }
        emitHudSnapshot(force = true)
    }

    private fun spawnWave() {
        val params = difficultySystem.evaluate(elapsedTimeSec)
        spawnTimerSec = params.spawnIntervalSec * (0.86f + Random.nextFloat() * 0.28f)

        val count = if (params.minObjects == params.maxObjects) {
            params.minObjects
        } else {
            Random.nextInt(params.minObjects, params.maxObjects + 1)
        }

        val minDim = min(width, height)
        val baseRadius = (minDim * 0.088f).coerceIn(40f * density, 74f * density)
        val gravity = height * 1.16f

        val marginX = baseRadius * 1.65f
        val usableWidth = (width - marginX * 2f).coerceAtLeast(baseRadius * 2f)
        val slotWidth = usableWidth / count.coerceAtLeast(1)

        var dangerSpawnedInWave = 0
        var normalSpawnedInWave = 0

        for (slot in 0 until count) {
            val obj = acquireObject() ?: break

            val roll = Random.nextFloat()
            val kind = when {
                dangerSpawnedInWave < params.maxDangerPerWave &&
                    (normalSpawnedInWave > 0 || slot < count - 1) &&
                    roll < params.dangerProbability -> {
                    dangerSpawnedInWave++
                    TargetKind.DANGER
                }
                roll < params.dangerProbability + params.rareProbability -> {
                    normalSpawnedInWave++
                    TargetKind.RARE_BONUS
                }
                else -> {
                    normalSpawnedInWave++
                    TargetKind.NORMAL
                }
            }

            val fruit = fruitTypes[Random.nextInt(fruitTypes.size)]
            val radius = when (kind) {
                TargetKind.NORMAL -> {
                    val fruitScale = when (fruit) {
                        FruitType.WATERMELON -> 1.12f
                        FruitType.STRAWBERRY -> 0.88f
                        else -> 1.0f
                    }
                    baseRadius * fruitScale * (0.94f + Random.nextFloat() * 0.14f)
                }
                TargetKind.RARE_BONUS -> baseRadius * 0.94f
                TargetKind.DANGER -> baseRadius * 0.90f
            }

            val slotLeft = marginX + slot * slotWidth
            val spawnX = (slotLeft + slotWidth * (0.2f + Random.nextFloat() * 0.6f))
                .coerceIn(marginX, width - marginX)
            val spawnY = height + radius + Random.nextFloat() * (height * 0.09f)

            val targetApexY = height * (0.17f + Random.nextFloat() * 0.25f)
            val travelHeight = (spawnY - targetApexY).coerceAtLeast(height * 0.45f)
            val baseVy = -sqrt(2f * gravity * travelHeight)
            val vy = baseVy * (0.94f + params.speedMultiplier * 0.08f)

            val centerBias = ((width * 0.5f) - spawnX) * (0.35f + Random.nextFloat() * 0.4f)
            val vx = (centerBias + (Random.nextFloat() - 0.5f) * width * 0.16f) *
                (0.85f + (params.speedMultiplier - 1f) * 0.3f)

            val angularVel = (Random.nextFloat() * 2f - 1f) * (1.8f + params.speedMultiplier * 1.1f)

            obj.reset(
                kind = kind,
                fruit = fruit,
                x = spawnX,
                y = spawnY,
                vx = vx,
                vy = vy,
                radius = radius,
                angle = Random.nextFloat() * 360f,
                angularVelocity = angularVel,
                pulsePhase = Random.nextFloat() * (2f * PI.toFloat()),
            )
        }
    }

    private fun updateObjects(dt: Float) {
        val gravity = height * 1.16f
        for (i in objects.indices) {
            val obj = objects[i]
            if (!obj.active) continue

            obj.vy += gravity * dt
            obj.x += obj.vx * dt
            obj.y += obj.vy * dt
            obj.angle += obj.angularVelocity * 60f * dt
            obj.pulsePhase += dt * 6f

            val minX = obj.radius * 1.05f
            val maxX = width - obj.radius * 1.05f
            if (obj.x < minX) {
                obj.x = minX
                obj.vx = kotlin.math.abs(obj.vx) * 0.85f
            } else if (obj.x > maxX) {
                obj.x = maxX
                obj.vx = -kotlin.math.abs(obj.vx) * 0.85f
            }

            if (obj.y < height - obj.radius * 0.3f) {
                obj.hasEnteredPlayfield = true
            }

            if (obj.hasEnteredPlayfield && obj.vy > 0f && obj.y > height + obj.radius * 1.8f) {
                obj.active = false
                if (obj.kind == TargetKind.NORMAL) {
                    comboSystem.breakCombo()
                    currentComboCount = 0
                }
            }
        }
    }

    private fun updateSplatters(dt: Float) {
        for (i in splatters.indices) {
            val sp = splatters[i]
            if (!sp.active) continue
            sp.life -= dt
            if (sp.life <= 0f) {
                sp.active = false
            }
        }
    }

    private fun updatePieces(dt: Float) {
        val gravity = height * 1.35f
        for (i in pieces.indices) {
            val p = pieces[i]
            if (!p.active) continue
            p.vy += gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.shapeAngle += p.angularVelocity * 60f * dt
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
            }
        }
    }

    private fun updateParticles(dt: Float) {
        val gravity = height * 0.85f
        for (i in particles.indices) {
            val pt = particles[i]
            if (!pt.active) continue
            if (pt.kind == ParticleKind.DROPLET) {
                pt.vy += gravity * dt
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
                pt.angle += pt.angularVelocity * 60f * dt
            }
            pt.life -= dt
            if (pt.life <= 0f) {
                pt.active = false
            }
        }
    }

    private fun updatePopups(dt: Float) {
        for (i in popups.indices) {
            val pop = popups[i]
            if (!pop.active) continue
            pop.y += pop.vy * dt
            pop.vy *= 0.94f
            pop.life -= dt
            if (pop.life <= 0f) {
                pop.active = false
            }
        }
    }

    private fun spawnSlicedHalves(obj: GameObject, cutAngle: Float, isPerfect: Boolean) {
        val nx = -sin(cutAngle)
        val ny = cos(cutAngle)
        val splitSpeed = (if (isPerfect) 260f else 190f) * density
        val tangentBoost = 120f * density

        val tx = cos(cutAngle)
        val ty = sin(cutAngle)

        acquirePiece()?.reset(
            fruit = obj.fruit,
            kind = obj.kind,
            x = obj.x + nx * 3f * density,
            y = obj.y + ny * 3f * density,
            vx = obj.vx * 0.45f + nx * splitSpeed + tx * tangentBoost,
            vy = obj.vy * 0.45f + ny * splitSpeed + ty * tangentBoost - 90f * density,
            radius = obj.radius,
            shapeAngle = obj.angle,
            angularVelocity = -3.0f,
            cutAngle = cutAngle,
            isPositiveSide = true,
            maxLife = 0.68f,
        )

        acquirePiece()?.reset(
            fruit = obj.fruit,
            kind = obj.kind,
            x = obj.x - nx * 3f * density,
            y = obj.y - ny * 3f * density,
            vx = obj.vx * 0.45f - nx * splitSpeed - tx * tangentBoost,
            vy = obj.vy * 0.45f - ny * splitSpeed - ty * tangentBoost - 90f * density,
            radius = obj.radius,
            shapeAngle = obj.angle,
            angularVelocity = 3.0f,
            cutAngle = cutAngle,
            isPositiveSide = false,
            maxLife = 0.68f,
        )
    }

    private fun spawnImpactEffects(
        x: Float,
        y: Float,
        radius: Float,
        cutAngle: Float,
        color: Int,
        isPerfect: Boolean,
        isRare: Boolean,
    ) {
        acquireParticle()?.resetSlashFlash(
            x = x,
            y = y,
            length = radius * (if (isPerfect || isRare) 4.4f else 3.1f),
            angle = cutAngle,
            color = COLOR_WHITE,
            maxLife = if (isPerfect) 0.16f else 0.11f,
        )

        acquireParticle()?.resetRing(
            x = x,
            y = y,
            startRadius = radius * 0.35f,
            endRadius = radius * (if (isPerfect || isRare) 2.9f else 1.95f),
            color = color,
            maxLife = if (isPerfect || isRare) 0.34f else 0.24f,
        )

        val dropCount = when {
            isRare -> 16
            isPerfect -> 12
            else -> 8
        }
        for (s in 0 until dropCount) {
            val pt = acquireParticle() ?: break
            val dirAngle = cutAngle + (Random.nextFloat() - 0.5f) * 2.5f + (if (s % 2 == 0) 0f else PI.toFloat())
            val speed = (210f + Random.nextFloat() * 440f) * density
            pt.resetDroplet(
                x = x,
                y = y,
                vx = cos(dirAngle) * speed,
                vy = sin(dirAngle) * speed - 110f * density,
                size = (6f + Random.nextFloat() * 9f) * density,
                color = if (s % 4 == 0) COLOR_WHITE else color,
                angle = Random.nextFloat() * 360f,
                angularVelocity = (Random.nextFloat() - 0.5f) * 10f,
                maxLife = 0.36f + Random.nextFloat() * 0.24f,
            )
        }
    }

    private fun spawnFloatingText(
        text: String,
        color: Int,
        x: Float,
        y: Float,
        textSizeSp: Float,
        bold: Boolean,
        maxLife: Float,
    ) {
        val popup = acquirePopup() ?: return
        val clampedX = x.coerceIn(width * 0.18f, width * 0.82f)
        val clampedY = y.coerceIn(height * 0.16f, height * 0.82f)
        popup.reset(
            text = text,
            color = color,
            x = clampedX,
            y = clampedY,
            vy = -105f * density,
            textSizeSp = textSizeSp,
            bold = bold,
            maxLife = maxLife,
        )
    }

    private fun emitHudSnapshot(force: Boolean) {
        val currentScore = scoringSystem.score
        val currentCombo = comboSystem.combo
        val currentProgress = comboSystem.progressFraction
        val progressChanged = currentCombo >= 2 && kotlin.math.abs(currentProgress - lastEmittedComboProgress) >= 0.035f

        if (force ||
            currentScore != lastEmittedScore ||
            currentCombo != lastEmittedCombo ||
            phase != lastEmittedPhase ||
            showHint != lastEmittedHint ||
            progressChanged
        ) {
            lastEmittedScore = currentScore
            lastEmittedCombo = currentCombo
            lastEmittedPhase = phase
            lastEmittedComboProgress = currentProgress
            lastEmittedHint = showHint

            onHudChanged(
                HudSnapshot(
                    phase = phase,
                    score = currentScore,
                    bestScore = maxOf(bestScore, currentScore),
                    combo = currentCombo,
                    maxCombo = comboSystem.maxCombo,
                    comboProgress = currentProgress,
                    isNewRecord = isNewRecordThisRun,
                    showHint = showHint,
                )
            )
        }
    }

    private fun acquireObject(): GameObject? {
        for (i in objects.indices) {
            if (!objects[i].active) return objects[i]
        }
        return null
    }

    private fun acquirePiece(): SlicedPiece? {
        for (i in pieces.indices) {
            if (!pieces[i].active) return pieces[i]
        }
        return null
    }

    private fun acquireSplatter(): JuiceSplatter? {
        var oldestIdx = 0
        var lowestLife = Float.MAX_VALUE
        for (i in splatters.indices) {
            if (!splatters[i].active) return splatters[i]
            if (splatters[i].life < lowestLife) {
                lowestLife = splatters[i].life
                oldestIdx = i
            }
        }
        return splatters[oldestIdx]
    }

    private fun acquireParticle(): ImpactParticle? {
        for (i in particles.indices) {
            if (!particles[i].active) return particles[i]
        }
        return null
    }

    private fun acquirePopup(): FloatingText? {
        for (i in popups.indices) {
            if (!popups[i].active) return popups[i]
        }
        return null
    }

    companion object {
        private const val MAX_OBJECTS = 28
        private const val MAX_PIECES = 48
        private const val MAX_SPLATTERS = 20
        private const val MAX_PARTICLES = 112
        private const val MAX_POPUPS = 16
        private const val TRAIL_MAX_AGE_NS = 145_000_000L

        private const val COLOR_WHITE = 0xFFFFFFFF.toInt()
        private const val COLOR_GOLDEN_FRUIT = 0xFFFFD030.toInt()
        private const val COLOR_DANGER_CRIMSON = 0xFFFF2E4C.toInt()
        private const val COLOR_TEXT_MINT = 0xFF4AF2A1.toInt()
        private const val COLOR_TEXT_CYAN = 0xFF4FD1FF.toInt()
        private const val COLOR_TEXT_CORAL = 0xFFFF8A65.toInt()
    }
}
