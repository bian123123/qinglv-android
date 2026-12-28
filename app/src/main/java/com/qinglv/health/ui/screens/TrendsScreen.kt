package com.qinglv.health.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.qinglv.health.ui.components.AnimatedCounterText
import com.qinglv.health.ui.components.AnimatedNumberText
import com.qinglv.health.ui.components.BodyHistoryCard
import com.qinglv.health.ui.components.SoftSegmentedControl
import com.qinglv.health.ui.components.WeeklyCoverageCard
import com.qinglv.health.ui.components.WeightProgressCard
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TrendsScreen(
    uiState: HealthUiState,
    onAddWeight: () -> Unit,
    onEditWeight: (WeightEntry) -> Unit,
    onDeleteWeight: (WeightEntry) -> Unit,
    listState: LazyListState = rememberLazyListState()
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
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = mainTabBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "体重与趋势",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )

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
                                text = bmi?.let {
                                    "BMI ${String.format(Locale.US, "%.1f", it)} · ${com.qinglv.health.data.BodyMetrics.bmiStatus(it)}"
                                } ?: "BMI --",
                                fontSize = 12.sp,
                                color = QingLvColors.LimeAccent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        if (latestWeightKg != null) {
                            AnimatedNumberText(
                                value = WeightConverter.kgToDisplay(latestWeightKg, unit),
                                fontSize = 42.sp,
                                color = Color.White,
                                format = { String.format(Locale.US, "%.1f", it) }
                            )
                        } else {
                            Text(
                                text = "--",
                                style = TextStyle(
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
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
                                    targetValue = if (active) QingLvColors.OnVioletPrimary else QingLvColors.InkMuted,
                                    animationSpec = tween(200),
                                    label = "rangeText"
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(chipBg)
                                        .bounceClickable(pressedScale = 0.92f) { selectedRange = range }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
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
                            .height(254.dp)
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
                        SoftSegmentedControl(
                            labels = listOf("热量", "运动"),
                            selectedIndex = weeklyChartMode,
                            onSelect = { weeklyChartMode = it },
                            modifier = Modifier.width(112.dp),
                            height = 32.dp,
                            fontSize = 11.sp
                        )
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

                    Spacer(modifier = Modifier.height(14.dp))
                    WeeklyBarChart(
                        summaries = currentWeek,
                        isExerciseMode = weeklyChartMode == 1,
                        targetValue = if (weeklyChartMode == 1) uiState.goals.dailyExerciseMinutesTarget else uiState.goals.dailyCalorieTarget,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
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
                        AnimatedNumberText(
                            value = uiState.totalLoggedDays.toFloat(),
                            fontSize = 24.sp,
                            color = QingLvColors.InkPrimary,
                            format = { it.roundToInt().toString() }
                        )
                        Text("累计打卡天数", fontSize = 12.sp, color = QingLvColors.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedNumberText(
                            value = totalMinutes.toFloat(),
                            fontSize = 24.sp,
                            color = QingLvColors.InkPrimary,
                            format = { it.roundToInt().toString() }
                        )
                        Text("累计运动分钟", fontSize = 12.sp, color = QingLvColors.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedNumberText(
                            value = totalBurned.toFloat(),
                            fontSize = 24.sp,
                            color = QingLvColors.InkPrimary,
                            format = { it.roundToInt().toString() }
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
        AnimatedCounterText(
            text = value,
            fontSize = 16.sp,
            color = QingLvColors.InkPrimary,
            fontWeight = FontWeight.Bold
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
    val hapticsEnabled by rememberUpdatedState(com.qinglv.health.ui.components.LocalHapticsEnabled.current)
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
    val midW = (minW + maxW) / 2f
    val span = (maxW - minW).coerceAtLeast(1f)
    val targetInViewport = targetDisplay.isFinite() && targetDisplay in minW..maxW
    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(entries, start, end, unit, targetWeightKg) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(580, easing = FastOutSlowInEasing))
    }
    val scrubFocus by animateFloatAsState(
        targetValue = if (scrubbedIndex != null) 1f else 0f,
        animationSpec = tween(140),
        label = "weightChartScrubFocus"
    )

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
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                AnimatedCounterText(
                    text = "${resolvedEntry.date} · ${WeightConverter.formatWithUnit(resolvedEntry.kg, unit)}",
                    fontSize = 12.sp,
                    color = lineColor,
                    fontWeight = FontWeight.SemiBold
                )
                AnimatedCounterText(
                    text = focusedMean?.let { "均值 ${WeightConverter.formatWithUnit(it.kg, unit)} · ${it.count}/7 天" } ?: "暂无均值",
                    fontSize = 11.sp,
                    color = meanColor,
                    fontWeight = FontWeight.Normal
                )
            }
            Text(
                text = if (targetInViewport) "目标 ${WeightConverter.formatWithUnit(targetWeightKg, unit)} · 虚线"
                else "目标 ${WeightConverter.formatWithUnit(targetWeightKg, unit)}（图外）",
                style = TextStyle(
                    fontSize = 11.sp,
                    color = targetColor,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact Y-axis ticks aligned with the 3 horizontal grid lines
            Column(
                modifier = Modifier
                    .width(36.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf(maxW, midW, minW).forEach { tick ->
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
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(fractions) {
                        fun selectAt(x: Float, widthPx: Int) {
                            val padH = 12.dp.toPx()
                            val chartW = (widthPx - padH * 2).coerceAtLeast(1f)
                            val ratio = ((x - padH) / chartW).coerceIn(0f, 1f)
                            val idx = fractions.indices.minByOrNull { abs(fractions[it] - ratio) } ?: 0
                            if (scrubbedIndex != idx) {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scrubbedIndex = idx
                            }
                        }

                        // Claim horizontal scrubs so the parent HorizontalPager never steals chart gestures,
                        // while still allowing vertical LazyColumn scrolling cleanly.
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            selectAt(down.position.x, size.width)
                            val startX = down.position.x
                            val startY = down.position.y
                            var lockedHorizontal = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dx = abs(change.position.x - startX)
                                val dy = abs(change.position.y - startY)
                                if (!lockedHorizontal) {
                                    if (dx > 6f && dx >= dy) {
                                        lockedHorizontal = true
                                    } else if (dy > 16f && dy > dx * 1.4f) {
                                        break
                                    }
                                }
                                if (lockedHorizontal) {
                                    change.consume()
                                    selectAt(change.position.x, size.width)
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padTop = 12.dp.toPx()
                    val padBottom = 12.dp.toPx()
                    val padH = 12.dp.toPx()
                    val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                    val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                    val progress = drawProgress.value
                    fun pos(index: Int, value: Float): Offset =
                        Offset(padH + chartW * fractions[index], padTop + chartH * (1f - (value - minW) / span))
                    repeat(3) { i ->
                        val y = padTop + chartH * i / 2f
                        drawLine(dividerColor, Offset(padH, y), Offset(padH + chartW, y), strokeWidth = 1.dp.toPx())
                    }
                    val points = values.mapIndexed { idx, value -> pos(idx, value) }
                    clipRect(right = padH + chartW * progress + 0.5f) {
                        if (targetInViewport) {
                            val targetY = padTop + chartH * (1f - (targetDisplay - minW) / span)
                            drawLine(targetColor.copy(alpha = 0.55f), Offset(padH, targetY),
                                Offset(padH + chartW, targetY), strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
                        }
                        // Soft area fill is drawn only for adjacent recorded days, preserving gap semantics.
                        var runStart = 0
                        for (i in 1..points.size) {
                            val broken = i == points.size ||
                                ChronoUnit.DAYS.between(entries[i - 1].date, entries[i].date) > 1
                            if (broken) {
                                val runEnd = i - 1
                                if (runEnd > runStart) {
                                    val area = Path().apply {
                                        moveTo(points[runStart].x, points[runStart].y)
                                        for (j in runStart + 1..runEnd) lineTo(points[j].x, points[j].y)
                                        lineTo(points[runEnd].x, padTop + chartH)
                                        lineTo(points[runStart].x, padTop + chartH)
                                        close()
                                    }
                                    drawPath(
                                        area,
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                lineColor.copy(alpha = 0.18f * progress),
                                                lineColor.copy(alpha = 0f)
                                            ),
                                            startY = padTop,
                                            endY = padTop + chartH
                                        )
                                    )
                                }
                                runStart = i
                            }
                        }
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
                            if (value != null) {
                                val reveal = (progress * (points.size + 1f) - idx).coerceIn(0f, 1f)
                                drawCircle(meanColor, 2.dp.toPx() * reveal, pos(idx, value))
                            }
                        }
                        points.forEachIndexed { idx, pt ->
                            val highlighted = idx == (scrubbedIndex ?: points.lastIndex)
                            val reveal = (progress * (points.size + 1f) - idx).coerceIn(0f, 1f)
                            val grow = if (highlighted) scrubFocus * 0.8.dp.toPx() else 0f
                            drawCircle(pointBackdrop, (if (highlighted) 6.dp.toPx() else 3.5.dp.toPx()) * reveal + grow, pt)
                            drawCircle(if (highlighted) activeNodeColor else lineColor,
                                (if (highlighted) 4.dp.toPx() else 2.3.dp.toPx()) * reveal * (1f + scrubFocus * 0.08f), pt)
                        }
                    }
                    scrubbedIndex?.let { idx ->
                        val pt = points.getOrNull(idx)
                        if (pt != null) drawLine(lineColor.copy(alpha = 0.4f * scrubFocus), Offset(pt.x, padTop),
                            Offset(pt.x, padTop + chartH), strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().padding(start = 40.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(start.toString().takeLast(5), fontSize = 11.sp, color = QingLvColors.InkMuted)
            Text("共 ${entries.size} 天 · 拖动查看", fontSize = 11.sp, color = QingLvColors.InkMuted)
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
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled by rememberUpdatedState(com.qinglv.health.ui.components.LocalHapticsEnabled.current)
    var selectedIdx by remember(summaries.size) { mutableStateOf<Int?>(null) }

    val values = summaries.map { if (isExerciseMode) it.exerciseMinutes else it.caloriesIn }
    val maxVal = maxOf(values.maxOrNull() ?: 0, targetValue, 1).toFloat()
    val unitLabel = if (isExerciseMode) "分钟" else "kcal"
    val barColor by animateColorAsState(
        targetValue = if (isExerciseMode) QingLvColors.MintInk else QingLvColors.VioletPrimary,
        animationSpec = tween(240),
        label = "weeklyBarColor"
    )
    val trackColor = QingLvColors.InputSurface
    val guideColor = QingLvColors.DividerLight

    val animatedRatios = values.mapIndexed { idx, v ->
        val ratio by animateFloatAsState(
            targetValue = if (v > 0) (v / maxVal).coerceIn(0.08f, 1f) else 0f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
            label = "weeklyBar_$idx"
        )
        ratio
    }

    val activeIdx = selectedIdx?.takeIf { it in summaries.indices }
    val activeDay = activeIdx?.let { summaries[it] }
    val activeVal = activeIdx?.let { values[it] }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (activeDay != null && activeVal != null) {
                    "${activeDay.shortLabel} · $activeVal $unitLabel"
                } else {
                    "点击柱状图查看当日数值"
                },
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = if (activeDay != null) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (activeDay != null) barColor else QingLvColors.InkMuted,
                    fontFeatureSettings = "tnum"
                )
            )
            Text(
                text = "目标线 $targetValue $unitLabel",
                style = TextStyle(
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(summaries.size) {
                    detectTapGestures { offset ->
                        val slotW = size.width.toFloat() / summaries.size.coerceAtLeast(1)
                        val tapped = (offset.x / slotW).toInt().coerceIn(0, summaries.lastIndex)
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIdx = if (selectedIdx == tapped) null else tapped
                    }
                }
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
                    val isDimmed = activeIdx != null && activeIdx != idx
                    // Track pill
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 4.dp.toPx()),
                        size = Size(barW, chartH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                    // Filled bar
                    val ratio = animatedRatios[idx]
                    if (ratio > 0.005f) {
                        val h = chartH * ratio
                        drawRoundRect(
                            color = if (isDimmed) barColor.copy(alpha = 0.42f) else barColor,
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
            summaries.forEachIndexed { idx, day ->
                val isSelected = activeIdx == idx
                Text(
                    text = day.shortLabel,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) barColor else QingLvColors.InkMuted
                )
            }
        }
    }
}
