package com.qinglv.health.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.AnimatedCounterText
import com.qinglv.health.ui.components.AnimatedNumberText
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.dietRecordDateLabel
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeroHealthCard(
    state: HealthUiState,
    onOpenGoals: () -> Unit,
    onOpenTrends: () -> Unit
) {
    val weight = remember(state.allWeights, state.selectedDate) {
        weightOverview(state.allWeights, state.selectedDate)
    }
    val goals = state.goals
    val lime = QingLvColors.LimeAccent
    val muted = QingLvColors.HeroSubtext
    val excess = state.calorieExceeded
    val heat = if (excess > 0) Color(0xFFFFB98A) else lime
    val gradient = Brush.linearGradient(
        listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroMid, QingLvColors.PlumHeroEnd)
    )
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(gradient)
            .padding(horizontal = 19.dp, vertical = 17.dp)
    ) {
        val narrow = maxWidth < 272.dp * LocalDensity.current.fontScale
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (narrow) {
                WeightReading(state, weight, onOpenGoals)
                WeightTrend(weight.week, state.weightUnit, onOpenTrends)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1.25f)) { WeightReading(state, weight, onOpenGoals) }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) { WeightTrend(weight.week, state.weightUnit, onOpenTrends) }
                }
            }
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.13f)))
            val calories = state.netCalories
            val minutes = state.totalExerciseMinutes
            val calTarget = goals.dailyCalorieTarget
            val exTarget = goals.dailyExerciseMinutesTarget
            TwoMetrics(narrow,
                first = { GoalProgress("净摄入", calories, calTarget, "kcal", heat) },
                second = { GoalProgress("运动", minutes, exTarget, "分钟", Color(0xFFB8ACFF)) }
            )
            val balance = if (excess > 0) "超出 $excess kcal" else "剩余 ${state.calorieRemaining} kcal"
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "摄入 ${state.totalCaloriesIn} − 运动消耗\u00a0${state.totalCaloriesBurned}",
                    modifier = Modifier.padding(end = 6.dp), color = muted, fontSize = 12.sp, lineHeight = 17.sp
                )
                Text(balance, fontSize = 12.sp, color = heat, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WeightReading(state: HealthUiState, weight: WeightOverview, onOpenGoals: () -> Unit) {
    val unit = state.weightUnit
    val muted = QingLvColors.HeroSubtext
    val kg = weight.latest?.weightKg
    val target = state.goals.targetWeightKg
    val label = when {
        weight.latest == null -> "体重"
        weight.latest.date != state.selectedDate.toString() ->
            "最近 · ${dietRecordDateLabel(LocalDate.parse(weight.latest.date))}"
        state.isTodaySelected -> "今日体重"
        else -> "当日体重"
    }
    Column {
        Text(label, fontSize = 13.sp, lineHeight = 18.sp, color = muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (kg != null) {
                AnimatedNumberText(
                    value = WeightConverter.kgToDisplay(kg, unit),
                    fontSize = 38.sp,
                    lineHeight = 46.sp,
                    color = Color.White,
                    modifier = Modifier.alignByBaseline(),
                    format = { String.format(Locale.US, "%.1f", it) }
                )
            } else {
                Text(
                    "—",
                    fontSize = 38.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold,
                    color = Color.White, modifier = Modifier.alignByBaseline()
                )
            }
            Spacer(Modifier.width(5.dp))
            Text(unit.symbol, color = muted, fontSize = 15.sp, modifier = Modifier.alignByBaseline())
        }
        val previous = weight.previous
        if (kg != null && previous != null) {
            val delta = kg - previous.weightKg
            val change = if (abs(delta) < 0.001f) "持平" else {
                val arrow = if (delta > 0) "↑" else "↓"
                "$arrow ${WeightConverter.formatWithUnit(abs(delta), unit)}"
            }
            Text("较上次 $change", fontSize = 12.sp, lineHeight = 17.sp, color = QingLvColors.LimeAccent)
        }
        val goal = when {
            kg == null -> "目标 ${WeightConverter.formatWithUnit(target, unit)}"
            abs(kg - target) < 0.001f -> "已达到目标体重"
            else -> "距目标 ${WeightConverter.formatWithUnit(abs(kg - target), unit)}"
        }
        Row(
            modifier = Modifier.bounceClickable(onClick = onOpenGoals).padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(goal, color = muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f, false))
            Icon(Icons.Rounded.ChevronRight, "设置目标", Modifier.size(15.dp), tint = muted)
        }
    }
}

