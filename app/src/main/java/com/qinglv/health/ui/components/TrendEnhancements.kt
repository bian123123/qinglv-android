package com.qinglv.health.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.data.TrendAnalytics
import com.qinglv.health.data.TrendRange
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun WeightProgressCard(
    weights: List<TrendAnalytics.DailyWeight>,
    targetWeightKg: Float,
    unit: WeightUnit,
    today: LocalDate
) {
    val mean = remember(weights, today) { TrendAnalytics.meanAt(weights, today) }
    val monthChange = remember(weights, today) { TrendAnalytics.weightChange(weights, 30, today) }
    val monthData = remember(weights, today) { TrendAnalytics.inRange(weights, 30, today) { it.date } }
    val goal = remember(weights, targetWeightKg) { TrendAnalytics.goalProgress(weights, targetWeightKg) }
    val latest = weights.lastOrNull()
    CleanCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("体重变化与进度", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TrendSummaryTile(
                    title = "近 7 日均值",
                    value = mean?.let { WeightConverter.formatWithUnit(it.kg, unit) } ?: "--",
                    detail = mean?.let { "${it.count}/7 天有记录" } ?: "暂无记录",
                    modifier = Modifier.weight(1f)
                )
                TrendSummaryTile(
                    title = "近 30 日变化",
                    value = monthChange?.let { signedWeight(it, unit) } ?: "--",
                    detail = if (monthData.size >= 2) "首末记录 · ${monthData.size} 天" else "至少两天有记录",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("自定目标进度", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
                AnimatedCounterText(
                    text = goal?.let { "${(it.fraction * 100).roundToInt()}%" } ?: "--",
                    fontSize = 14.sp,
                    color = QingLvColors.VioletPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (goal != null) {
                Spacer(Modifier.height(8.dp))
                TrendProgressTrack(goal.fraction)
                Spacer(Modifier.height(6.dp))
                Text(
                    "首次记录 ${WeightConverter.formatWithUnit(goal.initialKg, unit)} · 目标 ${WeightConverter.formatWithUnit(targetWeightKg, unit)}",
                    color = QingLvColors.InkMuted, fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            val distance = latest?.let { abs(it.kg - targetWeightKg) }
            Text(
                if (distance == null || !targetWeightKg.isFinite() || targetWeightKg <= 0f) "开始记录后可查看与自定目标的距离。"
                else if (goal == null) "与自定目标相差 ${WeightConverter.formatWithUnit(distance, unit)} · 进度需有可比较的起点。"
                else "与自定目标相差 ${WeightConverter.formatWithUnit(distance, unit)}。进度按首次记录和当前目标计算。",
                color = QingLvColors.InkSecondary, fontSize = 12.sp
            )
        }
    }
}

private fun signedWeight(kg: Float, unit: WeightUnit): String {
    val displayed = WeightConverter.kgToDisplay(kg, unit)
    return if (abs(displayed) < 0.05f) "0.0 ${unit.symbol}" else
        (if (kg > 0f) "+" else "−") + WeightConverter.formatWithUnit(abs(kg), unit)
}

@Composable
private fun TrendSummaryTile(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(QingLvColors.InputSurface).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, fontSize = 12.sp, color = QingLvColors.InkSecondary)
        AnimatedCounterText(
            text = value,
            fontSize = 19.sp,
            color = QingLvColors.InkPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(detail, fontSize = 11.sp, color = QingLvColors.InkMuted)
    }
}

@Composable
private fun TrendProgressTrack(fraction: Float, modifier: Modifier = Modifier) {
    SoftProgressBar(
        progress = fraction,
        height = 6.dp,
        color = QingLvColors.VioletPrimary,
        trackColor = QingLvColors.InputSurface,
        modifier = modifier
    )
}

@Composable
fun BodyHistoryCard(statuses: List<DailyStatus>, range: TrendRange, today: LocalDate) {
    var selectedMetric by remember { mutableStateOf(TrendAnalytics.BodyMetric.SLEEP) }
    val allSeries = remember(statuses, selectedMetric, today) { TrendAnalytics.bodySeries(statuses, selectedMetric, today) }
    val series = remember(allSeries, range, today) { TrendAnalytics.inRange(allSeries, range.days, today) { it.date } }
    val latest = series.lastOrNull()
    val baseline = series.firstOrNull()
    val value = { number: Float -> String.format(Locale.US, "%.1f", number) }
    CleanCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("身体与睡眠趋势", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
                Text(range.label, fontSize = 12.sp, color = QingLvColors.InkMuted)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TrendAnalytics.BodyMetric.entries.forEach { metric ->
                    val selected = metric == selectedMetric
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InputSurface,
                        animationSpec = tween(220),
                        label = "bodyMetricChipBg"
                    )
                    val chipText by animateColorAsState(
                        targetValue = if (selected) QingLvColors.OnVioletPrimary else QingLvColors.InkSecondary,
                        animationSpec = tween(220),
                        label = "bodyMetricChipText"
                    )
                    Column(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(chipBg)
                            .bounceClickable(pressedScale = 0.96f) { selectedMetric = metric }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            metric.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = chipText
                        )
                    }
                }
            }
            if (latest != null) {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            key(selectedMetric) {
                                AnimatedNumberText(
                                    value = latest.value,
                                    fontSize = 25.sp,
                                    color = QingLvColors.InkPrimary,
                                    format = { String.format(Locale.US, "%.1f", it) }
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = selectedMetric.unit,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.InkSecondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Text("最新 · ${latest.date}", fontSize = 11.sp, color = QingLvColors.InkMuted)
                    }
                    if (series.size >= 2 && baseline != null) {
                        val delta = latest.value - baseline.value
                        val deltaUnit = if (selectedMetric == TrendAnalytics.BodyMetric.BODY_FAT) "个百分点" else selectedMetric.unit
                        Column(horizontalAlignment = Alignment.End) {
                            AnimatedCounterText(
                                text = "${if (delta > 0.05f) "+" else ""}${value(delta)} $deltaUnit",
                                fontSize = 15.sp,
                                color = QingLvColors.VioletPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("选区首末变化", fontSize = 11.sp, color = QingLvColors.InkMuted)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            if (series.size < 2) {
                Box(Modifier.fillMaxWidth().height(92.dp), contentAlignment = Alignment.Center) {
                    Text(if (series.isEmpty()) "这个时间段还没有${selectedMetric.label}记录" else "再记录一天，即可查看趋势", fontSize = 13.sp, color = QingLvColors.InkMuted)
                }
            } else {
                val start = range.days?.let { today.minusDays(it.toLong() - 1) } ?: series.first().date
                key(selectedMetric) {
                    MetricTrendChart(series, start, today, Modifier.height(126.dp).fillMaxWidth())
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth().padding(start = 38.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(start.toString().takeLast(5), color = QingLvColors.InkMuted, fontSize = 11.sp)
                    Text("${series.size} 天有记录", color = QingLvColors.InkMuted, fontSize = 11.sp)
                    Text(today.toString().takeLast(5), color = QingLvColors.InkMuted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("仅展示已记录的数值；空白日期没有估算。", fontSize = 11.sp, color = QingLvColors.InkMuted)
        }
    }
}

@Composable
private fun MetricTrendChart(points: List<TrendAnalytics.MetricPoint>, start: LocalDate, end: LocalDate, modifier: Modifier = Modifier) {
    val lineColor = QingLvColors.SkyInk
    val gridColor = QingLvColors.DividerLight
    val pointBackdrop = QingLvColors.CardSurface
    val minValue = points.minOf { it.value }
    val maxValue = points.maxOf { it.value }
    val margin = ((maxValue - minValue) * 0.12f).coerceAtLeast(0.3f)
    val low = minValue - margin
    val high = maxValue + margin
    val span = (high - low).coerceAtLeast(0.6f)
    val mid = (high + low) / 2f
    val drawProgress = remember(points, start, end) { Animatable(0f) }
    LaunchedEffect(points, start, end) {
        drawProgress.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            listOf(high, mid, low).forEach { tick ->
                Text(
                    text = String.format(Locale.US, "%.1f", tick),
                    style = TextStyle(
                        fontSize = 10.sp,
                        color = QingLvColors.InkMuted,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Canvas(Modifier.weight(1f).fillMaxHeight()) {
            val pad = 8.dp.toPx()
            val w = (size.width - 2 * pad).coerceAtLeast(1f)
            val h = (size.height - 2 * pad).coerceAtLeast(1f)
            val progress = drawProgress.value
            repeat(3) { idx ->
                val y = pad + h * idx / 2f
                drawLine(gridColor, Offset(pad, y), Offset(pad + w, y), strokeWidth = 1.dp.toPx())
            }
            val positions = points.map { p ->
                Offset(pad + w * TrendAnalytics.xFraction(p.date, start, end), pad + h * (1f - (p.value - low) / span))
            }
            clipRect(right = pad + w * progress + 0.5f) {
                positions.zipWithNext().forEachIndexed { idx, (p1, p2) ->
                    val gap = ChronoUnit.DAYS.between(points[idx].date, points[idx + 1].date)
                    drawLine(lineColor, p1, p2, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = if (gap > 1) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f) else null)
                }
                positions.forEachIndexed { idx, point ->
                    val reveal = (progress * (positions.size + 1f) - idx).coerceIn(0f, 1f)
                    drawCircle(pointBackdrop, 4.dp.toPx() * reveal, point)
                    drawCircle(lineColor, 2.5.dp.toPx() * reveal, point)
                }
            }
        }
    }
}

@Composable
fun WeeklyCoverageCard(coverage: TrendAnalytics.WeeklyCoverage, today: LocalDate) {
    CleanCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("本周记录与目标", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
            Spacer(Modifier.height(4.dp))
            Text("${today.minusDays(6)} 至 $today", fontSize = 12.sp, color = QingLvColors.InkMuted)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    AnimatedCounterText(
                        text = "${coverage.recordedDays}/${coverage.totalDays} 天",
                        fontSize = 26.sp,
                        color = QingLvColors.InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text("至少有一项健康记录", fontSize = 12.sp, color = QingLvColors.InkSecondary)
                }
                AnimatedCounterText(
                    text = "${(100f * coverage.recordedDays / coverage.totalDays.coerceAtLeast(1)).roundToInt()}%",
                    fontSize = 20.sp,
                    color = QingLvColors.VioletPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            TrendProgressTrack(coverage.recordedDays.toFloat() / coverage.totalDays.coerceAtLeast(1))
            Spacer(Modifier.height(16.dp))
            Text("记录覆盖", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
            Spacer(Modifier.height(4.dp))
            CoverageRow("体重", coverage.weightDays, coverage.totalDays)
            CoverageRow("饮食", coverage.mealDays, coverage.totalDays)
            CoverageRow("饮水", coverage.waterRecordedDays, coverage.totalDays)
            CoverageRow("运动", coverage.exerciseRecordedDays, coverage.totalDays)
            CoverageRow("身体状态", coverage.bodyStatusDays, coverage.totalDays)
            Spacer(Modifier.height(12.dp))
            Text("按当前目标回看（仅已记录天数）", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
            Spacer(Modifier.height(4.dp))
            CoverageRow("饮水达标", coverage.waterGoalDays, coverage.waterRecordedDays)
            CoverageRow("运动达标", coverage.exerciseGoalDays, coverage.exerciseRecordedDays)
            CoverageRow("热量记录未超过目标", coverage.calorieTargetDays, coverage.calorieRecordedDays)
            Spacer(Modifier.height(8.dp))
            Text("未记录不等于未完成；饮食与热量数据仅供记录参考，不用于评估健康状况。",
                fontSize = 11.sp, color = QingLvColors.InkMuted)
        }
    }
}

@Composable
private fun CoverageRow(label: String, count: Int?, total: Int) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = QingLvColors.InkSecondary, modifier = Modifier.weight(1f))
        Box(Modifier.width(64.dp)) {
            TrendProgressTrack(if (count != null && total > 0) count.toFloat() / total else 0f)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (count != null && total > 0) "$count/$total 天" else "--",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = QingLvColors.InkPrimary,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.End
            ),
            modifier = Modifier.width(52.dp)
        )
    }
}
