package com.qinglv.health.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.ActivityLevel
import com.qinglv.health.data.BodyMetrics
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import kotlin.math.roundToInt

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

        GenderSelector(selectedGender) { selectedGender = it }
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
            label = "饮水目标 (杯，每杯 ${currentGoals.waterCupMl}ml)",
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
