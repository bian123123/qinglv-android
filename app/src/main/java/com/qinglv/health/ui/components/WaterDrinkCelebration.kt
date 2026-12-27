package com.qinglv.health.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import nl.dionsegijn.konfetti.core.models.Shape
import nl.dionsegijn.konfetti.core.models.Size
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin

data class WaterDrinkEvent(
    val id: Long = System.nanoTime(),
    val newCups: Int,
    val targetCups: Int
)

/**
 * Global celebratory popup triggered whenever the user logs a cup of water.
 * Combines a 60fps dual-wave liquid glass Canvas with Konfetti splash particles.
 */
@Composable
fun WaterDrinkCelebrationDialog(
    event: WaterDrinkEvent,
    onDismiss: () -> Unit
) {
    val safeTarget = event.targetCups.coerceAtLeast(1)
    val prevProgress = ((event.newCups - 1).coerceAtLeast(0).toFloat() / safeTarget).coerceIn(0f, 1f)
    val nextProgress = (event.newCups.toFloat() / safeTarget).coerceIn(0.08f, 1f)
    val goalReached = event.newCups >= safeTarget
    val justReachedGoal = event.newCups == safeTarget

    val cardScale = remember(event.id) { Animatable(0.84f) }
    val cardAlpha = remember(event.id) { Animatable(0f) }
    val waterLevel = remember(event.id) { Animatable(prevProgress) }
    val dropProgress = remember(event.id) { Animatable(0f) }
    val floatBadgeProgress = remember(event.id) { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "waterWaveLoop")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val bubblePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubblePhase"
    )

    val parties = remember(event.id, justReachedGoal) {
        if (justReachedGoal) {
            listOf(
                Party(
                    speed = 4f,
                    maxSpeed = 28f,
                    damping = 0.90f,
                    spread = 360,
                    colors = listOf(0xFF38BDF8.toInt(), 0xFF7DD3FC.toInt(), 0xFFC8EE6D.toInt(), 0xFF7C5CFC.toInt(), 0xFFFFFFFF.toInt()),
                    shapes = listOf(Shape.Circle, Shape.Square),
                    size = listOf(Size.SMALL, Size.MEDIUM),
                    timeToLive = 1500L,
                    emitter = Emitter(duration = 140, TimeUnit.MILLISECONDS).max(65),
                    position = Position.Relative(0.5, 0.44)
                )
            )
        } else {
            listOf(
                Party(
                    speed = 3f,
                    maxSpeed = 20f,
                    damping = 0.88f,
                    spread = 150,
                    angle = 270,
                    colors = listOf(0xFF38BDF8.toInt(), 0xFF7DD3FC.toInt(), 0xFFBAE6FD.toInt(), 0xFFE0F2FE.toInt()),
                    shapes = listOf(Shape.Circle),
                    size = listOf(Size.SMALL),
                    timeToLive = 1100L,
                    emitter = Emitter(duration = 100, TimeUnit.MILLISECONDS).max(32),
                    position = Position.Relative(0.5, 0.44)
                )
            )
        }
    }

    LaunchedEffect(event.id) {
        launch {
            cardAlpha.animateTo(1f, tween(180))
        }
        launch {
            cardScale.animateTo(
                1f,
                spring(dampingRatio = 0.68f, stiffness = 420f)
            )
        }
        // 1. Water droplet falls into cup
        dropProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        // 2. Water level rises smoothly & +250ml floats up
        launch {
            waterLevel.animateTo(
                nextProgress,
                tween(680, easing = FastOutSlowInEasing)
            )
        }
        launch {
            floatBadgeProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        delay(if (justReachedGoal) 1850L else 1450L)
        launch { cardAlpha.animateTo(0f, tween(180)) }
        cardScale.animateTo(0.92f, tween(180))
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val dismissInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = dismissInteraction,
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            // Third-party Konfetti particle splash layer
            KonfettiView(
                modifier = Modifier.fillMaxSize(),
                parties = parties
            )

            // Center celebration card
            val isDark = QingLvColors.isDark
            val cardBg = if (isDark) Color(0xFF1F1C2E) else Color.White
            val cardBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF38BDF8).copy(alpha = 0.20f)

            Column(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        alpha = cardAlpha.value
                    }
                    .width(248.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(30.dp))
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Floating +250 ml pill
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = (1f - floatBadgeProgress.value) * 14f
                            alpha = floatBadgeProgress.value
                        }
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (goalReached) QingLvColors.MintSoft else QingLvColors.SkySoft
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (justReachedGoal) "+250 ml · 今日达标" else "+250 ml",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (goalReached) QingLvColors.MintInk else QingLvColors.SkyInk
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 60fps Liquid Wave Glass Cup
                LiquidWaterCupCanvas(
                    fillProgress = waterLevel.value,
                    dropProgress = dropProgress.value,
                    wavePhase = wavePhase,
                    bubblePhase = bubblePhase,
                    isDark = isDark,
                    modifier = Modifier.size(width = 112.dp, height = 132.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "第 ${event.newCups}",
                        style = TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = "/ $safeTarget 杯",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkSecondary,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val totalMl = event.newCups * 250
                val remain = (safeTarget - event.newCups).coerceAtLeast(0)
                val subtitle = when {
                    justReachedGoal -> "今日 ${totalMl} ml · 目标达成，状态满分"
                    goalReached -> "已累计 ${totalMl} ml · 保持水润活力"
                    remain == 1 -> "已喝 ${totalMl} ml · 再喝 1 杯就达标啦"
                    else -> "已喝 ${totalMl} ml · 还差 $remain 杯达标"
                }
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }
    }
}

