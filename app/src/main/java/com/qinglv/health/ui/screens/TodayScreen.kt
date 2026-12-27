package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.AnimatedCounterText
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.dietRecordDateLabel
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun TodayScreen(
    uiState: HealthUiState,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenDailyStatus: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenProfileTab: () -> Unit,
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = mainTabBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TodayHeader(
                selectedDate = uiState.selectedDate,
                isToday = uiState.isTodaySelected,
                onJumpToToday = onJumpToToday
            )
        }

        item {
            TodayCalendarSection(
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

        // Daily body metrics & wellness status card
        item {
            DailyStatusCard(
                status = uiState.dayStatus,
                onClick = onOpenDailyStatus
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
                    text = if (uiState.isTodaySelected) "今日健康记录" else "${dateText(uiState.selectedDate)}记录",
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
                            text = "暂无体重、运动或饮食记录",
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
                    modifier = Modifier.animateItem(),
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
                    modifier = Modifier.animateItem(),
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
                    modifier = Modifier.animateItem(),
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
    onJumpToToday: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "每天，好一点。",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isToday) {
                    "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日${chineseWeekdayFull(selectedDate.dayOfWeek)} · 按自己的节奏来"
                } else {
                    "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日${chineseWeekdayFull(selectedDate.dayOfWeek)} · 历史记录"
                },
                fontSize = 13.sp,
                color = if (isToday) QingLvColors.InkSecondary else QingLvColors.VioletPrimary,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (!isToday) {
                Text(
                    text = "回今天",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.VioletPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .bounceClickable(pressedScale = 0.94f, onClick = onJumpToToday)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun TodayCalendarSection(
    weekDates: List<LocalDate>,
    selectedDate: LocalDate,
    loggedDates: Set<String>,
    canGoNextWeek: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    var isMonthView by remember { mutableStateOf(false) }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    // Keep displayedMonth synced when selectedDate jumps (e.g. clicking "回今天")
    LaunchedEffect(selectedDate) {
        if (!isMonthView) {
            displayedMonth = YearMonth.from(selectedDate)
        }
    }

    val headerLabel = if (isMonthView) {
        "${displayedMonth.year}年${displayedMonth.monthValue}月"
    } else {
        val anchor = weekDates.lastOrNull() ?: selectedDate
        "${anchor.year}年${anchor.monthValue}月"
    }

    val canGoNext = if (isMonthView) {
        displayedMonth.isBefore(currentMonth)
    } else {
        canGoNextWeek
    }

    fun goPrev() {
        if (isMonthView) {
            displayedMonth = displayedMonth.minusMonths(1)
        } else {
            onPreviousWeek()
        }
    }

    fun goNext() {
        if (isMonthView) {
            if (displayedMonth.isBefore(currentMonth)) {
                displayedMonth = displayedMonth.plusMonths(1)
            }
        } else if (canGoNextWeek) {
            onNextWeek()
        }
    }

    val swipeModifier = Modifier.pointerInput(isMonthView, displayedMonth, canGoNextWeek) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startX = down.position.x
            val startY = down.position.y
            var lockedHorizontal = false
            var totalDx = 0f
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    if (lockedHorizontal) {
                        val threshold = 48.dp.toPx()
                        if (totalDx > threshold) goPrev()
                        else if (totalDx < -threshold) goNext()
                    }
                    break
                }
                val dx = change.position.x - startX
                val dy = change.position.y - startY
                totalDx = dx
                if (!lockedHorizontal) {
                    if (abs(dx) > 10f && abs(dx) > abs(dy) * 1.2f) {
                        lockedHorizontal = true
                    } else if (abs(dy) > 18f && abs(dy) > abs(dx) * 1.2f) {
                        break
                    }
                }
                if (lockedHorizontal) {
                    change.consume()
                }
            }
        }
    }

    CleanCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(swipeModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            // Compact Calendar Header: Month title + Week/Month switcher + Prev/Next chevrons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = headerLabel,
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    // Segmented Week / Month toggle
                    com.qinglv.health.ui.components.SoftSegmentedControl(
                        labels = listOf("周", "月"),
                        selectedIndex = if (isMonthView) 1 else 0,
                        onSelect = { idx ->
                            val monthMode = idx == 1
                            if (monthMode && !isMonthView) {
                                displayedMonth = YearMonth.from(selectedDate)
                            }
                            isMonthView = monthMode
                        },
                        modifier = Modifier.width(74.dp),
                        height = 28.dp,
                        fontSize = 11.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SoftIconButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = if (isMonthView) "上个月" else "上一周",
                        tint = QingLvColors.InkSecondary,
                        touchSize = 32.dp,
                        iconSize = 18.dp,
                        onClick = ::goPrev
                    )
                    SoftIconButton(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = if (isMonthView) "下个月" else "下一周",
                        enabled = canGoNext,
                        tint = if (canGoNext) QingLvColors.InkSecondary else QingLvColors.DividerLight,
                        touchSize = 32.dp,
                        iconSize = 18.dp,
                        onClick = ::goNext
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = isMonthView,
                transitionSpec = {
                    (fadeIn(tween(220, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(160, easing = FastOutSlowInEasing)))
                },
                label = "calendarModeTransition"
            ) { monthMode ->
                if (!monthMode) {
                    AnimatedContent(
                        targetState = weekDates,
                        transitionSpec = {
                            val forward = (targetState.firstOrNull() ?: today).isAfter(initialState.firstOrNull() ?: today)
                            (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 })
                                .togetherWith(
                                    fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 }
                                )
                        },
                        label = "weekSlideTransition"
                    ) { dates ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            dates.forEach { date ->
                                CalendarDayCell(
                                    date = date,
                                    isSelected = date == selectedDate,
                                    isToday = date == today,
                                    isCurrentMonth = true,
                                    isFuture = date.isAfter(today),
                                    hasLog = loggedDates.contains(date.format(DateTimeFormatter.ISO_LOCAL_DATE)),
                                    showWeekday = true,
                                    onClick = { onSelectDate(date) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = displayedMonth,
                        transitionSpec = {
                            val forward = targetState.isAfter(initialState)
                            (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 })
                                .togetherWith(
                                    fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 }
                                )
                        },
                        label = "monthSlideTransition"
                    ) { month ->
                        MonthCalendarGrid(
                            month = month,
                            selectedDate = selectedDate,
                            today = today,
                            loggedDates = loggedDates,
                            onSelectDate = onSelectDate
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCalendarGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    loggedDates: Set<String>,
    onSelectDate: (LocalDate) -> Unit
) {
    val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    val firstDayOfMonth = month.atDay(1)
    val startOffset = firstDayOfMonth.dayOfWeek.value - 1 // Monday = 0 .. Sunday = 6
    val daysInMonth = month.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    val gridStart = firstDayOfMonth.minusDays(startOffset.toLong())

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Weekday header (一 .. 日)
        Row(modifier = Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { dow ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chineseWeekdayShort(dow),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = QingLvColors.InkMuted
                    )
                }
            }
        }

        // Calendar weeks
        for (row in 0 until totalCells / 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val date = gridStart.plusDays((row * 7 + col).toLong())
                    val inMonth = date.year == month.year && date.monthValue == month.monthValue
                    CalendarDayCell(
                        date = date,
                        isSelected = date == selectedDate,
                        isToday = date == today,
                        isCurrentMonth = inMonth,
                        isFuture = date.isAfter(today),
                        hasLog = loggedDates.contains(date.format(formatter)),
                        showWeekday = false,
                        onClick = { onSelectDate(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    isCurrentMonth: Boolean,
    isFuture: Boolean,
    hasLog: Boolean,
    showWeekday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickable = !isFuture && isCurrentMonth
    val circleBg by animateColorAsState(
        targetValue = if (isSelected) QingLvColors.VioletPrimary
        else Color.Transparent,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "dayCircleBg"
    )
    val dayTextColor by animateColorAsState(
        targetValue = when {
            isSelected -> QingLvColors.OnVioletPrimary
            !isCurrentMonth -> QingLvColors.InkMuted.copy(alpha = 0.35f)
            isFuture -> QingLvColors.InkMuted.copy(alpha = 0.45f)
            isToday -> QingLvColors.VioletPrimary
            else -> QingLvColors.InkPrimary
        },
        animationSpec = tween(180),
        label = "dayTextColor"
    )
    val circleScale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "dayScale"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .bounceClickable(enabled = clickable, pressedScale = 0.90f, onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showWeekday) {
            Text(
                text = chineseWeekdayShort(date.dayOfWeek),
                fontSize = 11.sp,
                color = if (isSelected) QingLvColors.VioletPrimary else QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(5.dp))
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = circleScale
                    scaleY = circleScale
                }
                .clip(CircleShape)
                .background(circleBg)
                .then(
                    if (isToday && !isSelected) {
                        Modifier.border(
                            width = 1.2.dp,
                            color = QingLvColors.VioletPrimary.copy(alpha = 0.55f),
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = dayTextColor,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(
                    if (hasLog && !isSelected && isCurrentMonth) QingLvColors.VioletPrimary.copy(alpha = 0.60f)
                    else Color.Transparent
                )
        )
    }
}

@Composable
private fun HeroHealthCard(
    uiState: HealthUiState,
    onPrimaryActionClick: () -> Unit
) {
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            QingLvColors.PlumHeroStart,
            QingLvColors.PlumHeroMid,
            QingLvColors.PlumHeroEnd
        )
    )
    val overCalorieTarget = uiState.calorieExceeded > 0
    val datePrefix = if (uiState.isTodaySelected) "今日" else "当日"
    val latestEntry = uiState.latestWeightEntry
    val priorWeightDate = latestEntry?.takeIf { it.date != uiState.selectedDate.toString() }?.let {
        runCatching { LocalDate.parse(it.date) }.getOrNull()
    }
    val warmAlertColor = Color(0xFFFFB07C)
    val calProgress = (uiState.totalCaloriesIn.toFloat() / uiState.goals.dailyCalorieTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
    val exProgress = (uiState.totalExerciseMinutes.toFloat() / uiState.goals.dailyExerciseMinutesTarget.coerceAtLeast(1)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(heroGradient)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(x = size.width * 0.84f, y = size.height * 0.34f)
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
                .padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (overCalorieTarget) warmAlertColor.copy(alpha = 0.16f)
                        else Color.White.copy(alpha = 0.13f)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = when {
                        overCalorieTarget -> "${datePrefix}净摄入超出目标 ${uiState.calorieExceeded} kcal"
                        uiState.totalCaloriesBurned > 0 ->
                            "${datePrefix}净摄入 ${uiState.netCalories} · 参考余量 ${uiState.calorieRemaining} kcal"
                        else -> "${datePrefix}热量余量 ${uiState.calorieRemaining} kcal"
                    },
                    fontSize = 12.sp,
                    color = if (overCalorieTarget) warmAlertColor else QingLvColors.LimeAccent,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HeroMetric(
                    modifier = Modifier.weight(1f),
                    value = uiState.latestWeightKg?.let { WeightConverter.formatValue(it, uiState.weightUnit) } ?: "--",
                    label = if (priorWeightDate == null) "体重 (${uiState.weightUnit.symbol})" else "最近体重 (${uiState.weightUnit.symbol})",
                    detail = priorWeightDate?.let { "${dateText(it)}测量" },
                    progress = null
                )
                HeroMetric(
                    modifier = Modifier.weight(1f),
                    value = uiState.totalCaloriesIn.toString(),
                    label = "摄入 / ${uiState.goals.dailyCalorieTarget}",
                    progress = calProgress,
                    progressColor = if (overCalorieTarget) warmAlertColor else QingLvColors.LimeAccent
                )
                HeroMetric(
                    modifier = Modifier.weight(1f),
                    value = uiState.totalExerciseMinutes.toString(),
                    label = "运动 / ${uiState.goals.dailyExerciseMinutesTarget}分",
                    progress = exProgress
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.LimeAccent)
                    .bounceClickable(pressedScale = 0.96f, onClick = onPrimaryActionClick)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (uiState.isTodaySelected) "快速记录今日状态" else "补记 ${dateText(uiState.selectedDate)}状态",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkOnLime
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = QingLvColors.InkOnLime,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetric(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    progress: Float?,
    progressColor: Color = QingLvColors.LimeAccent,
    detail: String? = null
) {
    Column(modifier = modifier) {
        AnimatedCounterText(
            text = value,
            fontSize = 26.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = QingLvColors.HeroSubtext
        )
        detail?.let {
            Text(it, fontSize = 11.sp, color = QingLvColors.HeroSubtext)
        }
        if (progress != null) {
            Spacer(modifier = Modifier.height(7.dp))
            SoftProgressBar(
                progress = progress,
                height = 4.dp,
                color = progressColor,
                trackColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth(0.88f)
            )
        }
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BentoStatTile(
            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
            iconBg = QingLvColors.MintSoft,
            iconTint = QingLvColors.MintInk,
            value = workoutCount.toString(),
            unit = "次",
            label = "运动记录",
            goalMet = exerciseGoalMet,
            modifier = Modifier.weight(1f)
        )
        BentoStatTile(
            icon = Icons.Rounded.WaterDrop,
            iconBg = QingLvColors.SkySoft,
            iconTint = QingLvColors.SkyInk,
            value = waterCups.toString(),
            unit = "杯",
            label = "饮水打卡",
            goalMet = waterGoalMet,
            badgeText = "+1",
            badgeBg = QingLvColors.SkySoft,
            badgeTint = QingLvColors.SkyInk,
            modifier = Modifier.weight(1f),
            onClick = onWaterClick
        )
        BentoStatTile(
            icon = Icons.Rounded.LocalFireDepartment,
            iconBg = QingLvColors.PeachSoft,
            iconTint = QingLvColors.PeachInk,
            value = streakDays.toString(),
            unit = "天",
            label = if (totalLoggedDays > streakDays) "连续·共${totalLoggedDays}天" else "连续打卡",
            goalMet = streakDays > 0,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BentoStatTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    value: String,
    unit: String,
    label: String,
    goalMet: Boolean,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeBg: Color = Color.Transparent,
    badgeTint: Color = QingLvColors.InkMuted,
    onClick: (() -> Unit)? = null
) {
    CleanCard(
        cornerRadius = 20.dp,
        modifier = modifier.then(
            if (onClick != null) Modifier.bounceClickable(pressedScale = 0.94f, onClick = onClick)
            else Modifier
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                when {
                    badgeText != null -> {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(badgeBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeTint
                            )
                        }
                    }
                    goalMet -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "已达标",
                            tint = QingLvColors.MintInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedCounterText(
                    text = value,
                    fontSize = 23.sp,
                    color = QingLvColors.InkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = unit,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.InkMuted,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = QingLvColors.InkMuted,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyStatusCard(
    status: DailyStatus,
    onClick: () -> Unit
) {
    CleanCard(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(pressedScale = 0.98f, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(QingLvColors.VioletSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "睡眠、维度与状态",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkPrimary
                    )
                }
                Text(
                    text = if (status.isEmpty) "去记录 ›" else "编辑 ›",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.VioletPrimary
                )
            }

            if (status.isEmpty) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "可记录睡眠时长、体脂率、腰围及当日心情标签",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                val metrics = buildList {
                    status.sleepHours?.let { add("睡眠 ${String.format(Locale.US, "%.1f", it)}h") }
                    status.bodyFatPercent?.let { add("体脂 ${String.format(Locale.US, "%.1f", it)}%") }
                    status.waistCm?.let { add("腰围 ${String.format(Locale.US, "%.1f", it)}cm") }
                }
                if (metrics.isNotEmpty()) {
                    Text(
                        text = metrics.joinToString("  ·  "),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = QingLvColors.InkPrimary
                    )
                }
                if (status.moodTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        status.moodTags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(QingLvColors.VioletSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = QingLvColors.VioletPrimary
                                )
                            }
                        }
                    }
                }
                if (status.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = status.note,
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }
            }
        }
    }
}

@Composable
fun RecordItemCard(
    modifier: Modifier = Modifier,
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
        modifier = modifier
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
            Spacer(modifier = Modifier.width(8.dp))
            SoftIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "删除",
                tint = QingLvColors.InkMuted,
                touchSize = 40.dp,
                iconSize = 20.dp,
                onClick = onDelete
            )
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

private fun dateText(date: LocalDate): String = dietRecordDateLabel(date)
