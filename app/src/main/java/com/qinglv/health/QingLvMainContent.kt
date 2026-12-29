package com.qinglv.health

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.qinglv.health.ui.components.LocalHapticsEnabled
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.qinglv.health.data.BackupPreview
import com.qinglv.health.data.EncryptedBackup
import com.qinglv.health.widget.QingLvWidgetProvider
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.GuidedPhase
import com.qinglv.health.ui.HealthViewModel
import com.qinglv.health.ui.components.ActiveSheet
import com.qinglv.health.ui.components.AchievementCelebrationDialog
import com.qinglv.health.ui.components.AchievementEvent
import com.qinglv.health.ui.components.AmbientBlurBackground
import com.qinglv.health.ui.components.BackupPasswordDialog
import com.qinglv.health.ui.components.LocalPrivacyScreenLocked
import com.qinglv.health.ui.components.PrivacySettingsDialog
import com.qinglv.health.ui.components.WaterDrinkCelebrationDialog
import com.qinglv.health.ui.components.WaterDrinkEvent
import com.qinglv.health.ui.components.WebDavSyncSheet
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.defaultMealTypeForNow
import com.qinglv.health.ui.components.dietRecordDateLabel
import com.qinglv.health.ui.screens.AiSettingsScreen
import com.qinglv.health.ui.screens.BodyDossierScreen
import com.qinglv.health.ui.screens.DietScreen
import com.qinglv.health.ui.screens.GuidedWorkoutPlayer
import com.qinglv.health.ui.screens.MilestonesScreen
import com.qinglv.health.ui.screens.ProfileScreen
import com.qinglv.health.ui.screens.RecordHabitsScreen
import com.qinglv.health.ui.screens.SettingsScreen
import com.qinglv.health.ui.screens.TodayScreen
import com.qinglv.health.ui.screens.TrendsScreen
import com.qinglv.health.ui.screens.WorkoutScreen
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class SecondaryPage(val depth: Int) {
    NONE(0),
    SETTINGS(1),
    BODY_DOSSIER(1),
    MILESTONES(1),
    AI_SETTINGS(2),
    RECORD_HABITS(2)
}

