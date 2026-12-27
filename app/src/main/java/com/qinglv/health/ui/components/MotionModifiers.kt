package com.qinglv.health.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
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
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.qinglv.health.data.MealType
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalTime

/** Shared short, interruptible transitions. Compose honors the platform animator duration scale. */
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
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    leadingIcon: ImageVector? = null,
    showClearButton: Boolean = false,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(QingLvColors.InputSurface)
                .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                .heightIn(min = 48.dp)
                .padding(start = 14.dp, end = if (showClearButton && enabled) 0.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (focused) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Box(
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 14.sp,
                        color = QingLvColors.InkMuted.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    interactionSource = interactionSource,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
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
            if (showClearButton && enabled) {
                if (value.isNotEmpty()) {
                    SoftIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "清空",
                        tint = QingLvColors.InkSecondary,
                        containerColor = QingLvColors.DividerLight,
                        touchSize = 22.dp,
                        iconSize = 13.dp,
                        onClick = { onValueChange("") }
                    )
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }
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
        animationSpec = QingLvMotion.selection(),
        label = "softChipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) QingLvColors.OnVioletPrimary else QingLvColors.InkSecondary,
        animationSpec = QingLvMotion.selection(),
        label = "softChipText"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { this.selected = selected; role = Role.Button }
            .bounceClickable(pressedScale = 0.92f, onClick = onClick)
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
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
            .heightIn(min = 48.dp)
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

    val source = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = source,
                indication = null,
                onValueChange = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(trackColor)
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
}

data class SegmentedOption(
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true
)

/**
 * Unified sliding pill segmented control for 2..N options across Settings, Workout, and Today screens.
 */
@JvmName("SoftSegmentedControlLabels")
@Composable
fun SoftSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    fontSize: TextUnit = 12.sp
) {
    SoftSegmentedControl(
        options = labels.map { SegmentedOption(label = it) },
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        height = height,
        fontSize = fontSize
    )
}

@Composable
fun SoftSegmentedControl(
    options: List<SegmentedOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    fontSize: TextUnit = 12.sp
) {
    if (options.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val isDark = QingLvColors.isDark
    val trackBg = if (isDark) {
        QingLvColors.CardSurface.copy(alpha = 0.80f)
    } else {
        Color(0xFFEDEAF5).copy(alpha = 0.85f)
    }
    val thumbBg = if (isDark) QingLvColors.PlumHeroEnd else Color.White
    val trackPadding = if (height <= 30.dp) 3.dp else 4.dp
    val thumbHeight = (height - trackPadding * 2).coerceAtLeast(20.dp)

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackBg)
            .border(
                width = 0.6.dp,
                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF2D2742).copy(alpha = 0.05f),
                shape = RoundedCornerShape(50)
            )
            .padding(trackPadding)
    ) {
        val segmentWidth = maxWidth / options.size
        val slideOffset by animateDpAsState(
            targetValue = segmentWidth * clampedIndex,
            animationSpec = QingLvMotion.selection(),
            label = "segmentedSlide"
        )
        Box(
            modifier = Modifier
                .offset(x = slideOffset)
                .width(segmentWidth)
                .height(thumbHeight)
                .shadow(
                    elevation = if (isDark) 2.dp else 2.5.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = Color(0xFF2D2742).copy(alpha = 0.07f),
                    spotColor = Color(0xFF2D2742).copy(alpha = 0.09f)
                )
                .clip(RoundedCornerShape(50))
                .background(thumbBg)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, option ->
                val selected = clampedIndex == idx
                val fgColor by animateColorAsState(
                    targetValue = when {
                        selected && isDark -> Color.White
                        selected -> QingLvColors.InkPrimary
                        option.enabled -> QingLvColors.InkSecondary
                        else -> QingLvColors.InkMuted.copy(alpha = 0.45f)
                    },
                    animationSpec = tween(180),
                    label = "segmentedFg_$idx"
                )
                val iconTint by animateColorAsState(
                    targetValue = when {
                        selected && isDark -> QingLvColors.LimeAccent
                        selected -> QingLvColors.VioletPrimary
                        option.enabled -> QingLvColors.InkMuted
                        else -> QingLvColors.InkMuted.copy(alpha = 0.40f)
                    },
                    animationSpec = tween(180),
                    label = "segmentedIcon_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(50))
                        .semantics { this.selected = selected; role = Role.Tab }
                        .bounceClickable(enabled = option.enabled, pressedScale = 0.96f) {
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = option.label,
                            fontSize = fontSize,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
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
                .imePadding()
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
                                .heightIn(min = 48.dp)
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
                            .heightIn(min = 48.dp)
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

/**
 * Clean, gap-free animated capsule progress bar matching QingLv's soft design system.
 */
@Composable
fun SoftProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    color: Color = QingLvColors.VioletPrimary,
    trackColor: Color = QingLvColors.InputSurface
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "softProgress"
    )
    val animatedColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(240),
        label = "softProgressColor"
    )
    val shape = RoundedCornerShape(height / 2f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .progressSemantics(progress.coerceIn(0f, 1f))
            .clip(shape)
            .background(trackColor)
    ) {
        if (animatedProgress > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(height)
                    .clip(shape)
                    .background(animatedColor)
            )
        }
    }
}

