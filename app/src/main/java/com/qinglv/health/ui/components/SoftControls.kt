package com.qinglv.health.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.qinglv.health.ui.theme.QingLvColors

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
    trailingIcon: (@Composable () -> Unit)? = null,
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
                .padding(
                    start = 14.dp,
                    end = when {
                        trailingIcon != null -> 2.dp
                        showClearButton && enabled -> 0.dp
                        else -> 14.dp
                    }
                ),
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
            if (trailingIcon != null) {
                trailingIcon()
            } else if (showClearButton && enabled) {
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
    fontSize: TextUnit = 12.sp,
    onDisabledSelect: ((Int) -> Unit)? = null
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
                        .bounceClickable(
                            enabled = option.enabled || onDisabledSelect != null,
                            pressedScale = if (option.enabled) 0.96f else 0.99f
                        ) {
                            if (option.enabled) onSelect(idx) else onDisabledSelect?.invoke(idx)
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
