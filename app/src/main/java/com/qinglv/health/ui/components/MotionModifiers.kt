package com.qinglv.health.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

object QingLvMotion {
    fun <T> size(): FiniteAnimationSpec<T> = tween(260, easing = FastOutSlowInEasing)
    fun <T> selection(): FiniteAnimationSpec<T> = tween(220, easing = FastOutSlowInEasing)
}

val LocalHapticsEnabled = staticCompositionLocalOf { true }

/**
 * Elastic, ripple-free press animation with optional subtle tactile haptic feedback.
 */
fun Modifier.bounceClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val globalHapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (haptic && globalHapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Smooth rolling numeric text with tabular figures (tnum) so numbers never jitter.
 */
@Composable
fun AnimatedCounterText(
    text: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (fadeIn(tween(180)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 3 })
                .togetherWith(
                    fadeOut(tween(140)) + slideOutVertically(tween(180)) { -it / 3 }
                )
        },
        label = "counterRoll",
        modifier = modifier
    ) { value ->
        Text(
            text = value,
            style = TextStyle(
                fontSize = fontSize,
                fontWeight = fontWeight,
                color = color,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

/**
 * Continuously interpolates metric values with tabular figures. The first appearance counts up
 * from zero; later edits roll from the currently displayed value and give it a brief pulse.
 */
@Composable
fun AnimatedNumberText(
    value: Float,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Bold,
    lineHeight: TextUnit = TextUnit.Unspecified,
    format: (Float) -> String
) {
    var hasEntered by rememberSaveable { mutableStateOf(false) }
    val animatedValue = remember { Animatable(if (hasEntered) value else 0f) }
    val pulse = remember { Animatable(1f) }

    LaunchedEffect(value) {
        if (!value.isFinite()) return@LaunchedEffect
        if (!hasEntered) {
            hasEntered = true
            if (animatedValue.value != value) {
                animatedValue.animateTo(
                    targetValue = value,
                    animationSpec = tween(460, easing = FastOutSlowInEasing)
                )
            }
        } else if (animatedValue.value != value) {
            coroutineScope {
                launch {
                    pulse.animateTo(1.035f, tween(110, easing = FastOutSlowInEasing))
                    pulse.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    animatedValue.animateTo(
                        targetValue = value,
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    Text(
        text = format(animatedValue.value),
        style = TextStyle(
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = color,
            lineHeight = lineHeight,
            fontFeatureSettings = "tnum"
        ),
        modifier = modifier.graphicsLayer {
            scaleX = pulse.value
            scaleY = pulse.value
        }
    )
}

/**
 * Soft Gaussian-blurred ambient backdrop adapting smoothly to both Light and Dark themes.
 */
