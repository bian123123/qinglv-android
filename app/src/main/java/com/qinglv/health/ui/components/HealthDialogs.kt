package com.qinglv.health.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.data.FavoriteFood
import com.qinglv.health.data.FoodCategory
import com.qinglv.health.data.FoodDatabase
import com.qinglv.health.data.FoodLibraryItem
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.ReminderItem
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import kotlin.math.roundToInt

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object QuickHub : ActiveSheet
    data class WeightEditor(val editing: WeightEntry? = null, val dateOverride: java.time.LocalDate? = null) : ActiveSheet
    data class WorkoutEditor(val editing: WorkoutEntry? = null) : ActiveSheet
    data class MealEditor(val editing: MealEntry? = null, val initialMealType: MealType = MealType.LUNCH) : ActiveSheet
    data class FoodSearch(val initialMealType: MealType = MealType.LUNCH) : ActiveSheet
    data object DailyStatusEditor : ActiveSheet
    data object RemindersManager : ActiveSheet
    data object ProfileEditor : ActiveSheet
    data object GoalsSettings : ActiveSheet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddHubSheet(
    onDismiss: () -> Unit,
    onSelectWeight: () -> Unit,
    onSelectWorkout: () -> Unit,
    onSelectFoodSearch: () -> Unit,
    onSelectDailyStatus: () -> Unit,
    onAddWaterCup: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.SheetSurface,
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
            Spacer(modifier = Modifier.height(18.dp))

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
                    title = "搜索记饮食",
                    subtitle = "100+ 食物热量库",
                    icon = Icons.Rounded.Restaurant,
                    bgColor = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    onClick = onSelectFoodSearch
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
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(QingLvColors.InputSurface)
                    .bounceClickable(pressedScale = 0.97f, onClick = onSelectDailyStatus)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(QingLvColors.VioletSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SelfImprovement,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "记录睡眠、体脂、腰围与状态标签",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "睡得好 / 聚餐 / 生理期等 · 轻松解释体重波动",
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }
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
            .background(QingLvColors.InputSurface)
            .bounceClickable(pressedScale = 0.95f, onClick = onClick)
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
        containerColor = QingLvColors.SheetSurface,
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

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(pressedScale = 0.92f) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-0.5f, -0.1f, 0.1f, 0.5f).forEach { delta ->
                    val label = if (delta > 0) "+$delta" else "$delta"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(QingLvColors.InputSurface)
                            .bounceClickable(pressedScale = 0.92f) { stepBy(delta) }
                            .padding(vertical = 11.dp),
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

            Spacer(modifier = Modifier.height(14.dp))

            SoftInputField(
                value = weightText,
                onValueChange = { weightText = it },
                label = "体重 (${activeUnit.symbol})",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Spacer(modifier = Modifier.height(12.dp))
            SoftInputField(
                value = noteText,
                onValueChange = { noteText = it },
                label = "备注（可选）",
                placeholder = "例如：晨起空腹称重"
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
        containerColor = QingLvColors.SheetSurface,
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
            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkoutCategory.entries.forEach { item ->
                    SoftChip(
                        label = item.label,
                        selected = item == category,
                        onClick = {
                            category = item
                            val mins = minutesText.toIntOrNull() ?: 20
                            caloriesText = (mins * item.kcalPerMin).toString()
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            SoftInputField(
                value = title,
                onValueChange = { title = it },
                label = "运动名称",
                placeholder = "如：户外轻松慢跑"
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftInputField(
                    value = minutesText,
                    onValueChange = { input ->
                        minutesText = input
                        input.toIntOrNull()?.let { mins ->
                            caloriesText = (mins * category.kcalPerMin).toString()
                        }
                    },
                    label = "时长 (分钟)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it },
                    label = "消耗 (kcal)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            SoftInputField(
                value = note,
                onValueChange = { note = it },
                label = "训练感受（可选）",
                placeholder = "如：微微出汗，状态不错"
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
    var mealType by remember(editing, initialMealType) { mutableStateOf(editing?.mealType ?: initialMealType) }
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
        containerColor = QingLvColors.SheetSurface,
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
                text = if (editing != null) "编辑饮食记录" else "自定义饮食",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { item ->
                    SoftChip(
                        label = item.label,
                        selected = item == mealType,
                        onClick = { mealType = item }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            SoftInputField(
                value = name,
                onValueChange = { name = it },
                label = "食物名称",
                placeholder = "如：鸡胸肉沙拉、番茄炒蛋饭"
            )
            Spacer(modifier = Modifier.height(12.dp))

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
                            .background(if (active) QingLvColors.VioletSoft else QingLvColors.InputSurface)
                            .bounceClickable(pressedScale = 0.93f) { caloriesText = kcal.toString() }
                            .padding(vertical = 9.dp),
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
            Spacer(modifier = Modifier.height(12.dp))

            SoftInputField(
                value = caloriesText,
                onValueChange = { caloriesText = it },
                label = "热量 (kcal)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .bounceClickable(pressedScale = 0.98f) { showMacros = !showMacros }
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
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftInputField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = "蛋白(g)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    SoftInputField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = "碳水(g)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    SoftInputField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = "脂肪(g)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoodLibrarySheet(
    initialMealType: MealType,
    favoriteFoods: List<FavoriteFood>,
    onToggleFavorite: (FavoriteFood) -> Unit,
    onAddMeal: (MealType, String, Int, Int, Int, Int) -> Unit,
    onSwitchToCustom: (MealType) -> Unit,
    onDismiss: () -> Unit
) {
    var mealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FoodCategory?>(null) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var pickedFood by remember { mutableStateOf<FoodLibraryItem?>(null) }
    var servingMultiplier by remember { mutableFloatStateOf(1f) }

    val favoriteNames = remember(favoriteFoods) { favoriteFoods.map { it.name }.toSet() }
    val results = remember(query, selectedCategory, showFavoritesOnly, favoriteFoods) {
        if (showFavoritesOnly) {
            favoriteFoods
                .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
                .map {
                    FoodLibraryItem(
                        name = it.name,
                        category = FoodCategory.DISH,
                        defaultMealType = it.mealType,
                        servingDesc = it.servingDesc.ifBlank { "1份" },
                        calories = it.calories,
                        proteinG = it.proteinG,
                        carbsG = it.carbsG,
                        fatG = it.fatG,
                        keywords = ""
                    )
                }
        } else {
            FoodDatabase.search(query, selectedCategory)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.SheetSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "食物热量库",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(pressedScale = 0.92f) { onSwitchToCustom(mealType) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "自定义录入 ›",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Meal type switcher
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { t ->
                    SoftChip(
                        label = t.label,
                        selected = t == mealType,
                        onClick = { mealType = t }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.InputSurface)
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = QingLvColors.InkMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                SoftInputField(
                    value = query,
                    onValueChange = { query = it; pickedFood = null },
                    label = "",
                    placeholder = "搜索 100+ 食物（如：米饭、鸡胸、拿铁、苹果）",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Category chips + Favorites filter
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SoftChip(
                    label = "全部",
                    selected = !showFavoritesOnly && selectedCategory == null,
                    onClick = { showFavoritesOnly = false; selectedCategory = null }
                )
                SoftChip(
                    label = "常吃(${favoriteFoods.size})",
                    selected = showFavoritesOnly,
                    onClick = { showFavoritesOnly = true; selectedCategory = null }
                )
                FoodCategory.entries.forEach { cat ->
                    SoftChip(
                        label = cat.label,
                        selected = !showFavoritesOnly && selectedCategory == cat,
                        onClick = { showFavoritesOnly = false; selectedCategory = cat }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Serving selector card when a food is tapped
            val selectedItem = pickedFood
            if (selectedItem != null) {
                val scaledKcal = (selectedItem.calories * servingMultiplier).roundToInt()
                val scaledP = (selectedItem.proteinG * servingMultiplier).roundToInt()
                val scaledC = (selectedItem.carbsG * servingMultiplier).roundToInt()
                val scaledF = (selectedItem.fatG * servingMultiplier).roundToInt()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(QingLvColors.InputSurface)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedItem.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary
                            )
                            Text(
                                text = "基准：${selectedItem.servingDesc}",
                                fontSize = 12.sp,
                                color = QingLvColors.InkMuted
                            )
                        }
                        Text(
                            text = "$scaledKcal kcal",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "蛋白 ${scaledP}g · 碳水 ${scaledC}g · 脂肪 ${scaledF}g",
                        fontSize = 12.sp,
                        color = QingLvColors.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.5f to "0.5份", 1f to "1份", 1.5f to "1.5份", 2f to "2份").forEach { (mult, label) ->
                            val active = servingMultiplier == mult
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) QingLvColors.VioletPrimary else QingLvColors.CardSurface)
                                    .bounceClickable(pressedScale = 0.92f) { servingMultiplier = mult }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else QingLvColors.InkSecondary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    PrimaryLimeButton(
                        text = "添加到${mealType.label} (+$scaledKcal kcal)",
                        onClick = {
                            val labelName = if (servingMultiplier == 1f) {
                                selectedItem.name
                            } else {
                                "${selectedItem.name} ×${servingMultiplier}份"
                            }
                            onAddMeal(mealType, labelName, scaledKcal, scaledP, scaledC, scaledF)
                            onDismiss()
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Food list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.name }) { item ->
                    val isFav = favoriteNames.contains(item.name)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (pickedFood?.name == item.name) QingLvColors.VioletSoft
                                else QingLvColors.InputSurface
                            )
                            .bounceClickable(pressedScale = 0.97f) {
                                pickedFood = item
                                servingMultiplier = 1f
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.InkPrimary
                            )
                            Text(
                                text = "${item.servingDesc} · ${item.calories} kcal · 蛋${item.proteinG} 碳${item.carbsG} 脂${item.fatG}",
                                fontSize = 11.sp,
                                color = QingLvColors.InkMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .bounceClickable(pressedScale = 0.85f) {
                                    onToggleFavorite(
                                        FavoriteFood(
                                            name = item.name,
                                            servingDesc = item.servingDesc,
                                            mealType = item.defaultMealType,
                                            calories = item.calories,
                                            proteinG = item.proteinG,
                                            carbsG = item.carbsG,
                                            fatG = item.fatG
                                        )
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "收藏常吃",
                                tint = if (isFav) QingLvColors.PeachInk else QingLvColors.InkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyStatusSheet(
    currentStatus: DailyStatus,
    onDismiss: () -> Unit,
    onSave: (Float?, Float?, Float?, List<String>, String) -> Unit
) {
    var sleepText by remember(currentStatus) {
        mutableStateOf(currentStatus.sleepHours?.let { String.format(Locale.US, "%.1f", it) } ?: "")
    }
    var bodyFatText by remember(currentStatus) {
        mutableStateOf(currentStatus.bodyFatPercent?.let { String.format(Locale.US, "%.1f", it) } ?: "")
    }
    var waistText by remember(currentStatus) {
        mutableStateOf(currentStatus.waistCm?.let { String.format(Locale.US, "%.1f", it) } ?: "")
    }
    var selectedTags by remember(currentStatus) { mutableStateOf(currentStatus.moodTags.toSet()) }
    var noteText by remember(currentStatus) { mutableStateOf(currentStatus.note) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.SheetSurface,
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
                text = "今日身体维度与状态",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "全部选填，帮助你读懂身体变化的原因",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftInputField(
                    value = sleepText,
                    onValueChange = { sleepText = it },
                    label = "睡眠 (小时)",
                    placeholder = "7.5",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = bodyFatText,
                    onValueChange = { bodyFatText = it },
                    label = "体脂率 (%)",
                    placeholder = "22.5",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = waistText,
                    onValueChange = { waistText = it },
                    label = "腰围 (cm)",
                    placeholder = "72",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "今日状态标签",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HealthPresets.moodTags.forEach { tag ->
                    val picked = selectedTags.contains(tag)
                    SoftChip(
                        label = tag,
                        selected = picked,
                        onClick = {
                            selectedTags = if (picked) selectedTags - tag else selectedTags + tag
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            SoftInputField(
                value = noteText,
                onValueChange = { noteText = it },
                label = "今日随手记（可选）",
                placeholder = "如：早睡了一小时，精神很棒"
            )

            Spacer(modifier = Modifier.height(20.dp))
            PrimaryLimeButton(
                text = "保存状态记录",
                onClick = {
                    onSave(
                        bodyFatText.toFloatOrNull()?.coerceIn(3f, 70f),
                        waistText.toFloatOrNull()?.coerceIn(40f, 180f),
                        sleepText.toFloatOrNull()?.coerceIn(0f, 24f),
                        selectedTags.toList(),
                        noteText
                    )
                    onDismiss()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersSheet(
    reminders: List<ReminderItem>,
    onUpdateReminder: (ReminderItem) -> Unit,
    onRequestPermissionIfNeeded: () -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.SheetSurface,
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
                text = "定时健康提醒",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "在合适的时间温柔提醒，不打扰你的专注节奏",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                reminders.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(QingLvColors.InputSurface)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.InkPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.subtitle,
                                    fontSize = 12.sp,
                                    color = QingLvColors.InkMuted
                                )
                            }
                            Switch(
                                checked = item.enabled,
                                onCheckedChange = { checked ->
                                    if (checked) onRequestPermissionIfNeeded()
                                    onUpdateReminder(item.copy(enabled = checked))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = QingLvColors.VioletPrimary
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "提醒时间：${item.formattedTime}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.VioletPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(QingLvColors.CardSurface)
                                        .bounceClickable(pressedScale = 0.88f) {
                                            val totalMins = (item.hour * 60 + item.minute - 15 + 1440) % 1440
                                            onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "早15分钟",
                                        tint = QingLvColors.InkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(QingLvColors.CardSurface)
                                        .bounceClickable(pressedScale = 0.88f) {
                                            val totalMins = (item.hour * 60 + item.minute + 15) % 1440
                                            onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "晚15分钟",
                                        tint = QingLvColors.InkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            SoftSecondaryButton(
                text = "发送一条测试通知",
                icon = Icons.Rounded.NotificationsActive,
                onClick = {
                    onRequestPermissionIfNeeded()
                    onSendTestNotification()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditSheet(
    currentGoals: UserGoals,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var selectedAvatarId by remember(currentGoals) { mutableStateOf(currentGoals.avatarId) }
    var nicknameText by remember(currentGoals) { mutableStateOf(currentGoals.nickname) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.SheetSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "编辑头像与昵称",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "挑选一个喜欢的轻律默认图标头像",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(18.dp))

            // 4x2 Avatar Preset Grid
            val rows = AvatarPresets.all.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowItems.forEach { preset ->
                            val isSelected = preset.id == selectedAvatarId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .bounceClickable(pressedScale = 0.90f) {
                                        selectedAvatarId = preset.id
                                    }
                            ) {
                                AvatarBadge(
                                    avatarId = preset.id,
                                    size = 56.dp,
                                    selected = isSelected,
                                    borderColor = if (isSelected) QingLvColors.VioletPrimary else Color.Transparent
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = preset.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SoftInputField(
                value = nicknameText,
                onValueChange = { if (it.length <= 16) nicknameText = it },
                label = "昵称",
                placeholder = "轻律伙伴"
            )

            Spacer(modifier = Modifier.height(20.dp))

            PrimaryLimeButton(
                text = "保存资料",
                onClick = {
                    onSave(selectedAvatarId, nicknameText.trim().ifBlank { "轻律伙伴" })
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
    onOpenReminders: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onRecoverBackup: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    var selectedUnit by remember { mutableStateOf(currentGoals.weightUnit) }
    var selectedTheme by remember { mutableStateOf(currentGoals.themeMode) }
    var heightText by remember { mutableStateOf(String.format(Locale.US, "%.0f", currentGoals.heightCm)) }
    var targetWeightText by remember {
        mutableStateOf(WeightConverter.formatValue(currentGoals.targetWeightKg, currentGoals.weightUnit))
    }
    var calorieText by remember { mutableStateOf(currentGoals.dailyCalorieTarget.toString()) }
    var exerciseText by remember { mutableStateOf(currentGoals.dailyExerciseMinutesTarget.toString()) }
    var waterText by remember { mutableStateOf(currentGoals.dailyWaterCupsTarget.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = QingLvColors.SheetSurface,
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
                text = "自定义每日目标、体重单位与外观主题",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "外观主题",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    SoftChip(
                        label = mode.label,
                        selected = mode == selectedTheme,
                        onClick = { selectedTheme = mode },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                    SoftChip(
                        label = unit.label,
                        selected = unit == selectedUnit,
                        onClick = {
                            if (unit != selectedUnit) {
                                val currentVal = targetWeightText.toFloatOrNull()
                                if (currentVal != null) {
                                    val asKg = WeightConverter.displayToKg(currentVal, selectedUnit)
                                    targetWeightText = WeightConverter.formatValue(asKg, unit)
                                }
                                selectedUnit = unit
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftInputField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = "身高 (cm)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = targetWeightText,
                    onValueChange = { targetWeightText = it },
                    label = "目标体重 (${selectedUnit.symbol})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftInputField(
                    value = calorieText,
                    onValueChange = { calorieText = it },
                    label = "热量目标 (kcal)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = exerciseText,
                    onValueChange = { exerciseText = it },
                    label = "运动目标 (分钟)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            SoftInputField(
                value = waterText,
                onValueChange = { waterText = it },
                label = "饮水目标 (杯，每杯 250ml)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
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
                        currentGoals.copy(
                            heightCm = heightText.toFloatOrNull()?.coerceIn(100f, 250f)
                                ?: currentGoals.heightCm,
                            targetWeightKg = targetKg,
                            dailyCalorieTarget = calorieText.toIntOrNull()?.coerceIn(800, 5000)
                                ?: currentGoals.dailyCalorieTarget,
                            dailyExerciseMinutesTarget = exerciseText.toIntOrNull()?.coerceIn(5, 300)
                                ?: currentGoals.dailyExerciseMinutesTarget,
                            dailyWaterCupsTarget = waterText.toIntOrNull()?.coerceIn(1, 20)
                                ?: currentGoals.dailyWaterCupsTarget,
                            weightUnit = selectedUnit,
                            themeMode = selectedTheme
                        )
                    )
                    onDismiss()
                }
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = QingLvColors.DividerLight)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.InputSurface)
                    .bounceClickable(pressedScale = 0.97f, onClick = onOpenReminders)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "定时健康提醒",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = "称重、喝水与晚间复盘通知",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
                Text(
                    text = "去管理 ›",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.VioletPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftSecondaryButton(
                    text = "导出备份",
                    icon = Icons.Rounded.Upload,
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f)
                )
                SoftSecondaryButton(
                    text = "恢复数据",
                    icon = Icons.Rounded.Download,
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            SoftSecondaryButton(
                text = "恢复前自动快照",
                icon = Icons.Rounded.Download,
                onClick = onRecoverBackup,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            SoftSecondaryButton(
                text = "隐私与安全 · 指纹 / 设备锁",
                icon = Icons.Rounded.Settings,
                onClick = onOpenPrivacy,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.InputSurface)
                    .bounceClickable(enabled = updateState !is UpdateState.Checking, onClick = onCheckUpdate)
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
        containerColor = QingLvColors.SheetSurface,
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
                        .background(QingLvColors.InputSurface)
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
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "在浏览器打开下载页",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = QingLvColors.VioletPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .bounceClickable(pressedScale = 0.94f) { onOpenInBrowser(info.downloadPageUrl) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                    Text(
                        text = "稍后再说",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = QingLvColors.InkMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .bounceClickable(pressedScale = 0.94f, onClick = onDismiss)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(if (enabled) QingLvColors.LimeAccent else QingLvColors.DividerLight)
            .bounceClickable(enabled = enabled, pressedScale = 0.96f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) QingLvColors.InkOnLime else QingLvColors.InkMuted
        )
    }
}
