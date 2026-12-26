package com.qinglv.health.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.qinglv.health.ui.theme.QingLvColors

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
 * Soft Gaussian-blurred ambient backdrop adapting smoothly to both Light and Dark themes.
 */
@Composable
fun AmbientBlurBackground(modifier: Modifier = Modifier) {
    val isDark = QingLvColors.isDark
    val baseColor = QingLvColors.Background

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(56.dp)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            drawRect(color = baseColor)

            if (isDark) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF473782).copy(alpha = 0.45f),
                            Color(0xFF2E2359).copy(alpha = 0.18f),
                            baseColor.copy(alpha = 0f)
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.88f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF284733).copy(alpha = 0.32f),
                            Color(0xFF1D3326).copy(alpha = 0.12f),
                            baseColor.copy(alpha = 0f)
                        ),
                        center = Offset(size.width * 0.10f, size.height * 0.45f),
                        radius = size.width * 0.68f
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width * 0.10f, size.height * 0.45f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF3E306E).copy(alpha = 0.36f),
                            Color(0xFF251D44).copy(alpha = 0.14f),
                            baseColor.copy(alpha = 0f)
                        ),
                        center = Offset(size.width * 0.55f, size.height * 0.92f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.55f, size.height * 0.92f)
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFDDD4FF).copy(alpha = 0.55f),
                            Color(0xFFEDE8FF).copy(alpha = 0.22f),
                            baseColor.copy(alpha = 0f)
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.88f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFDDF5B8).copy(alpha = 0.36f),
                            Color(0xFFECF9DA).copy(alpha = 0.14f),
                            baseColor.copy(alpha = 0f)
                        ),
                        center = Offset(size.width * 0.10f, size.height * 0.42f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.10f, size.height * 0.42f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE3DCFF).copy(alpha = 0.48f),
                            Color(0xFFF1EEFF).copy(alpha = 0.18f),
                            baseColor.copy(alpha = 0f)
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
}

/**
 * Flat, shadow-free card with translucent surface and subtle hairline border.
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

/**
 * Borderless soft-filled input field replacing boxy Material OutlinedTextField.
 */
@Composable
fun SoftInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> QingLvColors.PeachInk
            focused -> QingLvColors.VioletPrimary
            else -> QingLvColors.InputSurface
        },
        animationSpec = tween(180),
        label = "softInputBorder"
    )

    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = when {
                    isError -> QingLvColors.PeachInk
                    focused -> QingLvColors.VioletPrimary
                    else -> QingLvColors.InkMuted
                },
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(QingLvColors.InputSurface)
                .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 14.sp,
                    color = QingLvColors.InkMuted.copy(alpha = 0.7f)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                interactionSource = interactionSource,
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation,
                cursorBrush = SolidColor(QingLvColors.VioletPrimary),
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) QingLvColors.InkPrimary else QingLvColors.InkMuted,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Unified elastic soft pill chip replacing harsh Material FilterChip.
 */
@Composable
fun SoftChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InputSurface,
        animationSpec = tween(200),
        label = "softChipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else QingLvColors.InkSecondary,
        animationSpec = tween(200),
        label = "softChipText"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .bounceClickable(pressedScale = 0.92f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

/**
 * Unified soft secondary action button replacing Material OutlinedButton.
 */
@Composable
fun SoftSecondaryButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(QingLvColors.InputSurface)
            .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(16.dp))
            .bounceClickable(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
        }
    }
}

/**
 * Elastic capsule toggle switch matching QingLv's soft zero-ripple aesthetic.
 */
@Composable
fun SoftSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> QingLvColors.DividerLight.copy(alpha = 0.55f)
            checked -> QingLvColors.VioletPrimary
            else -> QingLvColors.DividerLight
        },
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "softSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "softSwitchThumb"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackColor)
            .bounceClickable(
                enabled = enabled,
                pressedScale = 0.94f,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Unified zero-shadow rounded dialog replacing harsh native Material3 AlertDialog.
 */
@Composable
fun QingLvDialog(
    onDismissRequest: () -> Unit,
    title: String? = null,
    confirmText: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    confirmDestructive: Boolean = false,
    dismissText: String? = "取消",
    onDismissAction: (() -> Unit)? = null,
    dismissEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CleanCard(
            cornerRadius = 26.dp,
            containerColor = QingLvColors.SheetSurface,
            borderColor = QingLvColors.CardHairline,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!dismissText.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(QingLvColors.InputSurface)
                                .bounceClickable(
                                    enabled = dismissEnabled,
                                    pressedScale = 0.96f,
                                    onClick = onDismissAction ?: onDismissRequest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dismissText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (dismissEnabled) QingLvColors.InkSecondary else QingLvColors.InkMuted
                            )
                        }
                    }

                    val confirmBg = when {
                        !confirmEnabled -> QingLvColors.DividerLight
                        confirmDestructive -> QingLvColors.PeachSoft
                        else -> QingLvColors.PlumHeroStart
                    }
                    val confirmFg = when {
                        !confirmEnabled -> QingLvColors.InkMuted
                        confirmDestructive -> QingLvColors.PeachInk
                        else -> QingLvColors.LimeAccent
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(confirmBg)
                            .bounceClickable(
                                enabled = confirmEnabled,
                                pressedScale = 0.96f,
                                onClick = onConfirm
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = confirmText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = confirmFg
                        )
                    }
                }
            }
        }
    }
}
