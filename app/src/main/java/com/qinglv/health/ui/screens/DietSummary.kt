package com.qinglv.health.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.MealEntry
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.AnimatedCounterText
import com.qinglv.health.ui.components.AnimatedNumberText
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.theme.QingLvColors
import kotlin.math.roundToInt

// Manual records can omit all three values. Do not present missing data as a measured zero.
internal data class MealNutrition(
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val reported: Int,
    val count: Int
) {
    fun grams(value: Int) = if (reported == 0) "—" else "$value g"

    fun description(): String = if (reported == 0) "未填写营养素"
        else "蛋白质 ${protein}g · 碳水 ${carbs}g · 脂肪 ${fat}g"
}

internal fun List<MealEntry>.nutrition() = MealNutrition(
    protein = sumOf { it.proteinG },
    carbs = sumOf { it.carbsG },
    fat = sumOf { it.fatG },
    reported = count { it.proteinG > 0 || it.carbsG > 0 || it.fatG > 0 },
    count = size
)

internal val HealthUiState.netCalorieProgress: Float
    get() = (netCalories.toFloat() / goals.dailyCalorieTarget.coerceAtLeast(1)).coerceIn(0f, 1f)

@Composable
internal fun DietSummary(state: HealthUiState) {
    val macros = remember(state.dayMeals) { state.dayMeals.nutrition() }
    val preset = state.goals.macroPreset
    val targetCalories = state.goals.dailyCalorieTarget.coerceAtLeast(1)
    val proteinTarget = (targetCalories * preset.proteinRatio / 4f).roundToInt().coerceAtLeast(1)
    val carbsTarget = (targetCalories * preset.carbsRatio / 4f).roundToInt().coerceAtLeast(1)
    val fatTarget = (targetCalories * preset.fatRatio / 9f).roundToInt().coerceAtLeast(1)
    val exceeded = state.calorieExceeded > 0
    val accent by animateColorAsState(
        targetValue = if (exceeded) Color(0xFFFFB98A) else QingLvColors.LimeAccent,
        animationSpec = tween(260),
        label = "dietEnergyAccent"
    )
    val scale = LocalDensity.current.fontScale
    val background = Brush.linearGradient(
        listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroMid, QingLvColors.PlumHeroEnd)
    )
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(background, RoundedCornerShape(26.dp)).padding(18.dp)
    ) {
        val narrow = maxWidth < 266.dp * scale
        val stackMacros = maxWidth < 214.dp * scale
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (narrow) {
                EnergyRing(state, accent)
                Spacer(Modifier.height(12.dp))
                EnergyBreakdown(state)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EnergyRing(state, accent)
                    Spacer(Modifier.width(22.dp))
                    EnergyBreakdown(state)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Color.White.copy(alpha = 0.14f))
            if (stackMacros) {
                Macro("蛋白质", macros.protein.takeIf { macros.reported > 0 }, proteinTarget, Color(0xFF85DEFF), inline = true)
                Spacer(Modifier.height(8.dp))
                Macro("碳水", macros.carbs.takeIf { macros.reported > 0 }, carbsTarget, Color(0xFFFFC88A), inline = true)
                Spacer(Modifier.height(8.dp))
                Macro("脂肪", macros.fat.takeIf { macros.reported > 0 }, fatTarget, Color(0xFFC4AEFF), inline = true)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    Macro("蛋白质", macros.protein.takeIf { macros.reported > 0 }, proteinTarget, Color(0xFF85DEFF))
                    Macro("碳水", macros.carbs.takeIf { macros.reported > 0 }, carbsTarget, Color(0xFFFFC88A))
                    Macro("脂肪", macros.fat.takeIf { macros.reported > 0 }, fatTarget, Color(0xFFC4AEFF))
                }
            }
            if (macros.reported < macros.count) {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (macros.reported == 0) "已记热量，暂无营养素数据"
                    else "营养素仅统计已填写的 ${macros.reported} 项食物",
                    fontSize = 12.sp, color = QingLvColors.HeroSubtext
                )
            }
        }
    }
}

