package com.qinglv.health

import android.content.Context
import androidx.compose.runtime.Composable
import com.qinglv.health.data.AppUpdater
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.HealthViewModel
import com.qinglv.health.ui.components.ActiveSheet
import com.qinglv.health.ui.components.AddMealSheet
import com.qinglv.health.ui.components.AddWeightSheet
import com.qinglv.health.ui.components.AddWorkoutSheet
import com.qinglv.health.ui.components.AiMealEstimateSheet
import com.qinglv.health.ui.components.AiWorkoutEstimateSheet
import com.qinglv.health.ui.components.AiWorkoutPlanSheet
import com.qinglv.health.ui.components.AppUpdateSheet
import com.qinglv.health.ui.components.DailyStatusSheet
import com.qinglv.health.ui.components.EnhancedFoodLibrarySheet
import com.qinglv.health.ui.components.GoalsSettingsSheet
import com.qinglv.health.ui.components.ProfileEditSheet
import com.qinglv.health.ui.components.QuickAddHubSheet
import com.qinglv.health.ui.components.RemindersSheet
import com.qinglv.health.ui.components.defaultMealTypeForNow
import com.qinglv.health.ui.components.dietRecordDateLabel
import java.time.LocalDate

@Composable
internal fun QingLvSheetHost(
    uiState: HealthUiState,
    activeSheet: ActiveSheet,
    onActiveSheetChange: (ActiveSheet) -> Unit,
    viewModel: HealthViewModel,
    context: Context,
    onAdjustWater: (LocalDate, Int, Boolean) -> Unit,
    onEnsureNotificationPermission: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenAiSettings: () -> Unit
) {
    when (val sheet = activeSheet) {
        is ActiveSheet.QuickHub -> QuickAddHubSheet(
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
            recordDate = sheet.recordDate,
            waterCupMl = uiState.goals.waterCupMl,
            onSelectWeight = { onActiveSheetChange(ActiveSheet.WeightEditor(null, sheet.recordDate)) },
            onSelectWorkout = { onActiveSheetChange(ActiveSheet.WorkoutEditor(null, sheet.recordDate)) },
            onSelectFoodSearch = {
                onActiveSheetChange(
                    ActiveSheet.FoodSearch(defaultMealTypeForNow(uiState.goals.defaultMealMode), sheet.recordDate)
                )
            },
            onSelectDailyStatus = { onActiveSheetChange(ActiveSheet.DailyStatusEditor(sheet.recordDate)) },
            onAddWaterCup = { onAdjustWater(sheet.recordDate, 1, false) }
        )

        is ActiveSheet.WeightEditor -> AddWeightSheet(
            editing = sheet.editing,
            recordDate = sheet.editing?.let { LocalDate.parse(it.date) } ?: sheet.dateOverride ?: uiState.selectedDate,
            initialWeightKg = if (sheet.dateOverride != null)
                uiState.allWeights.lastOrNull { it.date <= sheet.dateOverride.toString() }?.weightKg
                else uiState.latestWeightKg,
            weightUnit = uiState.weightUnit,
            defaultNote = uiState.goals.weightDefaultNote,
            onToggleUnit = viewModel::toggleWeightUnit,
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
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
            initialCategory = uiState.goals.defaultWorkoutCategory,
            initialMinutes = uiState.goals.defaultWorkoutMinutes,
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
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
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
            onSave = { mealType, name, calories, p, c, f ->
                val editing = sheet.editing
                if (editing != null) {
                    viewModel.updateMeal(editing.id, mealType, name, calories, p, c, f)
                } else {
                    viewModel.addMealForDate(sheet.recordDate, mealType, name, calories, p, c, f) { ok ->
                        onShowMessage(if (ok) "饮食记录已保存" else "保存失败，请重试")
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
                    onShowMessage(if (ok) "已记录到 ${dietRecordDateLabel(sheet.recordDate)} · ${mealType.label}" else "保存失败，请重试")
                }
            },
            onSwitchToCustom = { mealType ->
                onActiveSheetChange(ActiveSheet.MealEditor(null, mealType, sheet.recordDate))
            },
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
        )

        is ActiveSheet.AiMealEstimate -> AiMealEstimateSheet(
            initialMealType = sheet.initialMealType,
            recordDate = sheet.recordDate,
            onAddMeal = { mealType, name, calories, protein, carbs, fat ->
                viewModel.addMealForDate(sheet.recordDate, mealType, name, calories, protein, carbs, fat) { ok ->
                    onShowMessage(if (ok) "已记录到 ${dietRecordDateLabel(sheet.recordDate)} · ${mealType.label}" else "保存失败，请重试")
                }
            },
            onOpenSettings = {
                onActiveSheetChange(ActiveSheet.None)
                onOpenAiSettings()
            },
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
        )

        is ActiveSheet.AiWorkoutPlan -> AiWorkoutPlanSheet(
            uiState = uiState,
            onApplyPlan = { items, savePlanName, startNow ->
                viewModel.applyAiGuidedPlan(items, savePlanName)
                if (startNow) {
                    onEnsureNotificationPermission()
                    viewModel.startGuidedSession { msg -> onShowMessage(msg) }
                } else {
                    onShowMessage("已将 AI 推荐方案应用到动作清单")
                }
            },
            onOpenSettings = {
                onActiveSheetChange(ActiveSheet.None)
                onOpenAiSettings()
            },
            onDismiss = { onActiveSheetChange(ActiveSheet.None) }
        )

        is ActiveSheet.AiWorkoutEstimate -> AiWorkoutEstimateSheet(
            recordDate = sheet.recordDate,
            userWeightKg = uiState.latestWeightKg,
            onAddWorkout = { title, category, minutes, calories, note ->
                viewModel.addWorkoutForDate(sheet.recordDate, title, category, minutes, calories, note)
                onShowMessage("已记录「$title」· $calories 千卡")
            },
            onOpenSettings = {
                onActiveSheetChange(ActiveSheet.None)
                onOpenAiSettings()
            },
            onDismiss = { onActiveSheetChange(ActiveSheet.None) }
        )

        is ActiveSheet.GlobalAiQuickLog -> com.qinglv.health.ui.components.GlobalAiQuickLogSheet(
            defaultDate = sheet.recordDate,
            userWeightKg = uiState.latestWeightKg,
            weightUnit = uiState.weightUnit,
            defaultMealMode = uiState.goals.defaultMealMode,
            waterCupMl = uiState.goals.waterCupMl,
            onCommitTasks = { tasks ->
                tasks.forEach { task ->
                    when (task) {
                        is com.qinglv.health.data.AiQuickLogTask.Meal -> viewModel.addMealForDate(
                            date = task.date,
                            mealType = task.mealType,
                            name = task.name,
                            calories = task.calories,
                            proteinG = task.proteinG,
                            carbsG = task.carbsG,
                            fatG = task.fatG
                        )
                        is com.qinglv.health.data.AiQuickLogTask.Workout -> viewModel.addWorkoutForDate(
                            date = task.date,
                            title = task.title,
                            category = task.category,
                            durationMinutes = task.durationMinutes,
                            caloriesBurned = task.caloriesBurned,
                            note = task.note
                        )
                        is com.qinglv.health.data.AiQuickLogTask.Weight -> viewModel.addWeight(
                            weightKg = task.weightKg,
                            note = task.note,
                            date = task.date
                        )
                        is com.qinglv.health.data.AiQuickLogTask.Water -> onAdjustWater(
                            task.date,
                            task.cups,
                            false
                        )
                    }
                }
                if (tasks.isNotEmpty()) {
                    onShowMessage("AI 速记已保存 ${tasks.size} 项记录")
                }
            },
            onOpenSettings = {
                onActiveSheetChange(ActiveSheet.None)
                onOpenAiSettings()
            },
            onDismiss = { onActiveSheetChange(ActiveSheet.None) }
        )

        is ActiveSheet.DailyStatusEditor -> DailyStatusSheet(
            currentStatus = if (uiState.dayStatus.date == sheet.recordDate.toString()) uiState.dayStatus
                else uiState.allDailyStatuses.firstOrNull { it.date == sheet.recordDate.toString() }
                    ?: DailyStatus(date = sheet.recordDate.toString()),
            gender = uiState.goals.gender,
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
            onSave = { bodyFat, waist, sleep, tags, note ->
                viewModel.saveDailyStatusForDate(sheet.recordDate, bodyFat, waist, sleep, tags, note)
            }
        )

        is ActiveSheet.RemindersManager -> RemindersSheet(
            reminders = uiState.reminders,
            onUpdateReminder = viewModel::updateReminder,
            onRequestPermissionIfNeeded = onEnsureNotificationPermission,
            onSendTestNotification = {
                viewModel.sendTestReminderNotification()
                onShowMessage("已发送测试提醒通知")
            },
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
        )

        is ActiveSheet.ProfileEditor -> ProfileEditSheet(
            currentGoals = uiState.goals,
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
            onSave = { avatarId, nickname ->
                viewModel.updateGoals(uiState.goals.copy(avatarId = avatarId, nickname = nickname))
                onShowMessage("头像与昵称已更新")
            }
        )

        is ActiveSheet.GoalsSettings -> GoalsSettingsSheet(
            currentGoals = uiState.goals,
            latestWeightKg = uiState.latestWeightKg,
            onDismiss = { onActiveSheetChange(ActiveSheet.None) },
            onSave = viewModel::updateGoals
        )

        is ActiveSheet.None -> Unit
    }

    AppUpdateSheet(
        updateState = uiState.updateState,
        onStartDownload = { info ->
            onActiveSheetChange(ActiveSheet.None)
            viewModel.startDownloadAndInstall(info)
        },
        onRetryInstall = viewModel::retryInstall,
        onOpenInBrowser = { url -> AppUpdater.openInBrowser(context, url) },
        onDismiss = viewModel::dismissUpdateDialog
    )
    }
