package com.qinglv.health.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.BodyMetrics
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

@Composable
fun BodyDossierScreen(
    uiState: HealthUiState,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenGoals: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val goals = uiState.goals
    val unit = uiState.weightUnit
    val sortedWeights = uiState.allWeights.sortedWith(compareBy({ it.date }, { it.createdAt }))
    val firstWeight = sortedWeights.firstOrNull()
    val latestWeight = sortedWeights.lastOrNull()

    val sortedStatuses = uiState.allDailyStatuses.sortedBy { it.date }
    val latestBodyFat = sortedStatuses.lastOrNull { it.bodyFatPercent != null }?.bodyFatPercent
    val firstBodyFat = sortedStatuses.firstOrNull { it.bodyFatPercent != null }?.bodyFatPercent
    val latestWaist = sortedStatuses.lastOrNull { it.waistCm != null }?.waistCm
    val firstWaist = sortedStatuses.firstOrNull { it.waistCm != null }?.waistCm

    val earliestDate = (uiState.loggedDates + sortedWeights.map { it.date })
        .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        .minOrNull()
    val companionDays = earliestDate?.let {
        (ChronoUnit.DAYS.between(it, LocalDate.now()) + 1L).coerceAtLeast(1L).toInt()
    }

    val age = uiState.ageYears ?: BodyMetrics.DEFAULT_ESTIMATE_AGE
    val bmr = uiState.bmr
    val tdee = uiState.tdee
    val recommendedKcal = latestWeight?.let {
        BodyMetrics.recommendedCalories(
            currentWeightKg = it.weightKg,
            targetWeightKg = goals.targetWeightKg,
            heightCm = goals.heightCm,
            gender = goals.gender,
            ageYears = age,
            activityLevel = goals.activityLevel
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .bounceClickable(pressedScale = 0.90f, onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = QingLvColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "身体档案",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    if (companionDays != null) {
                        Text(
                            text = "轻律已陪伴第 $companionDays 天",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(pressedScale = 0.94f, onClick = onEditProfile)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "编辑资料",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                }
            }
        }

        // Section 1: Start vs Now Summary Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    DossierSectionHeader(
                        title = "起点与现状",
                        trailing = firstWeight?.let { "始于 ${it.date}" }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val weightDelta = if (firstWeight != null && latestWeight != null && sortedWeights.size >= 2) {
                            latestWeight.weightKg - firstWeight.weightKg
                        } else null
                        val weightDeltaLabel = weightDelta?.let { d ->
                            val v = WeightConverter.formatValue(abs(d), unit)
                            when {
                                d < -0.05f -> "累计 -$v ${unit.symbol}"
                                d > 0.05f -> "累计 +$v ${unit.symbol}"
                                else -> "与起点持平"
                            }
                        } ?: if (latestWeight != null) "首次记录" else "暂无记录"

                        DossierHeroStat(
                            label = "当前体重",
                            value = latestWeight?.let { WeightConverter.formatValue(it.weightKg, unit) } ?: "--",
                            unit = if (latestWeight != null) unit.symbol else "",
                            sub = weightDeltaLabel,
                            subColor = if (weightDelta != null && weightDelta < -0.05f) QingLvColors.MintInk else QingLvColors.InkMuted,
                            modifier = Modifier.weight(1f)
                        )

                        val fatDelta = if (firstBodyFat != null && latestBodyFat != null && firstBodyFat != latestBodyFat) {
                            latestBodyFat - firstBodyFat
                        } else null
                        DossierHeroStat(
                            label = "最新体脂",
                            value = latestBodyFat?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                            unit = if (latestBodyFat != null) "%" else "",
                            sub = fatDelta?.let { String.format(Locale.US, "变化 %+.1f%%", it) }
                                ?: (latestBodyFat?.let { BodyMetrics.bodyFatStatus(it, goals.gender) } ?: "未记录"),
                            subColor = QingLvColors.InkMuted,
                            modifier = Modifier.weight(1f)
                        )

                        val waistDelta = if (firstWaist != null && latestWaist != null && firstWaist != latestWaist) {
                            latestWaist - firstWaist
                        } else null
                        DossierHeroStat(
                            label = "最新腰围",
                            value = latestWaist?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                            unit = if (latestWaist != null) "cm" else "",
                            sub = waistDelta?.let { String.format(Locale.US, "变化 %+.1fcm", it) }
                                ?: (latestWaist?.let { BodyMetrics.waistStatus(it, goals.gender) } ?: "未记录"),
                            subColor = QingLvColors.InkMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Section 2: BMI Scale Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    val bmi = uiState.bmi
                    DossierSectionHeader(
                        title = "BMI 身体质量指数",
                        trailing = bmi?.let { BodyMetrics.bmiStatus(it) } ?: "待称重"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (bmi != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format(Locale.US, "%.1f", bmi),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "中国成人参考标准 (WS/T 428)",
                                fontSize = 11.sp,
                                color = QingLvColors.InkMuted,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        BmiRangeBar(bmi = bmi)
                    } else {
                        Text(
                            text = "记录一次体重后，这里会自动计算你的 BMI 与健康区间定位。",
                            fontSize = 13.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
            }
        }

        // Section 3: Metabolism & Energy Baseline Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    DossierSectionHeader(
                        title = "代谢与热量基线",
                        trailing = "调整目标 ›",
                        onTrailingClick = onOpenGoals
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    DossierMetricRow(
                        label = "基础代谢 BMR",
                        hint = "静息状态下每日基础能量消耗",
                        value = bmr?.let { "$it kcal" } ?: "--"
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierMetricRow(
                        label = "每日总消耗 TDEE",
                        hint = "结合「${goals.activityLevel.shortLabel}」活动系数估算",
                        value = tdee?.let { "$it kcal" } ?: "--"
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierMetricRow(
                        label = "科学建议摄入",
                        hint = "按目标体重 ${WeightConverter.formatWithUnit(goals.targetWeightKg, unit)} 推算",
                        value = recommendedKcal?.let { "$it kcal" } ?: "--",
                        valueColor = QingLvColors.VioletPrimary
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierMetricRow(
                        label = "当前每日热量目标",
                        hint = "你在健康目标中设定的每日上限",
                        value = "${goals.dailyCalorieTarget} kcal"
                    )
                }
            }
        }

        // Section 4: Body Composition References Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    DossierSectionHeader(title = "体脂与腰围参考")
                    Spacer(modifier = Modifier.height(6.dp))
                    DossierMetricRow(
                        label = "体脂率",
                        hint = BodyMetrics.bodyFatReferenceText(goals.gender),
                        value = latestBodyFat?.let {
                            val status = BodyMetrics.bodyFatStatus(it, goals.gender)
                            if (status != null) "${String.format(Locale.US, "%.1f", it)}% · $status"
                            else "${String.format(Locale.US, "%.1f", it)}%"
                        } ?: "未记录"
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierMetricRow(
                        label = "腰围",
                        hint = BodyMetrics.waistReferenceText(goals.gender),
                        value = latestWaist?.let {
                            val status = BodyMetrics.waistStatus(it, goals.gender)
                            if (status != null) "${String.format(Locale.US, "%.1f", it)} cm · $status"
                            else "${String.format(Locale.US, "%.1f", it)} cm"
                        } ?: "未记录"
                    )
                }
            }
        }

        // Section 5: Basic Profile Facts Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    DossierSectionHeader(
                        title = "基础档案",
                        trailing = "修改 ›",
                        onTrailingClick = onEditProfile
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    DossierSimpleRow("性别", goals.gender.label)
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierSimpleRow(
                        "年龄",
                        uiState.ageYears?.let { "${it}岁（${goals.birthYear}年）" } ?: "未设置（默认按 28 岁估算）"
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierSimpleRow("身高", "${String.format(Locale.US, "%.0f", goals.heightCm)} cm")
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierSimpleRow("日常活动量", goals.activityLevel.label)
                    HorizontalDivider(color = QingLvColors.DividerLight)
                    DossierSimpleRow("目标体重", WeightConverter.formatWithUnit(goals.targetWeightKg, unit))
                }
            }
        }
    }
}

