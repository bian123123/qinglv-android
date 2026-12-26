package com.qinglv.health.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    uiState: HealthUiState,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenGoals: () -> Unit,
    onAddWaterCup: () -> Unit,
    onEditWeight: (WeightEntry) -> Unit,
    onDeleteWeight: (WeightEntry) -> Unit,
    onEditWorkout: (WorkoutEntry) -> Unit,
    onDeleteWorkout: (WorkoutEntry) -> Unit,
    onEditMeal: (MealEntry) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            TodayHeader(
                selectedDate = uiState.selectedDate,
                isToday = uiState.isTodaySelected,
                badgeChar = uiState.goals.badgeChar,
                onJumpToToday = onJumpToToday,
                onEmblemClick = onOpenGoals
            )
        }

        item {
            WeekStrip(
                weekDates = uiState.weekDates,
                selectedDate = uiState.selectedDate,
                loggedDates = uiState.loggedDates,
                canGoNextWeek = uiState.canGoNextWeek,
                onSelectDate = onSelectDate,
                onPreviousWeek = onPreviousWeek,
                onNextWeek = onNextWeek
            )
        }

        item {
            HeroHealthCard(
                uiState = uiState,
                onSettingsClick = onOpenGoals,
                onPrimaryActionClick = onOpenQuickAdd
            )
        }

        item {
            SummaryStatsCard(
                workoutCount = uiState.dayWorkouts.size,
                exerciseGoalMet = uiState.exerciseGoalMet,
                waterCups = uiState.dayWaterCups,
                waterGoalMet = uiState.waterGoalMet,
                streakDays = uiState.streakDays,
                totalLoggedDays = uiState.totalLoggedDays,
                onWaterClick = onAddWaterCup
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (uiState.isTodaySelected) "今日健康记录" else "${uiState.selectedDate.monthValue}月${uiState.selectedDate.dayOfMonth}日记录",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .bounceClickable(pressedScale = 0.94f, onClick = onOpenQuickAdd)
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

        val isEmpty = uiState.dayWeights.isEmpty() &&
            uiState.dayWorkouts.isEmpty() &&
            uiState.dayMeals.isEmpty()

        if (isEmpty) {
            item {
                CleanCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth()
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
                    title = "体重 · ${WeightConverter.formatWithUnit(entry.weightKg, uiState.weightUnit)}",
                    subtitle = entry.note.ifBlank { "日常体重打卡 · 点击可编辑" },
                    onClick = { onEditWeight(entry) },
                    onDelete = { onDeleteWeight(entry) }
                )
            }

            items(uiState.dayWorkouts, key = { "ex_${it.id}" }) { entry ->
                RecordItemCard(
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = entry.title,
                    subtitle = "${entry.category.label} · ${entry.durationMinutes} 分钟 · 消耗 ${entry.caloriesBurned} kcal",
                    onClick = { onEditWorkout(entry) },
                    onDelete = { onDeleteWorkout(entry) }
                )
            }

            items(uiState.dayMeals, key = { "m_${it.id}" }) { entry ->
                val macroSummary = if (entry.proteinG > 0 || entry.carbsG > 0 || entry.fatG > 0) {
                    " · 蛋白 ${entry.proteinG}g / 碳水 ${entry.carbsG}g"
                } else {
                    ""
                }
                RecordItemCard(
                    icon = Icons.Rounded.Restaurant,
                    iconBg = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    title = "${entry.mealType.label} · ${entry.name}",
                    subtitle = "${entry.calories} kcal$macroSummary",
                    onClick = { onEditMeal(entry) },
                    onDelete = { onDeleteMeal(entry) }
                )
            }
        }
    }
}

