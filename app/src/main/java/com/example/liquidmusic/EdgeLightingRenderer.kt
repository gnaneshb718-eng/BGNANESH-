package com.example.liquidmusic

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import kotlin.math.PI
import kotlin.math.sin

/**
 * Hardware-friendly Android Canvas renderer used by the system-level EdgeService overlay.
 */
class EdgeLightingRenderer {
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bounds = RectF()
    private val shaderMatrix = Matrix()

    private var lastGlowPx = -1f
    private var lastShaderKey = ""
    private var cachedShader: Shader? = null

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        density: Float,
        phaseDegrees: Float,
        config: LightingConfig,
    ) {
        if (width <= 0f || height <= 0f) return

        val strokePx = (config.strokeWidthDp * density).coerceAtLeast(2f)
        val glowPx = (config.glowRadiusDp * density).coerceAtLeast(0f)
        val cornerPx = (config.cornerRadiusDp * density).coerceAtLeast(0f)
        val inset = strokePx * 0.5f + (if (glowPx > 0f) 1f else 0f)

        bounds.set(
            inset,
            inset,
            (width - inset).coerceAtLeast(inset + 1f),
            (height - inset).coerceAtLeast(inset + 1f),
        )

        val cx = width * 0.5f
        val cy = height * 0.5f
        val colors = buildShaderColors(config)
        val key = "${colors.contentHashCode()}_${width.toInt()}_${height.toInt()}_${config.effectMode.id}"
        val shader = if (cachedShader != null && key == lastShaderKey) {
            cachedShader!!
        } else {
            SweepGradient(cx, cy, colors, null).also {
                cachedShader = it
                lastShaderKey = key
            }
        }

        shaderMatrix.setRotate(phaseDegrees, cx, cy)
        shader.setLocalMatrix(shaderMatrix)

        val breathFactor = if (config.effectMode == EdgeEffectMode.BREATHING) {
            val wave = (sin(phaseDegrees * (PI / 180.0)) + 1.0) * 0.5
            (0.32f + 0.68f * wave.toFloat())
        } else {
            1.0f
        }

        val alphaInt = (config.opacity * breathFactor * 255f).toInt().coerceIn(0, 255)

        if (glowPx > 0.5f) {
            if (lastGlowPx != glowPx) {
                glowPaint.maskFilter = BlurMaskFilter(glowPx, BlurMaskFilter.Blur.NORMAL)
                lastGlowPx = glowPx
            }
            glowPaint.shader = shader
            glowPaint.strokeWidth = strokePx * 2.1f
            glowPaint.alpha = (alphaInt * 0.62f).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(bounds, cornerPx, cornerPx, glowPaint)
        }

        corePaint.shader = shader
        corePaint.strokeWidth = strokePx
        corePaint.alpha = alphaInt
        canvas.drawRoundRect(bounds, cornerPx, cornerPx, corePaint)
    }

    private fun buildShaderColors(config: LightingConfig): IntArray {
        val base = config.resolvedColors().map { it.toInt() }
        return when (config.effectMode) {
            EdgeEffectMode.RAINBOW -> {
                if (config.paletteId == "liquid_spectrum") {
                    IntArray(8) { index ->
                        if (index == 7) Color.HSVToColor(floatArrayOf(0f, 0.95f, 1f))
                        else Color.HSVToColor(floatArrayOf((index * 51.4f) % 360f, 0.95f, 1f))
                    }
                } else {
                    (base + base.first()).toIntArray()
                }
            }

            EdgeEffectMode.DUAL_FLOW -> {
                val c1 = base.first()
                val c2 = base.getOrElse(base.size / 2) { base.last() }
                intArrayOf(c1, c2, c1, c2, c1)
            }

            EdgeEffectMode.BREATHING -> {
                (base + base.first()).toIntArray()
            }

            EdgeEffectMode.CHASE -> {
                val lead = base.first()
                val tail = base.getOrElse(1) { lead }
                val faint = Color.argb(18, Color.red(tail), Color.green(tail), Color.blue(tail))
                val clear = Color.TRANSPARENT
                intArrayOf(clear, faint, tail, lead, Color.WHITE, lead, tail, clear, clear, faint, lead, clear)
            }
        }
    }
}
