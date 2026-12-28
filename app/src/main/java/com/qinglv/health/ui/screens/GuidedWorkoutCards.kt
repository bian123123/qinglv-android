package com.qinglv.health.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.ui.GuidedPhase
import com.qinglv.health.ui.GuidedSessionState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.ExercisePoseBadge
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors

/** Shared dark plum gradient container for the "stage" cards (start / active / timer). */
@Composable
internal fun WorkoutStageSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd))
            )
            .padding(18.dp)
    ) {
        content()
    }
}

/** Compact start card shown above the exercise list when no guided session is running. */
@Composable
internal fun GuidedStartCard(
    selectedCount: Int,
    totalMinutes: Int,
    estimatedKcal: Int,
    planName: String?,
    canStart: Boolean,
    isTodaySelected: Boolean,
    onStart: () -> Unit
) {
    WorkoutStageSurface {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = planName?.let { "计划 · $it" } ?: "间歇跟练",
                        fontSize = 12.sp,
                        color = QingLvColors.HeroSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (selectedCount > 0) "$selectedCount 个动作 · 约 $totalMinutes 分钟" else "还没有选择动作",
                        style = TextStyle(
                            fontSize = 19.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (selectedCount > 0) "预估消耗 $estimatedKcal 千卡 · 含组间休息" else "在下方勾选想练的动作",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = QingLvColors.HeroSubtext,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(if (canStart) QingLvColors.LimeAccent else Color.White.copy(alpha = 0.12f))
                        .bounceClickable(enabled = canStart, pressedScale = 0.9f, onClick = onStart),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "开始跟练",
                        tint = if (canStart) QingLvColors.InkOnLime else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            if (!isTodaySelected) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "当前浏览历史日期，跟练记录将计入今天",
                    fontSize = 11.sp,
                    color = QingLvColors.HeroSubtext
                )
            }
        }
    }
}

/** Live guided session card: progress segments, countdown ring and controls. */
@Composable
internal fun GuidedActiveCard(
    session: GuidedSessionState,
    controlsEnabled: Boolean,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val isWork = session.phase == GuidedPhase.WORK
    val accent by animateColorAsState(
        targetValue = if (isWork) QingLvColors.LimeAccent else QingLvColors.SkyInk,
        animationSpec = tween(280),
        label = "guidedActiveAccent"
    )
    val countdown = rememberGuidedCountdownProgress(session)
    val total = session.queue.size

    WorkoutStageSurface {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusDot(color = if (session.isPaused) QingLvColors.HeroSubtext else accent)
                    Text(
                        text = when {
                            session.isPaused -> "已暂停"
                            isWork -> "训练中"
                            else -> "组间休息"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(session.currentIndex + 1).coerceAtMost(total)} / $total",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.HeroSubtext,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .bounceClickable(pressedScale = 0.92f, onClick = onOpenPlayer)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = null,
                        tint = QingLvColors.LimeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "全屏跟练",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.LimeAccent
                    )
                }
            }

            if (total > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    session.queue.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    when {
                                        idx < session.currentIndex -> QingLvColors.LimeAccent
                                        idx == session.currentIndex -> accent.copy(alpha = 0.7f)
                                        else -> Color.White.copy(alpha = 0.16f)
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 8.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = 360f * countdown.fraction,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${countdown.seconds}",
                            style = TextStyle(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            text = "s",
                            fontSize = 13.sp,
                            color = QingLvColors.HeroSubtext,
                            modifier = Modifier.padding(bottom = 7.dp, start = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isWork) session.currentExercise?.title.orEmpty() else "调整呼吸",
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isWork) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = session.currentExercise?.posture.orEmpty(),
                            fontSize = 12.sp,
                            color = QingLvColors.HeroSubtext,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "下一个：${session.nextExercise?.title ?: "即将完成"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StageRoundButton(
                    icon = Icons.Rounded.Stop,
                    contentDescription = "结束跟练",
                    enabled = controlsEnabled,
                    onClick = onStop
                )
                StagePrimaryButton(
                    icon = if (session.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    text = if (session.isPaused) "继续" else "暂停",
                    enabled = controlsEnabled,
                    onClick = onTogglePause,
                    modifier = Modifier.weight(1f)
                )
                StageRoundButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "下一项",
                    enabled = controlsEnabled,
                    onClick = onSkip
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "切到后台也会继续计时，完成后自动记录",
                fontSize = 11.sp,
                color = QingLvColors.HeroSubtext.copy(alpha = 0.8f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

/** Queue preview below the active card so users can see what's done / coming up. */
@Composable
internal fun GuidedQueueCard(session: GuidedSessionState) {
    CleanCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            session.queue.forEachIndexed { idx, exercise ->
                key(exercise.id, idx) {
                    val done = idx < session.currentIndex
                    val current = idx == session.currentIndex
                    if (idx > 0) {
                        HorizontalDivider(
                            color = QingLvColors.DividerLight,
                            modifier = Modifier.padding(start = 50.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExercisePoseBadge(
                            exerciseId = exercise.id,
                            tint = if (current) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                            containerColor = if (current) QingLvColors.VioletSoft else QingLvColors.InputSurface,
                            size = 38.dp,
                            cornerRadius = 12.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = exercise.title,
                            modifier = Modifier.weight(1f),
                            fontSize = 14.sp,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                current -> QingLvColors.InkPrimary
                                done -> QingLvColors.InkMuted
                                else -> QingLvColors.InkSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (done) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "已完成",
                                tint = QingLvColors.MintInk,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = if (current) "进行中" else "${exercise.workSeconds}s",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (current) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StagePrimaryButton(
    icon: ImageVector,
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(QingLvColors.LimeAccent)
            .bounceClickable(enabled = enabled, pressedScale = 0.96f, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = QingLvColors.InkOnLime,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkOnLime
        )
    }
}

@Composable
internal fun StageRoundButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    size: Dp = 52.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .bounceClickable(enabled = enabled, pressedScale = 0.9f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = if (enabled) 0.9f else 0.4f),
            modifier = Modifier.size(22.dp)
        )
    }
}
