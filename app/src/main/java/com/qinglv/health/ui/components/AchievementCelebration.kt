package com.qinglv.health.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class AchievementEvent(
    val id: Long = System.nanoTime(),
    val eyebrow: String,
    val title: String,
    val message: String,
    val accent: Color = Color(0xFFD7F875)
)

/** One-shot milestone acknowledgement used for goals and streaks, never routine saves. */
@Composable
fun AchievementCelebrationDialog(
    event: AchievementEvent,
    onDismiss: () -> Unit
) {
    val visibility = remember(event.id) { Animatable(0f) }
    val burst = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        coroutineScope {
            launch { visibility.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            launch { burst.animateTo(1f, tween(1050, easing = FastOutSlowInEasing)) }
        }
        delay(1750L)
        visibility.animateTo(0f, tween(170))
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "关闭成就提示",
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = visibility.value
                    scaleX = 0.9f + 0.1f * visibility.value
                    scaleY = scaleX
                    translationY = (1f - visibility.value) * 14.dp.toPx()
                }
            ) {
                Box(modifier = Modifier.size(154.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = burst.value
                        val radius = size.minDimension * (0.34f + 0.15f * p)
                        drawCircle(
                            color = event.accent.copy(alpha = 0.15f),
                            radius = size.minDimension * 0.42f
                        )
                        drawCircle(
                            color = event.accent.copy(alpha = (1f - p) * 0.55f),
                            radius = radius,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        repeat(8) { index ->
                            val angle = index * 45f
                            val radians = Math.toRadians(angle.toDouble())
                            val inner = radius + 4.dp.toPx()
                            val outer = inner + (7.dp.toPx() * (1f - p * 0.55f))
                            val cx = center.x
                            val cy = center.y
                            drawLine(
                                color = event.accent.copy(alpha = 0.75f * (1f - p * 0.65f)),
                                start = androidx.compose.ui.geometry.Offset(
                                    cx + kotlin.math.cos(radians).toFloat() * inner,
                                    cy + kotlin.math.sin(radians).toFloat() * inner
                                ),
                                end = androidx.compose.ui.geometry.Offset(
                                    cx + kotlin.math.cos(radians).toFloat() * outer,
                                    cy + kotlin.math.sin(radians).toFloat() * outer
                                ),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    QingLvCharacter(
                        modifier = Modifier.size(122.dp),
                        pose = CharacterPose.Celebrate
                    )
                }
                Spacer(Modifier.height(10.dp))
                val shape = RoundedCornerShape(26.dp)
                Column(
                    modifier = Modifier
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                        .widthIn(min = 210.dp, max = 286.dp)
                        .background(QingLvColors.PlumHeroStart.copy(alpha = 0.97f), shape)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = event.eyebrow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = event.accent,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = event.title,
                        fontSize = 21.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = event.message,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFFE1DEFA),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
