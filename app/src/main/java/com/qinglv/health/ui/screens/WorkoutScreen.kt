package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.qinglv.health.ui.components.ExercisePoseBadge
import com.qinglv.health.ui.components.QingLvDialog
import com.qinglv.health.ui.components.QingLvMotion
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftInputField
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import kotlin.math.roundToInt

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
    // 0 = 跟练 (Guided Interval), 1 = 计时 (Free Stopwatch)
    var modeIndex by rememberSaveable { mutableIntStateOf(if (uiState.timerHasSession) 1 else 0) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var planName by remember { mutableStateOf("") }
    var deletingPlan by remember { mutableStateOf<WorkoutPlan?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }
    var historyLimit by remember { mutableIntStateOf(15) }

    LaunchedEffect(uiState.timerHasSession, uiState.guidedSession.isActive) {
        if (uiState.timerHasSession) modeIndex = 1
        else if (uiState.guidedSession.isActive) modeIndex = 0
    }

    val session = uiState.guidedSession
    val activePreset = uiState.activeTimerPreset
    val dailyTarget = uiState.goals.dailyExerciseMinutesTarget.coerceAtLeast(1)
    val dailyProgress = (uiState.totalExerciseMinutes.toFloat() / dailyTarget).coerceIn(0f, 1f)
    val selectedEstimatedKcal = remember(uiState.guidedExercises) {
        uiState.guidedExercises
            .filter { it.selected }
            .sumOf { (it.workSeconds / 60.0) * it.category.kcalPerMin }
            .roundToInt()
    }
    val history = remember(uiState.allWorkouts, uiState.dayWorkouts) {
        val dayIds = uiState.dayWorkouts.mapTo(HashSet()) { it.id }
        uiState.allWorkouts
            .filterNot { it.id in dayIds }
            .sortedWith(compareByDescending<WorkoutEntry> { it.date }.thenByDescending { it.createdAt })
    }

    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 16.dp,
            bottom = mainTabBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Clean Header + Compact Manual Log Pill
        item(key = "workout_header") {
            WorkoutHeader(
                isTodaySelected = uiState.isTodaySelected,
                selectedMonth = uiState.selectedDate.monthValue,
                selectedDay = uiState.selectedDate.dayOfMonth,
                todayMinutes = uiState.totalExerciseMinutes,
                dailyTarget = dailyTarget,
                todayKcal = uiState.totalCaloriesBurned,
                onAddCustomWorkout = onAddCustomWorkout
            )
        }

        // 2. Sleek Floating Pill Mode Switcher
        item(key = "workout_mode") {
            WorkoutModePillSwitcher(
                modeIndex = modeIndex,
                guidedEnabled = !uiState.timerHasSession,
                stopwatchEnabled = !session.isActive,
                onSelectMode = { modeIndex = it }
            )
        }

        // 3. Unified Hero Stage Card
        item(key = "workout_hero") {
            val heroState = when {
                modeIndex == 1 -> 2
                session.isActive -> 1
                else -> 0
            }
            AnimatedContent(
                targetState = heroState,
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    (fadeIn(tween(200)) togetherWith fadeOut(tween(140)))
                        .using(SizeTransform(clip = true) { _, _ -> QingLvMotion.size() })
                },
                label = "workoutHeroStage"
            ) { state ->
                when (state) {
                    1 -> GuidedActiveHeroCard(
                        uiState = uiState,
                        controlsEnabled = modeIndex == 0 && session.isActive,
                        onTogglePause = onTogglePauseGuided,
                        onSkip = onSkipGuidedPhase,
                        onStop = onStopGuidedSession
                    )
                    0 -> GuidedReadyHeroCard(
                        selectedCount = uiState.selectedGuidedCount,
                        totalMinutes = uiState.selectedGuidedTotalMinutes,
                        estimatedKcal = selectedEstimatedKcal,
                        todayMinutes = uiState.totalExerciseMinutes,
                        dailyTarget = dailyTarget,
                        dailyProgress = dailyProgress,
                        canStart = uiState.selectedGuidedCount > 0 && modeIndex == 0 && !session.isActive,
                        onStart = onStartGuidedSession
                    )
                    else -> FreeStopwatchHeroCard(
                        preset = activePreset,
                        elapsedSeconds = uiState.timerElapsedSeconds,
                        isRunning = uiState.timerIsRunning,
                        hasSession = uiState.timerHasSession,
                        todayMinutes = uiState.totalExerciseMinutes,
                        dailyTarget = dailyTarget,
                        todayKcal = uiState.totalCaloriesBurned,
                        dailyProgress = dailyProgress,
                        controlsEnabled = modeIndex == 1,
                        onToggleTimer = onToggleTimer,
                        onFinish = onFinishTimer,
                        onRequestReset = { confirmReset = true }
                    )
                }
            }
        }

        // 4. Mode-Specific Content
        if (modeIndex == 0) {
            if (!session.isActive) {
                // Compact horizontal saved plans strip (zero bulky card bloat)
                item(key = "saved_plans_strip") {
                    SavedPlansStrip(
                        plans = uiState.workoutPlans,
                        canSaveCurrent = uiState.selectedGuidedCount > 0 && !uiState.timerHasSession,
                        canLoad = !uiState.timerHasSession,
                        onSaveClick = { showPlanDialog = true },
                        onLoadPlan = { plan ->
                            onLoadWorkoutPlan(plan)
                            planName = plan.name
                        },
                        onDeletePlan = { deletingPlan = it }
                    )
                }

                // Exercise list header
                item(key = "guided_exercises_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "训练动作清单",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary
                            )
                            Text(
                                text = "勾选动作即可展开调整训练与休息秒数",
                                fontSize = 12.sp,
                                color = QingLvColors.InkMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(QingLvColors.VioletSoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "已选 ${uiState.selectedGuidedCount}/${uiState.guidedExercises.size}",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.VioletPrimary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }

                // Smart expandable exercise cards
                items(uiState.guidedExercises, key = { "guided_${it.id}" }) { ex ->
                    Box(Modifier.animateItem()) {
                        CompactGuidedExerciseCard(
                            exercise = ex,
                            onToggleSelect = { onToggleGuidedExercise(ex.id) },
                            onStepWork = { delta -> onAdjustGuidedDuration(ex.id, ex.workSeconds + delta, ex.restSeconds) },
                            onStepRest = { delta -> onAdjustGuidedDuration(ex.id, ex.workSeconds, ex.restSeconds + delta) }
                        )
                    }
                }
            }
        } else {
            // Free Stopwatch Mode: Preset Workout Selector
            item(key = "preset_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "选择运动项目",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = "点卡片切换计时项目，点右侧可直接速记",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
            }

            items(HealthPresets.workouts, key = { "preset_${it.title}" }) { preset ->
                Box(Modifier.animateItem()) {
                    RefinedPresetWorkoutCard(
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

        // 5. Today's Completed Workouts (Grouped inside a single clean container)
        if (uiState.dayWorkouts.isNotEmpty()) {
            item(key = "today_workouts_card") {
                WorkoutLogGroupCard(
                    title = if (uiState.isTodaySelected) "今日已完成" else "${uiState.selectedDate.monthValue}月${uiState.selectedDate.dayOfMonth}日已完成",
                    summary = "${uiState.dayWorkouts.size} 项 · ${uiState.totalExerciseMinutes} 分钟 · ${uiState.totalCaloriesBurned} kcal",
                    workouts = uiState.dayWorkouts,
                    showDateInSubtitle = false,
                    onEdit = onEditWorkout,
                    onDelete = onDeleteWorkout
                )
            }
        }

        // 6. Collapsible Workout History
        if (history.isNotEmpty()) {
            item(key = "history_workouts_card") {
                CleanCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .bounceClickable(pressedScale = 0.98f) {
                                    historyExpanded = !historyExpanded
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "历史运动记录",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QingLvColors.InkPrimary
                                )
                                Text(
                                    text = "共 ${history.size} 条往期记录",
                                    fontSize = 12.sp,
                                    color = QingLvColors.InkMuted
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (historyExpanded) "收起" else "展开",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.VioletPrimary
                                )
                                Icon(
                                    imageVector = if (historyExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = QingLvColors.VioletPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = historyExpanded,
                            enter = expandVertically(QingLvMotion.size()) + fadeIn(tween(180)),
                            exit = shrinkVertically(QingLvMotion.size()) + fadeOut(tween(120))
                        ) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                history.take(historyLimit).forEachIndexed { idx, workout ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = QingLvColors.DividerLight,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                    WorkoutLogRow(
                                        workout = workout,
                                        showDate = true,
                                        onEdit = { onEditWorkout(workout) },
                                        onDelete = { onDeleteWorkout(workout) }
                                    )
                                }
                                if (history.size > historyLimit) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SoftTextAction(
                                            text = "加载更多 (${history.size - historyLimit})",
                                            containerColor = QingLvColors.InputSurface,
                                            contentColor = QingLvColors.VioletPrimary,
                                            fontSize = 12.sp,
                                            horizontalPadding = 16.dp,
                                            verticalPadding = 8.dp,
                                            onClick = { historyLimit += 15 }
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

    // Dialogs
    if (showPlanDialog) {
        QingLvDialog(
            onDismissRequest = { showPlanDialog = false },
            title = "保存训练计划",
            confirmText = "保存",
            confirmEnabled = planName.isNotBlank(),
            onConfirm = {
                onSaveWorkoutPlan(planName)
                showPlanDialog = false
            }
        ) {
            SoftInputField(
                value = planName,
                onValueChange = { planName = it.take(80) },
                label = "计划名称",
                placeholder = "例如：晨间燃脂 15 分钟"
            )
            Text("若使用已有名称，将更新该计划的动作与时长。", fontSize = 12.sp, color = QingLvColors.InkMuted)
        }
    }

    deletingPlan?.let { plan ->
        QingLvDialog(
            onDismissRequest = { deletingPlan = null },
            title = "删除训练计划？",
            confirmText = "删除",
            confirmDestructive = true,
            onConfirm = {
                onDeleteWorkoutPlan(plan.id)
                deletingPlan = null
            }
        ) {
            Text("仅删除「${plan.name}」的计划模板，已有运动记录不会改变。", fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }

    if (confirmReset) {
        QingLvDialog(
            onDismissRequest = { confirmReset = false },
            title = "放弃本次计时？",
            confirmText = "清除",
            confirmDestructive = true,
            dismissText = "继续运动",
            onConfirm = {
                onResetTimer()
                confirmReset = false
            }
        ) {
            Text("本次尚未保存的运动时长将被清除。", fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }
}

@Composable
private fun WorkoutHeader(
    isTodaySelected: Boolean,
    selectedMonth: Int,
    selectedDay: Int,
    todayMinutes: Int,
    dailyTarget: Int,
    todayKcal: Int,
    onAddCustomWorkout: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "运动",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                if (!isTodaySelected) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(QingLvColors.VioletSoft)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${selectedMonth}月${selectedDay}日",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                }
            }
            Text(
                text = if (todayMinutes > 0) {
                    "已运动 $todayMinutes / $dailyTarget 分钟 · 消耗 $todayKcal kcal"
                } else {
                    "每日目标 $dailyTarget 分钟 · 开启今天的第一场训练"
                },
                style = TextStyle(
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        Box(
            modifier = Modifier
                .height(36.dp)
                .shadow(
                    elevation = if (QingLvColors.isDark) 0.dp else 2.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = Color(0xFF2D2742).copy(alpha = 0.05f),
                    spotColor = Color(0xFF2D2742).copy(alpha = 0.07f)
                )
                .clip(RoundedCornerShape(50))
                .background(QingLvColors.CardSurface)
                .border(0.6.dp, QingLvColors.CardHairline, RoundedCornerShape(50))
                .bounceClickable(pressedScale = 0.94f, onClick = onAddCustomWorkout)
                .padding(horizontal = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "手动记录",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
            }
        }
    }
}

@Composable
private fun WorkoutModePillSwitcher(
    modeIndex: Int,
    guidedEnabled: Boolean,
    stopwatchEnabled: Boolean,
    onSelectMode: (Int) -> Unit
) {
    val isDark = QingLvColors.isDark
    val trackBg = if (isDark) {
        QingLvColors.CardSurface.copy(alpha = 0.80f)
    } else {
        Color(0xFFEDEAF5).copy(alpha = 0.85f)
    }
    val thumbBg = if (isDark) QingLvColors.PlumHeroEnd else Color.White

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(trackBg)
            .border(
                width = 0.6.dp,
                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF2D2742).copy(alpha = 0.05f),
                shape = RoundedCornerShape(50)
            )
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / 2
        val slideOffset by animateDpAsState(
            targetValue = if (modeIndex == 0) 0.dp else segmentWidth,
            animationSpec = QingLvMotion.selection(),
            label = "workoutModeSlide"
        )
        Box(
            modifier = Modifier
                .offset(x = slideOffset)
                .width(segmentWidth)
                .height(34.dp)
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
            listOf(
                Triple("跟练计划", Icons.Rounded.FitnessCenter, 0),
                Triple("自由计时", Icons.Rounded.Timer, 1)
            ).forEach { (label, icon, idx) ->
                val selected = modeIndex == idx
                val enabled = if (idx == 0) guidedEnabled else stopwatchEnabled
                val fgColor by animateColorAsState(
                    targetValue = when {
                        selected && isDark -> Color.White
                        selected -> QingLvColors.InkPrimary
                        enabled -> QingLvColors.InkSecondary
                        else -> QingLvColors.InkMuted.copy(alpha = 0.45f)
                    },
                    animationSpec = tween(180),
                    label = "modeFg_$idx"
                )
                val iconTint by animateColorAsState(
                    targetValue = when {
                        selected && isDark -> QingLvColors.LimeAccent
                        selected -> QingLvColors.VioletPrimary
                        enabled -> QingLvColors.InkMuted
                        else -> QingLvColors.InkMuted.copy(alpha = 0.40f)
                    },
                    animationSpec = tween(180),
                    label = "modeIcon_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .semantics { this.selected = selected; role = Role.Tab }
                        .bounceClickable(enabled = enabled, pressedScale = 0.96f) {
                            onSelectMode(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = label,
                            fontSize = 13.sp,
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

@Composable
private fun GuidedReadyHeroCard(
    selectedCount: Int,
    totalMinutes: Int,
    estimatedKcal: Int,
    todayMinutes: Int,
    dailyTarget: Int,
    dailyProgress: Float,
    canStart: Boolean,
    onStart: () -> Unit
) {
    val percent = (dailyProgress * 100f).roundToInt()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "间歇跟练 · 含组间休息",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
                Text(
                    text = if (percent >= 100) "今日目标已达成" else "今日进度 $percent%",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.LimeAccent,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Clean 3-column frosted stat panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroStatColumn(value = "$selectedCount", unit = "个", label = "已选动作", modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                HeroStatColumn(value = "$totalMinutes", unit = "分", label = "预计时长", modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                HeroStatColumn(value = "$estimatedKcal", unit = "kcal", label = "预估消耗", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "今日运动目标",
                    fontSize = 11.sp,
                    color = QingLvColors.HeroSubtext
                )
                Text(
                    text = "$todayMinutes / $dailyTarget 分钟",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.85f),
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            SoftProgressBar(
                progress = dailyProgress,
                height = 6.dp,
                color = QingLvColors.LimeAccent,
                trackColor = Color.White.copy(alpha = 0.16f)
            )

            Spacer(modifier = Modifier.height(18.dp))

            val startFg = if (canStart) QingLvColors.InkOnLime else Color.White.copy(alpha = 0.48f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (canStart) QingLvColors.LimeAccent else Color.White.copy(alpha = 0.14f))
                    .bounceClickable(enabled = canStart, pressedScale = 0.97f, onClick = onStart),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (canStart) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = startFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (canStart) "开始跟练" else "请先在下方勾选动作",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = startFg
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatColumn(
    value: String,
    unit: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontFeatureSettings = "tnum"
                )
            )
            Text(
                text = unit,
                fontSize = 11.sp,
                color = QingLvColors.HeroSubtext,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = QingLvColors.HeroSubtext
        )
    }
}

@Composable
private fun GuidedActiveHeroCard(
    uiState: HealthUiState,
    controlsEnabled: Boolean,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit
) {
    val session = uiState.guidedSession
    val isWork = session.phase == GuidedPhase.WORK
    val ringColor by animateColorAsState(
        targetValue = if (isWork) QingLvColors.LimeAccent else QingLvColors.SkyInk,
        animationSpec = tween(280),
        label = "activeRingColor"
    )
    val sweepTarget = (session.remainingSeconds.toFloat() / session.phaseTotalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = sweepTarget,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "activeRingSweep"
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
            .padding(20.dp)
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
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isWork) "训练中 · ${session.currentIndex + 1}/${session.queue.size}" else "组间休息",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ringColor
                    )
                }
                Text(
                    text = if (session.isPaused) "已暂停" else "切后台保持计时",
                    fontSize = 11.sp,
                    color = QingLvColors.HeroSubtext
                )
            }

            // Segmented overall workout progress bar
            if (session.queue.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    session.queue.indices.forEach { idx ->
                        val segColor = when {
                            idx < session.currentIndex -> QingLvColors.LimeAccent
                            idx == session.currentIndex -> ringColor
                            else -> Color.White.copy(alpha = 0.18f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(segColor)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (isWork) session.currentExercise?.title.orEmpty() else "调整呼吸",
                fontSize = 22.sp,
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
                fontSize = 12.sp,
                color = QingLvColors.HeroSubtext
            )

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier.size(152.dp),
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
                            fontSize = 46.sp,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(QingLvColors.LimeAccent)
                        .bounceClickable(enabled = controlsEnabled, pressedScale = 0.96f, onClick = onTogglePause),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (session.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = QingLvColors.InkOnLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (session.isPaused) "继续" else "暂停",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkOnLime
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                        .bounceClickable(enabled = controlsEnabled, pressedScale = 0.94f, onClick = onSkip)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "下一项",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("下一项", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .bounceClickable(enabled = controlsEnabled, pressedScale = 0.92f, onClick = onStop),
                    contentAlignment = Alignment.Center
                ) {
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

@Composable
private fun FreeStopwatchHeroCard(
    preset: PresetWorkout,
    elapsedSeconds: Int,
    isRunning: Boolean,
    hasSession: Boolean,
    todayMinutes: Int,
    dailyTarget: Int,
    todayKcal: Int,
    dailyProgress: Float,
    controlsEnabled: Boolean,
    onToggleTimer: () -> Unit,
    onFinish: () -> Unit,
    onRequestReset: () -> Unit
) {
    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60
    val timeFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)
    val percent = (dailyProgress * 100f).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "自由计时 · ${preset.category.label}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
                if (isRunning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(QingLvColors.LimeAccent)
                        )
                        Text(
                            text = "后台运行中",
                            fontSize = 11.sp,
                            color = QingLvColors.LimeAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = preset.title,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = preset.subtitle,
                fontSize = 12.sp,
                color = QingLvColors.HeroSubtext
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = timeFormatted,
                style = TextStyle(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.LimeAccent,
                    fontFeatureSettings = "tnum"
                )
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "今日累计 $todayMinutes / $dailyTarget 分钟 · $todayKcal kcal",
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = QingLvColors.HeroSubtext,
                        fontFeatureSettings = "tnum"
                    )
                )
                Text(
                    text = if (percent >= 100) "已达标" else "$percent%",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.LimeAccent,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            SoftProgressBar(
                progress = dailyProgress,
                height = 6.dp,
                color = QingLvColors.LimeAccent,
                trackColor = Color.White.copy(alpha = 0.16f)
            )

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(QingLvColors.LimeAccent)
                        .bounceClickable(enabled = controlsEnabled, pressedScale = 0.96f, onClick = onToggleTimer),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = QingLvColors.InkOnLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isRunning) "暂停" else if (hasSession) "继续" else "开始计时",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkOnLime
                        )
                    }
                }

                AnimatedVisibility(
                    visible = hasSession,
                    enter = expandHorizontally(QingLvMotion.size()) + fadeIn(tween(180)),
                    exit = shrinkHorizontally(QingLvMotion.size()) + fadeOut(tween(110))
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(50))
                                .bounceClickable(enabled = controlsEnabled && hasSession, pressedScale = 0.94f, onClick = onFinish)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "完成",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("完成", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                                .bounceClickable(enabled = controlsEnabled && hasSession, pressedScale = 0.92f, onClick = onRequestReset),
                            contentAlignment = Alignment.Center
                        ) {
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

@Composable
private fun SavedPlansStrip(
    plans: List<WorkoutPlan>,
    canSaveCurrent: Boolean,
    canLoad: Boolean,
    onSaveClick: () -> Unit,
    onLoadPlan: (WorkoutPlan) -> Unit,
    onDeletePlan: (WorkoutPlan) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "save_plan_chip") {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (canSaveCurrent) QingLvColors.VioletSoft else QingLvColors.InputSurface)
                    .border(
                        0.8.dp,
                        if (canSaveCurrent) QingLvColors.VioletPrimary.copy(alpha = 0.26f) else QingLvColors.CardHairline,
                        RoundedCornerShape(50)
                    )
                    .bounceClickable(enabled = canSaveCurrent, pressedScale = 0.95f, onClick = onSaveClick)
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    tint = if (canSaveCurrent) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "存为计划",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canSaveCurrent) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                )
            }
        }

        items(plans, key = { "plan_${it.id}" }) { plan ->
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(QingLvColors.CardSurface)
                    .border(0.8.dp, QingLvColors.CardHairline, RoundedCornerShape(50))
                    .bounceClickable(enabled = canLoad, pressedScale = 0.96f) {
                        onLoadPlan(plan)
                    }
                    .padding(start = 13.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = plan.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${plan.exercises.size}项",
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(pressedScale = 0.88f) { onDeletePlan(plan) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "删除计划",
                        tint = QingLvColors.InkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactGuidedExerciseCard(
    exercise: GuidedExercise,
    onToggleSelect: () -> Unit,
    onStepWork: (Int) -> Unit,
    onStepRest: (Int) -> Unit
) {
    val selected = exercise.selected
    val poseBg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletSoft else QingLvColors.InputSurface,
        animationSpec = tween(180),
        label = "poseBg"
    )
    val poseTint by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
        animationSpec = tween(180),
        label = "poseTint"
    )
    val checkBg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else Color.Transparent,
        animationSpec = tween(180),
        label = "checkBg"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.DividerLight,
        animationSpec = tween(180),
        label = "checkBorder"
    )

    CleanCard(
        cornerRadius = 20.dp,
        borderColor = if (selected) QingLvColors.VioletPrimary.copy(alpha = 0.24f) else QingLvColors.CardHairline,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .bounceClickable(pressedScale = 0.985f, onClick = onToggleSelect),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExercisePoseBadge(
                    exerciseId = exercise.id,
                    tint = poseTint,
                    containerColor = poseBg,
                    size = 44.dp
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
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) QingLvColors.InkPrimary else QingLvColors.InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = exercise.category.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = exercise.posture,
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (!selected) {
                    Text(
                        text = "${exercise.workSeconds}s",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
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
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Only show compact inline duration controls when selected
            AnimatedVisibility(
                visible = selected,
                enter = expandVertically(QingLvMotion.size()) + fadeIn(tween(160)),
                exit = shrinkVertically(QingLvMotion.size()) + fadeOut(tween(110))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InlineSecondsStepper(
                        label = "训练",
                        seconds = exercise.workSeconds,
                        accentColor = QingLvColors.VioletPrimary,
                        step = 10,
                        onStep = onStepWork,
                        modifier = Modifier.weight(1f)
                    )
                    InlineSecondsStepper(
                        label = "休息",
                        seconds = exercise.restSeconds,
                        accentColor = QingLvColors.SkyInk,
                        step = 5,
                        onStep = onStepRest,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineSecondsStepper(
    label: String,
    seconds: Int,
    accentColor: Color,
    step: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(QingLvColors.InputSurface)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SoftIconButton(
            icon = Icons.Rounded.Remove,
            contentDescription = "${label}减${step}秒",
            tint = QingLvColors.InkSecondary,
            containerColor = QingLvColors.CardSurface,
            touchSize = 28.dp,
            iconSize = 14.dp,
            onClick = { onStep(-step) }
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = QingLvColors.InkMuted
            )
            Text(
                text = "${seconds}s",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        SoftIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "${label}加${step}秒",
            tint = QingLvColors.InkSecondary,
            containerColor = QingLvColors.CardSurface,
            touchSize = 28.dp,
            iconSize = 14.dp,
            onClick = { onStep(step) }
        )
    }
}

@Composable
private fun RefinedPresetWorkoutCard(
    preset: PresetWorkout,
    isSelected: Boolean,
    selectionEnabled: Boolean,
    onSelectForTimer: () -> Unit,
    onQuickLog: () -> Unit
) {
    val (categoryIcon, accentColor, softBg) = categoryVisuals(preset.category)
    val iconBg by animateColorAsState(
        targetValue = if (isSelected) QingLvColors.VioletPrimary else softBg,
        animationSpec = tween(200),
        label = "presetBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) QingLvColors.OnVioletPrimary else accentColor,
        animationSpec = tween(200),
        label = "presetTint"
    )

    CleanCard(
        cornerRadius = 20.dp,
        borderColor = if (isSelected) QingLvColors.VioletPrimary.copy(alpha = 0.28f) else QingLvColors.CardHairline,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { selected = isSelected; role = Role.RadioButton }
            .bounceClickable(enabled = selectionEnabled, pressedScale = 0.98f, onClick = onSelectForTimer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${preset.defaultMinutes}分钟 · 约 ${preset.estimatedCalories} kcal",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SoftTextAction(
                text = "+ 速记",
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

@Composable
private fun WorkoutLogGroupCard(
    title: String,
    summary: String,
    workouts: List<WorkoutEntry>,
    showDateInSubtitle: Boolean,
    onEdit: (WorkoutEntry) -> Unit,
    onDelete: (WorkoutEntry) -> Unit
) {
    CleanCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = summary,
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = QingLvColors.InkMuted,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            workouts.forEachIndexed { idx, workout ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                WorkoutLogRow(
                    workout = workout,
                    showDate = showDateInSubtitle,
                    onEdit = { onEdit(workout) },
                    onDelete = { onDelete(workout) }
                )
            }
        }
    }
}

@Composable
private fun WorkoutLogRow(
    workout: WorkoutEntry,
    showDate: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (categoryIcon, accentColor, softBg) = categoryVisuals(workout.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .bounceClickable(pressedScale = 0.985f, onClick = onEdit)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(softBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = workout.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    if (showDate) append("${workout.date} · ")
                    append("${workout.category.label} · ${workout.durationMinutes} 分钟")
                },
                style = TextStyle(
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(QingLvColors.InputSurface)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${workout.caloriesBurned} kcal",
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        SoftIconButton(
            icon = Icons.Rounded.DeleteOutline,
            contentDescription = "删除",
            tint = QingLvColors.InkMuted,
            touchSize = 36.dp,
            iconSize = 18.dp,
            onClick = onDelete
        )
    }
}

@Composable
private fun categoryVisuals(category: WorkoutCategory): Triple<ImageVector, Color, Color> = when (category) {
    WorkoutCategory.CARDIO -> Triple(
        Icons.AutoMirrored.Rounded.DirectionsRun,
        QingLvColors.MintInk,
        QingLvColors.MintSoft
    )
    WorkoutCategory.STRENGTH -> Triple(
        Icons.Rounded.FitnessCenter,
        QingLvColors.VioletPrimary,
        QingLvColors.VioletSoft
    )
    WorkoutCategory.STRETCH -> Triple(
        Icons.Rounded.SelfImprovement,
        QingLvColors.SkyInk,
        QingLvColors.SkySoft
    )
    WorkoutCategory.WALK -> Triple(
        Icons.AutoMirrored.Rounded.DirectionsWalk,
        QingLvColors.PeachInk,
        QingLvColors.PeachSoft
    )
}
