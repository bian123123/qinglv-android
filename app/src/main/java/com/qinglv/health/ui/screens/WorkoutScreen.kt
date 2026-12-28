package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.PresetWorkout
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.data.WorkoutPlan
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.QingLvDialog
import com.qinglv.health.ui.components.QingLvMotion
import com.qinglv.health.ui.components.SoftInputField
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import kotlin.math.roundToInt

private const val STAGE_GUIDED_READY = 0
private const val STAGE_GUIDED_ACTIVE = 1
private const val STAGE_FREE_TIMER = 2

@Composable
fun WorkoutScreen(
    uiState: HealthUiState,
    onAddCustomWorkout: () -> Unit,
    onOpenAiWorkoutEstimate: () -> Unit = {},
    onOpenAiWorkoutPlan: () -> Unit = {},
    onToggleGuidedExercise: (String) -> Unit,
    onAdjustGuidedDuration: (String, Int, Int) -> Unit,
    onSetAllGuidedSelected: (Boolean, Set<String>?) -> Unit = { _, _ -> },
    onApplyGuidedDurationToSelected: (Int, Int, String?) -> Unit = { _, _, _ -> },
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
    onSaveWorkoutPlan: (String, String?) -> Unit,
    onLoadWorkoutPlan: (WorkoutPlan) -> Unit,
    onDeleteWorkoutPlan: (String) -> Unit,
    onOpenGuidedPlayer: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    // 0 = 跟练计划, 1 = 自由计时
    var modeIndex by rememberSaveable { mutableIntStateOf(if (uiState.timerHasSession) 1 else 0) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var planName by remember { mutableStateOf("") }
    var deletingPlan by remember { mutableStateOf<WorkoutPlan?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmStopGuided by remember { mutableStateOf(false) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }
    var historyLimit by remember { mutableIntStateOf(15) }
    var editingGuidedId by rememberSaveable { mutableStateOf<String?>(null) }
    var guidedCategoryFilter by rememberSaveable { mutableStateOf("ALL") }

    LaunchedEffect(uiState.timerHasSession, uiState.guidedSession.isActive) {
        if (uiState.timerHasSession) modeIndex = 1
        else if (uiState.guidedSession.isActive) modeIndex = 0
    }

    val session = uiState.guidedSession
    val dailyTarget = uiState.goals.dailyExerciseMinutesTarget.coerceAtLeast(1)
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
    val editingGuidedExercise = editingGuidedId?.let { id ->
        uiState.guidedExercises.firstOrNull { it.id == id }
    }
    val stage = when {
        modeIndex == 1 -> STAGE_FREE_TIMER
        session.isActive -> STAGE_GUIDED_ACTIVE
        else -> STAGE_GUIDED_READY
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = mainTabBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "workout_header") {
                WorkoutHeader(
                    date = uiState.selectedDate,
                    isToday = uiState.isTodaySelected,
                    onOpenAiEstimate = onOpenAiWorkoutEstimate,
                    onAddWorkout = onAddCustomWorkout
                )
            }

            item(key = "workout_summary") {
                WorkoutDaySummaryCard(
                    minutes = uiState.totalExerciseMinutes,
                    target = dailyTarget,
                    kcal = uiState.totalCaloriesBurned,
                    sessions = uiState.dayWorkouts.size,
                    isToday = uiState.isTodaySelected
                )
            }

            item(key = "workout_mode") {
                Box(modifier = Modifier.padding(top = 4.dp)) {
                    WorkoutModeSwitcher(
                        modeIndex = modeIndex,
                        guidedEnabled = !uiState.timerHasSession,
                        stopwatchEnabled = !session.isActive,
                        onSelectMode = { modeIndex = it },
                        onDisabledSelect = { idx ->
                            onShowMessage(if (idx == 0) "请先结束当前自由计时" else "请先结束当前跟练")
                        }
                    )
                }
            }

            item(key = "workout_stage") {
                AnimatedContent(
                    targetState = stage,
                    modifier = Modifier.fillMaxWidth(),
                    transitionSpec = {
                        (fadeIn(tween(200, delayMillis = 60)) togetherWith fadeOut(tween(100)))
                            .using(SizeTransform(clip = false) { _, _ -> QingLvMotion.size() })
                    },
                    label = "workoutStage"
                ) { state ->
                    when (state) {
                        STAGE_GUIDED_READY -> GuidedReadyContent(
                            uiState = uiState,
                            estimatedKcal = selectedEstimatedKcal,
                            categoryFilter = guidedCategoryFilter,
                            onCategoryFilterChange = { guidedCategoryFilter = it },
                            onStart = onStartGuidedSession,
                            onAiPlanClick = onOpenAiWorkoutPlan,
                            onSaveClick = {
                                planName = ""
                                showPlanDialog = true
                            },
                            onLoadPlan = onLoadWorkoutPlan,
                            onDeletePlan = { deletingPlan = it },
                            onToggleExercise = { onToggleGuidedExercise(it) },
                            onEditExercise = { editingGuidedId = it },
                            onSetAllSelected = onSetAllGuidedSelected
                        )

                        STAGE_GUIDED_ACTIVE -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            GuidedActiveCard(
                                session = session,
                                controlsEnabled = modeIndex == 0 && session.isActive,
                                onTogglePause = onTogglePauseGuided,
                                onSkip = onSkipGuidedPhase,
                                onStop = { confirmStopGuided = true },
                                onOpenPlayer = onOpenGuidedPlayer
                            )
                            if (session.queue.isNotEmpty()) {
                                WorkoutSectionTitle(
                                    title = "本次动作",
                                    subtitle = "共 ${session.queue.size} 个，已完成 ${session.currentIndex.coerceAtMost(session.queue.size)} 个"
                                )
                                GuidedQueueCard(session = session)
                            }
                        }

                        else -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            FreeTimerCard(
                                preset = uiState.activeTimerPreset,
                                elapsedSeconds = uiState.timerElapsedSeconds,
                                isRunning = uiState.timerIsRunning,
                                hasSession = uiState.timerHasSession,
                                controlsEnabled = modeIndex == 1,
                                isTodaySelected = uiState.isTodaySelected,
                                onToggleTimer = onToggleTimer,
                                onFinish = onFinishTimer,
                                onRequestReset = { confirmReset = true }
                            )
                            WorkoutSectionTitle(
                                title = "运动项目",
                                subtitle = if (uiState.timerHasSession) "计时中无法切换项目，点 + 可直接记录一次"
                                else "点选切换计时项目，点 + 直接记录一次"
                            )
                            PresetWorkoutGrid(
                                presets = HealthPresets.workouts,
                                activePreset = uiState.activeTimerPreset,
                                selectionEnabled = !uiState.timerHasSession,
                                onSelect = { preset ->
                                    if (!uiState.timerHasSession) onSelectTimerPreset(preset)
                                },
                                onQuickLog = { preset ->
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
            }

            item(key = "workout_day_records") {
                Box(modifier = Modifier.padding(top = 6.dp)) {
                    WorkoutDayRecordsCard(
                        title = if (uiState.isTodaySelected) "今日记录"
                        else "${uiState.selectedDate.monthValue}月${uiState.selectedDate.dayOfMonth}日记录",
                        workouts = uiState.dayWorkouts,
                        onAdd = onAddCustomWorkout,
                        onEdit = onEditWorkout,
                        onDelete = onDeleteWorkout
                    )
                }
            }

            if (history.isNotEmpty()) {
                item(key = "workout_history") {
                    WorkoutHistoryCard(
                        history = history,
                        expanded = historyExpanded,
                        limit = historyLimit,
                        onToggleExpanded = { historyExpanded = !historyExpanded },
                        onLoadMore = { historyLimit += 15 },
                        onEdit = onEditWorkout,
                        onDelete = onDeleteWorkout,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    editingGuidedExercise?.let { exercise ->
        key(exercise.id) {
            GuidedExerciseEditorSheet(
                exercise = exercise,
                selectedCount = uiState.selectedGuidedCount,
                onDismiss = { editingGuidedId = null },
                onSave = { work, rest -> onAdjustGuidedDuration(exercise.id, work, rest) },
                onApplyToSelected = { work, rest ->
                    onApplyGuidedDurationToSelected(work, rest, exercise.id)
                }
            )
        }
    }

    if (showPlanDialog) {
        val updatablePlan = if (uiState.isActivePlanModified) uiState.activeWorkoutPlan else null
        val showUpdateOption = updatablePlan != null
        QingLvDialog(
            onDismissRequest = { showPlanDialog = false },
            title = if (showUpdateOption) "更新或另存计划" else "保存训练计划",
            confirmText = if (showUpdateOption) "另存为新计划" else "保存",
            confirmEnabled = planName.isNotBlank(),
            onConfirm = {
                onSaveWorkoutPlan(planName, null)
                showPlanDialog = false
            }
        ) {
            if (updatablePlan != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(pressedScale = 0.97f) {
                            onSaveWorkoutPlan(updatablePlan.name, updatablePlan.id)
                            showPlanDialog = false
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "更新「${updatablePlan.name}」",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            SoftInputField(
                value = planName,
                onValueChange = { planName = it.take(80) },
                label = if (showUpdateOption) "另存为新计划名称" else "计划名称",
                placeholder = "例如：晨间燃脂 15 分钟"
            )
            Text("输入新名称即可另存；若与已有名称相同将更新该计划。", fontSize = 12.sp, color = QingLvColors.InkMuted)
        }
    }

    if (confirmStopGuided) {
        QingLvDialog(
            onDismissRequest = { confirmStopGuided = false },
            title = "结束本次跟练？",
            confirmText = "结束并记录",
            confirmDestructive = true,
            dismissText = "继续训练",
            onConfirm = {
                confirmStopGuided = false
                onStopGuidedSession()
            }
        ) {
            Text(
                text = "已完成的动作会自动记录到运动日志；不足 15 秒则不会计入记录。",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = QingLvColors.InkSecondary
            )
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
private fun GuidedReadyContent(
    uiState: HealthUiState,
    estimatedKcal: Int,
    categoryFilter: String,
    onCategoryFilterChange: (String) -> Unit,
    onStart: () -> Unit,
    onAiPlanClick: () -> Unit,
    onSaveClick: () -> Unit,
    onLoadPlan: (WorkoutPlan) -> Unit,
    onDeletePlan: (WorkoutPlan) -> Unit,
    onToggleExercise: (String) -> Unit,
    onEditExercise: (String) -> Unit,
    onSetAllSelected: (Boolean, Set<String>?) -> Unit
) {
    val exercises = uiState.guidedExercises
    val categories = remember(exercises) { exercises.map { it.category }.distinct() }
    val filterKeys = remember(categories) { listOf("ALL") + categories.map { it.name } }
    val filterLabels = remember(categories) { listOf("全部") + categories.map { guidedCategoryShortLabel(it) } }
    val selectedFilterIndex = filterKeys.indexOf(categoryFilter).coerceAtLeast(0)
    val visibleExercises = remember(exercises, categoryFilter) {
        if (categoryFilter == "ALL") exercises else exercises.filter { it.category.name == categoryFilter }
    }
    val visibleIds = remember(visibleExercises) { visibleExercises.mapTo(HashSet()) { it.id } }
    val allVisibleSelected = visibleExercises.isNotEmpty() && visibleExercises.all { it.selected }
    val canSaveCurrent = uiState.selectedGuidedCount > 0 && !uiState.timerHasSession
    val activePlan = uiState.activeWorkoutPlan

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GuidedStartCard(
            selectedCount = uiState.selectedGuidedCount,
            totalMinutes = uiState.selectedGuidedTotalMinutes,
            estimatedKcal = estimatedKcal,
            planName = activePlan?.name,
            canStart = uiState.selectedGuidedCount > 0 && !uiState.guidedSession.isActive,
            isTodaySelected = uiState.isTodaySelected,
            onStart = onStart
        )

        SavedPlansSection(
            plans = uiState.workoutPlans,
            activePlanId = uiState.activeWorkoutPlanId,
            isActivePlanModified = uiState.isActivePlanModified,
            canSaveCurrent = canSaveCurrent,
            canLoad = !uiState.timerHasSession,
            onAiPlanClick = onAiPlanClick,
            onSaveClick = onSaveClick,
            onLoadPlan = onLoadPlan,
            onDeletePlan = onDeletePlan
        )

        WorkoutSectionTitle(
            title = "动作清单",
            subtitle = "已选 ${uiState.selectedGuidedCount}/${exercises.size} · 点时长可单独调整",
            modifier = Modifier.padding(top = 4.dp)
        ) {
            SoftTextAction(
                text = if (allVisibleSelected) "清空" else "全选",
                enabled = visibleExercises.isNotEmpty(),
                containerColor = QingLvColors.VioletSoft,
                contentColor = QingLvColors.VioletPrimary,
                fontSize = 12.sp,
                horizontalPadding = 12.dp,
                verticalPadding = 6.dp,
                onClick = { onSetAllSelected(!allVisibleSelected, visibleIds) }
            )
        }

        if (filterKeys.size > 2) {
            WorkoutFilterPills(
                labels = filterLabels,
                selectedIndex = selectedFilterIndex,
                onSelect = { idx -> onCategoryFilterChange(filterKeys[idx]) }
            )
        }

        GuidedExerciseListCard(
            allExercises = exercises,
            filterKeys = filterKeys,
            selectedFilterIndex = selectedFilterIndex,
            onToggleSelect = { onToggleExercise(it.id) },
            onEditClick = { onEditExercise(it.id) }
        )
    }
}
