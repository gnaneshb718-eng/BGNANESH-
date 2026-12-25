package com.example.liquidmusic.ui

import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.liquidmusic.EdgeEffectMode
import com.example.liquidmusic.LightingConfig
import kotlin.math.PI
import kotlin.math.sin

/**
 * GPU-accelerated Compose Canvas border preview mirroring the EdgeService overlay.
 * Uses multi-pass layered translucent strokes for crisp, silky neon halo glow.
 */
@Composable
fun EdgeBorderCanvas(
    config: LightingConfig,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    scaleFactor: Float = 1f,
) {
    var phaseDegrees by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animate, config.speedMultiplier) {
        if (!animate) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phaseDegrees = (phaseDegrees + dt * 110f * config.speedMultiplier) % 360f
                }
                lastNanos = frameNanos
            }
        }
    }

    val shaderColors = remember(
        config.effectMode,
        config.paletteId,
        config.customStartColor,
        config.customEndColor,
    ) {
        buildSweepColors(config)
    }
    val rotationMatrix = remember { Matrix() }

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas

        val strokePx = (config.strokeWidthDp * density * scaleFactor).coerceAtLeast(1.5f)
        val glowPx = (config.glowRadiusDp * density * scaleFactor).coerceAtLeast(0f)
        val cornerPx = (config.cornerRadiusDp * density * scaleFactor).coerceAtLeast(0f)

        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        val sweep = SweepGradient(cx, cy, shaderColors, null)
        rotationMatrix.setRotate(phaseDegrees, cx, cy)
        sweep.setLocalMatrix(rotationMatrix)
        val brush = ShaderBrush(sweep)

        val breathFactor = if (config.effectMode == EdgeEffectMode.BREATHING) {
            val wave = (sin(phaseDegrees * (PI / 180.0)) + 1.0) * 0.5
            0.34f + 0.66f * wave.toFloat()
        } else {
            1.0f
        }
        val baseAlpha = (config.opacity * breathFactor).coerceIn(0f, 1f)

        val inset = (strokePx * 0.5f).coerceAtLeast(1f)
        val rectTopLeft = Offset(inset, inset)
        val rectSize = Size(
            width = (size.width - inset * 2f).coerceAtLeast(1f),
            height = (size.height - inset * 2f).coerceAtLeast(1f),
        )
        val cornerRadius = CornerRadius(cornerPx, cornerPx)

        // Layered soft neon halo passes (GPU-accelerated, no software blur layer required)
        if (glowPx > 0.5f) {
            drawRoundRect(
                brush = brush,
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = cornerRadius,
                alpha = baseAlpha * 0.14f,
                style = Stroke(width = strokePx + glowPx * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawRoundRect(
                brush = brush,
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = cornerRadius,
                alpha = baseAlpha * 0.24f,
                style = Stroke(width = strokePx + glowPx * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawRoundRect(
                brush = brush,
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = cornerRadius,
                alpha = baseAlpha * 0.42f,
                style = Stroke(width = strokePx + glowPx * 0.35f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Crisp luminous core ring
        drawRoundRect(
            brush = brush,
            topLeft = rectTopLeft,
            size = rectSize,
            cornerRadius = cornerRadius,
            alpha = baseAlpha,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Subtle inner specular filament
        if (strokePx >= 3.2f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f * baseAlpha),
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = cornerRadius,
                style = Stroke(width = (strokePx * 0.24f).coerceAtLeast(1f)),
            )
        }
    }
}

fun buildSweepColors(config: LightingConfig): IntArray {
    val base = config.resolvedColors().map { it.toInt() }
    return when (config.effectMode) {
        EdgeEffectMode.RAINBOW -> {
            if (config.paletteId == "liquid_spectrum") {
                IntArray(8) { index ->
                    if (index == 7) AndroidColor.HSVToColor(floatArrayOf(0f, 0.95f, 1f))
                    else AndroidColor.HSVToColor(floatArrayOf((index * 51.4f) % 360f, 0.95f, 1f))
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
            val faint = AndroidColor.argb(24, AndroidColor.red(tail), AndroidColor.green(tail), AndroidColor.blue(tail))
            val clear = AndroidColor.TRANSPARENT
            intArrayOf(clear, faint, tail, lead, AndroidColor.WHITE, lead, tail, clear, clear, faint, lead, clear)
        }
    }
}
