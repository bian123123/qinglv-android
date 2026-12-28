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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.BodyMetrics
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.data.Gender
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import java.time.LocalDate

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
