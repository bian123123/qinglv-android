package com.qinglv.health.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.TrendRange
import com.qinglv.health.data.TrendAnalytics
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.data.WeeklyDaySummary
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.BodyHistoryCard
import com.qinglv.health.ui.components.WeeklyCoverageCard
import com.qinglv.health.ui.components.WeightProgressCard
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

@Composable
fun TrendsScreen(
    uiState: HealthUiState,
    onToggleWeightUnit: () -> Unit,
    onAddWeight: () -> Unit,
    onEditWeight: (WeightEntry) -> Unit,
    onDeleteWeight: (WeightEntry) -> Unit
) {
    var selectedRange by remember { mutableStateOf(TrendRange.DAYS_30) }
    var weeklyChartMode by remember { mutableIntStateOf(0) } // 0 = 热量摄入, 1 = 运动分钟
    val unit = uiState.weightUnit

    // Trends always describe calendar history through today, not the selected date in Today's diary.
    val today = LocalDate.now()
    val weights = remember(uiState.allWeights, today) { TrendAnalytics.dailyWeights(uiState.allWeights, today) }
    val latest = weights.lastOrNull()
    val latestWeightKg = latest?.kg
    val targetWeightKg = uiState.goals.targetWeightKg
    val diffKg = latestWeightKg?.let { it - targetWeightKg }
    val heightMeters = uiState.goals.heightCm / 100f
    val bmi = if (latestWeightKg != null && heightMeters.isFinite() && heightMeters > 0f) {
        (latestWeightKg / (heightMeters * heightMeters)).takeIf { it.isFinite() }
    } else null

    val filteredWeights = remember(weights, selectedRange, today) {
        TrendAnalytics.inRange(weights, selectedRange.days, today) { it.date }
    }
    val movingMeans = remember(weights, filteredWeights) {
        TrendAnalytics.movingMeans(weights, filteredWeights)
    }
    val currentWeek = remember(uiState.weeklySummaries, today) {
        uiState.weeklySummaries.filter { day ->
            val date = runCatching { LocalDate.parse(day.date) }.getOrNull()
            date != null && date >= today.minusDays(6) && date <= today
        }
    }
    val weekCaloriesLogged = currentWeek.filter { it.caloriesIn > 0 || it.date in uiState.mealRecordDates }
    val avgWeekCalories = if (weekCaloriesLogged.isNotEmpty()) {
        weekCaloriesLogged.sumOf { it.caloriesIn } / weekCaloriesLogged.size
    } else 0
    val weekTotalMinutes = currentWeek.sumOf { it.exerciseMinutes }
    val weekWeightDeltaKg = remember(weights, today) { TrendAnalytics.weightChange(weights, 7, today) }
    val coverage = remember(uiState.loggedDates, weights, uiState.allDailyStatuses, currentWeek, uiState.goals, today, uiState.mealRecordDates) {
        TrendAnalytics.weeklyCoverage(uiState.loggedDates, weights, uiState.allDailyStatuses, currentWeek, uiState.goals, today, uiState.mealRecordDates)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TRENDS · 轻律记录",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = QingLvColors.VioletPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "体重与趋势",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CleanCard(
                        cornerRadius = 16.dp,
                        modifier = Modifier.bounceClickable(pressedScale = 0.92f, onClick = onToggleWeightUnit)
                    ) {
                        Text(
                            text = if (unit == WeightUnit.KG) "kg ⇄ 斤" else "斤 ⇄ kg",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(QingLvColors.VioletSoft)
                            .bounceClickable(pressedScale = 0.92f, onClick = onAddWeight)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = QingLvColors.VioletPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "记体重",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.VioletPrimary
                            )
                        }
                    }
                }
            }
        }

        // Latest Weight + BMI Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                        )
                    )
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "最新体重",
                            fontSize = 13.sp,
                            color = QingLvColors.HeroSubtext
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "BMI ${bmi?.let { String.format(Locale.US, "%.1f", it) } ?: "--"} · 参考",
                                fontSize = 12.sp,
                                color = QingLvColors.LimeAccent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = latestWeightKg?.let { WeightConverter.formatValue(it, unit) } ?: "--",
                            style = TextStyle(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = unit.symbol,
                            fontSize = 16.sp,
                            color = QingLvColors.HeroSubtext,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val targetFormatted = WeightConverter.formatWithUnit(targetWeightKg, unit)
                    val targetText = when {
                        diffKg == null -> "记录一次体重，开启你的变化曲线"
                        abs(diffKg) < 0.05f -> "当前记录接近自定目标 $targetFormatted"
                        diffKg > 0 -> "比自定目标 $targetFormatted 高 ${WeightConverter.formatWithUnit(diffKg, unit)}"
                        else -> "比自定目标 $targetFormatted 低 ${WeightConverter.formatWithUnit(-diffKg, unit)}"
                    }
                    Text(
                        text = targetText,
                        fontSize = 13.sp,
                        color = QingLvColors.HeroSubtext
                    )
                    if (latest != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("记录日期 ${latest.date}", fontSize = 11.sp, color = QingLvColors.HeroSubtext)
                    }
                }
            }
        }

        item {
            WeightProgressCard(weights, targetWeightKg, unit, today)
        }

        // Interactive Scrubbable Weight Trend Line Chart + Target Reference Line
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "体重变化曲线",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TrendRange.entries.forEach { range ->
                                val active = range == selectedRange
                                val chipBg by animateColorAsState(
                                    targetValue = if (active) QingLvColors.VioletPrimary else QingLvColors.InputSurface,
                                    animationSpec = tween(200),
                                    label = "rangeBg"
                                )
                                val chipText by animateColorAsState(
                                    targetValue = if (active) Color.White else QingLvColors.InkMuted,
                                    animationSpec = tween(200),
                                    label = "rangeText"
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(chipBg)
                                        .bounceClickable(pressedScale = 0.92f) { selectedRange = range }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = range.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = chipText
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    InteractiveWeightTrendChart(
                        entries = filteredWeights,
                        means = movingMeans,
                        today = today,
                        range = selectedRange,
                        targetWeightKg = targetWeightKg,
                        unit = unit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(246.dp)
                    )
                }
            }
        }

        item {
            BodyHistoryCard(uiState.allDailyStatuses, selectedRange, today)
        }

        // Weekly Insights + Dual Bar Chart Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "近 7 天周报",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("热量" to 0, "运动" to 1).forEach { (label, idx) ->
                                val active = weeklyChartMode == idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) QingLvColors.VioletPrimary else QingLvColors.InputSurface)
                                        .bounceClickable(pressedScale = 0.92f) { weeklyChartMode = idx }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else QingLvColors.InkMuted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Weekly mini KPI strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(QingLvColors.InputSurface)
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val deltaStr = when {
                            weekWeightDeltaKg == null -> "--"
                            weekWeightDeltaKg > 0.05f -> "+${WeightConverter.formatValue(weekWeightDeltaKg, unit)}"
                            weekWeightDeltaKg < -0.05f -> "-${WeightConverter.formatValue(-weekWeightDeltaKg, unit)}"
                            else -> "0.0"
                        }
                        WeeklyMiniStat("近7天变化(${unit.symbol})", deltaStr)
                        WeeklyMiniStat("记录日均摄入", if (weekCaloriesLogged.isNotEmpty()) "$avgWeekCalories" else "--")
                        WeeklyMiniStat("近7天运动(分)", "$weekTotalMinutes")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    WeeklyBarChart(
                        summaries = currentWeek,
                        isExerciseMode = weeklyChartMode == 1,
                        targetValue = if (weeklyChartMode == 1) uiState.goals.dailyExerciseMinutesTarget else uiState.goals.dailyCalorieTarget,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    )
                }
            }
        }

        item {
            WeeklyCoverageCard(coverage, today)
        }

        // Cumulative Overview Card
        item {
            val totalMinutes = uiState.allWorkouts.sumOf { it.durationMinutes }
            val totalBurned = uiState.allWorkouts.sumOf { it.caloriesBurned }
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${uiState.totalLoggedDays}",
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text("累计打卡天数", fontSize = 12.sp, color = QingLvColors.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalMinutes",
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text("累计运动分钟", fontSize = 12.sp, color = QingLvColors.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalBurned",
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text("累计消耗千卡", fontSize = 12.sp, color = QingLvColors.InkMuted)
                    }
                }
            }
        }

        item {
            Text(
                text = "历史体重记录",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (uiState.allWeights.isEmpty()) {
            item {
                CleanCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "还没有体重记录",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "点击右上角「+ 记体重」，开始记录你的身体变化",
                            fontSize = 13.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
            }
        } else {
            items(uiState.allWeights.reversed(), key = { "hist_${it.id}" }) { entry ->
                RecordItemCard(
                    modifier = Modifier.animateItem(),
                    icon = Icons.Rounded.MonitorWeight,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = WeightConverter.formatWithUnit(entry.weightKg, unit),
                    subtitle = "${entry.date} · ${entry.note.ifBlank { "日常称重" }}",
                    onClick = { onEditWeight(entry) },
                    onDelete = { onDeleteWeight(entry) }
                )
            }
        }
    }
}

