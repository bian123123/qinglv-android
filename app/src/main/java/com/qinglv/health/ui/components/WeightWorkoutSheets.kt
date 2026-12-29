package com.qinglv.health.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import java.time.LocalDate

@Composable
fun AddWeightSheet(
    editing: WeightEntry?,
    initialWeightKg: Float?,
    weightUnit: WeightUnit,
    onToggleUnit: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Float, String) -> Unit,
    recordDate: LocalDate? = null,
    defaultNote: String = "晨起空腹称重"
) {
    val focusManager = LocalFocusManager.current
    val seedKg = editing?.weightKg ?: initialWeightKg ?: 60.0f
    var activeUnit by remember(weightUnit) { mutableStateOf(weightUnit) }
    var weightText by remember(editing, weightUnit) {
        mutableStateOf(WeightConverter.formatValue(seedKg, weightUnit))
    }
    var noteText by remember(editing, defaultNote) {
        mutableStateOf(editing?.note ?: defaultNote)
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
    recordDate: LocalDate? = null,
    initialCategory: WorkoutCategory = WorkoutCategory.CARDIO,
    initialMinutes: Int = 30
) {
    val focusManager = LocalFocusManager.current
    var title by remember(editing) { mutableStateOf(editing?.title ?: "户外轻松慢跑") }
    var category by remember(editing, initialCategory) { mutableStateOf(editing?.category ?: initialCategory) }
    var minutesText by remember(editing, initialMinutes) {
        mutableStateOf((editing?.durationMinutes ?: initialMinutes).toString())
    }
    var caloriesText by remember(editing, initialMinutes, initialCategory) {
        val defaultCalories = initialMinutes * initialCategory.kcalPerMin
        mutableStateOf((editing?.caloriesBurned ?: defaultCalories).toString())
    }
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
