package com.qinglv.health.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qinglv.health.ui.theme.QingLvColors

/**
 * Elastic, ripple-free press animation so taps feel soft and fluid instead of harsh gray Material ripples.
 */
fun Modifier.bounceClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit
): Modifier = composed {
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
    val alpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceAlpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Soft Gaussian-blurred pastel aurora backdrop that gives the entire app a dreamy, airy atmosphere.
 * Uses real RenderEffect Gaussian blur on Android 12+ (API 31+) with smooth radial fallback on older APIs.
 */
@Composable
fun AmbientBlurBackground(modifier: Modifier = Modifier) {
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(54.dp)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            // Base soft off-white canvas
            drawRect(color = QingLvColors.Background)

            // Top-right soft lavender aurora orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFDDD4FF).copy(alpha = 0.55f),
                        Color(0xFFEDE8FF).copy(alpha = 0.22f),
                        Color(0xFFF7F7FB).copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.88f, size.height * 0.08f)
            )

            // Mid-left gentle lime-mint glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFDDF5B8).copy(alpha = 0.36f),
                        Color(0xFFECF9DA).copy(alpha = 0.14f),
                        Color(0xFFF7F7FB).copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.42f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.10f, size.height * 0.42f)
            )

            // Bottom-center soft periwinkle mist behind the floating capsule
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE3DCFF).copy(alpha = 0.48f),
                        Color(0xFFF1EEFF).copy(alpha = 0.18f),
                        Color(0xFFF7F7FB).copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.55f, size.height * 0.92f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.55f, size.height * 0.92f)
            )
        }
    }
}

/**
 * Flat, shadow-free modern card with translucent milky white surface and subtle hairline border.
 */
@Composable
fun CleanCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = QingLvColors.CardSurface.copy(alpha = 0.88f),
    borderColor: Color = QingLvColors.CardHairline,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}
