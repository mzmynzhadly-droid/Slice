package com.example.game.model

enum class GamePhase {
    PLAYING,
    PAUSED,
    DYING,
    GAME_OVER,
}

enum class FruitType(
    val juiceColor: Int,
) {
    WATERMELON(0xFFFF3B5C.toInt()),
    ORANGE(0xFFFF9414.toInt()),
    APPLE(0xFFFF4852.toInt()),
    KIWI(0xFF5CE666.toInt()),
    BANANA(0xFFFFDC38.toInt()),
    STRAWBERRY(0xFFFF2A55.toInt()),
}

enum class TargetKind {
    NORMAL,
    RARE_BONUS,
    DANGER,
}

enum class ParticleKind {
    DROPLET,
    RING,
    SLASH_FLASH,
}

/**
 * Pooled fruit or bomb object. Mutated in-place to eliminate GC churn.
 */
class GameObject {
    var active: Boolean = false
    var kind: TargetKind = TargetKind.NORMAL
    var fruit: FruitType = FruitType.WATERMELON
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var radius: Float = 60f
    var angle: Float = 0f
    var angularVelocity: Float = 0f
    var pulsePhase: Float = 0f
    var nearMissed: Boolean = false
    var hasEnteredPlayfield: Boolean = false

    fun reset(
        kind: TargetKind,
        fruit: FruitType,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        angle: Float,
        angularVelocity: Float,
        pulsePhase: Float,
    ) {
        this.active = true
        this.kind = kind
        this.fruit = fruit
        this.x = x
        this.y = y
        this.vx = vx
        this.vy = vy
        this.radius = radius
        this.angle = angle
        this.angularVelocity = angularVelocity
        this.pulsePhase = pulsePhase
        this.nearMissed = false
        this.hasEnteredPlayfield = false
    }
}

/**
 * Pooled half-fruit created when a fruit is sliced along [cutAngle].
 */
class SlicedPiece {
    var active: Boolean = false
    var fruit: FruitType = FruitType.WATERMELON
    var kind: TargetKind = TargetKind.NORMAL
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var radius: Float = 60f
    var shapeAngle: Float = 0f
    var angularVelocity: Float = 0f
    var cutAngle: Float = 0f
    var isPositiveSide: Boolean = true
    var life: Float = 0f
    var maxLife: Float = 0.65f

    fun reset(
        fruit: FruitType,
        kind: TargetKind,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        shapeAngle: Float,
        angularVelocity: Float,
        cutAngle: Float,
        isPositiveSide: Boolean,
        maxLife: Float = 0.68f,
    ) {
        this.active = true
        this.fruit = fruit
        this.kind = kind
        this.x = x
        this.y = y
        this.vx = vx
        this.vy = vy
        this.radius = radius
        this.shapeAngle = shapeAngle
        this.angularVelocity = angularVelocity
        this.cutAngle = cutAngle
        this.isPositiveSide = isPositiveSide
        this.life = maxLife
        this.maxLife = maxLife
    }
}

/**
 * Pooled background juice splatter fading cleanly behind active fruits.
 */
class JuiceSplatter {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var radius: Float = 40f
    var color: Int = 0xFFFF3B5C.toInt()
    var rotation: Float = 0f
    var life: Float = 0f
    var maxLife: Float = 2.2f

    fun reset(x: Float, y: Float, radius: Float, color: Int, rotation: Float, maxLife: Float = 2.2f) {
        this.active = true
        this.x = x
        this.y = y
        this.radius = radius
        this.color = color
        this.rotation = rotation
        this.life = maxLife
        this.maxLife = maxLife
    }
}

/**
 * Pooled colorful impact particle (juice droplet, shockwave ring, or slash flash).
 */
class ImpactParticle {
    var active: Boolean = false
    var kind: ParticleKind = ParticleKind.DROPLET
    var color: Int = 0xFFFFFFFF.toInt()
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var size: Float = 12f
    var endSize: Float = 140f
    var angle: Float = 0f
    var angularVelocity: Float = 0f
    var life: Float = 0f
    var maxLife: Float = 0.4f

