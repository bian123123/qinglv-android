package com.qinglv.health

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import com.qinglv.health.data.PrivacySettings
import androidx.fragment.app.FragmentActivity
import androidx.activity.viewModels
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import com.qinglv.health.ui.components.LocalHapticsEnabled
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.qinglv.health.data.AppUpdater
import com.qinglv.health.data.BackupPreview
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.data.EncryptedBackup
import com.qinglv.health.widget.QingLvWidgetProvider
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.GuidedPhase
import com.qinglv.health.ui.HealthViewModel
import com.qinglv.health.ui.components.ActiveSheet
import com.qinglv.health.ui.components.AddMealSheet
import com.qinglv.health.ui.components.AddWeightSheet
import com.qinglv.health.ui.components.AddWorkoutSheet
import com.qinglv.health.ui.components.AiMealEstimateSheet
import com.qinglv.health.ui.components.AmbientBlurBackground
import com.qinglv.health.ui.components.AppUpdateSheet
import com.qinglv.health.ui.components.DailyStatusSheet
import com.qinglv.health.ui.components.DeepSeekSettingsDialog
import com.qinglv.health.ui.components.EnhancedFoodLibrarySheet
import com.qinglv.health.ui.components.BackupPasswordDialog
import com.qinglv.health.ui.components.LocalCharacterGender
import com.qinglv.health.ui.components.LocalPrivacyScreenLocked
import com.qinglv.health.ui.components.PrivacyGate
import com.qinglv.health.ui.components.PrivacySettingsDialog
import com.qinglv.health.ui.components.GoalsSettingsSheet
import com.qinglv.health.ui.components.ProfileEditSheet
import com.qinglv.health.ui.components.QuickAddHubSheet
import com.qinglv.health.ui.components.RemindersSheet
import com.qinglv.health.ui.components.WaterDrinkCelebrationDialog
import com.qinglv.health.ui.components.WaterDrinkEvent
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.defaultMealTypeForNow
import com.qinglv.health.ui.components.dietRecordDateLabel
import com.qinglv.health.ui.screens.AiSettingsScreen
import com.qinglv.health.ui.screens.DietScreen
import com.qinglv.health.ui.screens.OnboardingScreen
import com.qinglv.health.ui.screens.ProfileScreen
import com.qinglv.health.ui.screens.SettingsScreen
import com.qinglv.health.ui.screens.TodayScreen
import com.qinglv.health.ui.screens.TrendsScreen
import com.qinglv.health.ui.screens.WorkoutScreen
import com.qinglv.health.ui.theme.QingLvColors
import com.qinglv.health.ui.theme.QingLvTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : FragmentActivity() {
    private val healthViewModel: HealthViewModel by viewModels()
    private var widgetAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (PrivacySettings.isEnabled(this)) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        widgetAction = intent.getStringExtra(QingLvWidgetProvider.EXTRA_ACTION)
            ?.takeIf { it == QingLvWidgetProvider.ACTION_QUICK_ADD || it == QingLvWidgetProvider.ACTION_WEIGHT }
        intent.removeExtra(QingLvWidgetProvider.EXTRA_ACTION)
        enableEdgeToEdge()
        setContent {
            QingLvRoot(activity = this, viewModel = healthViewModel, widgetAction = widgetAction,
                onWidgetActionConsumed = { widgetAction = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetAction = intent.getStringExtra(QingLvWidgetProvider.EXTRA_ACTION)
            ?.takeIf { it == QingLvWidgetProvider.ACTION_QUICK_ADD || it == QingLvWidgetProvider.ACTION_WEIGHT }
        intent.removeExtra(QingLvWidgetProvider.EXTRA_ACTION)
        healthViewModel.refreshCurrentData()
    }

    override fun onResume() {
        super.onResume()
        healthViewModel.refreshCurrentData()
    }
}

private enum class BottomTab(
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
private fun QingLvRoot(
    activity: FragmentActivity,
    viewModel: HealthViewModel,
    widgetAction: String?,
    onWidgetActionConsumed: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val useDark = when (uiState.goals.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    // Sync system status & navigation bar icon colors dynamically with Light/Dark theme
    DisposableEffect(useDark) {
        val style = if (useDark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }

    QingLvTheme(
        themeMode = uiState.goals.themeMode,
        hapticsEnabled = uiState.goals.hapticsEnabled
    ) {
      PrivacyGate(activity = activity) {
        if (!uiState.isLoaded) {
            Box(modifier = Modifier.fillMaxSize()) {
                AmbientBlurBackground()
            }
        } else if (!uiState.goals.onboardingDone) {
            OnboardingScreen(
                onComplete = { goals, initialWeightKg ->
                    viewModel.completeOnboarding(goals, initialWeightKg)
                }
            )
        } else {
            CompositionLocalProvider(LocalCharacterGender provides uiState.goals.gender) {
                QingLvMainContent(
                    viewModel = viewModel,
                    widgetAction = widgetAction,
                    onWidgetActionConsumed = onWidgetActionConsumed
                )
            }
        }
      }
    }
}

@Composable
private fun QingLvMainContent(
    viewModel: HealthViewModel,
    widgetAction: String?,
    onWidgetActionConsumed: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val privacyLocked = LocalPrivacyScreenLocked.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val pagerState = rememberPagerState(
        initialPage = BottomTab.TODAY.ordinal,
        pageCount = { BottomTab.entries.size }
    )
    val currentTab = BottomTab.entries[pagerState.currentPage]
    val hazeState = remember { HazeState() }
    var showSettingsPage by remember { mutableStateOf(false) }
    var showAiSettingsPage by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }
    var showPrivacySettings by remember { mutableStateOf(false) }
    var deepSeekKeyVersion by remember { mutableIntStateOf(0) }
    var showBackupChoice by remember { mutableStateOf(false) }
    var showExportPassword by remember { mutableStateOf(false) }
    var pendingEncryptedImport by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Pair<String, BackupPreview>?>(null) }
    var exportPayload by remember { mutableStateOf<String?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var backupError by remember { mutableStateOf<String?>(null) }
    var waterCelebration by remember { mutableStateOf<WaterDrinkEvent?>(null) }

    fun handleAdjustWater(date: LocalDate, delta: Int, allowUndo: Boolean = false) {
        val currentCups = if (date == uiState.selectedDate) uiState.dayWaterCups else 0
        viewModel.adjustWaterForDate(date, delta)
        if (delta > 0) {
            waterCelebration = WaterDrinkEvent(
                newCups = (currentCups + delta).coerceAtMost(30),
                targetCups = uiState.goals.dailyWaterCupsTarget.coerceAtLeast(1),
                undoDate = date.takeIf { allowUndo }
            )
        }
    }

    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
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

    val inSecondaryPage = showSettingsPage || showAiSettingsPage
    BackHandler(enabled = inSecondaryPage) {
        if (showAiSettingsPage) showAiSettingsPage = false
        else showSettingsPage = false
    }

    LaunchedEffect(widgetAction, uiState.selectedDate, privacyLocked) {
        if (privacyLocked || widgetAction == null) return@LaunchedEffect
        if (uiState.selectedDate != LocalDate.now()) {
            viewModel.jumpToToday()
            return@LaunchedEffect
        }
        when (widgetAction) {
            QingLvWidgetProvider.ACTION_QUICK_ADD -> {
                showAiSettingsPage = false
                showSettingsPage = false
                viewModel.jumpToToday(); navigateToTab(BottomTab.TODAY); activeSheet = ActiveSheet.QuickHub(LocalDate.now())
                onWidgetActionConsumed()
            }
            QingLvWidgetProvider.ACTION_WEIGHT -> {
                showAiSettingsPage = false
                showSettingsPage = false
                viewModel.jumpToToday(); navigateToTab(BottomTab.TODAY); activeSheet = ActiveSheet.WeightEditor(null, LocalDate.now())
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
    waterCelebration?.let { event ->
        WaterDrinkCelebrationDialog(
            event = event,
            onDismiss = {
                waterCelebration = null
                event.undoDate?.let { date ->
                    showUndoSnackbar("饮水 +1 杯") { viewModel.adjustWaterForDate(date, -1) }
                }
            }
        )
    }
    if (showPrivacySettings) PrivacySettingsDialog(onDismiss = { showPrivacySettings = false })
    if (showBackupChoice) com.qinglv.health.ui.components.QingLvDialog(
        onDismissRequest = { if (!backupBusy) showBackupChoice = false },
        title = "选择备份方式",
        confirmText = "加密备份",
        confirmEnabled = !backupBusy,
        onConfirm = {
            showBackupChoice = false; backupError = null; showExportPassword = true
        },
        dismissText = "普通备份",
        dismissEnabled = !backupBusy,
        onDismissAction = { prepareExport() }
    ) {
        Text(
            "备份包含体重、饮食及其他健康信息。普通备份可直接阅读；加密备份需要密码才能恢复，请妥善保管密码。",
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = QingLvColors.InkSecondary
        )
    }
    if (showExportPassword) BackupPasswordDialog(
        isExport = true, error = backupError, busy = backupBusy,
        onConfirm = { prepareExport(it) },
        onDismiss = { if (!backupBusy) { showExportPassword = false; backupError = null } }
    )
    pendingEncryptedImport?.let { encrypted ->
        BackupPasswordDialog(
            isExport = false, error = backupError, busy = backupBusy,
            onDismiss = { if (!backupBusy) { pendingEncryptedImport = null; backupError = null } },
            onConfirm = { password ->
                if (!backupBusy) {
                    backupBusy = true
                    backupError = null
                    scope.launch {
                        val decrypted = withContext(Dispatchers.IO) {
                            runCatching {
                                val chars = password.toCharArray()
                                try { EncryptedBackup.decrypt(encrypted, chars) }
                                finally { chars.fill('\u0000') }
                            }
                        }
                        backupBusy = false
                        decrypted.onSuccess {
                            pendingEncryptedImport = null
                            previewImport(it)
                        }.onFailure { backupError = "密码错误或备份损坏，现有数据未修改" }
                    }
                }
            }
        )
    }
    pendingImport?.let { (json, preview) ->
        com.qinglv.health.ui.components.QingLvDialog(
            onDismissRequest = { if (!backupBusy) pendingImport = null },
            title = "确认恢复健康记录？",
            confirmText = if (backupBusy) "恢复中…" else "确认恢复",
            confirmEnabled = !backupBusy,
            dismissText = "取消",
            dismissEnabled = !backupBusy,
            onConfirm = {
                if (uiState.guidedSession.isActive || uiState.timerHasSession) {
                    showInfoSnackbar("请先结束当前运动，再恢复数据")
                } else {
                    backupBusy = true
                    viewModel.importBackupJson(json) { ok ->
                        backupBusy = false
                        pendingImport = null
                        showInfoSnackbar(if (ok) "数据已成功恢复" else "恢复失败，未覆盖原数据")
                    }
                }
            }
        ) {
            Text(
                preview.summary + "\n\n恢复会替换此备份包含的记录类型。恢复前会自动保留现有数据的本地快照。",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = QingLvColors.InkSecondary
            )
        }
    }

    }
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        ) {
            AmbientBlurBackground()

            val secondaryPageLevel = when {
                showAiSettingsPage -> 2
                showSettingsPage -> 1
                else -> 0
            }
            AnimatedContent(
                targetState = secondaryPageLevel,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                transitionSpec = {
                    if (targetState > initialState) {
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
            ) { pageLevel ->
                if (pageLevel == 2) {
                    AiSettingsScreen(
                        onBack = { showAiSettingsPage = false },
                        onConfigChanged = { msg ->
                            deepSeekKeyVersion++
                            showInfoSnackbar(msg)
                        }
                    )
                } else if (pageLevel == 1) {
                    SettingsScreen(
                        uiState = uiState,
                        onBack = { showSettingsPage = false },
                        onToggleHaptics = viewModel::updateHapticsEnabled,
                        onSelectThemeMode = viewModel::updateThemeMode,
                        onSelectWeightUnit = { unit ->
                            if (unit != uiState.weightUnit) {
                                viewModel.updateGoals(uiState.goals.copy(weightUnit = unit))
                            }
                        },
                        deepSeekKeyVersion = deepSeekKeyVersion,
                        onOpenDeepSeek = { showAiSettingsPage = true },
                        onOpenPrivacy = { showPrivacySettings = true },
                        onOpenReminders = { activeSheet = ActiveSheet.RemindersManager },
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
                        }
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Floating live timer banner when either guided session or stopwatch is running on another tab
                        AnimatedVisibility(
                            visible = uiState.anyTimerRunning && currentTab != BottomTab.WORKOUT,
                            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { -it / 2 },
                            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 }
                        ) {
                            val guided = uiState.guidedSession
                            val bannerTitle = if (guided.isActive) {
                                val phaseLabel = if (guided.phase == GuidedPhase.WORK) {
                                    guided.currentExercise?.title ?: "跟练中"
                                } else {
                                    "组间休息"
                                }
                                "跟练 · $phaseLabel"
                            } else {
                                "${uiState.activeTimerPreset.title} · 计时中"
                            }
                            val bannerTime = if (guided.isActive) {
                                "${guided.remainingSeconds}s"
                            } else {
                                String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    uiState.timerElapsedSeconds / 60,
                                    uiState.timerElapsedSeconds % 60
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(QingLvColors.PlumHeroStart)
                                    .bounceClickable(pressedScale = 0.97f) { navigateToTab(BottomTab.WORKOUT) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = QingLvColors.LimeAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = bannerTitle,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = bannerTime,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QingLvColors.LimeAccent
                                )
                            }
                        }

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
                                    onAddMeal = { activeSheet = ActiveSheet.FoodSearch(defaultMealTypeForNow(), uiState.selectedDate) },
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
                                    }
                                )

                                BottomTab.WORKOUT -> WorkoutScreen(
                                    uiState = uiState,
                                    onAddCustomWorkout = { activeSheet = ActiveSheet.WorkoutEditor(null, uiState.selectedDate) },
                                    onToggleGuidedExercise = viewModel::toggleGuidedExercise,
                                    onAdjustGuidedDuration = viewModel::adjustGuidedExerciseDurations,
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
                                    }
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
                                    onAdjustWater = { handleAdjustWater(uiState.selectedDate, it) }
                                )

                                BottomTab.TRENDS -> TrendsScreen(
                                    uiState = uiState,
                                    onAddWeight = { activeSheet = ActiveSheet.WeightEditor(null, LocalDate.now()) },
                                    onEditWeight = { activeSheet = ActiveSheet.WeightEditor(it) },
                                    onDeleteWeight = { entry ->
                                        val label = WeightConverter.formatWithUnit(entry.weightKg, uiState.weightUnit)
                                        viewModel.deleteWeightEntry(entry, label)
                                        showUndoSnackbar("已删除体重 $label")
                                    }
                                )

                                BottomTab.PROFILE -> ProfileScreen(
                                    uiState = uiState,
                                    onEditProfile = { activeSheet = ActiveSheet.ProfileEditor },
                                    onOpenGoals = { activeSheet = ActiveSheet.GoalsSettings },
                                    onOpenReminders = { activeSheet = ActiveSheet.RemindersManager },
                                    onOpenSettings = { showSettingsPage = true }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom overlay: floating Gaussian-blurred capsule tab bar + smooth content-wrapped toast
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
                Box(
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
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FloatingCapsuleTabBar(
                        pagerState = pagerState,
                        hazeState = hazeState,
                        onSelectTab = ::navigateToTab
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
    }

    if (!privacyLocked) {
    when (val sheet = activeSheet) {
        is ActiveSheet.QuickHub -> QuickAddHubSheet(
            onDismiss = { activeSheet = ActiveSheet.None },
            recordDate = sheet.recordDate,
            onSelectWeight = { activeSheet = ActiveSheet.WeightEditor(null, sheet.recordDate) },
            onSelectWorkout = { activeSheet = ActiveSheet.WorkoutEditor(null, sheet.recordDate) },
            onSelectFoodSearch = { activeSheet = ActiveSheet.FoodSearch(defaultMealTypeForNow(), sheet.recordDate) },
            onSelectDailyStatus = { activeSheet = ActiveSheet.DailyStatusEditor(sheet.recordDate) },
            onAddWaterCup = { handleAdjustWater(sheet.recordDate, 1) }
        )

        is ActiveSheet.WeightEditor -> AddWeightSheet(
            editing = sheet.editing,
            recordDate = sheet.editing?.let { LocalDate.parse(it.date) } ?: sheet.dateOverride ?: uiState.selectedDate,
            initialWeightKg = if (sheet.dateOverride != null)
                uiState.allWeights.lastOrNull { it.date <= sheet.dateOverride.toString() }?.weightKg
                else uiState.latestWeightKg,
            weightUnit = uiState.weightUnit,
            onToggleUnit = viewModel::toggleWeightUnit,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { weightKg, note ->
                val editing = sheet.editing
                if (editing != null) {
                    viewModel.updateWeight(editing.id, weightKg, note)
                } else {
                    viewModel.addWeight(weightKg, note, sheet.dateOverride ?: uiState.selectedDate)
                }
            }
        )

        is ActiveSheet.WorkoutEditor -> AddWorkoutSheet(
            editing = sheet.editing,
            recordDate = sheet.editing?.let { LocalDate.parse(it.date) } ?: sheet.recordDate,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { title, category, mins, kcal, note ->
                val editing = sheet.editing
                if (editing != null) {
                    viewModel.updateWorkout(editing.id, title, category, mins, kcal, note)
                } else {
                    viewModel.addWorkoutForDate(sheet.recordDate, title, category, mins, kcal, note)
                }
            }
        )

        is ActiveSheet.MealEditor -> AddMealSheet(
            editing = sheet.editing,
            recordDate = sheet.editing?.let { LocalDate.parse(it.date) } ?: sheet.recordDate,
            initialMealType = sheet.initialMealType,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { mealType, name, calories, p, c, f ->
                val editing = sheet.editing
                if (editing != null) {
                    viewModel.updateMeal(editing.id, mealType, name, calories, p, c, f)
                } else {
                    viewModel.addMealForDate(sheet.recordDate, mealType, name, calories, p, c, f) { ok ->
                        showInfoSnackbar(if (ok) "饮食记录已保存" else "保存失败，请重试")
                    }
                }
            }
        )

        is ActiveSheet.FoodSearch -> EnhancedFoodLibrarySheet(
            initialMealType = sheet.initialMealType,
            recordDate = sheet.recordDate,
            favoriteFoods = uiState.favoriteFoods,
            onToggleFavorite = viewModel::toggleFavoriteFood,
            onAddMeal = { mealType, name, calories, protein, carbs, fat ->
                viewModel.addMealForDate(sheet.recordDate, mealType, name, calories, protein, carbs, fat) { ok ->
                    showInfoSnackbar(if (ok) "已记录到 ${dietRecordDateLabel(sheet.recordDate)} · ${mealType.label}" else "保存失败，请重试")
                }
            },
            onSwitchToCustom = { mealType ->
                activeSheet = ActiveSheet.MealEditor(null, mealType, sheet.recordDate)
            },
            onDismiss = { activeSheet = ActiveSheet.None }
        )

        is ActiveSheet.AiMealEstimate -> AiMealEstimateSheet(
            initialMealType = sheet.initialMealType,
            recordDate = sheet.recordDate,
            onAddMeal = { mealType, name, calories, protein, carbs, fat ->
                viewModel.addMealForDate(sheet.recordDate, mealType, name, calories, protein, carbs, fat) { ok ->
                    showInfoSnackbar(if (ok) "已记录到 ${dietRecordDateLabel(sheet.recordDate)} · ${mealType.label}" else "保存失败，请重试")
                }
            },
            onOpenSettings = {
                activeSheet = ActiveSheet.None
                showAiSettingsPage = true
            },
            onDismiss = { activeSheet = ActiveSheet.None }
        )

        is ActiveSheet.DailyStatusEditor -> DailyStatusSheet(
            currentStatus = if (uiState.dayStatus.date == sheet.recordDate.toString()) uiState.dayStatus
                else uiState.allDailyStatuses.firstOrNull { it.date == sheet.recordDate.toString() }
                    ?: DailyStatus(date = sheet.recordDate.toString()),
            gender = uiState.goals.gender,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { bodyFat, waist, sleep, tags, note ->
                viewModel.saveDailyStatusForDate(sheet.recordDate, bodyFat, waist, sleep, tags, note)
            }
        )

        is ActiveSheet.RemindersManager -> RemindersSheet(
            reminders = uiState.reminders,
            onUpdateReminder = viewModel::updateReminder,
            onRequestPermissionIfNeeded = ::ensureNotificationPermission,
            onSendTestNotification = {
                viewModel.sendTestReminderNotification()
                showInfoSnackbar("已发送测试提醒通知")
            },
            onDismiss = { activeSheet = ActiveSheet.None }
        )

        is ActiveSheet.ProfileEditor -> ProfileEditSheet(
            currentGoals = uiState.goals,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { avatarId, nickname ->
                viewModel.updateGoals(uiState.goals.copy(avatarId = avatarId, nickname = nickname))
                showInfoSnackbar("头像与昵称已更新")
            }
        )

        is ActiveSheet.GoalsSettings -> GoalsSettingsSheet(
            currentGoals = uiState.goals,
            latestWeightKg = uiState.latestWeightKg,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = viewModel::updateGoals
        )

        is ActiveSheet.None -> Unit
    }

    AppUpdateSheet(
        updateState = uiState.updateState,
        onStartDownload = { info ->
            activeSheet = ActiveSheet.None
            viewModel.startDownloadAndInstall(info)
        },
        onRetryInstall = viewModel::retryInstall,
        onOpenInBrowser = { url -> AppUpdater.openInBrowser(context, url) },
        onDismiss = viewModel::dismissUpdateDialog
    )
    }
}

@Composable
private fun FloatingCapsuleTabBar(
    pagerState: PagerState,
    hazeState: HazeState,
    onSelectTab: (BottomTab) -> Unit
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
        modifier = Modifier
            .fillMaxWidth()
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