@Composable
private fun WeeklyMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary,
                fontFeatureSettings = "tnum"
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, fontSize = 11.sp, color = QingLvColors.InkMuted)
    }
}

@Composable
private fun InteractiveWeightTrendChart(
    entries: List<TrendAnalytics.DailyWeight>,
    means: Map<LocalDate, TrendAnalytics.MeanWeight>,
    today: LocalDate,
    range: TrendRange,
    targetWeightKg: Float,
    unit: WeightUnit,
    modifier: Modifier = Modifier
) {
    if (entries.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = if (entries.isEmpty()) "该时间段暂无记录"
                else "至少两天有体重记录后，将绘制趋势曲线",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
        }
        return
    }

    val haptics = LocalHapticFeedback.current
    val start = range.days?.let { today.minusDays(it.toLong() - 1) } ?: entries.first().date
    val end = today
    var scrubbedIndex by remember(entries, start, end) { mutableStateOf<Int?>(null) }
    val fractions = remember(entries, start, end) {
        entries.map { TrendAnalytics.xFraction(it.date, start, end) }
    }
    val values = entries.map { WeightConverter.kgToDisplay(it.kg, unit) }
    val meanValues = entries.map { point -> means[point.date]?.let { WeightConverter.kgToDisplay(it.kg, unit) } }
    val targetDisplay = WeightConverter.kgToDisplay(targetWeightKg, unit)
    val extrema = values + meanValues.filterNotNull()
    val valueMin = extrema.minOrNull() ?: 0f
    val valueMax = extrema.maxOrNull() ?: 0f
    val padMargin = if (unit == WeightUnit.JIN) 1.4f else 0.8f
    // Keep recorded changes legible; a distant goal must not flatten the actual data.
    val minW = valueMin - padMargin
    val maxW = valueMax + padMargin
    val span = (maxW - minW).coerceAtLeast(1f)

    val dividerColor = QingLvColors.DividerLight
    val lineColor = QingLvColors.VioletPrimary
    val meanColor = QingLvColors.SkyInk
    val targetColor = QingLvColors.MintInk
    val activeNodeColor = QingLvColors.InkPrimary
    val pointBackdrop = QingLvColors.CardSurface
    val focusedEntry = scrubbedIndex?.let { entries.getOrNull(it) }
    val resolvedEntry = focusedEntry ?: entries.last()
    val focusedMean = means[resolvedEntry.date]

    Column(modifier = modifier) {
        // Compact legend and a scrubbing tooltip; rolling window counts actual recorded days.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TrendLegend("每日末次体重", lineColor)
            TrendLegend("7 日均线", meanColor)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("${resolvedEntry.date} · ${WeightConverter.formatWithUnit(resolvedEntry.kg, unit)}",
                    fontSize = 12.sp, fontWeight = FontWeight.Medium, color = lineColor)
                Text(focusedMean?.let { "均值 ${WeightConverter.formatWithUnit(it.kg, unit)} · ${it.count}/7 天" } ?: "暂无均值",
                    fontSize = 11.sp, color = meanColor)
            }
            Text(
                text = "目标 ${WeightConverter.formatWithUnit(targetWeightKg, unit)}",
                fontSize = 11.sp,
                color = targetColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(fractions) {
                    detectTapGestures { offset ->
                        val padH = 12.dp.toPx()
                        val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                        val ratio = ((offset.x - padH) / chartW).coerceIn(0f, 1f)
                        val idx = fractions.indices.minByOrNull { abs(fractions[it] - ratio) } ?: 0
                        if (scrubbedIndex != idx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scrubbedIndex = idx
                        }
                    }
                }
                .pointerInput(fractions) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, _ ->
                            val padH = 12.dp.toPx()
                            val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                            val ratio = ((change.position.x - padH) / chartW).coerceIn(0f, 1f)
                            val idx = fractions.indices.minByOrNull { abs(fractions[it] - ratio) } ?: 0
                            if (scrubbedIndex != idx) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scrubbedIndex = idx
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padTop = 12.dp.toPx()
                val padBottom = 12.dp.toPx()
                val padH = 12.dp.toPx()
                val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                fun pos(index: Int, value: Float): Offset =
                    Offset(padH + chartW * fractions[index], padTop + chartH * (1f - (value - minW) / span))
                repeat(3) { i ->
                    val y = padTop + chartH * i / 2f
                    drawLine(dividerColor, Offset(padH, y), Offset(padH + chartW, y), strokeWidth = 1.dp.toPx())
                }
                if (targetDisplay.isFinite() && targetDisplay in minW..maxW) {
                    val targetY = padTop + chartH * (1f - (targetDisplay - minW) / span)
                    drawLine(targetColor.copy(alpha = 0.55f), Offset(padH, targetY),
                        Offset(padH + chartW, targetY), strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
                }
                val points = values.mapIndexed { idx, value -> pos(idx, value) }
                points.zipWithNext().forEachIndexed { idx, (first, last) ->
                    val gap = ChronoUnit.DAYS.between(entries[idx].date, entries[idx + 1].date)
                    drawLine(lineColor, first, last, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = if (gap > 1) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f) else null)
                }
                for (i in 0 until meanValues.lastIndex) {
                    val v1 = meanValues[i] ?: continue
                    val v2 = meanValues[i + 1] ?: continue
                    // Do not bridge periods whose trailing calendar windows don't overlap.
                    if (ChronoUnit.DAYS.between(entries[i].date, entries[i + 1].date) <= 6) {
                        drawLine(meanColor, pos(i, v1), pos(i + 1, v2), strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 4.dp.toPx()), 0f))
                    }
                }
                meanValues.forEachIndexed { idx, value ->
                    if (value != null) drawCircle(meanColor, 2.dp.toPx(), pos(idx, value))
                }
                scrubbedIndex?.let { idx ->
                    val pt = points.getOrNull(idx)
                    if (pt != null) drawLine(lineColor.copy(alpha = 0.4f), Offset(pt.x, padTop),
                        Offset(pt.x, padTop + chartH), strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                }
                points.forEachIndexed { idx, pt ->
                    val highlighted = idx == (scrubbedIndex ?: points.lastIndex)
                    drawCircle(pointBackdrop, if (highlighted) 6.dp.toPx() else 3.5.dp.toPx(), pt)
                    drawCircle(if (highlighted) activeNodeColor else lineColor, if (highlighted) 4.dp.toPx() else 2.3.dp.toPx(), pt)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(start.toString().takeLast(5), fontSize = 11.sp, color = QingLvColors.InkMuted)
            Text("共 ${entries.size} 天 · 滑动查看", fontSize = 11.sp, color = QingLvColors.InkMuted)
            Text(end.toString().takeLast(5), fontSize = 11.sp, color = QingLvColors.InkMuted)
        }
        Text("均线按前 7 个日历日的实际记录计算；跨缺失日用虚线连接。", fontSize = 10.sp, color = QingLvColors.InkMuted)
    }
}

