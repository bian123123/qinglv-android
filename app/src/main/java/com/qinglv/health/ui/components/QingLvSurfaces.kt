package com.qinglv.health.ui.components

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.qinglv.health.ui.theme.QingLvColors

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