    fun resetDroplet(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        size: Float,
        color: Int,
        angle: Float,
        angularVelocity: Float,
        maxLife: Float,
    ) {
        this.active = true
        this.kind = ParticleKind.DROPLET
        this.color = color
        this.x = x
        this.y = y
        this.vx = vx
        this.vy = vy
        this.size = size
        this.endSize = size
        this.angle = angle
        this.angularVelocity = angularVelocity
        this.life = maxLife
        this.maxLife = maxLife
    }

    fun resetRing(x: Float, y: Float, startRadius: Float, endRadius: Float, color: Int, maxLife: Float) {
        this.active = true
        this.kind = ParticleKind.RING
        this.color = color
        this.x = x
        this.y = y
        this.vx = 0f
        this.vy = 0f
        this.size = startRadius
        this.endSize = endRadius
        this.angle = 0f
        this.angularVelocity = 0f
        this.life = maxLife
        this.maxLife = maxLife
    }

    fun resetSlashFlash(x: Float, y: Float, length: Float, angle: Float, color: Int, maxLife: Float) {
        this.active = true
        this.kind = ParticleKind.SLASH_FLASH
        this.color = color
        this.x = x
        this.y = y
        this.vx = 0f
        this.vy = 0f
        this.size = length
        this.endSize = length
        this.angle = angle
        this.angularVelocity = 0f
        this.life = maxLife
        this.maxLife = maxLife
    }
}

/**
 * Pooled Persian floating feedback text rendered directly on Canvas.
 */
class FloatingText {
    var active: Boolean = false
    var text: String = ""
    var color: Int = 0xFFFFFFFF.toInt()
    var x: Float = 0f
    var y: Float = 0f
    var vy: Float = -120f
    var textSizeSp: Float = 24f
    var bold: Boolean = true
    var life: Float = 0f
    var maxLife: Float = 0.75f

    fun reset(
        text: String,
        color: Int,
        x: Float,
        y: Float,
        vy: Float,
        textSizeSp: Float,
        bold: Boolean,
        maxLife: Float = 0.75f,
    ) {
        this.active = true
        this.text = text
        this.color = color
        this.x = x
        this.y = y
        this.vy = vy
        this.textSizeSp = textSizeSp
        this.bold = bold
        this.life = maxLife
        this.maxLife = maxLife
    }
}

/**
 * Fixed-size ring buffer storing blade trail coordinates with zero per-frame allocations.
 */
class BladeTrailBuffer(val capacity: Int = 22) {
    class Point {
        var x: Float = 0f
        var y: Float = 0f
        var timeNs: Long = 0L
        var active: Boolean = false
    }

    val points = Array(capacity) { Point() }
    var count: Int = 0
        private set

    fun add(x: Float, y: Float, timeNs: Long) {
        if (count < capacity) {
            val pt = points[count]
            pt.x = x
            pt.y = y
            pt.timeNs = timeNs
            pt.active = true
            count++
        } else {
            for (i in 0 until capacity - 1) {
                val dst = points[i]
                val src = points[i + 1]
                dst.x = src.x
                dst.y = src.y
                dst.timeNs = src.timeNs
                dst.active = src.active
            }
            val tail = points[capacity - 1]
            tail.x = x
            tail.y = y
            tail.timeNs = timeNs
            tail.active = true
        }
    }

    fun pruneOlderThan(nowNs: Long, maxAgeNs: Long) {
        var removeCount = 0
        for (i in 0 until count) {
            if (nowNs - points[i].timeNs > maxAgeNs) {
                removeCount++
            } else {
                break
            }
        }
        if (removeCount > 0) {
            val remaining = count - removeCount
            for (i in 0 until remaining) {
                val dst = points[i]
                val src = points[i + removeCount]
                dst.x = src.x
                dst.y = src.y
                dst.timeNs = src.timeNs
                dst.active = src.active
            }
            for (i in remaining until count) {
                points[i].active = false
            }
            count = remaining
        }
    }

    fun clear() {
        for (i in 0 until count) {
            points[i].active = false
        }
        count = 0
    }
}

/**
 * Lightweight snapshot emitted to Compose HUD only when discrete values change.
 */
data class HudSnapshot(
    val phase: GamePhase = GamePhase.PLAYING,
    val score: Int = 0,
    val bestScore: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val comboProgress: Float = 0f,
    val isNewRecord: Boolean = false,
    val showHint: Boolean = true,
)