@Composable
private fun LiquidWaterCupCanvas(
    fillProgress: Float,
    dropProgress: Float,
    wavePhase: Float,
    bubblePhase: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Tapered glass geometry
        val topY = h * 0.14f
        val bottomY = h * 0.94f
        val topLeftX = w * 0.14f
        val topRightX = w * 0.86f
        val bottomLeftX = w * 0.22f
        val bottomRightX = w * 0.78f
        val cornerR = w * 0.10f

        val cupPath = Path().apply {
            moveTo(topLeftX, topY)
            lineTo(bottomLeftX, bottomY - cornerR)
            quadraticTo(bottomLeftX, bottomY, bottomLeftX + cornerR, bottomY)
            lineTo(bottomRightX - cornerR, bottomY)
            quadraticTo(bottomRightX, bottomY, bottomRightX, bottomY - cornerR)
            lineTo(topRightX, topY)
            close()
        }

        // Soft glass interior backdrop
        drawPath(
            path = cupPath,
            color = if (isDark) Color(0xFF2B2740) else Color(0xFFF0F9FF)
        )

        // Falling water droplet above the cup (during first 340ms)
        if (dropProgress in 0.01f..0.98f) {
            val dropY = (h * 0.02f) + dropProgress * (bottomY - h * 0.18f - (fillProgress * (bottomY - topY) * 0.85f))
            val dropRadius = w * 0.068f * (1f - dropProgress * 0.25f)
            val dropPath = Path().apply {
                moveTo(w * 0.5f, dropY - dropRadius * 1.55f)
                quadraticTo(w * 0.5f + dropRadius * 1.15f, dropY, w * 0.5f, dropY + dropRadius)
                quadraticTo(w * 0.5f - dropRadius * 1.15f, dropY, w * 0.5f, dropY - dropRadius * 1.55f)
                close()
            }
            drawPath(
                path = dropPath,
                color = Color(0xFF38BDF8).copy(alpha = (1f - dropProgress * 0.4f).coerceIn(0f, 1f))
            )
        }

        // Liquid fill clipped inside the glass silhouette
        val cupHeight = bottomY - topY
        val clampedFill = fillProgress.coerceIn(0.05f, 1.0f)
        val surfaceY = bottomY - cupHeight * (0.08f + clampedFill * 0.80f)
        val waveAmp = h * 0.032f

        clipPath(cupPath) {
            // Back wave (deeper sky blue, phase-shifted)
            val backWave = Path().apply {
                moveTo(0f, bottomY + 10f)
                lineTo(0f, surfaceY)
                val steps = 28
                for (i in 0..steps) {
                    val x = w * (i.toFloat() / steps)
                    val angle = (i.toFloat() / steps) * (2f * PI).toFloat() + wavePhase + 1.4f
                    val y = surfaceY + sin(angle) * waveAmp * 0.85f
                    lineTo(x, y)
                }
                lineTo(w, bottomY + 10f)
                close()
            }
            drawPath(
                path = backWave,
                color = Color(0xFF0EA5E9).copy(alpha = 0.50f)
            )

            // Front wave (bright gradient aqua -> sky)
            val frontWave = Path().apply {
                moveTo(0f, bottomY + 10f)
                lineTo(0f, surfaceY)
                val steps = 28
                for (i in 0..steps) {
                    val x = w * (i.toFloat() / steps)
                    val angle = (i.toFloat() / steps) * (2f * PI).toFloat() * 1.2f - wavePhase
                    val y = surfaceY + sin(angle) * waveAmp
                    lineTo(x, y)
                }
                lineTo(w, bottomY + 10f)
                close()
            }
            drawPath(
                path = frontWave,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
                    startY = surfaceY - waveAmp,
                    endY = bottomY
                )
            )

            // Rising bubbles inside the water
            val waterDepth = (bottomY - surfaceY).coerceAtLeast(1f)
            val bubbleSeeds = listOf(
                Triple(0.36f, 0.0f, 3.6f),
                Triple(0.54f, 0.35f, 2.8f),
                Triple(0.64f, 0.68f, 3.2f),
                Triple(0.45f, 0.52f, 2.2f)
            )
            bubbleSeeds.forEach { (xFrac, offset, radiusDp) ->
                val p = (bubblePhase + offset) % 1f
                val by = bottomY - p * waterDepth * 0.88f
                if (by > surfaceY + 6f) {
                    val bx = w * xFrac + sin(p * 6.28f) * 3.5f
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - p) * 0.55f),
                        radius = radiusDp.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
            }
        }

        // Glass specular highlight streak on left side
        drawRoundRect(
            color = Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
            topLeft = Offset(w * 0.23f, topY + cupHeight * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.065f, cupHeight * 0.58f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Crisp glass outline
        drawPath(
            path = cupPath,
            color = if (isDark) Color.White.copy(alpha = 0.32f) else Color(0xFF38BDF8).copy(alpha = 0.55f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
