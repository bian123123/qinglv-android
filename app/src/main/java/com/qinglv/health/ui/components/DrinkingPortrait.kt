package com.qinglv.health.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.qinglv.health.ui.theme.QingLvColors
import kotlin.math.sin

private val portraitCenter = Offset(120f, 120f)
private val grip = Offset(15f, 54f)
private val glass = characterPath("M0 0 H44 L39 55 Q39 60 34 60 H10 Q5 60 5 55Z")
private val water = Brush.verticalGradient(listOf(Color(0xFF30D6FF), Color(0xFF3573F5)), 0f, 52f)
private val star = characterPath("M0 -11 Q1 -1 9 0 Q1 1 0 11 Q-1 1 -9 0 Q-1 -1 0 -11Z")
private val droplet = characterPath("M0 -10 C-2 -5 -7 0 -7 4 A7 7 0 0 0 7 4 C7 0 2 -5 0 -10Z")

private fun Float.ease(start: Float, end: Float): Float {
    val t = ((this - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
internal fun DrinkingPortrait(
    cups: Int,
    target: Int,
    progress: () -> Float,
    modifier: Modifier = Modifier
) {
    val gender = LocalCharacterGender.current
    val accent = if (cups >= target) QingLvColors.LimeAccent else Color(0xFF64E6FF)
    val surface = remember { Path() }
    Canvas(modifier) {
        val t = progress()
        val lift = t.ease(0.05f, 0.36f) - t.ease(0.74f, 1f)
        val tilt = t.ease(0.32f, 0.62f) - t.ease(0.67f, 0.85f)
        val fill = ((cups - 1 + t.ease(0.35f, 0.86f)) / target).coerceIn(0f, 1f)

        scale(size.minDimension / 240f, pivot = Offset.Zero) {
            drawCharacterPortrait(gender, headAngle = -14f * tilt, mouthOpen = lift) { mouth ->
                val rim = mouth + Offset(10f, 20f) * (1f - lift)
                val angle = -5f - 12f * lift - 34f * tilt
                drawHoldingArm(gender, rim + grip.rotated(angle), angle) {
                    translate(-grip.x, -grip.y) { drawGlass(angle, t, surface) }
                }
            }

            drawCircle(Color.White.copy(alpha = 0.32f), 102f, portraitCenter, style = Stroke(4f))
            drawArc(
                color = accent, startAngle = -90f, sweepAngle = 360f * fill,
                useCenter = false, topLeft = Offset(18f, 18f), size = Size(204f, 204f),
                style = Stroke(4f, cap = StrokeCap.Round)
            )
            drawSplash(t, cups == target, accent)
        }
    }
}

private fun DrawScope.drawGlass(angle: Float, t: Float, surface: Path) {
    drawPath(glass, Color.White.copy(alpha = 0.56f))
    clipPath(glass) {
        // Counter-rotate the liquid around the lip. Once it reaches the rim,
        // the cup empties as it tips, and stays less full on the way down.
        rotate(-angle, Offset.Zero) {
            val depth = 16f + 17f * t.ease(0.36f, 0.65f)
            val level = (depth + Offset(44f, 0f).rotated(angle).y).coerceAtLeast(0f)
            val ripple = 3f * sin(t * 17f)
            surface.rewind()
            surface.moveTo(-5f, level)
            surface.cubicTo(18f, level + ripple, 39f, level - ripple, 80f, level)
            surface.lineTo(80f, 70f)
            surface.lineTo(-5f, 70f)
            surface.close()
            drawPath(surface, water)
            drawCircle(Color.White.copy(alpha = 0.65f), 1.6f, Offset(34f, level + 5f))
            drawCircle(Color.White.copy(alpha = 0.5f), 1f, Offset(29f, level + 8f))
            drawPath(surface, Color.White.copy(alpha = 0.8f), style = Stroke(1.5f))
        }
    }
    drawPath(glass, Color(0xFF589CDF), style = Stroke(2.5f))
    drawLine(Color.White, Offset(0f, 0f), Offset(44f, 0f), 3f, StrokeCap.Round)
    drawLine(Color.White, Offset(7f, 7f), Offset(8.5f, 22f), 3f, StrokeCap.Round)
}

private fun DrawScope.drawSplash(t: Float, justReached: Boolean, accent: Color) {
    val burst = t.ease(0.34f, 0.68f)
    val fade = 1f - t.ease(0.7f, 1f)
    for (i in 0..1) {
        val side = if (i == 0) -1f else 1f
        translate(120f + side * (91f + burst * 18f), 99f - 27f * burst) {
            rotate(32f * side, Offset.Zero) {
                drawPath(droplet, Color(0xFF69E5FF), alpha = burst * fade)
            }
        }
        translate(120f + side * 98f, 155f + side * 12f) {
            scale(0.8f + 0.24f * sin(t * 9f + side), Offset.Zero) {
                drawPath(star, Color.White)
            }
        }
    }
    translate(172f, 60f) {
        scale(1f + 0.25f * sin(t * 12f), Offset.Zero) { drawPath(star, Color.White) }
    }
    if (justReached && burst > 0f && fade > 0f) {
        repeat(8) { i ->
            val distance = 96f + burst * 22f
            val point = portraitCenter + Offset(distance, 0f).rotated(i * 45f + 15f)
            translate(point.x, point.y) {
                scale(0.9f * burst, Offset.Zero) {
                    drawPath(star, if (i % 2 == 0) accent else Color.White, alpha = fade)
                }
            }
        }
    }
}
