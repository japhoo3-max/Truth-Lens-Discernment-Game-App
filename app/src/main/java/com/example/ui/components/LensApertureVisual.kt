package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberIllumination
import com.example.ui.theme.ApertureCyan
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LensApertureVisual(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 140.dp,
    isActive: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lens_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Outer Lens Rim
            drawCircle(
                color = Color(0xFF1E2F52),
                radius = maxRadius * 0.96f,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            // Outer tick marks
            val tickCount = 24
            for (i in 0 until tickCount) {
                val angle = (i * 360f / tickCount) * (Math.PI / 180).toFloat()
                val r1 = maxRadius * 0.90f
                val r2 = if (i % 6 == 0) maxRadius * 0.82f else maxRadius * 0.86f
                val p1 = Offset(center.x + r1 * cos(angle), center.y + r1 * sin(angle))
                val p2 = Offset(center.x + r2 * cos(angle), center.y + r2 * sin(angle))
                drawLine(
                    color = if (i % 6 == 0) AmberIllumination.copy(alpha = 0.8f) else Color(0xFF334B75),
                    start = p1,
                    end = p2,
                    strokeWidth = if (i % 6 == 0) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Concentric Optical Focus Rings
            drawCircle(
                color = ApertureCyan.copy(alpha = 0.25f),
                radius = maxRadius * 0.76f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            drawCircle(
                color = ApertureCyan.copy(alpha = 0.15f),
                radius = maxRadius * 0.58f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Inner Aperture Blades (Rotating smoothly)
            val bladeCount = 6
            val innerRadius = maxRadius * 0.42f
            rotate(if (isActive) rotation else 15f, pivot = center) {
                for (b in 0 until bladeCount) {
                    val angle = (b * 360f / bladeCount) * (Math.PI / 180).toFloat()
                    val start = Offset(
                        center.x + innerRadius * cos(angle),
                        center.y + innerRadius * sin(angle)
                    )
                    val bladeEndAngle = angle + 0.65f
                    val end = Offset(
                        center.x + maxRadius * 0.72f * cos(bladeEndAngle),
                        center.y + maxRadius * 0.72f * sin(bladeEndAngle)
                    )
                    drawLine(
                        color = Color(0xFF3B568A).copy(alpha = 0.65f),
                        start = start,
                        end = end,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Central Glowing Truth Core (Illuminating amber light)
            val coreRadius = (maxRadius * 0.32f) * if (isActive) pulse else 0.9f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AmberGlow.copy(alpha = 0.85f),
                        AmberIllumination.copy(alpha = 0.4f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = coreRadius * 1.5f
                ),
                radius = coreRadius * 1.4f,
                center = center
            )

            // Center Pinpoint Focal Point
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = center
            )
        }
    }
}
