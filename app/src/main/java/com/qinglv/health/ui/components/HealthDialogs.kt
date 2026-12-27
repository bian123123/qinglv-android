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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.ActivityLevel
import com.qinglv.health.data.AppUpdateInfo
import com.qinglv.health.data.BodyMetrics
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.data.Gender
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.ReminderItem
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import java.time.LocalDate
import kotlin.math.roundToInt

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data class QuickHub(val recordDate: LocalDate) : ActiveSheet
    data class WeightEditor(val editing: WeightEntry? = null, val dateOverride: LocalDate? = null) : ActiveSheet
    data class WorkoutEditor(val editing: WorkoutEntry? = null, val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class MealEditor(val editing: MealEntry? = null, val initialMealType: MealType = MealType.LUNCH,
                          val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class FoodSearch(val initialMealType: MealType = MealType.LUNCH, val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class AiMealEstimate(val initialMealType: MealType = MealType.LUNCH, val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class DailyStatusEditor(val recordDate: LocalDate) : ActiveSheet
    data object RemindersManager : ActiveSheet
    data object ProfileEditor : ActiveSheet
    data object GoalsSettings : ActiveSheet
}

/** The visible date belongs to the pending record, not whoever last changed the calendar. */
fun recordDateLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String =
    (if (date == today) "今天 · " else "历史日期 · ") + dietRecordDateLabel(date, today)

@Composable
fun RecordDateHint(date: LocalDate?) {
    if (date == null) return
    Spacer(Modifier.height(4.dp))
    Text(
        text = "记录日期：${recordDateLabel(date)}",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = if (date == LocalDate.now()) QingLvColors.InkSecondary else QingLvColors.VioletPrimary
    )
}

@Composable
fun QuickAddHubSheet(
    onDismiss: () -> Unit,
    onSelectWeight: () -> Unit,
    onSelectWorkout: () -> Unit,
    onSelectFoodSearch: () -> Unit,
    onSelectDailyStatus: () -> Unit,
    onAddWaterCup: () -> Unit,
    recordDate: LocalDate = LocalDate.now()
) {
    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "快速记录",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "记录日期：${recordDateLabel(recordDate)}",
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

@Composable
fun AddWeightSheet(
    editing: WeightEntry?,
    initialWeightKg: Float?,
    weightUnit: WeightUnit,
    onToggleUnit: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Float, String) -> Unit,
    recordDate: LocalDate? = null
) {
    val focusManager = LocalFocusManager.current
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

    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = if (editing != null) "编辑体重记录" else "记录体重",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )

        RecordDateHint(recordDate)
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
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (delta > 0) QingLvColors.VioletPrimary else QingLvColors.InkSecondary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SoftInputField(
            value = weightText,
            onValueChange = { weightText = it },
            label = "体重 (${activeUnit.symbol})",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )
        Spacer(modifier = Modifier.height(12.dp))
        SoftInputField(
            value = noteText,
            onValueChange = { noteText = it },
            label = "备注（可选）",
            placeholder = "例如：晨起空腹称重",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddWorkoutSheet(
    editing: WorkoutEntry?,
    onDismiss: () -> Unit,
    onSave: (String, WorkoutCategory, Int, Int, String) -> Unit,
    recordDate: LocalDate? = null
) {
    val focusManager = LocalFocusManager.current
    var title by remember(editing) { mutableStateOf(editing?.title ?: "户外轻松慢跑") }
    var category by remember(editing) { mutableStateOf(editing?.category ?: WorkoutCategory.CARDIO) }
    var minutesText by remember(editing) { mutableStateOf((editing?.durationMinutes ?: 30).toString()) }
    var caloriesText by remember(editing) { mutableStateOf((editing?.caloriesBurned ?: 270).toString()) }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }

    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = if (editing != null) "编辑运动记录" else "记录运动",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        RecordDateHint(recordDate)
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
            placeholder = "如：户外轻松慢跑",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f)
            )
            SoftInputField(
                value = caloriesText,
                onValueChange = { caloriesText = it },
                label = "消耗 (kcal)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        SoftInputField(
            value = note,
            onValueChange = { note = it },
            label = "训练感受（可选）",
            placeholder = "如：微微出汗，状态不错",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMealSheet(
    editing: MealEntry?,
    initialMealType: MealType = MealType.LUNCH,
    onDismiss: () -> Unit,
    onSave: (MealType, String, Int, Int, Int, Int) -> Unit,
    recordDate: LocalDate? = null
) {
    val focusManager = LocalFocusManager.current
    var mealType by remember(editing, initialMealType) { mutableStateOf(editing?.mealType ?: initialMealType) }
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var caloriesText by remember(editing) { mutableStateOf((editing?.calories ?: 450).toString()) }
    var showMacros by remember(editing) {
        mutableStateOf(editing != null && (editing.proteinG > 0 || editing.carbsG > 0 || editing.fatG > 0))
    }
    var proteinText by remember(editing) { mutableStateOf(if (editing != null && editing.proteinG > 0) editing.proteinG.toString() else "") }
    var carbsText by remember(editing) { mutableStateOf(if (editing != null && editing.carbsG > 0) editing.carbsG.toString() else "") }
    var fatText by remember(editing) { mutableStateOf(if (editing != null && editing.fatG > 0) editing.fatG.toString() else "") }

    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = if (editing != null) "编辑饮食记录" else "自定义饮食",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        RecordDateHint(recordDate)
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
            placeholder = "如：鸡胸肉沙拉、番茄炒蛋饭",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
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
                        .padding(vertical = 10.dp),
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = carbsText,
                    onValueChange = { carbsText = it },
                    label = "碳水(g)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = fatText,
                    onValueChange = { fatText = it },
                    label = "脂肪(g)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyStatusSheet(
    currentStatus: DailyStatus,
    gender: Gender = Gender.UNSPECIFIED,
    onDismiss: () -> Unit,
    onSave: (Float?, Float?, Float?, List<String>, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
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

    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "身体维度与状态",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        RecordDateHint(runCatching { LocalDate.parse(currentStatus.date) }.getOrNull())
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f)
            )
            SoftInputField(
                value = bodyFatText,
                onValueChange = { bodyFatText = it },
                label = "体脂率 (%)",
                placeholder = "22.5",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f)
            )
            SoftInputField(
                value = waistText,
                onValueChange = { waistText = it },
                label = "腰围 (cm)",
                placeholder = "72",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.weight(1f)
            )
        }

        val bfVal = bodyFatText.toFloatOrNull()
        val waistVal = waistText.toFloatOrNull()
        val bfStatus = bfVal?.let { BodyMetrics.bodyFatStatus(it, gender) }
        val waistStatus = waistVal?.let { BodyMetrics.waistStatus(it, gender) }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(QingLvColors.InputSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = buildString {
                        append(BodyMetrics.bodyFatReferenceText(gender))
                        if (bfStatus != null) append(" · 当前$bfStatus")
                    },
                    fontSize = 11.sp,
                    color = QingLvColors.InkSecondary
                )
                Text(
                    text = buildString {
                        append(BodyMetrics.waistReferenceText(gender))
                        if (waistStatus != null) append(" · 当前$waistStatus")
                    },
                    fontSize = 11.sp,
                    color = QingLvColors.InkSecondary
                )
            }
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
            placeholder = "如：早睡了一小时，精神很棒",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersSheet(
    reminders: List<ReminderItem>,
    onUpdateReminder: (ReminderItem) -> Unit,
    onRequestPermissionIfNeeded: () -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    var expandedTimeId by remember { mutableStateOf<String?>(null) }

    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "定时健康提醒",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "在合适的时间温柔提醒，点时间可展开快捷时段",
            fontSize = 13.sp,
            color = QingLvColors.InkMuted
        )
        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            reminders.forEach { item ->
                val timeExpanded = expandedTimeId == item.id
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
                        SoftSwitch(
                            checked = item.enabled,
                            onCheckedChange = { checked ->
                                if (checked) onRequestPermissionIfNeeded()
                                onUpdateReminder(item.copy(enabled = checked))
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(QingLvColors.CardSurface)
                                .bounceClickable(pressedScale = 0.94f) {
                                    expandedTimeId = if (timeExpanded) null else item.id
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.formattedTime,
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QingLvColors.VioletPrimary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (timeExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "展开快捷时间",
                                tint = QingLvColors.InkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftIconButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "早15分钟",
                                tint = QingLvColors.InkSecondary,
                                containerColor = QingLvColors.CardSurface,
                                touchSize = 38.dp,
                                iconSize = 17.dp,
                                onClick = {
                                    val totalMins = (item.hour * 60 + item.minute - 15 + 1440) % 1440
                                    onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                }
                            )
                            SoftIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "晚15分钟",
                                tint = QingLvColors.InkSecondary,
                                containerColor = QingLvColors.CardSurface,
                                touchSize = 38.dp,
                                iconSize = 17.dp,
                                onClick = {
                                    val totalMins = (item.hour * 60 + item.minute + 15) % 1440
                                    onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                }
                            )
                        }
                    }

                    AnimatedVisibility(visible = timeExpanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoftTextAction(
                                    text = "-1 小时",
                                    containerColor = QingLvColors.CardSurface,
                                    contentColor = QingLvColors.InkSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val totalMins = (item.hour * 60 + item.minute - 60 + 1440) % 1440
                                        onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                    }
                                )
                                SoftTextAction(
                                    text = "+1 小时",
                                    containerColor = QingLvColors.CardSurface,
                                    contentColor = QingLvColors.VioletPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val totalMins = (item.hour * 60 + item.minute + 60) % 1440
                                        onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    7 to 30, 8 to 0, 10 to 30, 15 to 0, 18 to 30, 21 to 0
                                ).forEach { (h, m) ->
                                    val active = item.hour == h && item.minute == m
                                    val label = String.format(Locale.US, "%02d:%02d", h, m)
                                    SoftTextAction(
                                        text = label,
                                        containerColor = if (active) QingLvColors.VioletPrimary else QingLvColors.CardSurface,
                                        contentColor = if (active) QingLvColors.OnVioletPrimary else QingLvColors.InkSecondary,
                                        fontSize = 12.sp,
                                        onClick = {
                                            onUpdateReminder(item.copy(hour = h, minute = m))
                                        }
                                    )
                                }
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

@Composable
fun ProfileEditSheet(
    currentGoals: UserGoals,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var selectedAvatarId by remember(currentGoals) { mutableStateOf(currentGoals.avatarId) }
    var nicknameText by remember(currentGoals) { mutableStateOf(currentGoals.nickname) }

    QingLvBottomSheet(onDismissRequest = onDismiss) {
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
            placeholder = "轻律伙伴",
            showClearButton = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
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

@Composable
fun GoalsSettingsSheet(
    currentGoals: UserGoals,
    latestWeightKg: Float? = null,
    onDismiss: () -> Unit,
    onSave: (UserGoals) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var selectedUnit by remember { mutableStateOf(currentGoals.weightUnit) }
    var selectedGender by remember { mutableStateOf(currentGoals.gender) }
    var birthYearText by remember { mutableStateOf(currentGoals.birthYear?.toString() ?: "") }
    var selectedActivity by remember { mutableStateOf(currentGoals.activityLevel) }
    var heightText by remember { mutableStateOf(String.format(Locale.US, "%.0f", currentGoals.heightCm)) }
    var targetWeightText by remember {
        mutableStateOf(WeightConverter.formatValue(currentGoals.targetWeightKg, currentGoals.weightUnit))
    }
    var calorieText by remember { mutableStateOf(currentGoals.dailyCalorieTarget.toString()) }
    var exerciseText by remember { mutableStateOf(currentGoals.dailyExerciseMinutesTarget.toString()) }
    var waterText by remember { mutableStateOf(currentGoals.dailyWaterCupsTarget.toString()) }

    val parsedHeight = heightText.toFloatOrNull()?.coerceIn(100f, 250f) ?: currentGoals.heightCm
    val parsedTargetKg = targetWeightText.toFloatOrNull()
        ?.let { WeightConverter.displayToKg(it, selectedUnit) }
        ?.coerceIn(30f, 200f)
        ?: currentGoals.targetWeightKg
    val parsedBirthYear = birthYearText.toIntOrNull()?.takeIf { BodyMetrics.ageFromBirthYear(it) != null }
    val parsedAge = BodyMetrics.ageFromBirthYear(parsedBirthYear)
    val refWeightKg = latestWeightKg ?: parsedTargetKg
    val ageForEst = parsedAge ?: BodyMetrics.DEFAULT_ESTIMATE_AGE
    val bmrEst = BodyMetrics.bmrMifflinStJeor(refWeightKg, parsedHeight, selectedGender, ageForEst).roundToInt()
    val tdeeEst = BodyMetrics.tdee(refWeightKg, parsedHeight, selectedGender, ageForEst, selectedActivity).roundToInt()
    val recommendedKcal = BodyMetrics.recommendedCalories(
        currentWeightKg = refWeightKg,
        targetWeightKg = parsedTargetKg,
        heightCm = parsedHeight,
        gender = selectedGender,
        ageYears = ageForEst,
        activityLevel = selectedActivity
    )

    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "我的健康目标",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "自定义身体档案与每日温和目标",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "性别（用于基础代谢、体脂与腰围参考）",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = QingLvColors.InkSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Gender.FEMALE, Gender.MALE, Gender.UNSPECIFIED).forEach { option ->
                SoftChip(
                    label = if (option == Gender.UNSPECIFIED) "未设置" else option.label,
                    selected = selectedGender == option,
                    onClick = { selectedGender = option }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftInputField(
                value = birthYearText,
                onValueChange = { if (it.length <= 4) birthYearText = it.filter(Char::isDigit) },
                label = if (parsedAge != null) "出生年份（$parsedAge 岁）" else "出生年份（选填）",
                placeholder = "1996",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f)
            )
            SoftInputField(
                value = heightText,
                onValueChange = { heightText = it },
                label = "身高 (cm)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        SoftInputField(
            value = targetWeightText,
            onValueChange = { targetWeightText = it },
            label = "目标体重 (${selectedUnit.symbol})",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "日常活动量",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = QingLvColors.InkSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityLevel.entries.forEach { level ->
                SoftChip(
                    label = level.shortLabel,
                    selected = selectedActivity == level,
                    onClick = { selectedActivity = level }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Live BMR / TDEE & one-tap calorie target suggestion
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(QingLvColors.VioletSoft)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "基础代谢约 $bmrEst · 日耗约 $tdeeEst kcal",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.VioletPrimary
                )
                Text(
                    text = "推荐摄入 $recommendedKcal kcal/天" + if (parsedAge == null) "（暂按 28 岁估算）" else "",
                    fontSize = 11.sp,
                    color = QingLvColors.InkSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SoftTextAction(
                text = "应用推荐",
                containerColor = QingLvColors.VioletPrimary,
                contentColor = Color.White,
                fontSize = 11.sp,
                onClick = { calorieText = recommendedKcal.toString() }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftInputField(
                value = calorieText,
                onValueChange = { calorieText = it },
                label = "热量目标 (kcal)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f)
            )
            SoftInputField(
                value = exerciseText,
                onValueChange = { exerciseText = it },
                label = "运动目标 (分钟)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        SoftInputField(
            value = waterText,
            onValueChange = { waterText = it },
            label = "饮水目标 (杯，每杯 250ml)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
        Spacer(modifier = Modifier.height(20.dp))

        PrimaryLimeButton(
            text = "保存目标",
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
                        gender = selectedGender,
                        birthYear = parsedBirthYear,
                        activityLevel = selectedActivity
                    )
                )
                onDismiss()
            }
        )
    }
}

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

    QingLvBottomSheet(
        onDismissRequest = { if (!isDownloading) onDismiss() }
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
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.VioletPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SoftProgressBar(
                        progress = updateState.progressPercent / 100f,
                        height = 10.dp,
                        color = QingLvColors.VioletPrimary,
                        trackColor = QingLvColors.VioletSoft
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
                SoftTextAction(
                    text = "在浏览器打开下载页",
                    contentColor = QingLvColors.VioletPrimary,
                    fontSize = 13.sp,
                    horizontalPadding = 8.dp,
                    onClick = { onOpenInBrowser(info.downloadPageUrl) }
                )
                SoftTextAction(
                    text = "稍后再说",
                    contentColor = QingLvColors.InkMuted,
                    fontSize = 13.sp,
                    horizontalPadding = 8.dp,
                    onClick = onDismiss
                )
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
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) QingLvColors.LimeAccent else QingLvColors.DividerLight)
            .bounceClickable(enabled = enabled, pressedScale = 0.96f, onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