@Composable
private fun WeightTrend(week: List<Float?>, unit: WeightUnit, onClick: () -> Unit) {
    val values = week.filterNotNull()
    val lime = QingLvColors.LimeAccent
    val muted = QingLvColors.HeroSubtext
    val description = week.joinToString("，") { it?.let { v -> WeightConverter.formatWithUnit(v, unit) } ?: "未记录" }
    Column(
        modifier = Modifier.fillMaxWidth().bounceClickable(onClick = onClick)
            .semantics { contentDescription = "查看体重趋势，近七天依次为$description" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("近 7 天", color = muted, fontSize = 12.sp, lineHeight = 17.sp)
            Icon(Icons.Rounded.ChevronRight, null, Modifier.size(15.dp), tint = muted)
        }
        if (values.size < 2) {
            Box(Modifier.heightIn(min = 60.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (values.isEmpty()) "还没有称重记录" else "再记录一天看趋势",
                    color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center
                )
            }
            return@Column
        }
        val low = values.min()
        val high = values.max()
        val range = (high - low).coerceAtLeast(0.5f)
        Canvas(Modifier.padding(top = 8.dp, start = 6.dp, end = 6.dp).fillMaxWidth().height(55.dp)) {
            val mid = (low + high) / 2f
            val points = week.mapIndexedNotNull { i, kg ->
                kg?.let { Offset(i * size.width / 6, size.height * (0.5f - 0.72f * (it - mid) / range)) }
            }
            for (i in 0..2) {
                val y = size.height * i / 2f
                drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(path, Brush.verticalGradient(listOf(lime.copy(alpha = 0.24f), lime.copy(alpha = 0f))))
            val gap = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            points.zipWithNext().forEach { (a, b) ->
                drawLine(lime, a, b, 2.dp.toPx(), StrokeCap.Round,
                    pathEffect = if (b.x - a.x > size.width / 5f) gap else null)
            }
            points.forEach { drawCircle(lime, 2.6.dp.toPx(), it) }
            drawCircle(lime.copy(alpha = 0.25f), 7.dp.toPx(), points.last())
            drawCircle(lime, 4.dp.toPx(), points.last())
        }
    }
}

@Composable
private fun TwoMetrics(narrow: Boolean, first: @Composable () -> Unit, second: @Composable () -> Unit) {
    if (narrow) {
        first()
        second()
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Box(Modifier.weight(1f)) { first() }
            Box(Modifier.weight(1f)) { second() }
        }
    }
}

@Composable
private fun GoalProgress(label: String, value: Int, target: Int, unit: String, color: Color) {
    Column {
        Text(label, fontSize = 12.sp, lineHeight = 16.sp, color = QingLvColors.HeroSubtext)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedNumberText(
                value = value.toFloat(),
                fontSize = 19.sp,
                lineHeight = 24.sp,
                color = Color.White,
                modifier = Modifier.alignByBaseline(),
                format = { it.roundToInt().toString() }
            )
            Text(" / $target $unit", fontSize = 12.sp, color = QingLvColors.HeroSubtext, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.height(6.dp))
        SoftProgressBar(
            progress = value.toFloat() / target.coerceAtLeast(1), color = color,
            trackColor = Color.White.copy(alpha = 0.16f), height = 5.dp
        )
    }
}

@Composable
internal fun QuickRecords(
    state: HealthUiState,
    onWeight: () -> Unit,
    onMeal: () -> Unit,
    onWorkout: () -> Unit,
    onWater: () -> Unit
) {
    val weight = state.dayWeights.firstOrNull()?.let { WeightConverter.formatWithUnit(it.weightKg, state.weightUnit) }
    val water = "${state.dayWaterCups}/${state.goals.dailyWaterCupsTarget} 杯"
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 306.dp * LocalDensity.current.fontScale
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickRecord("称体重", weight ?: "未称重", Icons.Rounded.MonitorWeight,
                    QingLvColors.VioletSoft, QingLvColors.VioletPrimary, Modifier.weight(1f), onWeight)
                QuickRecord("记饮食", "${state.totalCaloriesIn} kcal", Icons.Rounded.Restaurant,
                    QingLvColors.PeachSoft, QingLvColors.PeachInk, Modifier.weight(1f), onMeal)
                if (!narrow) {
                    ActivityActions(state, water, onWorkout, onWater)
                }
            }
            if (narrow) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActivityActions(state, water, onWorkout, onWater)
                }
            }
        }
    }
}

@Composable
private fun RowScope.ActivityActions(state: HealthUiState, water: String, onWorkout: () -> Unit, onWater: () -> Unit) {
    QuickRecord("记运动", "${state.totalExerciseMinutes} 分钟", Icons.AutoMirrored.Rounded.DirectionsRun,
        QingLvColors.MintSoft, QingLvColors.MintInk, Modifier.weight(1f), onWorkout)
    QuickRecord("喝水 +1", water, Icons.Rounded.WaterDrop,
        QingLvColors.SkySoft, QingLvColors.SkyInk, Modifier.weight(1f), onWater)
}

@Composable
private fun QuickRecord(
    label: String, value: String, icon: ImageVector, background: Color, tint: Color,
    modifier: Modifier, onClick: () -> Unit
) {
    CleanCard(modifier = modifier.bounceClickable(pressedScale = 0.94f, onClick = onClick), cornerRadius = 19.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(13.dp)).background(background), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(20.dp), tint = tint)
            }
            Spacer(Modifier.height(7.dp))
            Text(label, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
            AnimatedCounterText(
                text = value,
                fontSize = 12.sp,
                color = QingLvColors.InkMuted,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