@Composable
private fun TodayHeader(
    selectedDate: LocalDate,
    isToday: Boolean,
    badgeChar: String,
    onJumpToToday: () -> Unit,
    onEmblemClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "QINGLV · 轻律日常",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = QingLvColors.VioletPrimary
                )
                if (!isToday) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(QingLvColors.VioletSoft)
                            .bounceClickable(pressedScale = 0.92f, onClick = onJumpToToday)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "回今天",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                }
            }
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
                .bounceClickable(pressedScale = 0.90f, onClick = onEmblemClick),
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
    canGoNextWeek: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .bounceClickable(pressedScale = 0.86f, onClick = onPreviousWeek),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "上一周",
                tint = QingLvColors.InkMuted,
                modifier = Modifier.size(20.dp)
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekDates.forEach { date ->
                val isSelected = date == selectedDate
                val hasLog = loggedDates.contains(date.format(formatter))

                val circleBg by animateColorAsState(
                    targetValue = if (isSelected) QingLvColors.VioletPrimary
                    else QingLvColors.VioletPrimary.copy(alpha = 0f),
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "dayCircleBg"
                )
                val dayTextColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else QingLvColors.InkPrimary,
                    animationSpec = tween(200),
                    label = "dayTextColor"
                )
                val circleScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                    label = "dayScale"
                )

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .bounceClickable(pressedScale = 0.90f) { onSelectDate(date) }
                        .padding(horizontal = 2.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = chineseWeekdayShort(date.dayOfWeek),
                        fontSize = 11.sp,
                        color = if (isSelected) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = circleScale
                                scaleY = circleScale
                            }
                            .clip(CircleShape)
                            .background(circleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = dayTextColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (hasLog && !isSelected) QingLvColors.VioletPrimary.copy(alpha = 0.5f)
                                else QingLvColors.VioletPrimary.copy(alpha = 0f)
                            )
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .bounceClickable(enabled = canGoNextWeek, pressedScale = 0.86f, onClick = onNextWeek),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "下一周",
                tint = if (canGoNextWeek) QingLvColors.InkMuted else QingLvColors.DividerLight,
                modifier = Modifier.size(20.dp)
            )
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
                        .bounceClickable(pressedScale = 0.90f, onClick = onSettingsClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "目标与设置",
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
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                HeroMetric(
                    value = uiState.latestWeightKg?.let { WeightConverter.formatValue(it, uiState.weightUnit) } ?: "--",
                    label = "当前体重 (${uiState.weightUnit.symbol})"
                )
                HeroMetric(
                    value = uiState.totalCaloriesIn.toString(),
                    label = "摄入 / ${uiState.goals.dailyCalorieTarget}"
                )
                HeroMetric(
                    value = uiState.totalExerciseMinutes.toString(),
                    label = "运动 / ${uiState.goals.dailyExerciseMinutesTarget}分"
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Elastic lime pill CTA (zero gray Material ripple)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(QingLvColors.LimeAccent)
                    .bounceClickable(pressedScale = 0.96f, onClick = onPrimaryActionClick),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "记录今日健康状态",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkOnLime
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = QingLvColors.InkOnLime,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
    exerciseGoalMet: Boolean,
    waterCups: Int,
    waterGoalMet: Boolean,
    streakDays: Int,
    totalLoggedDays: Int,
    onWaterClick: () -> Unit
) {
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
            StatColumn(
                value = workoutCount.toString(),
                label = "今日运动记录",
                goalMet = exerciseGoalMet,
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                value = waterCups.toString(),
                label = "今日饮水(点+1)",
                goalMet = waterGoalMet,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .bounceClickable(pressedScale = 0.92f, onClick = onWaterClick)
            )
            StatColumn(
                value = streakDays.toString(),
                label = if (totalLoggedDays > streakDays) "连续打卡(共${totalLoggedDays}天)" else "连续打卡天数",
                goalMet = streakDays > 0,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    goalMet: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            if (goalMet) {
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "已达标",
                    tint = QingLvColors.MintInk,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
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
    onClick: () -> Unit = {},
    onDelete: () -> Unit
) {
    CleanCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(pressedScale = 0.975f, onClick = onClick)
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
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .bounceClickable(pressedScale = 0.85f, onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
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