@Composable
internal fun QingLvMainContent(
    viewModel: HealthViewModel,
    widgetAction: String?,
    onWidgetActionConsumed: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val privacyLocked = LocalPrivacyScreenLocked.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val initialHomeTabOrdinal = remember {
        runCatching { BottomTab.valueOf(uiState.goals.defaultHomeTab.name) }
            .getOrDefault(BottomTab.TODAY)
            .ordinal
    }
    val pagerState = rememberPagerState(
        initialPage = initialHomeTabOrdinal,
        pageCount = { BottomTab.entries.size }
    )
    // Hoisted above the secondary-page switch and pager so every page keeps its scroll position.
    val todayListState = rememberLazyListState()
    val workoutListState = rememberLazyListState()
    val dietListState = rememberLazyListState()
    val trendsListState = rememberLazyListState()
    val profileListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val recordHabitsListState = rememberLazyListState()
    val aiSettingsListState = rememberLazyListState()
    val bodyDossierListState = rememberLazyListState()
    val milestonesListState = rememberLazyListState()
    val currentTab = BottomTab.entries[pagerState.currentPage]
    val hazeState = remember { HazeState() }
    var showSettingsPage by remember { mutableStateOf(false) }
    var showRecordHabitsPage by remember { mutableStateOf(false) }
    var showAiSettingsPage by remember { mutableStateOf(false) }
    var showBodyDossierPage by remember { mutableStateOf(false) }
    var showMilestonesPage by remember { mutableStateOf(false) }
    var showGuidedPlayer by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }
    var showPrivacySettings by remember { mutableStateOf(false) }
    var deepSeekKeyVersion by remember { mutableIntStateOf(0) }
    var showWebDavSync by remember { mutableStateOf(false) }
    var webDavVersion by remember { mutableIntStateOf(0) }
    var showBackupChoice by remember { mutableStateOf(false) }
    var showExportPassword by remember { mutableStateOf(false) }
    var pendingEncryptedImport by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Pair<String, BackupPreview>?>(null) }
    var exportPayload by remember { mutableStateOf<String?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var backupError by remember { mutableStateOf<String?>(null) }
    var waterCelebration by remember { mutableStateOf<WaterDrinkEvent?>(null) }
    val achievementQueue = remember { mutableStateListOf<AchievementEvent>() }
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    fun handleAdjustWater(date: LocalDate, delta: Int, allowUndo: Boolean = false) {
        val currentCups = if (date == uiState.selectedDate) uiState.dayWaterCups else 0
        viewModel.adjustWaterForDate(date, delta)
        if (delta > 0) {
            val newCups = (currentCups + delta).coerceAtMost(30)
            val target = uiState.goals.dailyWaterCupsTarget.coerceAtLeast(1)
            if (uiState.goals.waterCelebrationEnabled) {
                waterCelebration = WaterDrinkEvent(
                    newCups = newCups,
                    targetCups = target,
                    undoDate = date.takeIf { allowUndo },
                    cupSizeMl = uiState.goals.waterCupMl
                )
            }
            if (uiState.goals.waterGoalHapticEnabled && hapticsEnabled && newCups == target) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }


    TrackQingLvAchievements(uiState, achievementQueue)
    var lastSettledPage by remember { mutableStateOf(pagerState.settledPage) }

    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != lastSettledPage) {
            lastSettledPage = pagerState.settledPage
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun navigateToTab(tab: BottomTab) {
        if (pagerState.currentPage != tab.ordinal) {
            scope.launch {
                pagerState.animateScrollToPage(
                    page = tab.ordinal,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = 260f
                    )
                )
            }
        }
    }

    val inSecondaryPage = showSettingsPage || showRecordHabitsPage || showAiSettingsPage || showBodyDossierPage || showMilestonesPage
    BackHandler(enabled = inSecondaryPage) {
        when {
            showAiSettingsPage -> showAiSettingsPage = false
            showRecordHabitsPage -> showRecordHabitsPage = false
            showBodyDossierPage -> showBodyDossierPage = false
            showMilestonesPage -> showMilestonesPage = false
            else -> showSettingsPage = false
        }
    }

    // Enter immersive player automatically when a guided session starts (or is restored),
    // while keeping manual minimize available until the session ends.
    LaunchedEffect(uiState.guidedSession.isActive) {
        showGuidedPlayer = uiState.guidedSession.isActive
    }

    LaunchedEffect(widgetAction, uiState.selectedDate, privacyLocked) {
        if (privacyLocked || widgetAction == null) return@LaunchedEffect
        if (uiState.selectedDate != uiState.todayLogDate) {
            viewModel.jumpToToday()
            return@LaunchedEffect
        }
        when (widgetAction) {
            QingLvWidgetProvider.ACTION_QUICK_ADD -> {
                showAiSettingsPage = false
                showSettingsPage = false
                showRecordHabitsPage = false
                showBodyDossierPage = false
                showMilestonesPage = false
                viewModel.jumpToToday(); navigateToTab(BottomTab.TODAY); activeSheet = ActiveSheet.QuickHub(uiState.todayLogDate)
                onWidgetActionConsumed()
            }
            QingLvWidgetProvider.ACTION_WEIGHT -> {
                showAiSettingsPage = false
                showSettingsPage = false
                showRecordHabitsPage = false
                showBodyDossierPage = false
                showMilestonesPage = false
                viewModel.jumpToToday(); navigateToTab(BottomTab.TODAY); activeSheet = ActiveSheet.WeightEditor(null, uiState.todayLogDate)
                onWidgetActionConsumed()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkForUpdate(silent = true)
    }

    fun showUndoSnackbar(message: String, undo: () -> Unit = { viewModel.undoLastDelete() }) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "撤销",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                undo()
            }
        }
    }

    fun showInfoSnackbar(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(uiState.workoutEvent?.first) {
        uiState.workoutEvent?.second?.let { showInfoSnackbar(it) }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            showInfoSnackbar("未授予通知权限，提醒可能无法弹出")
        }
    }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = exportPayload
        exportPayload = null
        if (uri != null && payload != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }.isSuccess
                }
                showInfoSnackbar(if (ok) "数据备份已导出" else "导出失败，请重试")
            }
        } else if (uri != null) showInfoSnackbar("备份状态已失效，请重新导出")
    }

    fun prepareExport(password: String? = null) {
        if (backupBusy) return
        backupBusy = true
        backupError = null
        scope.launch {
            val result = runCatching {
                val plain = viewModel.exportBackupJson()
                if (password == null) plain else withContext(Dispatchers.IO) {
                    val chars = password.toCharArray()
                    try { EncryptedBackup.encrypt(plain, chars) } finally { chars.fill('\u0000') }
                }
            }
            backupBusy = false
            result.onSuccess { payload ->
                showExportPassword = false
                showBackupChoice = false
                exportPayload = payload
                val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                exportLauncher.launch("qinglv-backup-$stamp${if (password != null) "-encrypted" else ""}.json")
            }.onFailure {
                if (showExportPassword) backupError = "加密备份失败，请检查密码后重试"
                else showInfoSnackbar("导出备份失败，请重试")
            }
        }
    }

    fun previewImport(json: String) {
        scope.launch {
            val preview = viewModel.previewBackupJson(json)
            preview.onSuccess { pendingImport = json to it }
                .onFailure { showInfoSnackbar(it.message ?: "备份格式无效，未修改任何数据") }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                require(out.size() + count <= EncryptedBackup.MAX_ENVELOPE_BYTES) { "备份文件过大" }
                                out.write(buffer, 0, count)
                            }
                            out.toString("UTF-8")
                        } ?: error("无法读取备份文件")
                    }
                }
                result.onSuccess { raw ->
                    if (EncryptedBackup.isEncrypted(raw)) {
                        backupError = null
                        pendingEncryptedImport = raw
                    } else previewImport(raw)
                }.onFailure { showInfoSnackbar(it.message ?: "无法读取备份文件") }
            }
        }
    }

    if (!privacyLocked) {
        QingLvFeedbackDialogs(
            waterCelebration = waterCelebration,
            onDismissWater = { event ->
                waterCelebration = null
                event.undoDate?.let { date ->
                    showUndoSnackbar("饮水 +1 杯") { viewModel.adjustWaterForDate(date, -1) }
                }
            },
            achievement = achievementQueue.firstOrNull(),
            onDismissAchievement = {
                val event = achievementQueue.firstOrNull()
                if (event != null) achievementQueue.removeAt(0)
            },
            showPrivacySettings = showPrivacySettings,
            onDismissPrivacySettings = { showPrivacySettings = false }
        )
    QingLvBackupDialogs(
        showBackupChoice = showBackupChoice,
        onShowBackupChoiceChange = { showBackupChoice = it },
        showExportPassword = showExportPassword,
        onShowExportPasswordChange = { showExportPassword = it },
        pendingEncryptedImport = pendingEncryptedImport,
        onPendingEncryptedImportChange = { pendingEncryptedImport = it },
        pendingImport = pendingImport,
        onPendingImportChange = { pendingImport = it },
        backupBusy = backupBusy,
        onBackupBusyChange = { backupBusy = it },
        backupError = backupError,
        onBackupErrorChange = { backupError = it },
        workoutSessionActive = uiState.guidedSession.isActive || uiState.timerHasSession,
        onPrepareExport = { password -> prepareExport(password) },
        onPreviewImport = { previewImport(it) },
        onImportBackup = { json, onComplete -> viewModel.importBackupJson(json, onComplete) },
        onShowMessage = { showInfoSnackbar(it) }
    )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        ) {
            AmbientBlurBackground()

            val secondaryPage = when {
                showAiSettingsPage -> SecondaryPage.AI_SETTINGS
                showRecordHabitsPage -> SecondaryPage.RECORD_HABITS
                showBodyDossierPage -> SecondaryPage.BODY_DOSSIER
                showMilestonesPage -> SecondaryPage.MILESTONES
                showSettingsPage -> SecondaryPage.SETTINGS
                else -> SecondaryPage.NONE
            }
            AnimatedContent(
                targetState = secondaryPage,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                transitionSpec = {
                    if (targetState.depth > initialState.depth) {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 4 })
                            .togetherWith(
                                fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 10 }
                            )
                    } else {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 10 })
                            .togetherWith(
                                fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 4 }
                            )
                    }
                },
                label = "secondaryPageTransition"
            ) { page ->
                when (page) {
                    SecondaryPage.AI_SETTINGS -> AiSettingsScreen(
                        onBack = { showAiSettingsPage = false },
                        onConfigChanged = { msg ->
                            deepSeekKeyVersion++
                            showInfoSnackbar(msg)
                        },
                        listState = aiSettingsListState
                    )
                    SecondaryPage.BODY_DOSSIER -> BodyDossierScreen(
                        uiState = uiState,
                        onBack = { showBodyDossierPage = false },
                        onEditProfile = { activeSheet = ActiveSheet.ProfileEditor },
                        onOpenGoals = { activeSheet = ActiveSheet.GoalsSettings },
                        listState = bodyDossierListState
                    )
                    SecondaryPage.MILESTONES -> MilestonesScreen(
                        uiState = uiState,
                        onBack = { showMilestonesPage = false },
                        listState = milestonesListState
                    )
                    SecondaryPage.RECORD_HABITS -> RecordHabitsScreen(
                        uiState = uiState,
                        onBack = { showRecordHabitsPage = false },
                        onUpdateGoals = viewModel::updateGoals,
                        listState = recordHabitsListState
                    )
                    SecondaryPage.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        onBack = { showSettingsPage = false },
                        onToggleHaptics = viewModel::updateHapticsEnabled,
                        onSelectThemeMode = viewModel::updateThemeMode,
                        onSelectWeightUnit = { unit ->
                            if (unit != uiState.weightUnit) {
                                viewModel.updateGoals(uiState.goals.copy(weightUnit = unit))
                            }
                        },
                        onOpenRecordHabits = { showRecordHabitsPage = true },
                        deepSeekKeyVersion = deepSeekKeyVersion,
                        webDavVersion = webDavVersion,
                        onOpenDeepSeek = { showAiSettingsPage = true },
                        onOpenPrivacy = { showPrivacySettings = true },
                        onOpenReminders = { activeSheet = ActiveSheet.RemindersManager },
                        onOpenWebDav = { showWebDavSync = true },
                        onExportBackup = { showBackupChoice = true },
                        onImportBackup = {
                            importLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onRecoverBackup = {
                            scope.launch {
                                val json = viewModel.readPreRestoreBackupJson()
                                if (json == null) showInfoSnackbar("暂无恢复前快照") else previewImport(json)
                            }
                        },
                        onCheckUpdate = {
                            viewModel.checkForUpdate(silent = false) { msg ->
                                showInfoSnackbar(msg)
                            }
                        },
                        listState = settingsListState
                    )
                    SecondaryPage.NONE -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier.weight(1f)
                        ) { page ->
                            when (BottomTab.entries[page]) {
                                BottomTab.TODAY -> TodayScreen(
                                    uiState = uiState,
                                    onSelectDate = viewModel::selectDate,
                                    onPreviousWeek = viewModel::previousWeek,
                                    onNextWeek = viewModel::nextWeek,
                                    onJumpToToday = viewModel::jumpToToday,
                                    onOpenQuickAdd = { activeSheet = ActiveSheet.QuickHub(uiState.selectedDate) },
                                    onOpenDailyStatus = { activeSheet = ActiveSheet.DailyStatusEditor(uiState.selectedDate) },
                                    onAddWeight = { activeSheet = ActiveSheet.WeightEditor(null, uiState.selectedDate) },
                                    onAddMeal = {
                                        activeSheet = ActiveSheet.FoodSearch(
                                            defaultMealTypeForNow(uiState.goals.defaultMealMode),
                                            uiState.selectedDate
                                        )
                                    },
                                    onAddWorkout = { activeSheet = ActiveSheet.WorkoutEditor(null, uiState.selectedDate) },
                                    onOpenTrends = { navigateToTab(BottomTab.TRENDS) },
                                    onOpenProfileTab = { navigateToTab(BottomTab.PROFILE) },
                                    onOpenGoals = { activeSheet = ActiveSheet.GoalsSettings },
                                    onAddWaterCup = {
                                        val date = uiState.selectedDate
                                        if (uiState.dayWaterCups >= 30) {
                                            showInfoSnackbar("当天已记录 30 杯")
                                        } else {
                                            handleAdjustWater(date, 1, allowUndo = true)
                                        }
                                    },
                                    onEditWeight = { activeSheet = ActiveSheet.WeightEditor(it) },
                                    onDeleteWeight = { entry ->
                                        val label = WeightConverter.formatWithUnit(entry.weightKg, uiState.weightUnit)
                                        viewModel.deleteWeightEntry(entry, label)
                                        showUndoSnackbar("已删除体重 $label")
                                    },
                                    onEditWorkout = { activeSheet = ActiveSheet.WorkoutEditor(it) },
                                    onDeleteWorkout = { entry ->
                                        viewModel.deleteWorkoutEntry(entry)
                                        showUndoSnackbar("已删除运动「${entry.title}」")
                                    },
                                    onEditMeal = { activeSheet = ActiveSheet.MealEditor(it) },
                                    onDeleteMeal = { entry ->
                                        viewModel.deleteMealEntry(entry)
                                        showUndoSnackbar("已删除饮食「${entry.name}」")
                                    },
                                    listState = todayListState
                                )

                                BottomTab.WORKOUT -> WorkoutScreen(
                                    uiState = uiState,
                                    onAddCustomWorkout = { activeSheet = ActiveSheet.WorkoutEditor(null, uiState.selectedDate) },
                                    onOpenAiWorkoutEstimate = { activeSheet = ActiveSheet.AiWorkoutEstimate(uiState.selectedDate) },
                                    onOpenAiWorkoutPlan = { activeSheet = ActiveSheet.AiWorkoutPlan },
                                    onToggleGuidedExercise = viewModel::toggleGuidedExercise,
                                    onAdjustGuidedDuration = viewModel::adjustGuidedExerciseDurations,
                                    onSetAllGuidedSelected = viewModel::setAllGuidedSelected,
                                    onApplyGuidedDurationToSelected = viewModel::applyGuidedDurationToSelected,
                                    onAddCustomGuidedExercise = viewModel::addCustomGuidedExercise,
                                    onUpdateCustomGuidedExercise = viewModel::updateCustomGuidedExercise,
                                    onDeleteCustomGuidedExercise = viewModel::deleteCustomGuidedExercise,
                                    onStartGuidedSession = {
                                        ensureNotificationPermission()
                                        viewModel.startGuidedSession { msg -> showInfoSnackbar(msg) }
                                    },
                                    onTogglePauseGuided = {
                                        viewModel.togglePauseGuided { msg -> showInfoSnackbar(msg) }
                                    },
                                    onSkipGuidedPhase = {
                                        viewModel.skipGuidedPhase { msg -> showInfoSnackbar(msg) }
                                    },
                                    onStopGuidedSession = {
                                        viewModel.stopGuidedSession(logIfProgressed = true) { msg ->
                                            showInfoSnackbar(msg)
                                        }
                                    },
                                    onSelectTimerPreset = viewModel::selectTimerPreset,
                                    onToggleTimer = { ensureNotificationPermission(); viewModel.toggleTimer() },
                                    onFinishTimer = {
                                        viewModel.finishTimerAndLog()
                                    },
                                    onResetTimer = viewModel::resetTimer,
                                    onQuickLogWorkout = { title, category, minutes, kcal, note ->
                                        viewModel.addWorkoutForDate(uiState.selectedDate, title, category, minutes, kcal, note)
                                    },
                                    onSaveWorkoutPlan = viewModel::saveWorkoutPlan,
                                    onLoadWorkoutPlan = viewModel::loadWorkoutPlan,
                                    onDeleteWorkoutPlan = viewModel::deleteWorkoutPlan,
                                    onEditWorkout = { activeSheet = ActiveSheet.WorkoutEditor(it) },
                                    onDeleteWorkout = { entry ->
                                        viewModel.deleteWorkoutEntry(entry)
                                        showUndoSnackbar("已删除运动「${entry.title}」")
                                    },
                                    onOpenGuidedPlayer = { showGuidedPlayer = true },
                                    onShowMessage = { msg -> showInfoSnackbar(msg) },
                                    listState = workoutListState
                                )

                                BottomTab.DIET -> DietScreen(
                                    uiState = uiState,
                                    onSelectDate = viewModel::selectDate,
                                    onOpenFoodSearch = { mealType ->
                                        activeSheet = ActiveSheet.FoodSearch(mealType, uiState.selectedDate)
                                    },
                                    onOpenAiEstimate = { mealType ->
                                        activeSheet = ActiveSheet.AiMealEstimate(mealType, uiState.selectedDate)
                                    },
                                    onAddCustomMeal = { mealType ->
                                        activeSheet = ActiveSheet.MealEditor(null, mealType, uiState.selectedDate)
                                    },
                                    onQuickAddFood = { mealType, name, calories, protein, carbs, fat ->
                                        val date = uiState.selectedDate
                                        viewModel.addMealForDate(date, mealType, name, calories, protein, carbs, fat) { ok ->
                                            showInfoSnackbar(if (ok) "已记录到 ${dietRecordDateLabel(date)} · ${mealType.label}" else "饮食记录保存失败，请重试")
                                        }
                                    },
                                    onAddMealCombo = { combo -> viewModel.addMealComboForDate(uiState.selectedDate, combo) { ok ->
                                        showInfoSnackbar(if (ok) "常用餐已添加" else "添加失败，请重试")
                                    } },
                                    onEditMeal = { activeSheet = ActiveSheet.MealEditor(it) },
                                    onDeleteMeal = { entry ->
                                        viewModel.deleteMealEntry(entry)
                                        showUndoSnackbar("已删除饮食「${entry.name}」")
                                    },
                                    onAdjustWater = { handleAdjustWater(uiState.selectedDate, it) },
                                    onOpenTrends = { navigateToTab(BottomTab.TRENDS) },
                                    listState = dietListState
                                )

                                BottomTab.TRENDS -> TrendsScreen(
                                    uiState = uiState,
                                    onAddWeight = { activeSheet = ActiveSheet.WeightEditor(null, uiState.todayLogDate) },
                                    onEditWeight = { activeSheet = ActiveSheet.WeightEditor(it) },
                                    onDeleteWeight = { entry ->
                                        val label = WeightConverter.formatWithUnit(entry.weightKg, uiState.weightUnit)
                                        viewModel.deleteWeightEntry(entry, label)
                                        showUndoSnackbar("已删除体重 $label")
                                    },
                                    listState = trendsListState
                                )

                                BottomTab.PROFILE -> ProfileScreen(
                                    uiState = uiState,
                                    onEditProfile = { activeSheet = ActiveSheet.ProfileEditor },
                                    onOpenBodyDossier = { showBodyDossierPage = true },
                                    onOpenMilestones = { showMilestonesPage = true },
                                    onOpenGoals = { activeSheet = ActiveSheet.GoalsSettings },
                                    onOpenReminders = { activeSheet = ActiveSheet.RemindersManager },
                                    onOpenSettings = { showSettingsPage = true },
                                    listState = profileListState
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        // Bottom overlay: split frosted capsule tab bar + circular AI button + toast
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            AnimatedVisibility(
                visible = !inSecondaryPage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 },
                exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                    slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.72f to QingLvColors.Background.copy(alpha = 0.08f),
                                1.0f to QingLvColors.Background.copy(alpha = 0.24f)
                            )
                        )
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FloatingCapsuleTabBar(
                        pagerState = pagerState,
                        hazeState = hazeState,
                        onSelectTab = ::navigateToTab,
                        modifier = Modifier.weight(1f)
                    )
                    FloatingAiCapsuleButton(
                        hazeState = hazeState,
                        onClick = {
                            activeSheet = ActiveSheet.GlobalAiQuickLog(uiState.selectedDate)
                        }
                    )
                }
            }

            val snackbarBottomPadding by animateDpAsState(
                targetValue = if (inSecondaryPage) 14.dp else 82.dp,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = 380f
                ),
                label = "snackbarBottomClearance"
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = snackbarBottomPadding)
            ) { data ->
                val isDark = QingLvColors.isDark
                val toastBg = if (isDark) Color(0xFFF4F1FC) else Color(0xFF1F1A30)
                val toastBorder = if (isDark) Color.White.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.16f)
                val toastTextColor = if (isDark) Color(0xFF1B172A) else Color.White
                val dotColor = if (isDark) QingLvColors.VioletPrimary else QingLvColors.LimeAccent
                val actionBg = if (isDark) QingLvColors.PlumHeroStart else QingLvColors.LimeAccent
                val actionTextColor = if (isDark) QingLvColors.LimeAccent else QingLvColors.InkOnLime

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .wrapContentWidth()
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(50),
                                ambientColor = Color.Black.copy(alpha = 0.14f),
                                spotColor = Color.Black.copy(alpha = 0.16f)
                            )
                            .clip(RoundedCornerShape(50))
                            .background(toastBg)
                            .border(1.dp, toastBorder, RoundedCornerShape(50))
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = data.visuals.message,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = toastTextColor,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        data.visuals.actionLabel?.let { actionLabel ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(actionBg)
                                    .bounceClickable(pressedScale = 0.94f) { data.performAction() }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = actionLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = actionTextColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-screen immersive guided workout player (covers tab bar and secondary pages)
        AnimatedVisibility(
            visible = showGuidedPlayer && uiState.guidedSession.isActive,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 14 },
            exit = fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 18 }
        ) {
            GuidedWorkoutPlayer(
                uiState = uiState,
                onMinimize = { showGuidedPlayer = false },
                onTogglePause = { viewModel.togglePauseGuided {} },
                onSkip = { viewModel.skipGuidedPhase {} },
                onStop = { viewModel.stopGuidedSession(logIfProgressed = true) {} }
            )
        }
    }


    if (!privacyLocked) {
        if (showWebDavSync) {
            WebDavSyncSheet(
                onExportJson = { viewModel.exportBackupJson() },
                onDownloadedJson = { json ->
                    showWebDavSync = false
                    previewImport(json)
                },
                onConfigUpdated = { webDavVersion++ },
                onInfoMessage = { showInfoSnackbar(it) },
                onDismiss = { showWebDavSync = false }
            )
        }
        QingLvSheetHost(
            uiState = uiState,
            activeSheet = activeSheet,
            onActiveSheetChange = { activeSheet = it },
            viewModel = viewModel,
            context = context,
            onAdjustWater = { date, delta, allowUndo -> handleAdjustWater(date, delta, allowUndo) },
            onEnsureNotificationPermission = { ensureNotificationPermission() },
            onShowMessage = { showInfoSnackbar(it) },
            onOpenAiSettings = { showAiSettingsPage = true }
        )
    }
}
