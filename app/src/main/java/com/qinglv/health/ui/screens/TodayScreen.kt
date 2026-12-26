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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.theme.QingLvColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    uiState: HealthUiState,
    onSelectDate: (LocalDate) -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenGoals: () -> Unit,
    onAddWaterCup: () -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    onDeleteMeal: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(QingLvColors.Background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Top Header (matching YAOAN · 日常训练 / 每天，好一点。 / emblem)
        item {
            TodayHeader(
                selectedDate = uiState.selectedDate,
                badgeChar = uiState.goals.badgeChar,
                onEmblemClick = onOpenGoals
            )
        }

        // 2. 7-Day Horizontal Week Strip
        item {
            WeekStrip(
                weekDates = uiState.weekDates,
                selectedDate = uiState.selectedDate,
                loggedDates = uiState.loggedDates,
                onSelectDate = onSelectDate
            )
        }

        // 3. Signature Dark Plum Hero Card with Lime CTA
        item {
            HeroHealthCard(
                uiState = uiState,
                onSettingsClick = onOpenGoals,
                onPrimaryActionClick = onOpenQuickAdd
            )
        }

        // 4. 3-Column White Summary Stats Card
        item {
            SummaryStatsCard(
                workoutCount = uiState.dayWorkouts.size,
                waterCups = uiState.dayWaterCups,
                totalLoggedDays = uiState.totalLoggedDays,
                onWaterClick = onAddWaterCup
            )
        }

        // 5. Section Header: 今日健康记录 + 快速添加 >
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "今日健康记录",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenQuickAdd)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "快速添加",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = QingLvColors.VioletPrimary
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 6. Today's Weight, Workout, and Meal Cards
        val isEmpty = uiState.dayWeights.isEmpty() &&
            uiState.dayWorkouts.isEmpty() &&
            uiState.dayMeals.isEmpty()

        if (isEmpty) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = QingLvColors.CardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x14000000))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "这一天还没有记录",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "点击上方按钮，记录体重、运动或饮食吧",
                            fontSize = 13.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
            }
        } else {
            items(uiState.dayWeights, key = { "w_${it.id}" }) { entry ->
                RecordItemCard(
                    icon = Icons.Rounded.MonitorWeight,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "体重 · ${String.format("%.1f", entry.weightKg)} kg",
                    subtitle = entry.note.ifBlank { "日常体重打卡" },
                    onDelete = { onDeleteWeight(entry.id) }
                )
            }

            items(uiState.dayWorkouts, key = { "ex_${it.id}" }) { entry ->
                RecordItemCard(
                    icon = Icons.Rounded.DirectionsRun,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = entry.title,
                    subtitle = "${entry.category.label} · ${entry.durationMinutes} 分钟 · 消耗 ${entry.caloriesBurned} kcal",
                    onDelete = { onDeleteWorkout(entry.id) }
                )
            }

            items(uiState.dayMeals, key = { "m_${it.id}" }) { entry ->
                RecordItemCard(
                    icon = Icons.Rounded.Restaurant,
                    iconBg = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    title = "${entry.mealType.label} · ${entry.name}",
                    subtitle = "${entry.calories} kcal · 蛋白 ${entry.proteinG}g / 碳水 ${entry.carbsG}g",
                    onDelete = { onDeleteMeal(entry.id) }
                )
            }
        }
    }
}

@Composable
private fun TodayHeader(
    selectedDate: LocalDate,
    badgeChar: String,
    onEmblemClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "QINGLV · 轻律日常",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = QingLvColors.VioletPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "每天，好一点。",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日${chineseWeekdayFull(selectedDate.dayOfWeek)} · 按自己的节奏来",
                fontSize = 13.sp,
                color = QingLvColors.InkMuted
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(QingLvColors.EmblemDark)
                .clickable(onClick = onEmblemClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeChar,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = QingLvColors.LimeTextOnDark
            )
        }
    }
}

@Composable
private fun WeekStrip(
    weekDates: List<LocalDate>,
    selectedDate: LocalDate,
    loggedDates: Set<String>,
    onSelectDate: (LocalDate) -> Unit
) {
    val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        weekDates.forEach { date ->
            val isSelected = date == selectedDate
            val hasLog = loggedDates.contains(date.format(formatter))
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectDate(date) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = chineseWeekdayShort(date.dayOfWeek),
                    fontSize = 12.sp,
                    color = if (isSelected) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) QingLvColors.VioletPrimary else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) Color.White else QingLvColors.InkPrimary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasLog && !isSelected) QingLvColors.VioletPrimary.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                )
            }
        }
    }
}

@Composable
private fun HeroHealthCard(
    uiState: HealthUiState,
    onSettingsClick: () -> Unit,
    onPrimaryActionClick: () -> Unit
) {
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            QingLvColors.PlumHeroStart,
            QingLvColors.PlumHeroMid,
            QingLvColors.PlumHeroEnd
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(heroGradient)
    ) {
        // Subtle decorative concentric ring on the right (matching reference image)
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(x = size.width * 0.84f, y = size.height * 0.38f)
            drawCircle(
                color = Color.White.copy(alpha = 0.045f),
                radius = size.minDimension * 0.46f,
                center = center,
                style = Stroke(width = 48.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.03f),
                radius = size.minDimension * 0.22f,
                center = center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.13f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "我的今日健康计划",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.13f))
                        .clickable(onClick = onSettingsClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "目标设置",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "给身体一点\n温柔的坚持",
                fontSize = 27.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "体重 · 运动 · 饮食 · 记录每一次自律",
                fontSize = 13.sp,
                color = QingLvColors.HeroSubtext
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                HeroMetric(
                    value = uiState.latestWeightKg?.let { String.format("%.1f", it) } ?: "--",
                    label = "当前体重 (kg)"
                )
                HeroMetric(
                    value = uiState.totalCaloriesIn.toString(),
                    label = "摄入千卡 / ${uiState.goals.dailyCalorieTarget}"
                )
                HeroMetric(
                    value = uiState.totalExerciseMinutes.toString(),
                    label = "运动分钟"
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onPrimaryActionClick,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QingLvColors.LimeAccent,
                    contentColor = QingLvColors.InkOnLime
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = "记录今日健康状态",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroMetric(value: String, label: String) {
    Column {
        Text(
            text = value,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = QingLvColors.HeroSubtext
        )
    }
}

@Composable
private fun SummaryStatsCard(
    workoutCount: Int,
    waterCups: Int,
    totalLoggedDays: Int,
    onWaterClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = QingLvColors.CardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x12000000))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatColumn(
                value = workoutCount.toString(),
                label = "今日运动记录",
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                value = waterCups.toString(),
                label = "今日饮水(点+1)",
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onWaterClick)
            )
            StatColumn(
                value = totalLoggedDays.toString(),
                label = "累计打卡天数",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = QingLvColors.InkMuted
        )
    }
}

@Composable
fun RecordItemCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = QingLvColors.CardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x10000000))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除",
                    tint = QingLvColors.InkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun chineseWeekdayShort(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "一"
    DayOfWeek.TUESDAY -> "二"
    DayOfWeek.WEDNESDAY -> "三"
    DayOfWeek.THURSDAY -> "四"
    DayOfWeek.FRIDAY -> "五"
    DayOfWeek.SATURDAY -> "六"
    DayOfWeek.SUNDAY -> "日"
}

private fun chineseWeekdayFull(day: DayOfWeek): String = "星期${chineseWeekdayShort(day)}"