/**
 * Compact elastic action pill / text action replacing raw Material TextButton.
 */
@Composable
fun SoftTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = Color.Transparent,
    contentColor: Color = QingLvColors.VioletPrimary,
    fontSize: TextUnit = 13.sp,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 6.dp
) {
    val resolvedFg = if (enabled) contentColor else QingLvColors.InkMuted.copy(alpha = 0.6f)
    val resolvedBg = if (enabled) containerColor else containerColor.copy(alpha = 0.5f)
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { role = Role.Button }
            .bounceClickable(enabled = enabled, pressedScale = 0.92f, onClick = onClick)
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(resolvedBg)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            color = resolvedFg,
            maxLines = 1
        )
    }
}

/**
 * Elastic circular icon button with 48dp touch target and compact visual replacing raw Material IconButton.
 */
@Composable
fun SoftIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = QingLvColors.InkSecondary,
    containerColor: Color = Color.Transparent,
    touchSize: Dp = 40.dp,
    iconSize: Dp = 19.dp
) {
    Box(
        modifier = modifier
            .sizeIn(minWidth = maxOf(touchSize, 48.dp), minHeight = maxOf(touchSize, 48.dp))
            .semantics { role = Role.Button }
            .bounceClickable(enabled = enabled, pressedScale = 0.86f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else QingLvColors.InkMuted.copy(alpha = 0.45f),
            modifier = Modifier
                .size(touchSize)
                .clip(CircleShape)
                .background(containerColor)
                .padding(((touchSize - iconSize) / 2).coerceAtLeast(0.dp))
        )
    }
}

/**
 * Unified QingLv bottom sheet with subtle drag handle, keyboard avoidance, and navigation-bar safety.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QingLvBottomSheet(
    onDismissRequest: () -> Unit,
    scrollable: Boolean = true,
    contentHorizontalPadding: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.SheetSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(QingLvColors.DividerLight)
                )
            }
        }
    ) {
        if (scrollable) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .animateContentSize(QingLvMotion.size(), alignment = Alignment.TopStart)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = contentHorizontalPadding, vertical = 6.dp)
                    .padding(bottom = 22.dp),
                content = content
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .animateContentSize(QingLvMotion.size(), alignment = Alignment.TopStart),
                content = content
            )
        }
    }
}

/**
 * Dynamic bottom padding for main tab LazyColumns so content clears both the floating capsule
 * tab bar and any 3-button or gesture navigation bar inset.
 */
@Composable
fun mainTabBottomPadding(): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return 104.dp + navBottom
}

/**
 * Suggests the most natural default meal type based on the current local hour.
 */
fun defaultMealTypeForNow(): MealType = when (LocalTime.now().hour) {
    in 5..9 -> MealType.BREAKFAST
    in 10..14 -> MealType.LUNCH
    in 15..20 -> MealType.DINNER
    else -> MealType.SNACK
}