@Composable
private fun TrendLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(14.dp).height(3.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = QingLvColors.InkMuted)
    }
}

@Composable
private fun WeeklyBarChart(
    summaries: List<WeeklyDaySummary>,
    isExerciseMode: Boolean,
    targetValue: Int,
    modifier: Modifier = Modifier
) {
    if (summaries.isEmpty()) return
    val values = summaries.map { if (isExerciseMode) it.exerciseMinutes else it.caloriesIn }
    val maxVal = maxOf(values.maxOrNull() ?: 0, targetValue, 1).toFloat()

    val barColor = if (isExerciseMode) QingLvColors.MintInk else QingLvColors.VioletPrimary
    val trackColor = QingLvColors.InputSurface
    val guideColor = QingLvColors.DividerLight

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barCount = summaries.size
                val slotW = size.width / barCount
                val barW = (slotW * 0.42f).coerceAtMost(24.dp.toPx())
                val chartH = size.height - 8.dp.toPx()

                // Target line
                val targetY = chartH * (1f - (targetValue / maxVal).coerceIn(0f, 1f)) + 4.dp.toPx()
                drawLine(
                    color = guideColor,
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                summaries.forEachIndexed { idx, _ ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    // Track pill
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 4.dp.toPx()),
                        size = Size(barW, chartH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                    // Filled bar
                    val v = values[idx]
                    if (v > 0) {
                        val h = (chartH * (v / maxVal).coerceIn(0.08f, 1f))
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, 4.dp.toPx() + chartH - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            summaries.forEach { day ->
                Text(
                    text = day.shortLabel,
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }
    }
}
