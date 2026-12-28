package com.qinglv.health

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import com.qinglv.health.ui.components.LocalHapticsEnabled
import com.qinglv.health.ui.components.bounceClickable
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch

internal enum class BottomTab(
    val label: String,
    val icon: ImageVector
) {
    TODAY("今日", Icons.Rounded.Home),
    WORKOUT("运动", Icons.AutoMirrored.Rounded.DirectionsRun),
    DIET("饮食", Icons.Rounded.Restaurant),
    TRENDS("记录", Icons.Rounded.BarChart),
    PROFILE("我的", Icons.Rounded.Person)
}

@Composable
internal fun FloatingCapsuleTabBar(
    pagerState: PagerState,
    hazeState: HazeState,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = BottomTab.entries
    val tabCount = tabs.size
    val maxIndex = (tabCount - 1).toFloat()
    val isDark = QingLvColors.isDark
    val capsuleShape = RoundedCornerShape(30.dp)
    val pillShape = RoundedCornerShape(24.dp)

    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember {
        TextStyle(
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    // Continuous fractional position from HorizontalPager swipe/scroll
    val pagerPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, maxIndex)
    val latestPagerPosition by rememberUpdatedState(pagerPosition)

    // Interactive drag/settle state: null means follow pagerState 1:1
    val dragAnim = remember { Animatable(pagerPosition) }
    var isDragging by remember { mutableStateOf(false) }
    var isSettling by remember { mutableStateOf(false) }
    var dragVelocityNorm by remember { mutableFloatStateOf(0f) }

    val activePosition = if (isDragging || isSettling) {
        dragAnim.value.coerceIn(-0.18f, maxIndex + 0.18f)
    } else {
        pagerPosition
    }
    val visualPosition = activePosition.coerceIn(0f, maxIndex)
    val edgeRubberOffsetDp = remember(activePosition, maxIndex) {
        when {
            activePosition < 0f -> activePosition * 18f
            activePosition > maxIndex -> (activePosition - maxIndex) * 18f
            else -> 0f
        }
    }

    val dragLift by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "tabPillDragLift"
    )
    val smoothVelocityStretch by animateFloatAsState(
        targetValue = if (isDragging) (abs(dragVelocityNorm) * 0.032f).coerceIn(0f, 0.08f) else 0f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
        label = "tabPillStretch"
    )

    val expandExtra = 0.92f
    val totalWeight = tabCount + expandExtra

    val inactiveIconColor = QingLvColors.InkPrimary.copy(alpha = if (isDark) 0.62f else 0.50f)
    val activeIconColor = QingLvColors.LimeAccent
    val activeTextColor = Color.White

    Box(
        modifier = modifier
            .height(58.dp)
            .shadow(
                elevation = if (isDark) 8.dp else 6.dp,
                shape = capsuleShape,
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.28f) else Color(0xFF2D2742).copy(alpha = 0.06f),
                spotColor = if (isDark) Color.Black.copy(alpha = 0.34f) else Color(0xFF2D2742).copy(alpha = 0.08f)
            )
            .clip(capsuleShape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = if (isDark) Color(0xFF1A1626) else Color.White,
                    tint = HazeTint(
                        color = if (isDark) {
                            Color(0xFF1F1A2D).copy(alpha = 0.68f)
                        } else {
                            Color.White.copy(alpha = 0.78f)
                        }
                    ),
                    blurRadius = 24.dp,
                    noiseFactor = 0.02f
                )
            )
            .border(
                width = 0.25.dp,
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFD8D8DF),
                shape = capsuleShape
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(tabCount, hapticsEnabled) {
                    val widthPx = size.width.toFloat().coerceAtLeast(1f)
                    val unitWidthPx = widthPx / totalWeight
                    val pillWidthPx = unitWidthPx * (1f + expandExtra)
                    val usableTrackPx = (widthPx - pillWidthPx).coerceAtLeast(1f)
                    val touchSlop = viewConfig.touchSlop

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        val startX = down.position.x
                        var lastX = startX
                        var dragged = false
                        var grabOffsetPx = 0f
                        var lastDetent = pagerState.currentPage

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                if (dragged) {
                                    val velocityX = velocityTracker.calculateVelocity().x
                                    val flingBias = (velocityX / unitWidthPx) * 0.12f
                                    val targetIndex = (dragAnim.value + flingBias)
                                        .roundToInt()
                                        .coerceIn(0, tabCount - 1)
                                    val targetTab = tabs[targetIndex]

                                    isDragging = false
                                    isSettling = true
                                    dragVelocityNorm = 0f

                                    onSelectTab(targetTab)
                                    scope.launch {
                                        dragAnim.animateTo(
                                            targetValue = targetIndex.toFloat(),
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = 300f
                                            )
                                        )
                                        isSettling = false
                                    }
                                } else {
                                    // Pure tap: locate tapped slot according to current expanded widths
                                    val currentPos = latestPagerPosition
                                    var cursor = 0f
                                    var tappedIndex = latestPagerPosition.roundToInt().coerceIn(0, tabCount - 1)
                                    for (i in 0 until tabCount) {
                                        val raw = (1f - abs(currentPos - i)).coerceIn(0f, 1f)
                                        val p = raw * raw * (3f - 2f * raw)
                                        val slotW = unitWidthPx * (1f + expandExtra * p)
                                        if (change.position.x <= cursor + slotW || i == tabCount - 1) {
                                            tappedIndex = i
                                            break
                                        }
                                        cursor += slotW
                                    }
                                    onSelectTab(tabs[tappedIndex])
                                }
                                break
                            }

                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val deltaFromStart = change.position.x - startX
                            if (!dragged && abs(deltaFromStart) > touchSlop) {
                                dragged = true
                                isDragging = true
                                isSettling = false
                                val livePos = latestPagerPosition
                                val currentPillCenterPx = unitWidthPx * livePos + pillWidthPx / 2f
                                val hitOnPill = abs(startX - currentPillCenterPx) <= pillWidthPx * 0.62f
                                grabOffsetPx = if (hitOnPill) startX - currentPillCenterPx else 0f
                                scope.launch { dragAnim.snapTo(livePos) }
                                if (hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            if (dragged) {
                                change.consume()
                                val targetCenterPx = change.position.x - grabOffsetPx
                                val targetLeftPx = targetCenterPx - pillWidthPx / 2f
                                val rawNormalized = (targetLeftPx / usableTrackPx) * maxIndex
                                // Gentle rubber-band overscroll outside [0, maxIndex]
                                val rubberNormalized = when {
                                    rawNormalized < 0f -> (rawNormalized * 0.25f).coerceAtLeast(-0.18f)
                                    rawNormalized > maxIndex -> maxIndex + ((rawNormalized - maxIndex) * 0.25f).coerceAtMost(0.18f)
                                    else -> rawNormalized
                                }

                                val instantVelocity = ((change.position.x - lastX) / unitWidthPx).coerceIn(-3f, 3f)
                                dragVelocityNorm = instantVelocity
                                lastX = change.position.x

                                val nearestDetent = rubberNormalized.roundToInt().coerceIn(0, tabCount - 1)
                                if (nearestDetent != lastDetent) {
                                    lastDetent = nearestDetent
                                    if (hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }

                                scope.launch { dragAnim.snapTo(rubberNormalized) }
                            }
                        }
                    }
                }
        ) {
            val unitWidth = maxWidth / totalWeight
            val pillWidth = unitWidth * (1f + expandExtra)
            val pillOffsetX = unitWidth * visualPosition + edgeRubberOffsetDp.dp
            val maxLabelWidthDp = (pillWidth - 34.dp).coerceAtLeast(24.dp)

            // Unified continuous sliding Deep Plum pill with subtle elastic lift & stretch on drag
            Box(
                modifier = Modifier
                    .offset(x = pillOffsetX)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1f + smoothVelocityStretch + dragLift * 0.02f
                        scaleY = 1f + dragLift * 0.07f
                    }
                    .clip(pillShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                QingLvColors.PlumHeroStart,
                                QingLvColors.PlumHeroEnd
                            )
                        )
                    )
                    .border(
                        width = (0.8f + dragLift * 0.4f).dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.20f + dragLift * 0.18f),
                                Color.Transparent
                            )
                        ),
                        shape = pillShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize().selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    // Smoothstep easing prevents harsh popping at the start/end of transitions
                    val rawProgress = (1f - abs(visualPosition - index)).coerceIn(0f, 1f)
                    val progress = rawProgress * rawProgress * (3f - 2f * rawProgress)
                    val slotWeight = 1f + expandExtra * progress
                    val iconTint = lerp(inactiveIconColor, activeIconColor, progress)
                    val iconScale = 1f + 0.06f * progress + dragLift * 0.04f * progress
                    val labelWidthFraction = ((progress - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    val labelAlpha = ((progress - 0.24f) / 0.76f).coerceIn(0f, 1f)
                    val measuredLabelDp = remember(tab.label, density.fontScale, maxLabelWidthDp) {
                        val textWidthPx = textMeasurer.measure(tab.label, style = labelStyle).size.width
                        val needed = with(density) { textWidthPx.toDp() } + 8.dp
                        needed.coerceAtMost(maxLabelWidthDp)
                    }

                    Box(
                        modifier = Modifier
                            .weight(slotWeight)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clearAndSetSemantics {
                                role = Role.Tab
                                selected = pagerState.currentPage == index
                                contentDescription = tab.label
                                onClick { onSelectTab(tab); true }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            if (labelWidthFraction > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .width(measuredLabelDp * labelWidthFraction)
                                        .graphicsLayer {
                                            alpha = labelAlpha
                                            translationX = (1f - labelAlpha) * 6.dp.toPx()
                                        },
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = labelStyle,
                                        color = activeTextColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FloatingAiCapsuleButton(
    hazeState: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = QingLvColors.isDark
    Box(
        modifier = modifier
            .size(58.dp)
            .shadow(
                elevation = if (isDark) 8.dp else 6.dp,
                shape = CircleShape,
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.28f) else Color(0xFF2D2742).copy(alpha = 0.06f),
                spotColor = if (isDark) Color.Black.copy(alpha = 0.34f) else Color(0xFF2D2742).copy(alpha = 0.08f)
            )
            .clip(CircleShape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = if (isDark) Color(0xFF1A1626) else Color.White,
                    tint = HazeTint(
                        color = if (isDark) {
                            Color(0xFF1F1A2D).copy(alpha = 0.68f)
                        } else {
                            Color.White.copy(alpha = 0.78f)
                        }
                    ),
                    blurRadius = 24.dp,
                    noiseFactor = 0.02f
                )
            )
            .border(
                width = 0.25.dp,
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFD8D8DF),
                shape = CircleShape
            )
            .bounceClickable(pressedScale = 0.90f, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            QingLvColors.PlumHeroStart,
                            QingLvColors.PlumHeroEnd
                        )
                    )
                )
                .border(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "AI 全局速记",
                tint = QingLvColors.LimeAccent,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

