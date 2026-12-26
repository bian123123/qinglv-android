package com.qinglv.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qinglv.health.data.AppUpdater
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.HealthViewModel
import com.qinglv.health.ui.components.ActiveSheet
import com.qinglv.health.ui.components.AddMealSheet
import com.qinglv.health.ui.components.AddWeightSheet
import com.qinglv.health.ui.components.AddWorkoutSheet
import com.qinglv.health.ui.components.AmbientBlurBackground
import com.qinglv.health.ui.components.AppUpdateSheet
import com.qinglv.health.ui.components.GoalsSettingsSheet
import com.qinglv.health.ui.components.QuickAddHubSheet
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.screens.DietScreen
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            QingLvTheme {
                QingLvApp()
            }
        }
    }
}

private enum class BottomTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("今日", Icons.Rounded.Home, Icons.Outlined.Home),
    WORKOUT("运动", Icons.AutoMirrored.Rounded.DirectionsRun, Icons.AutoMirrored.Outlined.DirectionsRun),
    DIET("饮食", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    TRENDS("记录", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
}

@Composable
private fun QingLvApp(viewModel: HealthViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(BottomTab.TODAY) }
    var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }

    LaunchedEffect(Unit) {
        viewModel.checkForUpdate(silent = true)
    }

    fun showUndoSnackbar(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "撤销",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoLastDelete()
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

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }
                }.isSuccess
                showInfoSnackbar(if (ok) "数据备份已导出" else "导出失败，请重试")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (json != null) {
                    viewModel.importBackupJson(json) { ok ->
                        showInfoSnackbar(if (ok) "数据已成功恢复" else "备份文件格式无效")
                    }
                } else {
                    showInfoSnackbar("无法读取备份文件")
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Soft Gaussian-blurred pastel ambient background
        AmbientBlurBackground()

        // Full-bleed scrolling screen content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            AnimatedVisibility(
                visible = uiState.timerIsRunning && currentTab != BottomTab.WORKOUT,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { -it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 }
            ) {
                val mins = uiState.timerElapsedSeconds / 60
                val secs = uiState.timerElapsedSeconds % 60
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.PlumHeroStart)
                        .bounceClickable(pressedScale = 0.97f) { currentTab = BottomTab.WORKOUT }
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
                            text = "${uiState.activeTimerPreset.title} · 计时中",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.LimeAccent
                    )
                }
            }

            // Smooth animated tab transitions
            AnimatedContent(
                targetState = currentTab,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val slideOffset: (Int) -> Int = { width -> if (forward) width / 12 else -width / 12 }
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing), slideOffset))
                        .togetherWith(
                            fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -slideOffset(it) }
                        )
                },
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    BottomTab.TODAY -> TodayScreen(
                        uiState = uiState,
                        onSelectDate = viewModel::selectDate,
                        onPreviousWeek = viewModel::previousWeek,
                        onNextWeek = viewModel::nextWeek,
                        onJumpToToday = viewModel::jumpToToday,
                        onOpenQuickAdd = { activeSheet = ActiveSheet.QuickHub },
                        onOpenGoals = { activeSheet = ActiveSheet.GoalsSettings },
                        onAddWaterCup = { viewModel.adjustWater(1) },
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
                        onAddCustomWorkout = { activeSheet = ActiveSheet.WorkoutEditor(null) },
                        onSelectTimerPreset = viewModel::selectTimerPreset,
                        onToggleTimer = viewModel::toggleTimer,
                        onFinishTimer = {
                            viewModel.finishTimerAndLog()
                            showInfoSnackbar("计时运动已自动记录")
                        },
                        onResetTimer = viewModel::resetTimer,
                        onQuickLogWorkout = viewModel::addWorkout,
                        onEditWorkout = { activeSheet = ActiveSheet.WorkoutEditor(it) },
                        onDeleteWorkout = { entry ->
                            viewModel.deleteWorkoutEntry(entry)
                            showUndoSnackbar("已删除运动「${entry.title}」")
                        }
                    )

                    BottomTab.DIET -> DietScreen(
                        uiState = uiState,
                        onAddCustomMeal = { activeSheet = ActiveSheet.MealEditor(null) },
                        onQuickAddFood = viewModel::addMeal,
                        onEditMeal = { activeSheet = ActiveSheet.MealEditor(it) },
                        onDeleteMeal = { entry ->
                            viewModel.deleteMealEntry(entry)
                            showUndoSnackbar("已删除饮食「${entry.name}」")
                        },
                        onAdjustWater = viewModel::adjustWater
                    )

                    BottomTab.TRENDS -> TrendsScreen(
                        uiState = uiState,
                        onToggleWeightUnit = viewModel::toggleWeightUnit,
                        onAddWeight = { activeSheet = ActiveSheet.WeightEditor(null) },
                        onEditWeight = { activeSheet = ActiveSheet.WeightEditor(it) },
                        onDeleteWeight = { entry ->
                            val label = WeightConverter.formatWithUnit(entry.weightKg, uiState.weightUnit)
                            viewModel.deleteWeightEntry(entry, label)
                            showUndoSnackbar("已删除体重 $label")
                        }
                    )
                }
            }
        }

        // Bottom safe-area gradient fade-out scrim + Snackbar + floating frosted capsule tab bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to QingLvColors.Background.copy(alpha = 0f),
                        0.36f to QingLvColors.Background.copy(alpha = 0.72f),
                        0.72f to QingLvColors.Background.copy(alpha = 0.94f),
                        1.0f to QingLvColors.Background
                    )
                )
                .navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 8.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = QingLvColors.PlumHeroStart,
                    contentColor = Color.White,
                    actionColor = QingLvColors.LimeAccent
                )
            }

            FloatingCapsuleTabBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it }
            )
        }
    }

    when (val sheet = activeSheet) {
        is ActiveSheet.QuickHub -> QuickAddHubSheet(
            onDismiss = { activeSheet = ActiveSheet.None },
            onSelectWeight = { activeSheet = ActiveSheet.WeightEditor(null) },
            onSelectWorkout = { activeSheet = ActiveSheet.WorkoutEditor(null) },
            onSelectMeal = { activeSheet = ActiveSheet.MealEditor(null) },
            onAddWaterCup = { viewModel.adjustWater(1) }
        )

        is ActiveSheet.WeightEditor -> AddWeightSheet(
            editing = sheet.editing,
            initialWeightKg = uiState.latestWeightKg,
            weightUnit = uiState.weightUnit,
            onToggleUnit = viewModel::toggleWeightUnit,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { weightKg, note ->
                val editing = sheet.editing
                if (editing != null) {
                    viewModel.updateWeight(editing.id, weightKg, note)
                } else {
                    viewModel.addWeight(weightKg, note)
                }
            }
        )

        is ActiveSheet.WorkoutEditor -> AddWorkoutSheet(
            editing = sheet.editing,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { title, category, mins, kcal, note ->
                val editing = sheet.editing
                if (editing != null) {
                    viewModel.updateWorkout(editing.id, title, category, mins, kcal, note)
                } else {
                    viewModel.addWorkout(title, category, mins, kcal, note)
                }
            }
        )

        is ActiveSheet.MealEditor -> AddMealSheet(
            editing = sheet.editing,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = { mealType, name, calories, p, c, f ->
                val editing = sheet.editing
                if (editing != null) {
                    viewModel.updateMeal(editing.id, mealType, name, calories, p, c, f)
                } else {
                    viewModel.addMeal(mealType, name, calories, p, c, f)
                }
            }
        )

        is ActiveSheet.GoalsSettings -> GoalsSettingsSheet(
            currentGoals = uiState.goals,
            updateState = uiState.updateState,
            onDismiss = { activeSheet = ActiveSheet.None },
            onSave = viewModel::updateGoals,
            onExportBackup = {
                activeSheet = ActiveSheet.None
                val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                exportLauncher.launch("qinglv-backup-$stamp.json")
            },
            onImportBackup = {
                activeSheet = ActiveSheet.None
                importLauncher.launch(arrayOf("application/json", "*/*"))
            },
            onCheckUpdate = {
                viewModel.checkForUpdate(silent = false) { msg ->
                    activeSheet = ActiveSheet.None
                    showInfoSnackbar(msg)
                }
            }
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

@Composable
private fun FloatingCapsuleTabBar(
    currentTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit
) {
    val tabs = BottomTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = QingLvColors.GlassCapsuleBg,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    QingLvColors.CardHairline
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "capsuleIndicatorOffset"
            )

            // Silky spring-gliding active pill (no gray flash!)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(QingLvColors.VioletSoft)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = tab == currentTab
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "tabContentColor"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.58f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tabIconScale"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .bounceClickable(pressedScale = 0.90f) { onSelectTab(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
