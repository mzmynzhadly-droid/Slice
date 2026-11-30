package com.example.game.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.game.engine.GameEngine
import com.example.game.model.FruitType
import com.example.game.model.GameObject
import com.example.game.model.ParticleKind
import com.example.game.model.TargetKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-performance colorful Android Canvas renderer for SLYCE's fruit-slicing gameplay.
 * Draws detailed vector fruits, sliced fruit cross-sections, juice splatters, sizzling bombs,
 * and a luminous blade trail using pre-allocated Paint, Path, and RectF instances.
 */
class GameRenderer(context: Context) {

    private val density = context.resources.displayMetrics.density
    private val scaledDensity = context.resources.displayMetrics.scaledDensity

    var highContrastEnabled: Boolean = false

    private val persianTypeface: Typeface = try {
        ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT_BOLD
    } catch (_: Throwable) {
        Typeface.DEFAULT_BOLD
    }

    private val bgGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val splatterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val bladeAuraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val bladeCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }

    private val particleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val particleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val flashPaint = Paint().apply {
        style = Paint.Style.FILL
    }

    private val glitchBarPaint = Paint().apply {
        style = Paint.Style.FILL
    }

    private val popupFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        typeface = persianTypeface
    }

    private val popupStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f * density
        strokeJoin = Paint.Join.ROUND
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
        typeface = persianTypeface
    }

    // Reusable paths & rects — zero allocations inside draw()
    private val workPath = Path()
    private val bladePath = Path()
    private val tempRect = RectF()

    fun render(canvas: Canvas, width: Float, height: Float, engine: GameEngine) {
        // 1. Rich midnight berry background (or pure black in high contrast mode)
        canvas.drawColor(if (highContrastEnabled) Color.BLACK else BG_MIDNIGHT)

        val saveCount = canvas.save()

        if (engine.shakeIntensity > 0.001f) {
            val maxShake = 18f * density * engine.shakeIntensity
            val sx = (Random.nextFloat() * 2f - 1f) * maxShake
            val sy = (Random.nextFloat() * 2f - 1f) * maxShake
            canvas.translate(sx, sy)
        }

        // 2. Subtle atmospheric dojo cutting-board rings
        drawBackdropMotif(canvas, width, height)

        // 3. Background fruit juice splatters
        drawSplatters(canvas, engine)

        // 4. Sliced fruit halves flying apart
        drawSlicedPieces(canvas, engine)

        // 5. Active fruits, golden rare starfruits, and bombs
        for (i in engine.objects.indices) {
            val obj = engine.objects[i]
            if (!obj.active) continue
            drawGameObject(canvas, obj)
        }

        // 6. Juice droplets, shockwave rings, and slash flashes
        drawParticles(canvas, engine)

        // 7. Luminous colorful blade trail
        drawBladeTrail(canvas, engine)

        // 8. Persian floating popups
        drawPopups(canvas, engine)

        // 9. Brief impact flash
        if (engine.flashAlpha > 0.005f) {
            flashPaint.color = engine.flashColor
            flashPaint.alpha = (engine.flashAlpha.coerceIn(0f, 1f) * 195).toInt()
            canvas.drawRect(0f, 0f, width, height, flashPaint)
        }

        // 10. Danger hit glitch bars
        if (engine.glitchTimer > 0f) {
            drawGlitchOverlay(canvas, width, height, engine.glitchTimer)
        }

        canvas.restoreToCount(saveCount)
    }

    private fun drawBackdropMotif(canvas: Canvas, width: Float, height: Float) {
        bgGridPaint.color = if (highContrastEnabled) Color.rgb(42, 42, 42) else Color.rgb(34, 30, 50)
        val cx = width * 0.5f
        val cy = height * 0.52f
        val r = minOf(width, height) * 0.36f

        canvas.drawCircle(cx, cy, r, bgGridPaint)
        canvas.drawCircle(cx, cy, r * 0.65f, bgGridPaint)

        val tick = 14f * density
        canvas.drawLine(cx - r - tick, cy, cx - r + tick * 0.5f, cy, bgGridPaint)
        canvas.drawLine(cx + r - tick * 0.5f, cy, cx + r + tick, cy, bgGridPaint)
    }

    private fun drawSplatters(canvas: Canvas, engine: GameEngine) {
        for (i in engine.splatters.indices) {
            val sp = engine.splatters[i]
            if (!sp.active) continue
            val t = (sp.life / sp.maxLife).coerceIn(0f, 1f)
            val alpha = (t * 105).toInt()
            splatterPaint.color = sp.color
            splatterPaint.alpha = alpha

            canvas.save()
            canvas.translate(sp.x, sp.y)
            canvas.rotate(sp.rotation)

            canvas.drawCircle(0f, 0f, sp.radius * 0.68f, splatterPaint)
            canvas.drawCircle(sp.radius * 0.72f, -sp.radius * 0.25f, sp.radius * 0.28f, splatterPaint)
            canvas.drawCircle(-sp.radius * 0.65f, sp.radius * 0.38f, sp.radius * 0.24f, splatterPaint)
            canvas.drawCircle(sp.radius * 0.22f, sp.radius * 0.80f, sp.radius * 0.18f, splatterPaint)
            canvas.drawCircle(-sp.radius * 0.38f, -sp.radius * 0.74f, sp.radius * 0.20f, splatterPaint)

            canvas.restore()
        }
    }

    private fun drawGameObject(canvas: Canvas, obj: GameObject) {
        canvas.save()
        canvas.translate(obj.x, obj.y)

        when (obj.kind) {
            TargetKind.NORMAL -> {
                canvas.rotate(obj.angle)
                drawWholeFruit(canvas, obj.fruit, obj.radius, alpha = 255)
            }
            TargetKind.RARE_BONUS -> {
                drawGoldenStarfruit(canvas, obj.radius, obj.angle, obj.pulsePhase, alpha = 255)
            }
            TargetKind.DANGER -> {
                drawBomb(canvas, obj.radius, obj.angle, obj.pulsePhase, alpha = 255)
            }
        }

        canvas.restore()
    }

    private fun drawSlicedPieces(canvas: Canvas, engine: GameEngine) {
        val radToDeg = (180.0 / PI).toFloat()
        for (i in engine.pieces.indices) {
            val piece = engine.pieces[i]
            if (!piece.active) continue

            val t = (piece.life / piece.maxLife).coerceIn(0f, 1f)
            val alpha = (t * 255).toInt()

            canvas.save()
            canvas.translate(piece.x, piece.y)

            val cutDeg = piece.cutAngle * radToDeg
            canvas.rotate(cutDeg)

            val clipExtent = piece.radius * 1.65f
            if (piece.isPositiveSide) {
                canvas.clipRect(-clipExtent, 0f, clipExtent, clipExtent)
            } else {
                canvas.clipRect(-clipExtent, -clipExtent, clipExtent, 0f)
            }

            canvas.save()
            canvas.rotate(piece.shapeAngle - cutDeg)
            when (piece.kind) {
                TargetKind.DANGER -> drawBomb(canvas, piece.radius, 0f, 0f, alpha)
                TargetKind.RARE_BONUS -> drawGoldenStarfruit(canvas, piece.radius, 0f, 0f, alpha)
                TargetKind.NORMAL -> drawSlicedFruitInterior(canvas, piece.fruit, piece.radius, alpha)
            }
            canvas.restore()

            // Juicy bright rim along the cut line
            strokePaint.color = if (piece.kind == TargetKind.DANGER) COLOR_DANGER_RED else Color.WHITE
            strokePaint.alpha = (t * 220).toInt()
            strokePaint.strokeWidth = 2.4f * density
            canvas.drawLine(-piece.radius * 0.98f, 0f, piece.radius * 0.98f, 0f, strokePaint)

            canvas.restore()
        }
    }

    private fun drawWholeFruit(canvas: Canvas, fruit: FruitType, r: Float, alpha: Int) {
        when (fruit) {
            FruitType.WATERMELON -> {
                // Dark green outer skin + lighter stripes
                fillPaint.color = Color.rgb(22, 138, 62)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r, fillPaint)

                // Dark green stripes
                strokePaint.color = Color.rgb(10, 74, 32)
                strokePaint.alpha = alpha
                strokePaint.strokeWidth = r * 0.16f
                tempRect.set(-r * 0.72f, -r * 0.82f, r * 0.72f, r * 0.82f)
                canvas.drawArc(tempRect, -65f, 130f, false, strokePaint)
                canvas.drawArc(tempRect, 115f, 130f, false, strokePaint)

                // Glossy highlight
                drawGlossHighlight(canvas, r, alpha)
            }

            FruitType.ORANGE -> {
                fillPaint.color = Color.rgb(255, 136, 17)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r, fillPaint)

                // Subtle inner warm rim
                fillPaint.color = Color.rgb(255, 168, 52)
                fillPaint.alpha = alpha
                canvas.drawCircle(-r * 0.14f, -r * 0.14f, r * 0.74f, fillPaint)

                drawLeaf(canvas, 0f, -r * 0.92f, r * 0.42f, alpha)
                drawGlossHighlight(canvas, r, alpha)
            }

            FruitType.APPLE -> {
                // Crisp apple silhouette using two overlapping lobes
                fillPaint.color = Color.rgb(228, 30, 52)
                fillPaint.alpha = alpha
                canvas.drawCircle(-r * 0.24f, r * 0.04f, r * 0.76f, fillPaint)
                canvas.drawCircle(r * 0.24f, r * 0.04f, r * 0.76f, fillPaint)

                // Stem + green leaf
                strokePaint.color = Color.rgb(122, 74, 42)
                strokePaint.alpha = alpha
                strokePaint.strokeWidth = 3.2f * density
                canvas.drawLine(0f, -r * 0.55f, r * 0.08f, -r * 1.05f, strokePaint)
                drawLeaf(canvas, r * 0.08f, -r * 0.92f, r * 0.42f, alpha)
                drawGlossHighlight(canvas, r, alpha)
            }

            FruitType.KIWI -> {
                // Warm fuzzy brown outer skin + vibrant green peek
                fillPaint.color = Color.rgb(142, 94, 56)
                fillPaint.alpha = alpha
                tempRect.set(-r, -r * 0.88f, r, r * 0.88f)
                canvas.drawOval(tempRect, fillPaint)

                // Subtle brown texture ring
                strokePaint.color = Color.rgb(94, 58, 32)
                strokePaint.alpha = alpha
                strokePaint.strokeWidth = 2.4f * density
                canvas.drawOval(tempRect, strokePaint)

                // Small dark nub
                fillPaint.color = Color.rgb(72, 44, 24)
                fillPaint.alpha = alpha
                canvas.drawCircle(-r * 0.92f, 0f, r * 0.11f, fillPaint)
                drawGlossHighlight(canvas, r * 0.9f, alpha)
            }

            FruitType.BANANA -> {
                // Curved golden crescent
                fillPaint.color = Color.rgb(255, 214, 40)
                fillPaint.alpha = alpha
                workPath.rewind()
                workPath.moveTo(-r * 0.92f, -r * 0.42f)
                workPath.quadTo(0f, r * 0.95f, r * 0.96f, -r * 0.24f)
                workPath.quadTo(0f, r * 0.26f, -r * 0.92f, -r * 0.42f)
                workPath.close()
                canvas.drawPath(workPath, fillPaint)

                // Brown banana tips
                fillPaint.color = Color.rgb(104, 68, 32)
                fillPaint.alpha = alpha
                canvas.drawCircle(-r * 0.92f, -r * 0.42f, r * 0.10f, fillPaint)
                canvas.drawCircle(r * 0.96f, -r * 0.24f, r * 0.09f, fillPaint)
            }

            FruitType.STRAWBERRY -> {
                // Berry red rounded triangle-heart
                fillPaint.color = Color.rgb(244, 28, 68)
                fillPaint.alpha = alpha
                workPath.rewind()
                workPath.moveTo(0f, r * 1.02f)
                workPath.cubicTo(-r * 1.05f, r * 0.35f, -r * 0.95f, -r * 0.78f, 0f, -r * 0.65f)
                workPath.cubicTo(r * 0.95f, -r * 0.78f, r * 1.05f, r * 0.35f, 0f, r * 1.02f)
                workPath.close()
                canvas.drawPath(workPath, fillPaint)

                // Golden seeds
                fillPaint.color = Color.rgb(255, 224, 110)
                fillPaint.alpha = alpha
                val seedOffsets = floatArrayOf(-0.35f, -0.15f, 0.35f, -0.15f, 0f, 0.15f, -0.22f, 0.42f, 0.22f, 0.42f)
                for (i in seedOffsets.indices step 2) {
                    canvas.drawCircle(seedOffsets[i] * r, seedOffsets[i + 1] * r, r * 0.055f, fillPaint)
                }

                // Green leafy crown
                fillPaint.color = Color.rgb(42, 204, 102)
                fillPaint.alpha = alpha
                workPath.rewind()
                workPath.moveTo(-r * 0.55f, -r * 0.58f)
                workPath.lineTo(-r * 0.18f, -r * 0.98f)
                workPath.lineTo(0f, -r * 0.70f)
                workPath.lineTo(r * 0.18f, -r * 0.98f)
                workPath.lineTo(r * 0.55f, -r * 0.58f)
                workPath.close()
                canvas.drawPath(workPath, fillPaint)
            }
        }

        if (highContrastEnabled) {
            strokePaint.color = Color.WHITE
            strokePaint.alpha = alpha
            strokePaint.strokeWidth = 2.6f * density
            canvas.drawCircle(0f, 0f, r * 1.02f, strokePaint)
        }
    }

    private fun drawSlicedFruitInterior(canvas: Canvas, fruit: FruitType, r: Float, alpha: Int) {
        when (fruit) {
            FruitType.WATERMELON -> {
                // Green rind -> pale pith -> bright crimson flesh -> black seeds
                fillPaint.color = Color.rgb(22, 138, 62)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r, fillPaint)

                fillPaint.color = Color.rgb(210, 245, 192)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.86f, fillPaint)

                fillPaint.color = Color.rgb(255, 55, 88)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.76f, fillPaint)

                fillPaint.color = Color.rgb(24, 18, 20)
                fillPaint.alpha = alpha
                for (k in 0 until 6) {
                    val a = k * (PI.toFloat() / 3f) + 0.3f
                    canvas.drawCircle(cos(a) * r * 0.42f, sin(a) * r * 0.42f, r * 0.065f, fillPaint)
                }
            }

            FruitType.ORANGE -> {
                fillPaint.color = Color.rgb(255, 136, 17)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r, fillPaint)

                fillPaint.color = Color.rgb(255, 244, 214)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.86f, fillPaint)

                fillPaint.color = Color.rgb(255, 166, 36)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.78f, fillPaint)

                // Citrus wedge lines
                strokePaint.color = Color.rgb(255, 244, 214)
                strokePaint.alpha = alpha
                strokePaint.strokeWidth = 2.0f * density
                for (k in 0 until 4) {
                    val a = k * (PI.toFloat() / 4f)
                    canvas.drawLine(
                        cos(a) * r * 0.78f,
                        sin(a) * r * 0.78f,
                        -cos(a) * r * 0.78f,
                        -sin(a) * r * 0.78f,
                        strokePaint,
                    )
                }
            }

            FruitType.APPLE -> {
                fillPaint.color = Color.rgb(228, 30, 52)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.94f, fillPaint)

                fillPaint.color = Color.rgb(255, 244, 208)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.82f, fillPaint)

                fillPaint.color = Color.rgb(72, 42, 24)
                fillPaint.alpha = alpha
                canvas.drawCircle(-r * 0.16f, 0f, r * 0.07f, fillPaint)
                canvas.drawCircle(r * 0.16f, 0f, r * 0.07f, fillPaint)
            }

            FruitType.KIWI -> {
                fillPaint.color = Color.rgb(142, 94, 56)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.95f, fillPaint)

                fillPaint.color = Color.rgb(86, 224, 96)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.84f, fillPaint)

                fillPaint.color = Color.rgb(224, 250, 182)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.30f, fillPaint)

                fillPaint.color = Color.rgb(24, 24, 24)
                fillPaint.alpha = alpha
                for (k in 0 until 8) {
                    val a = k * (PI.toFloat() / 4f)
                    canvas.drawCircle(cos(a) * r * 0.44f, sin(a) * r * 0.44f, r * 0.055f, fillPaint)
                }
            }

            FruitType.BANANA -> {
                fillPaint.color = Color.rgb(255, 214, 40)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.72f, fillPaint)
                fillPaint.color = Color.rgb(255, 247, 198)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.56f, fillPaint)
            }

            FruitType.STRAWBERRY -> {
                fillPaint.color = Color.rgb(244, 28, 68)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.90f, fillPaint)
                fillPaint.color = Color.rgb(255, 168, 182)
                fillPaint.alpha = alpha
                canvas.drawCircle(0f, 0f, r * 0.46f, fillPaint)
            }
        }
    }

    private fun drawGoldenStarfruit(canvas: Canvas, r: Float, angle: Float, pulsePhase: Float, alpha: Int) {
        val pulse = 1f + 0.09f * sin(pulsePhase)
        strokePaint.color = COLOR_GOLDEN
        strokePaint.alpha = (alpha * 0.75f).toInt()
        strokePaint.strokeWidth = 2.4f * density
        canvas.drawCircle(0f, 0f, r * 1.26f * pulse, strokePaint)

        // Orbiting bright sparkles
        val orbitR = r * 1.26f * pulse
        fillPaint.color = Color.rgb(255, 244, 178)
        fillPaint.alpha = alpha
        val orbitBase = angle * 0.03f
        for (k in 0 until 4) {
            val a = orbitBase + k * (PI.toFloat() * 0.5f)
            canvas.drawCircle(cos(a) * orbitR, sin(a) * orbitR, 3.8f * density, fillPaint)
        }

        canvas.rotate(angle)
        // 5-pointed starfruit geometry
        workPath.rewind()
        val points = 10
        val step = (2.0 * PI / points).toFloat()
        for (i in 0 until points) {
            val a = -PI.toFloat() * 0.5f + i * step
            val rad = if (i % 2 == 0) r * 1.08f else r * 0.56f
            val px = cos(a) * rad
            val py = sin(a) * rad
            if (i == 0) workPath.moveTo(px, py) else workPath.lineTo(px, py)
        }
        workPath.close()

        fillPaint.color = COLOR_GOLDEN
        fillPaint.alpha = alpha
        canvas.drawPath(workPath, fillPaint)

        fillPaint.color = Color.rgb(255, 248, 200)
        fillPaint.alpha = alpha
        canvas.drawCircle(0f, 0f, r * 0.28f, fillPaint)
    }

    private fun drawBomb(canvas: Canvas, r: Float, angle: Float, pulsePhase: Float, alpha: Int) {
        val pulse = 1f + 0.08f * sin(pulsePhase * 1.8f)

        // Pulsing crimson hazard aura
        strokePaint.color = COLOR_DANGER_RED
        strokePaint.alpha = (alpha * (if (highContrastEnabled) 0.9f else 0.55f)).toInt()
        strokePaint.strokeWidth = (if (highContrastEnabled) 2.6f else 1.8f) * density
        canvas.drawCircle(0f, 0f, r * 1.24f * pulse, strokePaint)

        canvas.rotate(angle * 0.45f)

        // Dark charcoal bomb sphere + crisp crimson danger rim
        fillPaint.color = Color.rgb(26, 25, 34)
        fillPaint.alpha = alpha
        canvas.drawCircle(0f, 0f, r * 0.92f, fillPaint)

        strokePaint.color = COLOR_DANGER_RED
        strokePaint.alpha = alpha
        strokePaint.strokeWidth = (if (highContrastEnabled) 3.8f else 2.8f) * density
        canvas.drawCircle(0f, 0f, r * 0.92f, strokePaint)

        // Metallic glint
        fillPaint.color = Color.argb((alpha * 0.35f).toInt(), 255, 255, 255)
        canvas.drawCircle(-r * 0.32f, -r * 0.30f, r * 0.20f, fillPaint)

        // Red X warning emblem
        val cross = r * 0.36f
        strokePaint.color = COLOR_DANGER_RED
        strokePaint.alpha = alpha
        strokePaint.strokeWidth = 3.4f * density
        canvas.drawLine(-cross, -cross, cross, cross, strokePaint)
        canvas.drawLine(cross, -cross, -cross, cross, strokePaint)

        // Fuse cap + spark
        fillPaint.color = Color.rgb(72, 72, 86)
        fillPaint.alpha = alpha
        canvas.drawRect(-r * 0.18f, -r * 1.08f, r * 0.18f, -r * 0.86f, fillPaint)

        strokePaint.color = Color.rgb(210, 170, 110)
        strokePaint.alpha = alpha
        strokePaint.strokeWidth = 2.4f * density
        canvas.drawLine(0f, -r * 1.08f, r * 0.24f, -r * 1.32f, strokePaint)

        // Flickering orange-yellow spark
        fillPaint.color = Color.rgb(255, 196, 40)
        fillPaint.alpha = alpha
        canvas.drawCircle(r * 0.26f, -r * 1.34f, r * (0.14f + 0.05f * sin(pulsePhase * 4f)), fillPaint)
    }

    private fun drawLeaf(canvas: Canvas, x: Float, y: Float, size: Float, alpha: Int) {
        fillPaint.color = Color.rgb(52, 211, 108)
        fillPaint.alpha = alpha
        workPath.rewind()
        workPath.moveTo(x, y)
        workPath.quadTo(x + size * 0.9f, y - size * 0.65f, x + size * 1.15f, y + size * 0.12f)
        workPath.quadTo(x + size * 0.45f, y + size * 0.38f, x, y)
        workPath.close()
        canvas.drawPath(workPath, fillPaint)
    }

    private fun drawGlossHighlight(canvas: Canvas, r: Float, alpha: Int) {
        fillPaint.color = Color.argb((alpha * 0.28f).toInt(), 255, 255, 255)
        canvas.save()
        canvas.translate(-r * 0.34f, -r * 0.34f)
        canvas.rotate(-35f)
        tempRect.set(-r * 0.26f, -r * 0.12f, r * 0.26f, r * 0.12f)
        canvas.drawOval(tempRect, fillPaint)
        canvas.restore()
    }

    private fun drawParticles(canvas: Canvas, engine: GameEngine) {
        for (i in engine.particles.indices) {
            val pt = engine.particles[i]
            if (!pt.active) continue

            val progress = 1f - (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val fade = (1f - progress)

            when (pt.kind) {
                ParticleKind.DROPLET -> {
                    particleFillPaint.color = pt.color
                    particleFillPaint.alpha = (fade * 255).toInt()
                    val r = pt.size * (0.45f + 0.55f * fade)
                    canvas.drawCircle(pt.x, pt.y, r, particleFillPaint)
                }

                ParticleKind.RING -> {
                    val r = pt.size + (pt.endSize - pt.size) * (1f - fade * fade)
                    particleStrokePaint.color = pt.color
                    particleStrokePaint.alpha = (fade * 225).toInt()
                    particleStrokePaint.strokeWidth = (3.8f * fade + 0.8f) * density
                    canvas.drawCircle(pt.x, pt.y, r, particleStrokePaint)
                }

                ParticleKind.SLASH_FLASH -> {
                    val halfLen = pt.size * 0.5f * (0.7f + 0.3f * fade)
                    particleStrokePaint.color = pt.color
                    particleStrokePaint.alpha = (fade * 255).toInt()
                    particleStrokePaint.strokeWidth = (4.5f * fade + 1f) * density
                    val dx = cos(pt.angle) * halfLen
                    val dy = sin(pt.angle) * halfLen
                    canvas.drawLine(pt.x - dx, pt.y - dy, pt.x + dx, pt.y + dy, particleStrokePaint)
                }
            }
        }
    }

    private fun drawBladeTrail(canvas: Canvas, engine: GameEngine) {
        val count = engine.trailBuffer.count
        if (count < 2) return

        val pts = engine.trailBuffer.points
        val maxHalfWidth = (if (highContrastEnabled) 9.0f else 7.2f) * density

        bladePath.rewind()

        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val widthFactor = if (i == count - 1) 0.08f else sin(t * PI.toFloat() * 0.85f)
            val halfW = maxHalfWidth * widthFactor

            val p = pts[i]
            val prev = pts[(i - 1).coerceAtLeast(0)]
            val next = pts[(i + 1).coerceAtMost(count - 1)]
            val dx = next.x - prev.x
            val dy = next.y - prev.y
            val len = hypot(dx, dy).coerceAtLeast(0.001f)
            val nx = -dy / len
            val ny = dx / len

            val lx = p.x + nx * halfW
            val ly = p.y + ny * halfW
            if (i == 0) bladePath.moveTo(lx, ly) else bladePath.lineTo(lx, ly)
        }

        for (i in count - 1 downTo 0) {
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val widthFactor = if (i == count - 1) 0.08f else sin(t * PI.toFloat() * 0.85f)
            val halfW = maxHalfWidth * widthFactor

            val p = pts[i]
            val prev = pts[(i - 1).coerceAtLeast(0)]
            val next = pts[(i + 1).coerceAtMost(count - 1)]
            val dx = next.x - prev.x
            val dy = next.y - prev.y
            val len = hypot(dx, dy).coerceAtLeast(0.001f)
            val nx = -dy / len
            val ny = dx / len

            bladePath.lineTo(p.x - nx * halfW, p.y - ny * halfW)
        }
        bladePath.close()

        // Luminous blade aura: golden during high combo, icy cyan normally
        bladeAuraPaint.color = if (engine.currentComboCount >= 3) COLOR_GOLDEN else COLOR_BLADE_CYAN
        bladeAuraPaint.alpha = 215
        canvas.drawPath(bladePath, bladeAuraPaint)

        bladeCorePaint.alpha = 255
        bladeCorePaint.strokeWidth = 2.6f * density
        for (i in (count - 6).coerceAtLeast(1) until count) {
            val a = pts[i - 1]
            val b = pts[i]
            canvas.drawLine(a.x, a.y, b.x, b.y, bladeCorePaint)
        }
    }

    private fun drawPopups(canvas: Canvas, engine: GameEngine) {
        for (i in engine.popups.indices) {
            val pop = engine.popups[i]
            if (!pop.active) continue

            val t = (pop.life / pop.maxLife).coerceIn(0f, 1f)
            val alpha = (minOf(1f, t * 2.2f) * 255).toInt()
            val pxSize = pop.textSizeSp * scaledDensity

            popupStrokePaint.textSize = pxSize
            popupStrokePaint.alpha = alpha
            popupFillPaint.color = pop.color
            popupFillPaint.textSize = pxSize
            popupFillPaint.alpha = alpha

            canvas.drawText(pop.text, pop.x, pop.y, popupStrokePaint)
            canvas.drawText(pop.text, pop.x, pop.y, popupFillPaint)
        }
    }

    private fun drawGlitchOverlay(canvas: Canvas, width: Float, height: Float, timer: Float) {
        val barCount = 7
        val intensity = (timer / 0.36f).coerceIn(0f, 1f)
        for (i in 0 until barCount) {
            val y = Random.nextFloat() * height
            val barH = (4f + Random.nextFloat() * 18f) * density
            val barW = width * (0.25f + Random.nextFloat() * 0.75f)
            val x = Random.nextFloat() * (width - barW)
            glitchBarPaint.color = if (i % 2 == 0) COLOR_DANGER_RED else Color.WHITE
            glitchBarPaint.alpha = (intensity * 180).toInt()
            canvas.drawRect(x, y, x + barW, y + barH, glitchBarPaint)
        }
    }

    companion object {
        private val BG_MIDNIGHT = Color.rgb(17, 16, 24)
        private val COLOR_GOLDEN = Color.rgb(255, 208, 48)
        private val COLOR_BLADE_CYAN = Color.rgb(56, 189, 248)
        private val COLOR_DANGER_RED = Color.rgb(255, 46, 76)
    }
}