@Composable
private fun EnergyRing(state: HealthUiState, accent: Color) {
    val exceeded = state.calorieExceeded > 0
    val amount = if (exceeded) state.calorieExceeded else state.calorieRemaining
    val progress by animateFloatAsState(state.netCalorieProgress, tween(500), label = "netCalories")
    val scale = LocalDensity.current.fontScale
    Box(
        modifier = Modifier.size(122.dp * scale.coerceIn(1f, 1.65f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().progressSemantics(state.netCalorieProgress)) {
            val stroke = 9.dp.toPx()
            val radius = (size.minDimension - stroke) / 2
            drawCircle(Color.White.copy(alpha = 0.14f), radius, style = Stroke(stroke))
            if (progress > 0f) {
                drawArc(
                    accent, -90f, progress * 360f, false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (exceeded) "超出目标" else "剩余热量", color = QingLvColors.HeroSubtext, fontSize = 12.sp, lineHeight = 16.sp)
            AnimatedNumberText(
                value = amount.toFloat(),
                fontSize = when {
                    amount >= 100000 -> 19.sp
                    amount >= 10000 -> 23.sp
                    else -> 29.sp
                },
                color = accent,
                format = { it.roundToInt().toString() }
            )
            Text("kcal", color = QingLvColors.HeroSubtext, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun EnergyBreakdown(state: HealthUiState) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EnergyRow("食物摄入", state.totalCaloriesIn)
        EnergyRow("运动消耗", state.totalCaloriesBurned)
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        EnergyRow("净摄入", state.netCalories, highlight = true)
        EnergyRow("每日目标", state.goals.dailyCalorieTarget)
    }
}

@Composable
private fun EnergyRow(label: String, value: Int, highlight: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = QingLvColors.HeroSubtext, fontSize = 13.sp, lineHeight = 18.sp)
        AnimatedNumberText(
            value = value.toFloat(),
            fontSize = if (highlight) 18.sp else 14.sp,
            lineHeight = 21.sp,
            color = Color.White,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            format = { it.roundToInt().toString() }
        )
    }
}

@Composable
private fun Macro(label: String, value: Int?, target: Int, color: Color, inline: Boolean = false) {
    val over = value != null && target > 0 && value > target
    val valueColor = if (over) Color(0xFFFFB98A) else Color.White
    val progress = if (value == null || target <= 0) 0f else (value.toFloat() / target).coerceIn(0f, 1f)
    val name: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(if (over) Color(0xFFFFB98A) else color, CircleShape))
            Spacer(Modifier.width(5.dp))
            Text(label, fontSize = 12.sp, lineHeight = 18.sp, color = QingLvColors.HeroSubtext)
        }
    }
    val number: @Composable () -> Unit = {
        if (value == null) {
            Text("— / ${target}g", fontSize = 13.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.HeroSubtext)
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedNumberText(
                    value = value.toFloat(),
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    color = valueColor,
                    fontWeight = FontWeight.SemiBold,
                    format = { it.roundToInt().toString() }
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "g / ${target}g",
                    fontSize = 10.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.HeroSubtext
                )
            }
        }
    }
    if (inline) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                name()
                number()
            }
            Spacer(Modifier.height(4.dp))
            SoftProgressBar(
                progress = progress,
                height = 4.dp,
                color = if (over) Color(0xFFFFB98A) else color,
                trackColor = Color.White.copy(alpha = 0.14f)
            )
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            name()
            Spacer(Modifier.height(2.dp))
            number()
            Spacer(Modifier.height(5.dp))
            Box(Modifier.width(72.dp)) {
                SoftProgressBar(
                    progress = progress,
                    height = 4.dp,
                    color = if (over) Color(0xFFFFB98A) else color,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }
        }
    }
}

@Composable
internal fun WaterTracker(cups: Int, target: Int, cupSizeMl: Int = 250, onAdjust: (Int) -> Unit) {
    val goal = target.coerceAtLeast(1)
    val progress = (cups.toFloat() / goal).coerceIn(0f, 1f)
    val fill by animateFloatAsState(progress, tween(420), label = "waterCups")
    val blue = QingLvColors.SkyInk
    val track = QingLvColors.SkySoft
    CleanCard(Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
        Row(
            Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(38.dp).background(track, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.WaterDrop, null, Modifier.size(22.dp), tint = blue)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                AnimatedCounterText(
                    text = "饮水  $cups / $goal 杯",
                    fontSize = 15.sp,
                    color = QingLvColors.InkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Canvas(Modifier.fillMaxWidth().padding(vertical = 5.dp).height(6.dp).progressSemantics(progress)) {
                    val segments = if (goal <= 16) goal else 1
                    val gap = 3.dp.toPx()
                    val width = (size.width - gap * (segments - 1)).coerceAtLeast(0f) / segments
                    repeat(segments) { i ->
                        val start = Offset((width + gap) * i, 0f)
                        val fraction = (fill * segments - i).coerceIn(0f, 1f)
                        val radius = CornerRadius(size.height / 2)
                        drawRoundRect(track, start, Size(width, size.height), radius)
                        if (fraction > 0) drawRoundRect(blue, start, Size(width * fraction, size.height), radius)
                    }
                }
                val detail = if (cups >= goal) "已达标" else "还差 ${goal - cups} 杯"
                AnimatedCounterText(
                    text = "${cups * cupSizeMl} ml · $detail",
                    fontSize = 12.sp,
                    color = QingLvColors.InkSecondary,
                    fontWeight = FontWeight.Normal
                )
            }
            Spacer(Modifier.width(8.dp))
            SoftIconButton(Icons.Rounded.Remove, "减少一杯饮水", { onAdjust(-1) },
                enabled = cups > 0, containerColor = QingLvColors.InputSurface)
            SoftIconButton(Icons.Rounded.Add, "喝水加一杯，${cupSizeMl} 毫升", { onAdjust(1) },
                enabled = cups < 30, tint = QingLvColors.OnVioletPrimary, containerColor = QingLvColors.VioletPrimary)
        }
    }
}
