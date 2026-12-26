package com.qinglv.health.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.GuidedExercise
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.PresetWorkout
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.GuidedPhase
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale

@Composable
fun WorkoutScreen(
    uiState: HealthUiState,
    onAddCustomWorkout: () -> Unit,
    onToggleGuidedExercise: (String) -> Unit,
    onAdjustGuidedDuration: (String, Int, Int) -> Unit,
    onStartGuidedSession: () -> Unit,
    onTogglePauseGuided: () -> Unit,
    onSkipGuidedPhase: () -> Unit,
    onStopGuidedSession: () -> Unit,
    onSelectTimerPreset: (PresetWorkout) -> Unit,
    onToggleTimer: () -> Unit,
    onFinishTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onQuickLogWorkout: (String, WorkoutCategory, Int, Int, String) -> Unit,
    onEditWorkout: (WorkoutEntry) -> Unit,
    onDeleteWorkout: (WorkoutEntry) -> Unit
) {
    // 0 = 跟练计划 (Guided Interval), 1 = 自由计时 (Free Stopwatch)
    var modeIndex by remember { mutableIntStateOf(if (uiState.timerIsRunning) 1 else 0) }
    val session = uiState.guidedSession
    val activePreset = uiState.activeTimerPreset

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "EXERCISE · 轻律运动",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = QingLvColors.VioletPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "运动与跟练",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(pressedScale = 0.93f, onClick = onAddCustomWorkout)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "自定义",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                }
            }
        }

        // Mode switcher: Guided Plan vs Free Stopwatch
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftChip(
                    label = "跟练计划 · 含休息",
                    selected = modeIndex == 0,
                    onClick = { modeIndex = 0 },
                    modifier = Modifier.weight(1f)
                )
                SoftChip(
                    label = "自由计时",
                    selected = modeIndex == 1,
                    onClick = { modeIndex = 1 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (modeIndex == 0) {
            // === GUIDED INTERVAL WORKOUT HERO ===
            item {
                if (session.isActive) {
                    val isWork = session.phase == GuidedPhase.WORK
                    val ringColor by animateColorAsState(
                        targetValue = if (isWork) QingLvColors.LimeAccent else QingLvColors.SkyInk,
                        animationSpec = tween(300),
                        label = "ringColor"
                    )
                    val sweepTarget = (session.remainingSeconds.toFloat() / session.phaseTotalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val animatedSweep by animateFloatAsState(
                        targetValue = sweepTarget,
                        animationSpec = tween(500, easing = FastOutSlowInEasing),
                        label = "ringSweep"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                                )
                            )
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (isWork) "训练中 · 第 ${session.currentIndex + 1}/${session.queue.size} 个动作" else "组间休息 · 调整呼吸",
                                        fontSize = 12.sp,
                                        color = ringColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = if (session.isPaused) "已暂停" else "提示音已开",
                                    fontSize = 11.sp,
                                    color = QingLvColors.HeroSubtext
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (isWork) session.currentExercise?.title.orEmpty() else "休息片刻",
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isWork) {
                                    session.currentExercise?.posture.orEmpty()
                                } else {
                                    "下一个：${session.nextExercise?.title ?: "即将完成"}"
                                },
                                fontSize = 13.sp,
                                color = QingLvColors.HeroSubtext
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Circular Countdown Ring
                            Box(
                                modifier = Modifier.size(148.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 10.dp.toPx()
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.14f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedSweep,
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${session.remainingSeconds}",
                                        style = TextStyle(
                                            fontSize = 44.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ringColor,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    Text(
                                        text = "秒",
                                        fontSize = 12.sp,
                                        color = QingLvColors.HeroSubtext
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(QingLvColors.LimeAccent)
                                        .bounceClickable(pressedScale = 0.96f, onClick = onTogglePauseGuided),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (session.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                            contentDescription = null,
                                            tint = QingLvColors.InkOnLime,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (session.isPaused) "继续" else "暂停",
                                            fontWeight = FontWeight.SemiBold,
                                            color = QingLvColors.InkOnLime
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .bounceClickable(pressedScale = 0.92f, onClick = onSkipGuidedPhase)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = "跳过",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("下一项", fontSize = 13.sp, color = Color.White)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .bounceClickable(pressedScale = 0.90f, onClick = onStopGuidedSession)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = "结束",
                                            tint = QingLvColors.HeroSubtext,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Ready state guided plan hero card (closely inspired by the reference screenshot!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                                )
                            )
                            .padding(22.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "我的今日跟练计划",
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "计时 · 跟练 · 含组间休息",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "每个动作切换自动响铃震动，完成后自动记入今日运动",
                                fontSize = 12.sp,
                                color = QingLvColors.HeroSubtext
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                                Column {
                                    Text(
                                        text = "${uiState.selectedGuidedCount}",
                                        style = TextStyle(
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    Text("已选动作", fontSize = 12.sp, color = QingLvColors.HeroSubtext)
                                }
                                Column {
                                    Text(
                                        text = "${uiState.selectedGuidedTotalMinutes}",
                                        style = TextStyle(
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    Text("分钟 · 含休息", fontSize = 12.sp, color = QingLvColors.HeroSubtext)
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(
                                        if (uiState.selectedGuidedCount > 0) QingLvColors.LimeAccent
                                        else Color.White.copy(alpha = 0.2f)
                                    )
                                    .bounceClickable(
                                        enabled = uiState.selectedGuidedCount > 0,
                                        pressedScale = 0.96f,
                                        onClick = onStartGuidedSession
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "开始今日跟练",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = QingLvColors.InkOnLime
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = QingLvColors.InkOnLime,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "勾选今日动作（点击调整时长）",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(uiState.guidedExercises, key = { it.id }) { ex ->
                GuidedExerciseCard(
                    exercise = ex,
                    onToggleSelect = { onToggleGuidedExercise(ex.id) },
                    onStepWork = { delta ->
                        onAdjustGuidedDuration(ex.id, ex.workSeconds + delta, ex.restSeconds)
                    }
                )
            }
        } else {
            // === FREE STOPWATCH MODE ===
            item {
                val mins = uiState.timerElapsedSeconds / 60
                val secs = uiState.timerElapsedSeconds % 60
                val timeFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "自由计时 · ${activePreset.category.label}",
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                            if (uiState.timerIsRunning) {
                                Text(
                                    text = "切后台不中断",
                                    fontSize = 11.sp,
                                    color = QingLvColors.LimeAccent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = activePreset.title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = activePreset.subtitle,
                            fontSize = 13.sp,
                            color = QingLvColors.HeroSubtext
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = timeFormatted,
                            style = TextStyle(
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.LimeAccent,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            text = "当日已累计运动 ${uiState.totalExerciseMinutes} 分钟 · 消耗 ${uiState.totalCaloriesBurned} kcal",
                            fontSize = 12.sp,
                            color = QingLvColors.HeroSubtext
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(QingLvColors.LimeAccent)
                                    .bounceClickable(pressedScale = 0.96f, onClick = onToggleTimer),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (uiState.timerIsRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = QingLvColors.InkOnLime,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.timerIsRunning) "暂停" else if (uiState.timerElapsedSeconds > 0) "继续" else "开始计时",
                                        fontWeight = FontWeight.SemiBold,
                                        color = QingLvColors.InkOnLime
                                    )
                                }
                            }

                            if (uiState.timerElapsedSeconds > 0) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .bounceClickable(pressedScale = 0.94f, onClick = onFinishTimer)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "完成并记录",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("完成", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .bounceClickable(pressedScale = 0.90f, onClick = onResetTimer)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = "重置",
                                            tint = QingLvColors.HeroSubtext,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "常用运动项目",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(HealthPresets.workouts) { preset ->
                PresetWorkoutCard(
                    preset = preset,
                    isSelected = preset == activePreset,
                    onSelectForTimer = { onSelectTimerPreset(preset) },
                    onQuickLog = {
                        onQuickLogWorkout(
                            preset.title,
                            preset.category,
                            preset.defaultMinutes,
                            preset.estimatedCalories,
                            preset.subtitle
                        )
                    }
                )
            }
        }

        if (uiState.dayWorkouts.isNotEmpty()) {
            item {
                Text(
                    text = "当日已完成运动",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(uiState.dayWorkouts, key = { "wk_${it.id}" }) { workout ->
                RecordItemCard(
                    modifier = Modifier.animateItem(),
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = workout.title,
                    subtitle = "${workout.category.label} · ${workout.durationMinutes} 分钟 · 消耗 ${workout.caloriesBurned} kcal",
                    onClick = { onEditWorkout(workout) },
                    onDelete = { onDeleteWorkout(workout) }
                )
            }
        }
    }
}

@Composable
private fun GuidedExerciseCard(
    exercise: GuidedExercise,
    onToggleSelect: () -> Unit,
    onStepWork: (Int) -> Unit
) {
    val badgeBg by animateColorAsState(
        targetValue = if (exercise.selected) QingLvColors.VioletPrimary else QingLvColors.InputSurface,
        animationSpec = tween(200),
        label = "guidedCheckBg"
    )
    val badgeTint by animateColorAsState(
        targetValue = if (exercise.selected) Color.White else QingLvColors.InkMuted,
        animationSpec = tween(200),
        label = "guidedCheckTint"
    )

    CleanCard(
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(pressedScale = 0.98f, onClick = onToggleSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${exercise.posture} · 休${exercise.restSeconds}秒",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(pressedScale = 0.85f) { onStepWork(-10) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "减10秒",
                        tint = QingLvColors.InkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${exercise.workSeconds}s",
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.VioletPrimary,
                        fontFeatureSettings = "tnum"
                    )
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(pressedScale = 0.85f) { onStepWork(10) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "加10秒",
                        tint = QingLvColors.InkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetWorkoutCard(
    preset: PresetWorkout,
    isSelected: Boolean,
    onSelectForTimer: () -> Unit,
    onQuickLog: () -> Unit
) {
    val iconBg by animateColorAsState(
        targetValue = if (isSelected) QingLvColors.VioletPrimary else QingLvColors.MintSoft,
        animationSpec = tween(220),
        label = "presetIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) Color.White else QingLvColors.MintInk,
        animationSpec = tween(220),
        label = "presetIconTint"
    )

    CleanCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(pressedScale = 0.975f, onClick = onSelectForTimer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${preset.subtitle} · ${preset.defaultMinutes}分钟 / ${preset.estimatedCalories}kcal",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(QingLvColors.VioletSoft)
                    .bounceClickable(pressedScale = 0.92f, onClick = onQuickLog)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "+ 记录",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.VioletPrimary
                )
            }
        }
    }
}
