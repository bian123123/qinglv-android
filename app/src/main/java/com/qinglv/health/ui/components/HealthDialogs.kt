package com.qinglv.health.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.MealType
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.ui.theme.QingLvColors

enum class ActiveSheet {
    NONE,
    QUICK_HUB,
    ADD_WEIGHT,
    ADD_WORKOUT,
    ADD_MEAL,
    GOALS_SETTINGS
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
                    subtitle = "追踪体态趋势",
                    icon = Icons.Rounded.MonitorWeight,
                    bgColor = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    onClick = onSelectWeight
                )
                QuickActionTile(
                    modifier = Modifier.weight(1f),
                    title = "记录运动",
                    subtitle = "时长与消耗",
                    icon = Icons.Rounded.DirectionsRun,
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
                    subtitle = "热量与营养",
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
    initialWeight: Float?,
    onDismiss: () -> Unit,
    onSave: (Float, String) -> Unit
) {
    var weightText by remember {
        mutableStateOf(initialWeight?.let { String.format("%.1f", it) } ?: "62.0")
    }
    var noteText by remember { mutableStateOf("晨起空腹称重") }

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
                text = "记录体重",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                label = { Text("体重 (kg)") },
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

            val parsedWeight = weightText.toFloatOrNull()
            val isValid = parsedWeight != null && parsedWeight in 20f..300f

            PrimaryLimeButton(
                text = "保存体重记录",
                enabled = isValid,
                onClick = {
                    if (parsedWeight != null) {
                        onSave(parsedWeight, noteText)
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
    onDismiss: () -> Unit,
    onSave: (String, WorkoutCategory, Int, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("户外轻松慢跑") }
    var category by remember { mutableStateOf(WorkoutCategory.CARDIO) }
    var minutesText by remember { mutableStateOf("30") }
    var caloriesText by remember { mutableStateOf("270") }
    var note by remember { mutableStateOf("") }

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
                text = "记录运动",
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
                text = "保存运动记录",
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
    initialMealType: MealType = MealType.LUNCH,
    onDismiss: () -> Unit,
    onSave: (MealType, String, Int, Int, Int, Int) -> Unit
) {
    var mealType by remember { mutableStateOf(initialMealType) }
    var name by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("420") }
    var proteinText by remember { mutableStateOf("24") }
    var carbsText by remember { mutableStateOf("45") }
    var fatText by remember { mutableStateOf("12") }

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
                text = "记录饮食",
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
                label = { Text("食物名称（如：鸡胸肉沙拉）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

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
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Spacer(modifier = Modifier.height(20.dp))

            val calories = caloriesText.toIntOrNull() ?: 0
            PrimaryLimeButton(
                text = "保存饮食记录",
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
    onDismiss: () -> Unit,
    onSave: (UserGoals) -> Unit
) {
    var heightText by remember { mutableStateOf(String.format("%.0f", currentGoals.heightCm)) }
    var targetWeightText by remember { mutableStateOf(String.format("%.1f", currentGoals.targetWeightKg)) }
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
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "我的健康目标",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "自定义专属于你的每日健康节奏",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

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
                    label = { Text("目标体重 (kg)") },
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
            Spacer(modifier = Modifier.height(20.dp))

            PrimaryLimeButton(
                text = "保存目标设置",
                enabled = true,
                onClick = {
                    onSave(
                        UserGoals(
                            heightCm = heightText.toFloatOrNull()?.coerceIn(100f, 250f)
                                ?: currentGoals.heightCm,
                            targetWeightKg = targetWeightText.toFloatOrNull()?.coerceIn(30f, 200f)
                                ?: currentGoals.targetWeightKg,
                            dailyCalorieTarget = calorieText.toIntOrNull()?.coerceIn(800, 5000)
                                ?: currentGoals.dailyCalorieTarget,
                            dailyExerciseMinutesTarget = exerciseText.toIntOrNull()?.coerceIn(5, 300)
                                ?: currentGoals.dailyExerciseMinutesTarget,
                            dailyWaterCupsTarget = waterText.toIntOrNull()?.coerceIn(1, 20)
                                ?: currentGoals.dailyWaterCupsTarget,
                            badgeChar = badgeChar.ifBlank { "律" }
                        )
                    )
                    onDismiss()
                }
            )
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
