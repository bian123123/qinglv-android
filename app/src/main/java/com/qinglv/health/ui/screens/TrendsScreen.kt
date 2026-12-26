package com.qinglv.health.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.TrendRange
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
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
    val unit = uiState.weightUnit

    val latestWeightKg = uiState.latestWeightKg
    val targetWeightKg = uiState.goals.targetWeightKg
    val diffKg = latestWeightKg?.let { it - targetWeightKg }
    val bmi = uiState.bmi
    val bmiLabel = when {
        bmi == null -> "--"
        bmi < 18.5f -> "偏轻"
        bmi < 24.0f -> "理想"
        bmi < 28.0f -> "偏重"
        else -> "超重"
    }

    val filteredWeights = remember(uiState.allWeights, selectedRange) {
        val days = selectedRange.days
        if (days == null) {
            uiState.allWeights
        } else {
            val cutoff = LocalDate.now().minusDays(days.toLong() - 1)
                .format(DateTimeFormatter.ISO_LOCAL_DATE)
            uiState.allWeights.filter { it.date >= cutoff }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(QingLvColors.Background),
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
                    // Instant global kg <-> 斤 switcher
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(QingLvColors.CardSurface)
                            .clickable(onClick = onToggleWeightUnit)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (unit == WeightUnit.KG) "kg ⇄ 斤" else "斤 ⇄ kg",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(QingLvColors.VioletSoft)
                            .clickable(onClick = onAddWeight)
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

        // Current Weight + BMI + Goal Hero Card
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
                                text = "BMI ${bmi?.let { String.format(Locale.US, "%.1f", it) } ?: "--"} · $bmiLabel",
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
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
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
                        abs(diffKg) < 0.05f -> "已达成目标体重 $targetFormatted！"
                        diffKg > 0 -> "距离目标 $targetFormatted 还差 ${WeightConverter.formatWithUnit(diffKg, unit)}"
                        else -> "已低于目标 $targetFormatted 约 ${WeightConverter.formatWithUnit(-diffKg, unit)}"
                    }
                    Text(
                        text = targetText,
                        fontSize = 13.sp,
                        color = QingLvColors.HeroSubtext
                    )
                }
            }
        }

        // Smooth Weight Trend Line Chart Card with 7天 / 30天 / 全部 switcher
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = QingLvColors.CardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(5.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x12000000))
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
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) QingLvColors.VioletPrimary else QingLvColors.Background)
                                        .clickable { selectedRange = range }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = range.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else QingLvColors.InkMuted
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    WeightTrendChart(
                        entries = filteredWeights,
                        unit = unit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                }
            }
        }

        // Cumulative Overview Card
        item {
            val totalMinutes = uiState.allWorkouts.sumOf { it.durationMinutes }
            val totalBurned = uiState.allWorkouts.sumOf { it.caloriesBurned }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = QingLvColors.CardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x10000000))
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
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Text("累计打卡天数", fontSize = 12.sp, color = QingLvColors.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalMinutes",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Text("累计运动分钟", fontSize = 12.sp, color = QingLvColors.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalBurned",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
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
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = QingLvColors.CardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x10000000))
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
private fun WeightTrendChart(
    entries: List<WeightEntry>,
    unit: WeightUnit,
    modifier: Modifier = Modifier
) {
    if (entries.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "该时间段内记录 2 次以上体重后将自动绘制趋势曲线",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
        }
        return
    }

    val values = entries.map { WeightConverter.kgToDisplay(it.weightKg, unit) }
    val padMargin = if (unit == WeightUnit.JIN) 1.2f else 0.8f
    val minW = values.min() - padMargin
    val maxW = values.max() + padMargin
    val span = (maxW - minW).coerceAtLeast(1f)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padTop = 16.dp.toPx()
                val padBottom = 16.dp.toPx()
                val padH = 12.dp.toPx()
                val chartW = size.width - padH * 2
                val chartH = size.height - padTop - padBottom

                repeat(3) { i ->
                    val y = padTop + chartH * (i / 2f)
                    drawLine(
                        color = QingLvColors.DividerLight,
                        start = Offset(padH, y),
                        end = Offset(size.width - padH, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val points = values.mapIndexed { idx, value ->
                    val x = padH + chartW * (idx.toFloat() / (values.size - 1))
                    val ratio = (value - minW) / span
                    val y = padTop + chartH * (1f - ratio)
                    Offset(x, y)
                }

                val fillPath = Path().apply {
                    moveTo(points.first().x, padTop + chartH)
                    lineTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                    lineTo(points.last().x, padTop + chartH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            QingLvColors.VioletPrimary.copy(alpha = 0.24f),
                            QingLvColors.VioletPrimary.copy(alpha = 0.0f)
                        ),
                        startY = padTop,
                        endY = padTop + chartH
                    )
                )

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = QingLvColors.VioletPrimary,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                points.forEachIndexed { idx, pt ->
                    val isLast = idx == points.lastIndex
                    drawCircle(
                        color = Color.White,
                        radius = if (isLast) 6.dp.toPx() else 4.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = if (isLast) QingLvColors.PlumHeroStart else QingLvColors.VioletPrimary,
                        radius = if (isLast) 4.dp.toPx() else 2.8.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = entries.first().date.takeLast(5),
                fontSize = 11.sp,
                color = QingLvColors.InkMuted
            )
            Text(
                text = "最低 ${WeightConverter.formatWithUnit(entries.minOf { it.weightKg }, unit)} · 最高 ${WeightConverter.formatWithUnit(entries.maxOf { it.weightKg }, unit)}",
                fontSize = 11.sp,
                color = QingLvColors.InkMuted
            )
            Text(
                text = entries.last().date.takeLast(5),
                fontSize = 11.sp,
                color = QingLvColors.InkMuted
            )
        }
    }
}
