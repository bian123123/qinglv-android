package com.qinglv.health.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SegmentedOption
import com.qinglv.health.ui.components.SoftSegmentedControl
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import kotlin.math.roundToInt

/** Page title row: "运动" + date subtitle, with AI quick-log and manual-record actions on the right. */
@Composable
internal fun WorkoutHeader(
    date: LocalDate,
    isToday: Boolean,
    onOpenAiEstimate: () -> Unit,
    onAddWorkout: () -> Unit
) {
    val weekDay = "一二三四五六日"[date.dayOfWeek.value - 1]
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "运动",
                fontSize = 25.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Text(
                text = if (isToday) "今天 · 周$weekDay" else "${date.monthValue}月${date.dayOfMonth}日 · 周$weekDay",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = if (isToday) QingLvColors.InkSecondary else QingLvColors.VioletPrimary
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(QingLvColors.VioletSoft)
                    .border(
                        width = 1.dp,
                        color = QingLvColors.VioletPrimary.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50)
                    )
                    .bounceClickable(pressedScale = 0.94f, onClick = onOpenAiEstimate)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "AI 速记",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.VioletPrimary
                )
            }
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(QingLvColors.PlumHeroStart)
                    .border(
                        width = if (QingLvColors.isDark) 1.dp else 0.dp,
                        color = if (QingLvColors.isDark) QingLvColors.CardHairline else Color.Transparent,
                        shape = RoundedCornerShape(50)
                    )
                    .bounceClickable(pressedScale = 0.94f, onClick = onAddWorkout)
                    .padding(start = 11.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = QingLvColors.LimeAccent,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "记一笔",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

/** Light summary card: goal ring + minutes / kcal / session count for the selected day. */
@Composable
internal fun WorkoutDaySummaryCard(
    minutes: Int,
    target: Int,
    kcal: Int,
    sessions: Int,
    isToday: Boolean
) {
    val safeTarget = target.coerceAtLeast(1)
    val progress = (minutes.toFloat() / safeTarget).coerceIn(0f, 1f)
    val reached = minutes >= safeTarget
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "workoutGoalRing"
    )
    val ringColor = if (reached) QingLvColors.MintInk else QingLvColors.VioletPrimary
    val trackColor = QingLvColors.InputSurface

    CleanCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 8.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (animated > 0.005f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animated,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                if (reached) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已达成目标",
                        tint = ringColor,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isToday) "今日运动" else "当日运动",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$minutes",
                        style = TextStyle(
                            fontSize = 30.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = " / $safeTarget 分钟",
                        style = TextStyle(
                            fontSize = 13.sp,
                            color = QingLvColors.InkMuted,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryPill(
                        icon = Icons.Rounded.LocalFireDepartment,
                        text = "$kcal 千卡",
                        bg = QingLvColors.PeachSoft,
                        fg = QingLvColors.PeachInk
                    )
                    SummaryPill(
                        icon = Icons.Rounded.FitnessCenter,
                        text = "$sessions 次",
                        bg = QingLvColors.MintSoft,
                        fg = QingLvColors.MintInk
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(icon: ImageVector, text: String, bg: Color, fg: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
        Text(
            text = text,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
internal fun WorkoutModeSwitcher(
    modeIndex: Int,
    guidedEnabled: Boolean,
    stopwatchEnabled: Boolean,
    onSelectMode: (Int) -> Unit,
    onDisabledSelect: ((Int) -> Unit)? = null
) {
    SoftSegmentedControl(
        options = listOf(
            SegmentedOption(label = "跟练计划", icon = Icons.Rounded.FitnessCenter, enabled = guidedEnabled),
            SegmentedOption(label = "自由计时", icon = Icons.Rounded.Timer, enabled = stopwatchEnabled)
        ),
        selectedIndex = modeIndex,
        onSelect = onSelectMode,
        onDisabledSelect = onDisabledSelect,
        modifier = Modifier.fillMaxWidth(),
        height = 44.dp,
        fontSize = 13.sp
    )
}

/** Consistent section title used throughout the workout page. */
@Composable
internal fun WorkoutSectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
        trailing?.invoke()
    }
}

/** Small round dot used for status indicators on dark cards. */
@Composable
internal fun StatusDot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}
