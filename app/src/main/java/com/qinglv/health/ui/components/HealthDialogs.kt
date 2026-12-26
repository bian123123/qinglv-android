package com.qinglv.health.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.AppUpdateInfo
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object QuickHub : ActiveSheet
    data class WeightEditor(val editing: WeightEntry? = null) : ActiveSheet
    data class WorkoutEditor(val editing: WorkoutEntry? = null) : ActiveSheet
    data class MealEditor(val editing: MealEntry? = null) : ActiveSheet
    data object GoalsSettings : ActiveSheet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddHubSheet(
    onDismiss: () -> Unit,
    onSelectWeight: () -> Unit,
    onSelectWorkout: () -> Unit,
    onSelectMeal: () -> Unit,
    onAddWaterCup: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "快速记录",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "按自己的节奏，记录今天的点滴变化",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionTile(
                    modifier = Modifier.weight(1f),
                    title = "记录体重",
                    subtitle = "微调步进 · 快速打卡",
                    icon = Icons.Rounded.MonitorWeight,
                    bgColor = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    onClick = onSelectWeight
                )
                QuickActionTile(
                    modifier = Modifier.weight(1f),
                    title = "记录运动",
                    subtitle = "时长与热量消耗",
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    bgColor = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    onClick = onSelectWorkout
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionTile(
                    modifier = Modifier.weight(1f),
                    title = "记录饮食",
                    subtitle = "快捷热量档位",
                    icon = Icons.Rounded.Restaurant,
                    bgColor = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    onClick = onSelectMeal
                )
                QuickActionTile(
                    modifier = Modifier.weight(1f),
                    title = "喝水 +1 杯",
                    subtitle = "约 250 ml",
                    icon = Icons.Rounded.LocalDrink,
                    bgColor = QingLvColors.SkySoft,
                    iconTint = QingLvColors.SkyInk,
                    onClick = {
                        onAddWaterCup()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(QingLvColors.Background)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = QingLvColors.InkMuted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWeightSheet(
    editing: WeightEntry?,
    initialWeightKg: Float?,
    weightUnit: WeightUnit,
    onToggleUnit: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Float, String) -> Unit
) {
    val seedKg = editing?.weightKg ?: initialWeightKg ?: 60.0f
    var activeUnit by remember(weightUnit) { mutableStateOf(weightUnit) }
    var weightText by remember(editing, weightUnit) {
        mutableStateOf(WeightConverter.formatValue(seedKg, weightUnit))
    }
    var noteText by remember(editing) {
        mutableStateOf(editing?.note ?: "晨起空腹称重")
    }

    fun stepBy(deltaDisplay: Float) {
        val current = weightText.toFloatOrNull() ?: WeightConverter.kgToDisplay(seedKg, activeUnit)
        val minVal = if (activeUnit == WeightUnit.JIN) 40f else 20f
        val maxVal = if (activeUnit == WeightUnit.JIN) 600f else 300f
        val updated = (current + deltaDisplay).coerceIn(minVal, maxVal)
        weightText = String.format(Locale.US, "%.1f", updated)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editing != null) "编辑体重记录" else "记录体重",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )

                // Quick unit toggle pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(QingLvColors.VioletSoft)
                        .clickable {
                            val currentVal = weightText.toFloatOrNull()
                            val nextUnit = if (activeUnit == WeightUnit.KG) WeightUnit.JIN else WeightUnit.KG
                            if (currentVal != null) {
                                val asKg = WeightConverter.displayToKg(currentVal, activeUnit)
                                weightText = WeightConverter.formatValue(asKg, nextUnit)
                            }
                            activeUnit = nextUnit
                            onToggleUnit()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "当前：${activeUnit.symbol} · 点切换",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick stepper row (-0.5 / -0.1 / +0.1 / +0.5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-0.5f, -0.1f, 0.1f, 0.5f).forEach { delta ->
                    val label = if (delta > 0) "+${delta}" else "$delta"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(QingLvColors.Background)
                            .clickable { stepBy(delta) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (delta > 0) QingLvColors.VioletPrimary else QingLvColors.InkSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                label = { Text("体重 (${activeUnit.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("备注（可选）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))

            val parsedDisplay = weightText.toFloatOrNull()
            val parsedKg = parsedDisplay?.let { WeightConverter.displayToKg(it, activeUnit) }
            val isValid = parsedKg != null && parsedKg in 20f..300f

            PrimaryLimeButton(
                text = if (editing != null) "保存修改" else "保存体重记录",
                enabled = isValid,
                onClick = {
                    if (parsedKg != null) {
                        onSave(parsedKg, noteText)
                        onDismiss()
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddWorkoutSheet(
    editing: WorkoutEntry?,
    onDismiss: () -> Unit,
    onSave: (String, WorkoutCategory, Int, Int, String) -> Unit
) {
    var title by remember(editing) { mutableStateOf(editing?.title ?: "户外轻松慢跑") }
    var category by remember(editing) { mutableStateOf(editing?.category ?: WorkoutCategory.CARDIO) }
    var minutesText by remember(editing) { mutableStateOf((editing?.durationMinutes ?: 30).toString()) }
    var caloriesText by remember(editing) { mutableStateOf((editing?.caloriesBurned ?: 270).toString()) }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (editing != null) "编辑运动记录" else "记录运动",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WorkoutCategory.entries.forEach { item ->
                    val selected = item == category
                    FilterChip(
                        selected = selected,
                        onClick = {
                            category = item
                            val mins = minutesText.toIntOrNull() ?: 20
                            caloriesText = (mins * item.kcalPerMin).toString()
                        },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QingLvColors.VioletPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("运动名称") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { input ->
                        minutesText = input
                        input.toIntOrNull()?.let { mins ->
                            caloriesText = (mins * category.kcalPerMin).toString()
                        }
                    },
                    label = { Text("时长 (分钟)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it },
                    label = { Text("消耗 (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("训练感受（可选）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))

            val mins = minutesText.toIntOrNull() ?: 0
            val kcal = caloriesText.toIntOrNull() ?: 0
            PrimaryLimeButton(
                text = if (editing != null) "保存修改" else "保存运动记录",
                enabled = title.isNotBlank() && mins > 0,
                onClick = {
                    onSave(title, category, mins, kcal, note)
                    onDismiss()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMealSheet(
    editing: MealEntry?,
    initialMealType: MealType = MealType.LUNCH,
    onDismiss: () -> Unit,
    onSave: (MealType, String, Int, Int, Int, Int) -> Unit
) {
    var mealType by remember(editing) { mutableStateOf(editing?.mealType ?: initialMealType) }
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var caloriesText by remember(editing) { mutableStateOf((editing?.calories ?: 450).toString()) }
    var showMacros by remember(editing) {
        mutableStateOf(editing != null && (editing.proteinG > 0 || editing.carbsG > 0 || editing.fatG > 0))
    }
    var proteinText by remember(editing) { mutableStateOf(if (editing != null && editing.proteinG > 0) editing.proteinG.toString() else "") }
    var carbsText by remember(editing) { mutableStateOf(if (editing != null && editing.carbsG > 0) editing.carbsG.toString() else "") }
    var fatText by remember(editing) { mutableStateOf(if (editing != null && editing.fatG > 0) editing.fatG.toString() else "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (editing != null) "编辑饮食记录" else "记录饮食",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { item ->
                    FilterChip(
                        selected = item == mealType,
                        onClick = { mealType = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QingLvColors.VioletPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("食物名称（如：鸡胸肉沙拉、番茄炒蛋饭）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Quick calorie presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("轻食 300" to 300, "常规 550" to 550, "丰盛 800" to 800).forEach { (label, kcal) ->
                    val active = caloriesText == kcal.toString()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) QingLvColors.VioletSoft else QingLvColors.Background)
                            .clickable { caloriesText = kcal.toString() }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) QingLvColors.VioletPrimary else QingLvColors.InkSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = caloriesText,
                onValueChange = { caloriesText = it },
                label = { Text("热量 (kcal)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Collapsible optional macros section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showMacros = !showMacros }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "更多营养素（蛋白 / 碳水 / 脂肪，选填）",
                    fontSize = 13.sp,
                    color = QingLvColors.InkSecondary
                )
                Icon(
                    imageVector = if (showMacros) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = QingLvColors.InkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = showMacros) {
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = { Text("蛋白(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = textFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = { Text("碳水(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = textFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text("脂肪(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = textFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val calories = caloriesText.toIntOrNull() ?: 0
            PrimaryLimeButton(
                text = if (editing != null) "保存修改" else "保存饮食记录",
                enabled = name.isNotBlank() && calories > 0,
                onClick = {
                    onSave(
                        mealType,
                        name,
                        calories,
                        proteinText.toIntOrNull() ?: 0,
                        carbsText.toIntOrNull() ?: 0,
                        fatText.toIntOrNull() ?: 0
                    )
                    onDismiss()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsSettingsSheet(
    currentGoals: UserGoals,
    updateState: UpdateState,
    onDismiss: () -> Unit,
    onSave: (UserGoals) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    var selectedUnit by remember { mutableStateOf(currentGoals.weightUnit) }
    var heightText by remember { mutableStateOf(String.format(Locale.US, "%.0f", currentGoals.heightCm)) }
    var targetWeightText by remember {
        mutableStateOf(WeightConverter.formatValue(currentGoals.targetWeightKg, currentGoals.weightUnit))
    }
    var calorieText by remember { mutableStateOf(currentGoals.dailyCalorieTarget.toString()) }
    var exerciseText by remember { mutableStateOf(currentGoals.dailyExerciseMinutesTarget.toString()) }
    var waterText by remember { mutableStateOf(currentGoals.dailyWaterCupsTarget.toString()) }
    var badgeChar by remember { mutableStateOf(currentGoals.badgeChar) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "目标与偏好设置",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "自定义每日目标、体重单位、备份与版本更新",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Global Weight Unit Switcher
            Text(
                text = "全局体重单位",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeightUnit.entries.forEach { unit ->
                    val selected = unit == selectedUnit
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) QingLvColors.VioletPrimary else QingLvColors.Background)
                            .clickable {
                                if (unit != selectedUnit) {
                                    val currentVal = targetWeightText.toFloatOrNull()
                                    if (currentVal != null) {
                                        val asKg = WeightConverter.displayToKg(currentVal, selectedUnit)
                                        targetWeightText = WeightConverter.formatValue(asKg, unit)
                                    }
                                    selectedUnit = unit
                                }
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = unit.label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else QingLvColors.InkSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = { Text("身高 (cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetWeightText,
                    onValueChange = { targetWeightText = it },
                    label = { Text("目标体重 (${selectedUnit.symbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = calorieText,
                    onValueChange = { calorieText = it },
                    label = { Text("热量目标 (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = exerciseText,
                    onValueChange = { exerciseText = it },
                    label = { Text("运动目标 (分钟)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = waterText,
                    onValueChange = { waterText = it },
                    label = { Text("饮水目标 (杯)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = badgeChar,
                    onValueChange = { if (it.length <= 1) badgeChar = it },
                    label = { Text("主页徽章字") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))

            PrimaryLimeButton(
                text = "保存设置",
                enabled = true,
                onClick = {
                    val targetDisplay = targetWeightText.toFloatOrNull()
                    val targetKg = targetDisplay?.let { WeightConverter.displayToKg(it, selectedUnit) }
                        ?.coerceIn(30f, 200f)
                        ?: currentGoals.targetWeightKg

                    onSave(
                        UserGoals(
                            heightCm = heightText.toFloatOrNull()?.coerceIn(100f, 250f)
                                ?: currentGoals.heightCm,
                            targetWeightKg = targetKg,
                            dailyCalorieTarget = calorieText.toIntOrNull()?.coerceIn(800, 5000)
                                ?: currentGoals.dailyCalorieTarget,
                            dailyExerciseMinutesTarget = exerciseText.toIntOrNull()?.coerceIn(5, 300)
                                ?: currentGoals.dailyExerciseMinutesTarget,
                            dailyWaterCupsTarget = waterText.toIntOrNull()?.coerceIn(1, 20)
                                ?: currentGoals.dailyWaterCupsTarget,
                            badgeChar = badgeChar.ifBlank { "律" },
                            weightUnit = selectedUnit
                        )
                    )
                    onDismiss()
                }
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = QingLvColors.DividerLight)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "本地数据备份与恢复",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "离线 JSON 文件，换机或重装前可随时导出保存",
                fontSize = 12.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportBackup,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Upload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("导出备份", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("恢复数据", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = QingLvColors.DividerLight)
            Spacer(modifier = Modifier.height(14.dp))

            // App Version & In-App Update Check
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.Background)
                    .clickable(enabled = updateState !is UpdateState.Checking, onClick = onCheckUpdate)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "检查新版本",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = "当前版本 v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }

                if (updateState is UpdateState.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = QingLvColors.VioletPrimary
                    )
                } else {
                    Text(
                        text = if (updateState is UpdateState.UpToDate) "已是最新" else "立即检查 ›",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateSheet(
    updateState: UpdateState,
    onStartDownload: (AppUpdateInfo) -> Unit,
    onRetryInstall: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val info = when (updateState) {
        is UpdateState.Available -> updateState.info
        is UpdateState.Downloading -> updateState.info
        is UpdateState.ReadyToInstall -> updateState.info
        is UpdateState.Error -> updateState.info ?: return
        else -> return
    }

    val isDownloading = updateState is UpdateState.Downloading
    val sizeMb = if (info.sizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", info.sizeBytes / (1024f * 1024f))
    } else {
        ""
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(QingLvColors.PlumHeroStart)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "NEW v${info.versionName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.LimeAccent
                    )
                }
                if (sizeMb.isNotBlank()) {
                    Text(
                        text = "安装包 $sizeMb",
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "发现轻律新版本",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )

            if (info.releaseNotes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.Background)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    info.releaseNotes.forEach { line ->
                        Text(
                            text = "• $line",
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = QingLvColors.InkSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            when (updateState) {
                is UpdateState.Available -> {
                    PrimaryLimeButton(
                        text = "立即下载并安装",
                        onClick = { onStartDownload(info) }
                    )
                }

                is UpdateState.Downloading -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "正在下载并校验安装包...",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = QingLvColors.InkPrimary
                            )
                            Text(
                                text = "${updateState.progressPercent}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.VioletPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = QingLvColors.VioletPrimary,
                            trackColor = QingLvColors.VioletSoft,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    if (updateState.needsPermissionHint) {
                        Text(
                            text = "请在系统设置中允许「轻律」安装应用，授权后返回点击下方按钮即可安装。",
                            fontSize = 12.sp,
                            color = QingLvColors.PeachInk,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    PrimaryLimeButton(
                        text = if (updateState.needsPermissionHint) "已授权，立即安装" else "立即安装 v${info.versionName}",
                        onClick = onRetryInstall
                    )
                }

                is UpdateState.Error -> {
                    Text(
                        text = updateState.message,
                        fontSize = 13.sp,
                        color = QingLvColors.PeachInk,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    PrimaryLimeButton(
                        text = "重新下载",
                        onClick = { onStartDownload(info) }
                    )
                }

                else -> Unit
            }

            if (!isDownloading) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { onOpenInBrowser(info.downloadPageUrl) }) {
                        Text(
                            text = "在浏览器打开下载页",
                            fontSize = 13.sp,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "稍后再说",
                            fontSize = 13.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PrimaryLimeButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = QingLvColors.LimeAccent,
            contentColor = QingLvColors.InkOnLime,
            disabledContainerColor = QingLvColors.DividerLight,
            disabledContentColor = QingLvColors.InkMuted
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = QingLvColors.VioletPrimary,
    unfocusedBorderColor = QingLvColors.DividerLight,
    focusedLabelColor = QingLvColors.VioletPrimary,
    cursorColor = QingLvColors.VioletPrimary
)
