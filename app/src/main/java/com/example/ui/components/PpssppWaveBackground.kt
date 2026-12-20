package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.LocalPpssppTheme
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun PpssppWaveBackground(
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalPpssppTheme.current
    val transition = rememberInfiniteTransition(label = "ppsspp_waves")
    val phase by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.8f) }
    }

    val drift by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_drift"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1.2f) }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Deep XMB vertical gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
            )
        )

        // Subtle atmospheric corner glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.wavePrimary.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.14f),
                radius = w * 0.85f
            ),
            center = Offset(w * 0.85f, h * 0.14f),
            radius = w * 0.85f
        )

        // Draw 3 layered flowing translucent silk ribbons
        val ribbonConfigs = listOf(
            Triple(0.52f, 0.085f, 0.14f),
            Triple(0.59f, 0.105f, 0.10f),
            Triple(0.66f, 0.065f, 0.08f)
        )
        ribbonConfigs.forEachIndexed { idx, (baseRatio, ampRatio, fillAlpha) ->
            val phaseOffset = idx * 1.65f
            val baseY = h * baseRatio
            val amp = h * ampRatio
            val steps = 28
            val fillPath = Path().apply {
                moveTo(0f, h)
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = w * t
                    val y = baseY +
                        sin(t * PI * 1.85 + phase + phaseOffset).toFloat() * amp +
                        sin(t * PI * 0.9 - phase * 0.7 + idx).toFloat() * (amp * 0.45f)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }

            val linePath = Path().apply {
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = w * t
                    val y = baseY +
                        sin(t * PI * 1.85 + phase + phaseOffset).toFloat() * amp +
                        sin(t * PI * 0.9 - phase * 0.7 + idx).toFloat() * (amp * 0.45f)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }

            val ribbonColor = if (idx % 2 == 0) palette.wavePrimary else palette.waveSecondary
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ribbonColor.copy(alpha = fillAlpha),
                        Color.Transparent
                    ),
                    startY = baseY - amp,
                    endY = h
                )
            )
            drawPath(
                path = linePath,
                color = Color.White.copy(alpha = 0.22f - idx * 0.05f),
                style = Stroke(width = (2.2f - idx * 0.4f).coerceAtLeast(1f))
            )
        }

        // Subtle bokeh floating specks
        val specks = listOf(
            Triple(0.14f, 0.28f, 3.2f),
            Triple(0.32f, 0.16f, 2.1f),
            Triple(0.58f, 0.34f, 4.0f),
            Triple(0.76f, 0.22f, 2.6f),
            Triple(0.88f, 0.44f, 3.4f),
            Triple(0.24f, 0.68f, 2.8f),
            Triple(0.68f, 0.74f, 3.1f),
            Triple(0.44f, 0.84f, 2.0f)
        )
        specks.forEachIndexed { idx, (xr, yr, r) ->
            val dx = sin(drift + idx * 1.1f).toFloat() * 14f
            val dy = sin(drift * 0.8f + idx * 1.9f).toFloat() * 18f
            val alpha = 0.12f + (sin(drift * 1.5f + idx).toFloat() * 0.06f)
            drawCircle(
                color = Color.White.copy(alpha = alpha.coerceIn(0.05f, 0.25f)),
                radius = r * density,
                center = Offset(w * xr + dx, h * yr + dy)
            )
        }
    }
}