@Composable
private fun DossierSectionHeader(
    title: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = 12.sp,
                fontWeight = if (onTrailingClick != null) FontWeight.SemiBold else FontWeight.Medium,
                color = if (onTrailingClick != null) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                modifier = if (onTrailingClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .bounceClickable(onClick = onTrailingClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                } else Modifier
            )
        }
    }
}

@Composable
private fun DossierHeroStat(
    label: String,
    value: String,
    unit: String,
    sub: String,
    subColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = QingLvColors.InkMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = unit,
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = sub,
            fontSize = 11.sp,
            color = subColor,
            maxLines = 1
        )
    }
}

@Composable
private fun BmiRangeBar(bmi: Float) {
    val minBmi = 15f
    val maxBmi = 33f
    val fraction = ((bmi - minBmi) / (maxBmi - minBmi)).coerceIn(0.02f, 0.98f)

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val totalWidth = maxWidth
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(Modifier.weight(3.5f).fillMaxSize().background(QingLvColors.SkyInk.copy(alpha = 0.55f)))
                Box(Modifier.weight(5.5f).fillMaxSize().background(QingLvColors.MintInk.copy(alpha = 0.75f)))
                Box(Modifier.weight(4.0f).fillMaxSize().background(QingLvColors.PeachInk.copy(alpha = 0.65f)))
                Box(Modifier.weight(5.0f).fillMaxSize().background(QingLvColors.PeachInk.copy(alpha = 0.95f)))
            }
            Box(
                modifier = Modifier
                    .offset(x = (totalWidth - 14.dp) * fraction)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(QingLvColors.CardSurface)
                    .border(3.dp, QingLvColors.VioletPrimary, CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("偏轻 <18.5", fontSize = 10.sp, color = QingLvColors.InkMuted)
            Text("理想 18.5–23.9", fontSize = 10.sp, color = QingLvColors.MintInk, fontWeight = FontWeight.Medium)
            Text("偏重 24–27.9", fontSize = 10.sp, color = QingLvColors.InkMuted)
            Text("肥胖 ≥28", fontSize = 10.sp, color = QingLvColors.InkMuted)
        }
    }
}

@Composable
private fun DossierMetricRow(
    label: String,
    hint: String,
    value: String,
    valueColor: Color = QingLvColors.InkPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = hint,
                fontSize = 11.sp,
                color = QingLvColors.InkMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun DossierSimpleRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            color = QingLvColors.InkSecondary
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = QingLvColors.InkPrimary
        )
    }
}
