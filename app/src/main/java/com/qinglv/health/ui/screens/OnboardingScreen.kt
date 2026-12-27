package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.ActivityLevel
import com.qinglv.health.data.BodyMetrics
import com.qinglv.health.data.Gender
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.components.AmbientBlurBackground
import com.qinglv.health.ui.components.AvatarBadge
import com.qinglv.health.ui.components.AvatarPresets
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.PrimaryLimeButton
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.SoftInputField
import com.qinglv.health.ui.components.SoftSecondaryButton
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    onComplete: (UserGoals, Float?) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var weightUnit by remember { mutableStateOf(WeightUnit.KG) }
    var avatarId by remember { mutableStateOf("sprout") }
    var nickname by remember { mutableStateOf("轻律伙伴") }
    var gender by remember { mutableStateOf(Gender.UNSPECIFIED) }
    var birthYearText by remember { mutableStateOf("") }
    var activityLevel by remember { mutableStateOf(ActivityLevel.LIGHT) }
    var heightText by remember { mutableStateOf("168") }
    var currentWeightText by remember { mutableStateOf("60.0") }
    var targetWeightText by remember { mutableStateOf("56.0") }
    var calorieTargetText by remember { mutableStateOf("1750") }
    var exerciseTargetText by remember { mutableStateOf("30") }
    var waterTargetText by remember { mutableStateOf("8") }

    fun recalculateRecommendedCalories() {
        val h = heightText.toFloatOrNull() ?: 168f
        val curDisplay = currentWeightText.toFloatOrNull()
        val tgtDisplay = targetWeightText.toFloatOrNull()
        val curKg = curDisplay?.let { WeightConverter.displayToKg(it, weightUnit) } ?: 60f
        val tgtKg = tgtDisplay?.let { WeightConverter.displayToKg(it, weightUnit) } ?: curKg
        val age = BodyMetrics.ageFromBirthYear(birthYearText.toIntOrNull()) ?: BodyMetrics.DEFAULT_ESTIMATE_AGE
        val recommended = BodyMetrics.recommendedCalories(
            currentWeightKg = curKg,
            targetWeightKg = tgtKg,
            heightCm = h,
            gender = gender,
            ageYears = age,
            activityLevel = activityLevel
        )
        calorieTargetText = recommended.toString()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBlurBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { idx ->
                        val active = idx <= step
                        val pillBg by animateColorAsState(
                            targetValue = if (active) QingLvColors.VioletPrimary else QingLvColors.DividerLight,
                            animationSpec = tween(240),
                            label = "stepPill"
                        )
                        Box(
                            modifier = Modifier
                                .width(if (idx == step) 28.dp else 10.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(pillBg)
                        )
                    }
                }

                Text(
                    text = "跳过",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.InkMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .bounceClickable(pressedScale = 0.92f) {
                            onComplete(
                                UserGoals(
                                    weightUnit = weightUnit,
                                    avatarId = avatarId,
                                    nickname = nickname.trim().ifBlank { "轻律伙伴" },
                                    onboardingDone = true
                                ),
                                null
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(260)) { if (forward) it / 8 else -it / 8 })
                        .togetherWith(
                            fadeOut(tween(180)) +
                                slideOutHorizontally(tween(200)) { if (forward) -it / 8 else it / 8 }
                        )
                },
                label = "onboardingStep"
            ) { currentStep ->
                when (currentStep) {
                    0 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 18.dp, bottom = 16.dp)
                    ) {
                        AvatarBadge(
                            avatarId = avatarId,
                            size = 64.dp,
                            borderColor = QingLvColors.CardHairline
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "欢迎来到轻律",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "每天，好一点。花 20 秒定制专属于你的健康节奏。",
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = QingLvColors.InkSecondary
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        CleanCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "选择默认头像",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.InkPrimary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AvatarPresets.all.chunked(4).forEach { rowPresets ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            rowPresets.forEach { preset ->
                                                val picked = preset.id == avatarId
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(64.dp)
                                                        .bounceClickable(pressedScale = 0.88f) {
                                                            avatarId = preset.id
                                                        }
                                                ) {
                                                    AvatarBadge(
                                                        avatarId = preset.id,
                                                        size = 46.dp,
                                                        selected = picked,
                                                        borderColor = if (picked) QingLvColors.VioletPrimary else Color.Transparent
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = preset.label,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (picked) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                SoftInputField(
                                    value = nickname,
                                    onValueChange = { if (it.length <= 16) nickname = it },
                                    label = "你的昵称",
                                    placeholder = "轻律伙伴",
                                    showClearButton = true
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "你更习惯用哪种体重单位？",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.InkPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WeightUnit.entries.forEach { u ->
                                        val selected = u == weightUnit
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (selected) QingLvColors.VioletPrimary else QingLvColors.InputSurface)
                                                .bounceClickable(pressedScale = 0.94f) {
                                                    if (u != weightUnit) {
                                                        currentWeightText.toFloatOrNull()?.let {
                                                            val kg = WeightConverter.displayToKg(it, weightUnit)
                                                            currentWeightText = WeightConverter.formatValue(kg, u)
                                                        }
                                                        targetWeightText.toFloatOrNull()?.let {
                                                            val kg = WeightConverter.displayToKg(it, weightUnit)
                                                            targetWeightText = WeightConverter.formatValue(kg, u)
                                                        }
                                                        weightUnit = u
                                                    }
                                                }
                                                .padding(vertical = 13.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = u.label,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) QingLvColors.OnVioletPrimary else QingLvColors.InkSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 20.dp, bottom = 16.dp)
                    ) {
                        Text(
                            text = "记录你的初始体态",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "用于计算 BMI 与推荐每日合理热量目标，所有数据仅保存在手机本地。",
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = QingLvColors.InkSecondary
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                        CleanCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "性别（用于基础代谢、体脂与腰围参考）",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = QingLvColors.InkSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(Gender.FEMALE, Gender.MALE, Gender.UNSPECIFIED).forEach { option ->
                                            SoftChip(
                                                label = if (option == Gender.UNSPECIFIED) "暂不填" else option.label,
                                                selected = gender == option,
                                                onClick = { gender = option }
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val parsedAge = BodyMetrics.ageFromBirthYear(birthYearText.toIntOrNull())
                                    SoftInputField(
                                        value = birthYearText,
                                        onValueChange = { if (it.length <= 4) birthYearText = it.filter(Char::isDigit) },
                                        label = if (parsedAge != null) "出生年份（$parsedAge 岁）" else "出生年份（选填）",
                                        placeholder = "1996",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    SoftInputField(
                                        value = heightText,
                                        onValueChange = { heightText = it },
                                        label = "身高 (cm)",
                                        placeholder = "168",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SoftInputField(
                                        value = currentWeightText,
                                        onValueChange = { currentWeightText = it },
                                        label = "当前体重 (${weightUnit.symbol})",
                                        placeholder = if (weightUnit == WeightUnit.JIN) "120.0" else "60.0",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                    SoftInputField(
                                        value = targetWeightText,
                                        onValueChange = { targetWeightText = it },
                                        label = "目标体重 (${weightUnit.symbol})",
                                        placeholder = if (weightUnit == WeightUnit.JIN) "112.0" else "56.0",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "日常活动量（影响每日热量消耗估算）",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = QingLvColors.InkSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ActivityLevel.entries.forEach { level ->
                                            SoftChip(
                                                label = level.shortLabel,
                                                selected = activityLevel == level,
                                                onClick = { activityLevel = level }
                                            )
                                        }
                                    }
                                }

                                val h = heightText.toFloatOrNull()
                                val wDisplay = currentWeightText.toFloatOrNull()
                                if (h != null && h > 100f && wDisplay != null && wDisplay > 20f) {
                                    val wKg = WeightConverter.displayToKg(wDisplay, weightUnit)
                                    val bmi = BodyMetrics.bmi(wKg, h)
                                    if (bmi != null) {
                                        val status = BodyMetrics.bmiStatus(bmi)
                                        val ageForEst = BodyMetrics.ageFromBirthYear(birthYearText.toIntOrNull())
                                            ?: BodyMetrics.DEFAULT_ESTIMATE_AGE
                                        val bmr = BodyMetrics.bmrMifflinStJeor(wKg, h, gender, ageForEst).roundToInt()
                                        val tdee = BodyMetrics.tdee(wKg, h, gender, ageForEst, activityLevel).roundToInt()
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(QingLvColors.VioletSoft)
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = "当前 BMI 约 ${String.format(Locale.US, "%.1f", bmi)} · $status",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = QingLvColors.VioletPrimary
                                                )
                                                Text(
                                                    text = "基础代谢约 $bmr kcal · 日常消耗约 $tdee kcal/天",
                                                    fontSize = 12.sp,
                                                    color = QingLvColors.InkSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 20.dp, bottom = 16.dp)
                    ) {
                        Text(
                            text = "你的每日温和目标",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "已根据你的性别、年龄、身高体重和活动量推算，随时可在目标设置中微调。",
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = QingLvColors.InkSecondary
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                        CleanCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                SoftInputField(
                                    value = calorieTargetText,
                                    onValueChange = { calorieTargetText = it },
                                    label = "每日建议摄入热量 (kcal)",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                SoftInputField(
                                    value = exerciseTargetText,
                                    onValueChange = { exerciseTargetText = it },
                                    label = "每日运动目标 (分钟)",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                SoftInputField(
                                    value = waterTargetText,
                                    onValueChange = { waterTargetText = it },
                                    label = "每日饮水目标 (杯，每杯 250ml)",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom navigation buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    SoftSecondaryButton(
                        text = "上一步",
                        onClick = { step -= 1 },
                        modifier = Modifier.width(104.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    PrimaryLimeButton(
                        text = if (step < 2) "下一步" else "开启轻律日常",
                        onClick = {
                            if (step == 0) {
                                step = 1
                            } else if (step == 1) {
                                recalculateRecommendedCalories()
                                step = 2
                            } else {
                                val curKg = currentWeightText.toFloatOrNull()
                                    ?.let { WeightConverter.displayToKg(it, weightUnit) }
                                    ?.coerceIn(20f, 300f)
                                val tgtKg = targetWeightText.toFloatOrNull()
                                    ?.let { WeightConverter.displayToKg(it, weightUnit) }
                                    ?.coerceIn(30f, 200f) ?: 60f
                                val validBirthYear = birthYearText.toIntOrNull()?.takeIf {
                                    BodyMetrics.ageFromBirthYear(it) != null
                                }

                                onComplete(
                                    UserGoals(
                                        heightCm = heightText.toFloatOrNull()?.coerceIn(100f, 250f) ?: 170f,
                                        targetWeightKg = tgtKg,
                                        dailyCalorieTarget = calorieTargetText.toIntOrNull()?.coerceIn(800, 5000) ?: 1800,
                                        dailyExerciseMinutesTarget = exerciseTargetText.toIntOrNull()?.coerceIn(5, 300) ?: 30,
                                        dailyWaterCupsTarget = waterTargetText.toIntOrNull()?.coerceIn(1, 20) ?: 8,
                                        weightUnit = weightUnit,
                                        themeMode = ThemeMode.SYSTEM,
                                        onboardingDone = true,
                                        avatarId = avatarId,
                                        nickname = nickname.trim().ifBlank { "轻律伙伴" },
                                        gender = gender,
                                        birthYear = validBirthYear,
                                        activityLevel = activityLevel
                                    ),
                                    curKg
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
