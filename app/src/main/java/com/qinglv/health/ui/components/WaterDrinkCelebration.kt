package com.qinglv.health.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import java.time.LocalDate

data class WaterDrinkEvent(
    val id: Long = System.nanoTime(),
    val newCups: Int,
    val targetCups: Int,
    val undoDate: LocalDate? = null,
    val cupSizeMl: Int = 250
)

@Composable
fun WaterDrinkCelebrationDialog(
    event: WaterDrinkEvent,
    onDismiss: () -> Unit
) {
    val target = event.targetCups.coerceAtLeast(1)
    val justReachedGoal = event.newCups == target
    val visibility = remember(event.id) { Animatable(0f) }
    val sip = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        coroutineScope {
            launch { visibility.animateTo(1f, tween(200)) }
            launch { sip.animateTo(1f, tween(1320, easing = LinearEasing)) }
            // Keep the confirmation readable even with system animations disabled.
            delay(if (justReachedGoal) 1970L else 1580L)
        }
        visibility.animateTo(0f, tween(160))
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
                    onClickLabel = "关闭饮水提示",
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .drawWithCache {
                        val radius = size.maxDimension * 0.73f
                        val shade = Brush.radialGradient(
                            0.45f to Color(0xBF19132F),
                            1f to Color.Transparent,
                            radius = radius
                        )
                        onDrawBehind { drawCircle(shade, radius, alpha = visibility.value) }
                    }
                    .graphicsLayer {
                        alpha = visibility.value
                        scaleX = 0.91f + 0.09f * alpha
                        scaleY = scaleX
                        translationY = (1f - alpha) * 12.dp.toPx()
                    }
            ) {
                DrinkingPortrait(
                    cups = event.newCups,
                    target = target,
                    progress = { sip.value },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .width(212.dp)
                        .aspectRatio(1f)
                )
                WaterSummary(event.newCups, target, event.cupSizeMl)
            }
        }
    }
}

@Composable
private fun WaterSummary(cups: Int, target: Int, cupSizeMl: Int) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = Modifier
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .widthIn(min = 190.dp)
            .background(QingLvColors.PlumHeroStart.copy(alpha = 0.96f), shape)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (cups == target) "饮水达标" else "+${cupSizeMl} ml",
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            color = if (cups >= target) QingLvColors.LimeAccent else Color.White,
            textAlign = TextAlign.Center
        )
        Text(
            text = "$cups / $target 杯  ·  累计 ${cups * cupSizeMl} ml",
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = Color(0xFFE1DEFA),
            textAlign = TextAlign.Center
        )
    }
}
