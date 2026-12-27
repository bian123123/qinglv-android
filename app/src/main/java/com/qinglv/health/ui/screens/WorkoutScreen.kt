package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.GuidedExercise
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.PresetWorkout
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.data.WorkoutPlan
import com.qinglv.health.ui.GuidedPhase
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.QingLvMotion
import com.qinglv.health.ui.components.ExercisePoseBadge
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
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
    onDeleteWorkout: (WorkoutEntry) -> Unit,
    onSaveWorkoutPlan: (String) -> Unit,
    onLoadWorkoutPlan: (WorkoutPlan) -> Unit,
    onDeleteWorkoutPlan: (String) -> Unit
) {
    // 0 = 跟练计划 (Guided Interval), 1 = 自由计时 (Free Stopwatch)
    var modeIndex by rememberSaveable { mutableIntStateOf(if (uiState.timerHasSession) 1 else 0) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var planName by remember { mutableStateOf("") }
    var deletingPlan by remember { mutableStateOf<WorkoutPlan?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var historyLimit by remember { mutableIntStateOf(20) }
    LaunchedEffect(uiState.timerHasSession, uiState.guidedSession.isActive) {
        if (uiState.timerHasSession) modeIndex = 1
        else if (uiState.guidedSession.isActive) modeIndex = 0
    }
    val session = uiState.guidedSession
    val activePreset = uiState.activeTimerPreset

    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = mainTabBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "workout_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "运动与跟练",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = if (uiState.isTodaySelected) "今日记录 · 计时自动记录实际训练日期"
                            else "${uiState.selectedDate.monthValue}月${uiState.selectedDate.dayOfMonth}日记录 · 计时仍按实际训练日期",
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.VioletSoft)
                        .border(
                            width = 1.dp,
                            color = QingLvColors.VioletPrimary.copy(alpha = if (QingLvColors.isDark) 0.42f else 0.28f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .bounceClickable(pressedScale = 0.93f, onClick = onAddCustomWorkout)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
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

        // Mode switcher: unified bordered segmented control for crisp boundary visibility
        item(key = "workout_mode") {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.CardSurface.copy(alpha = 0.92f))
                    .border(
                        width = 1.dp,
                        color = if (QingLvColors.isDark) {
                            Color.White.copy(alpha = 0.14f)
                        } else {
                            Color(0xFF2D2742).copy(alpha = 0.14f)
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(4.dp)
            ) {
                val segmentWidth = (maxWidth - 4.dp) / 2
                val slideOffset by animateDpAsState(
                    targetValue = if (modeIndex == 0) 0.dp else segmentWidth + 4.dp,
                    animationSpec = QingLvMotion.selection(),
                    label = "workoutModeSlide"
                )
                Box(
                    Modifier
                        .offset(x = slideOffset)
                        .width(segmentWidth)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(QingLvColors.VioletPrimary)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "跟练计划 · 含休息" to 0,
                        "自由计时" to 1
                    ).forEach { (label, idx) ->
                        val selected = modeIndex == idx
                        val enabled = if (idx == 0) !uiState.timerHasSession else !session.isActive
                        val pillFg by animateColorAsState(
                            targetValue = when {
                                selected -> QingLvColors.OnVioletPrimary
                                enabled -> QingLvColors.InkPrimary.copy(alpha = 0.72f)
                                else -> QingLvColors.InkMuted.copy(alpha = 0.5f)
                            },
                            animationSpec = tween(200),
                            label = "workoutModeFg_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .semantics { this.selected = selected; role = Role.Tab }
                                .bounceClickable(
                                    enabled = enabled,
                                    pressedScale = 0.95f
                                ) { modeIndex = idx }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = pillFg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item(key = "workout_hero") {
            val heroMode = if (modeIndex == 1) 2 else if (session.isActive) 1 else 0
            AnimatedContent(
                targetState = heroMode,
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    (fadeIn(tween(200)) togetherWith fadeOut(tween(140)))
                        .using(SizeTransform(clip = true) { _, _ -> QingLvMotion.size() })
                },
                label = "workoutHero"
            ) { shownMode ->
                when (shownMode) {
                    1 -> {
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
                                            .bounceClickable(enabled = modeIndex == 0 && session.isActive, pressedScale = 0.96f, onClick = onTogglePauseGuided),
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
                                            .bounceClickable(enabled = modeIndex == 0 && session.isActive, pressedScale = 0.92f, onClick = onSkipGuidedPhase)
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
                                            .bounceClickable(enabled = modeIndex == 0 && session.isActive, pressedScale = 0.90f, onClick = onStopGuidedSession)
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
                    }
                    0 -> {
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
                                    text = "动作切换时响铃震动，完成后记入开始运动的日期；锁屏通知可暂停或结束",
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
                                val startEnabled = uiState.selectedGuidedCount > 0
                                val startFg = if (startEnabled) QingLvColors.InkOnLime else Color.White.copy(alpha = 0.45f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(
                                            if (startEnabled) QingLvColors.LimeAccent
                                            else Color.White.copy(alpha = 0.14f)
                                        )
                                        .bounceClickable(
                                            enabled = startEnabled && modeIndex == 0 && !session.isActive,
                                            pressedScale = 0.96f,
                                            onClick = onStartGuidedSession
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (startEnabled) "开始今日跟练" else "请先勾选至少 1 个动作",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = startFg
                                        )
                                        if (startEnabled) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = startFg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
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
                                AnimatedContent(
                                    targetState = activePreset,
                                    transitionSpec = {
                                        (fadeIn(tween(180)) togetherWith fadeOut(tween(110)))
                                            .using(SizeTransform(clip = true) { _, _ -> QingLvMotion.size() })
                                    },
                                    label = "activeWorkoutPreset"
                                ) { shownPreset ->
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(
                                            text = shownPreset.title,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = shownPreset.subtitle,
                                            fontSize = 13.sp,
                                            color = QingLvColors.HeroSubtext
                                        )
                                    }
                                }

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
                                val dailyTarget = uiState.goals.dailyExerciseMinutesTarget.coerceAtLeast(1)
                                val dailyProgress = (uiState.totalExerciseMinutes.toFloat() / dailyTarget).coerceIn(0f, 1f)
                                val dailyPercent = (dailyProgress * 100).toInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "当日累计 ${uiState.totalExerciseMinutes} / $dailyTarget 分钟 · 消耗 ${uiState.totalCaloriesBurned} kcal",
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            color = QingLvColors.HeroSubtext,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    Text(
                                        text = if (dailyPercent >= 100) "已达标" else "$dailyPercent%",
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = QingLvColors.LimeAccent,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(7.dp))
                                SoftProgressBar(
                                    progress = dailyProgress,
                                    height = 7.dp,
                                    color = QingLvColors.LimeAccent,
                                    trackColor = Color.White.copy(alpha = 0.16f)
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
                                            .bounceClickable(enabled = modeIndex == 1, pressedScale = 0.96f, onClick = onToggleTimer),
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
                                                text = if (uiState.timerIsRunning) "暂停" else if (uiState.timerHasSession) "继续" else "开始计时",
                                                fontWeight = FontWeight.SemiBold,
                                                color = QingLvColors.InkOnLime
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = uiState.timerHasSession,
                                        enter = expandHorizontally(QingLvMotion.size()) + fadeIn(tween(180)),
                                        exit = shrinkHorizontally(QingLvMotion.size()) + fadeOut(tween(110))
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(24.dp),
                                                color = Color.White.copy(alpha = 0.12f),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .bounceClickable(enabled = modeIndex == 1 && uiState.timerHasSession, pressedScale = 0.94f, onClick = onFinishTimer)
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
                                                    .bounceClickable(enabled = modeIndex == 1 && uiState.timerHasSession, pressedScale = 0.90f, onClick = { confirmReset = true })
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
                    }
                }
            }
        }

        if (modeIndex == 0) {
            if (!session.isActive) {
                item(key = "guided_plans") {
                    CleanCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth().animateItem()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("我的训练计划", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = QingLvColors.InkPrimary)
                                SoftTextAction(
                                    text = "保存当前",
                                    enabled = uiState.selectedGuidedCount > 0 && !uiState.timerHasSession,
                                    containerColor = QingLvColors.VioletSoft,
                                    contentColor = QingLvColors.VioletPrimary,
                                    fontSize = 12.sp,
                                    onClick = { showPlanDialog = true }
                                )
                            }
                            Text("勾选动作并设定训练与休息时间，然后保存。下次可一键复用。", fontSize = 12.sp, color = QingLvColors.InkMuted)
                            if (uiState.workoutPlans.isEmpty()) Text("还没有已保存计划", fontSize = 13.sp, color = QingLvColors.InkSecondary)
                            uiState.workoutPlans.forEach { plan ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp)).background(QingLvColors.InputSurface).padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(plan.name, color = QingLvColors.InkPrimary, fontWeight = FontWeight.SemiBold)
                                        Text("${plan.exercises.size} 个动作", color = QingLvColors.InkMuted, fontSize = 12.sp)
                                    }
                                    SoftTextAction(
                                        text = "使用",
                                        enabled = !uiState.timerHasSession,
                                        containerColor = QingLvColors.VioletSoft,
                                        contentColor = QingLvColors.VioletPrimary,
                                        fontSize = 12.sp,
                                        onClick = {
                                            onLoadWorkoutPlan(plan)
                                            planName = plan.name
                                        }
                                    )
                                    SoftTextAction(
                                        text = "删除",
                                        contentColor = QingLvColors.InkMuted,
                                        fontSize = 12.sp,
                                        horizontalPadding = 8.dp,
                                        onClick = { deletingPlan = plan }
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "guided_exercises_title") {
                    Text(
                        text = "自选动作 · 训练与休息时长",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary,
                        modifier = Modifier.animateItem().padding(top = 4.dp)
                    )
                }

                items(uiState.guidedExercises, key = { "guided_${it.id}" }) { ex ->
                    Box(Modifier.animateItem()) {
                        GuidedExerciseCard(
                            exercise = ex,
                            onToggleSelect = { onToggleGuidedExercise(ex.id) },
                            onStepWork = { delta -> onAdjustGuidedDuration(ex.id, ex.workSeconds + delta, ex.restSeconds) },
                            onStepRest = { delta -> onAdjustGuidedDuration(ex.id, ex.workSeconds, ex.restSeconds + delta) }
                        )
                    }
                }
            }
        } else {
            // === FREE STOPWATCH MODE ===
            item(key = "preset_title") {
                Text(
                    text = "常用运动项目",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    modifier = Modifier.animateItem().padding(top = 4.dp)
                )
            }

            items(HealthPresets.workouts, key = { "preset_${it.title}" }) { preset ->
                Box(Modifier.animateItem()) {
                    PresetWorkoutCard(
                        preset = preset,
                        isSelected = preset == activePreset,
                        selectionEnabled = !uiState.timerHasSession,
                        onSelectForTimer = { if (!uiState.timerHasSession) onSelectTimerPreset(preset) },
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
        }

        if (uiState.dayWorkouts.isNotEmpty()) {
            item(key = "workout_today_header") {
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
                    subtitle = "${workout.category.label} · ${workout.durationMinutes} 分钟 · 估算 ${workout.caloriesBurned} kcal" +
                        workout.note.takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty(),
                    onClick = { onEditWorkout(workout) },
                    onDelete = { onDeleteWorkout(workout) }
                )
            }
        }

        val history = uiState.allWorkouts.filterNot { item -> uiState.dayWorkouts.any { it.id == item.id } }
            .sortedWith(compareByDescending<WorkoutEntry> { it.date }.thenByDescending { it.createdAt })
        item {
            Text("运动历史", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
            Text("按日期查看已完成的训练记录", fontSize = 12.sp, color = QingLvColors.InkMuted)
        }
        if (history.isEmpty()) item {
            CleanCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Text("暂无其他日期的运动记录", modifier = Modifier.padding(18.dp), fontSize = 13.sp, color = QingLvColors.InkMuted)
            }
        }
        items(history.take(historyLimit), key = { "history_${it.id}" }) { workout ->
            RecordItemCard(
                modifier = Modifier.animateItem(),
                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                iconBg = QingLvColors.MintSoft, iconTint = QingLvColors.MintInk,
                title = workout.title,
                subtitle = "${workout.date} · ${workout.durationMinutes} 分钟 · ${workout.caloriesBurned} kcal" +
                    workout.note.takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty(),
                onClick = { onEditWorkout(workout) }, onDelete = { onDeleteWorkout(workout) }
            )
        }
        if (history.size > historyLimit) item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                SoftTextAction(
                    text = "查看更多历史记录",
                    containerColor = QingLvColors.InputSurface,
                    contentColor = QingLvColors.VioletPrimary,
                    fontSize = 13.sp,
                    horizontalPadding = 18.dp,
                    verticalPadding = 10.dp,
                    onClick = { historyLimit += 20 }
                )
            }
        }
    }
    if (showPlanDialog) {
        com.qinglv.health.ui.components.QingLvDialog(
            onDismissRequest = { showPlanDialog = false },
            title = "保存训练计划",
            confirmText = "保存",
            confirmEnabled = planName.isNotBlank(),
            onConfirm = {
                onSaveWorkoutPlan(planName)
                showPlanDialog = false
            }
        ) {
            com.qinglv.health.ui.components.SoftInputField(
                value = planName,
                onValueChange = { planName = it.take(80) },
                label = "计划名称",
                placeholder = "例如：晨间燃脂 15 分钟"
            )
            Text("若使用已有名称，将更新该计划的动作与时长。", fontSize = 12.sp, color = QingLvColors.InkMuted)
        }
    }
    deletingPlan?.let { plan ->
        com.qinglv.health.ui.components.QingLvDialog(
            onDismissRequest = { deletingPlan = null },
            title = "删除训练计划？",
            confirmText = "删除",
            confirmDestructive = true,
            onConfirm = { onDeleteWorkoutPlan(plan.id); deletingPlan = null }
        ) {
            Text("仅删除「${plan.name}」的计划模板，已有运动记录不会改变。", fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }
    if (confirmReset) {
        com.qinglv.health.ui.components.QingLvDialog(
            onDismissRequest = { confirmReset = false },
            title = "放弃本次计时？",
            confirmText = "清除",
            confirmDestructive = true,
            dismissText = "继续运动",
            onConfirm = { onResetTimer(); confirmReset = false }
        ) {
            Text("本次尚未保存的运动时长将被清除。", fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }
}

@Composable
private fun GuidedExerciseCard(
    exercise: GuidedExercise,
    onToggleSelect: () -> Unit,
    onStepWork: (Int) -> Unit,
    onStepRest: (Int) -> Unit
) {
    val selected = exercise.selected
    val poseBg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletSoft else QingLvColors.InputSurface,
        animationSpec = tween(200),
        label = "poseBadgeBg"
    )
    val poseTint by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
        animationSpec = tween(200),
        label = "poseBadgeTint"
    )
    val checkBg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else Color.Transparent,
        animationSpec = tween(200),
        label = "guidedCheckBg"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.DividerLight,
        animationSpec = tween(200),
        label = "guidedCheckBorder"
    )
    val totalSec = (exercise.workSeconds + exercise.restSeconds).coerceAtLeast(1)
    val workRatio = exercise.workSeconds.toFloat() / totalSec

    CleanCard(
        cornerRadius = 22.dp,
        borderColor = if (selected) QingLvColors.VioletPrimary.copy(alpha = 0.28f) else QingLvColors.CardHairline,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Row 1: Monochrome vector pose icon + Title/Category/Posture + Checkmark toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .bounceClickable(pressedScale = 0.98f, onClick = onToggleSelect),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExercisePoseBadge(
                    exerciseId = exercise.id,
                    tint = poseTint,
                    containerColor = poseBg,
                    size = 48.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = exercise.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) QingLvColors.InkPrimary else QingLvColors.InkSecondary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(QingLvColors.InputSurface)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = exercise.category.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = exercise.posture,
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(1.5.dp, checkBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "已选中",
                            tint = QingLvColors.OnVioletPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Work/Rest proportional ratio mini progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(QingLvColors.InputSurface),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(workRatio.coerceAtLeast(0.05f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted.copy(alpha = 0.35f)
                        )
                )
                Box(
                    modifier = Modifier
                        .weight((1f - workRatio).coerceAtLeast(0.05f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (selected) QingLvColors.SkyInk.copy(alpha = 0.65f) else QingLvColors.DividerLight
                        )
                )
            }

            // Row 2: Equal-width compact steppers for Work & Rest seconds
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DurationAdjuster(
                    label = "训练",
                    seconds = exercise.workSeconds,
                    accentColor = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkSecondary,
                    step = 10,
                    onStep = onStepWork,
                    modifier = Modifier.weight(1f)
                )
                DurationAdjuster(
                    label = "休息",
                    seconds = exercise.restSeconds,
                    accentColor = if (selected) QingLvColors.SkyInk else QingLvColors.InkSecondary,
                    step = 5,
                    onStep = onStepRest,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DurationAdjuster(
    label: String,
    seconds: Int,
    accentColor: Color,
    step: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(QingLvColors.InputSurface)
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = QingLvColors.InkMuted
        )
        Text(
            text = "${seconds}s",
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "${label}减${step}秒",
                tint = QingLvColors.InkSecondary,
                containerColor = QingLvColors.CardSurface,
                touchSize = 30.dp,
                iconSize = 15.dp,
                onClick = { onStep(-step) }
            )
            SoftIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "${label}加${step}秒",
                tint = QingLvColors.InkSecondary,
                containerColor = QingLvColors.CardSurface,
                touchSize = 30.dp,
                iconSize = 15.dp,
                onClick = { onStep(step) }
            )
        }
    }
}

@Composable
private fun PresetWorkoutCard(
    preset: PresetWorkout,
    isSelected: Boolean,
    selectionEnabled: Boolean,
    onSelectForTimer: () -> Unit,
    onQuickLog: () -> Unit
) {
    val iconBg by animateColorAsState(
        targetValue = if (isSelected) QingLvColors.VioletPrimary else QingLvColors.MintSoft,
        animationSpec = tween(220),
        label = "presetIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) QingLvColors.OnVioletPrimary else QingLvColors.MintInk,
        animationSpec = tween(220),
        label = "presetIconTint"
    )

    CleanCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { selected = isSelected; role = Role.RadioButton }
            .bounceClickable(enabled = selectionEnabled, pressedScale = 0.975f, onClick = onSelectForTimer)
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
            Spacer(modifier = Modifier.width(8.dp))
            SoftTextAction(
                text = "+ 记录",
                containerColor = QingLvColors.VioletSoft,
                contentColor = QingLvColors.VioletPrimary,
                fontSize = 12.sp,
                horizontalPadding = 12.dp,
                verticalPadding = 7.dp,
                onClick = onQuickLog
            )
        }
    }
}
