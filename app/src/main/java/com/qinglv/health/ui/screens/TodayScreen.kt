package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.qinglv.health.ui.components.CharacterPose
import com.qinglv.health.ui.components.DrinkingPortrait
import com.qinglv.health.ui.components.QingLvCharacter
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.dietRecordDateLabel
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.delay
import java.time.LocalTime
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
    onAddWeight: () -> Unit,
    onAddMeal: () -> Unit,
    onAddWorkout: () -> Unit,
    onOpenTrends: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onOpenGoals: () -> Unit,
    onAddWaterCup: () -> Unit,
    onEditWeight: (WeightEntry) -> Unit,
    onDeleteWeight: (WeightEntry) -> Unit,
    onEditWorkout: (WorkoutEntry) -> Unit,
    onDeleteWorkout: (WorkoutEntry) -> Unit,
    onEditMeal: (MealEntry) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val timeline = remember(
        uiState.dayWeights, uiState.dayWorkouts, uiState.dayMeals, uiState.goals.timelineLatestFirst
    ) { uiState.timeline(uiState.goals.timelineLatestFirst) }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = mainTabBottomPadding())
    ) {
        item {
            TodayHeader(uiState, onJumpToToday, onOpenProfileTab)
            Spacer(Modifier.height(12.dp))
            TodayCalendarSection(
                weekDates = uiState.weekDates,
                selectedDate = uiState.selectedDate,
                todayDate = uiState.todayLogDate,
                loggedDates = uiState.loggedDates,
                canGoNextWeek = uiState.canGoNextWeek,
                weekStartsOnMonday = uiState.goals.weekStartsOnMonday,
                onSelectDate = onSelectDate,
                onPreviousWeek = onPreviousWeek,
                onNextWeek = onNextWeek
            )
        }
        if (uiState.goals.homeShowHero) {
            item {
                Spacer(Modifier.height(14.dp))
                HeroHealthCard(uiState, onOpenGoals, onOpenTrends)
            }
        }
        if (uiState.goals.homeShowQuickRecords) {
            item {
                Spacer(Modifier.height(14.dp))
                QuickRecords(uiState, onAddWeight, onAddMeal, onAddWorkout, onAddWaterCup)
            }
        }
        if (uiState.goals.homeShowDailyStatus) {
            item {
                Spacer(Modifier.height(14.dp))
                DailyStatusCard(status = uiState.dayStatus, onClick = onOpenDailyStatus)
            }
        }
        item {
            Spacer(Modifier.height(if (uiState.goals.homeShowDailyStatus) 12.dp else 14.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (uiState.isTodaySelected) "今日记录" else "${dateText(uiState.selectedDate)}记录",
                    fontSize = 19.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).bounceClickable(onClick = onOpenQuickAdd)
                        .heightIn(min = 48.dp).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = QingLvColors.VioletPrimary)
                    Text("添加记录", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = QingLvColors.VioletPrimary)
                }
            }
        }
        if (timeline.isEmpty()) {
            item {
                CleanCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "还没有体重、运动或饮食记录",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        color = QingLvColors.InkSecondary, fontSize = 14.sp, textAlign = TextAlign.Center
                    )
                }
            }
        }
        itemsIndexed(timeline, key = { _, entry -> entry.key }) { index, item ->
            TimelineRow(
                time = item.timeLabel(uiState.selectedDate, format24h = uiState.goals.timeFormat24h),
                first = index == 0, last = index == timeline.lastIndex,
                modifier = Modifier.animateItem()
            ) {
                when (item) {
                    is TimelineEntry.Weight -> {
                        val entry = item.value
                        RecordItemCard(
                            icon = Icons.Rounded.MonitorWeight,
                            iconBg = QingLvColors.VioletSoft, iconTint = QingLvColors.VioletPrimary,
                            title = "体重 · ${WeightConverter.formatWithUnit(entry.weightKg, uiState.weightUnit)}",
                            subtitle = entry.note.ifBlank { "日常称重" },
                            onClick = { onEditWeight(entry) }, onDelete = { onDeleteWeight(entry) }
                        )
                    }
                    is TimelineEntry.Workout -> {
                        val entry = item.value
                        RecordItemCard(
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            iconBg = QingLvColors.MintSoft, iconTint = QingLvColors.MintInk,
                            title = entry.title,
                            subtitle = "${entry.category.label} · ${entry.durationMinutes} 分钟 · ${entry.caloriesBurned}\u00a0kcal",
                            onClick = { onEditWorkout(entry) }, onDelete = { onDeleteWorkout(entry) }
                        )
                    }
                    is TimelineEntry.Meal -> {
                        val entry = item.value
                        val macros = if (entry.proteinG > 0 || entry.carbsG > 0 || entry.fatG > 0) {
                            " · 蛋白 ${entry.proteinG}g / 碳水 ${entry.carbsG}g / 脂肪 ${entry.fatG}g"
                        } else ""
                        RecordItemCard(
                            icon = Icons.Rounded.Restaurant,
                            iconBg = QingLvColors.PeachSoft, iconTint = QingLvColors.PeachInk,
                            title = "${entry.mealType.label} · ${entry.name}",
                            subtitle = "${entry.calories} kcal$macros",
                            onClick = { onEditMeal(entry) }, onDelete = { onDeleteMeal(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(
    time: String, first: Boolean, last: Boolean, modifier: Modifier, content: @Composable () -> Unit
) {
    val line = QingLvColors.CardHairline
    val dot = QingLvColors.VioletPrimary
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            time, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = with(LocalDensity.current) { 36.sp.toDp() }).padding(bottom = 10.dp),
            color = QingLvColors.InkSecondary
        )
        Canvas(Modifier.width(22.dp).fillMaxHeight()) {
            val y = center.y - 5.dp.toPx()
            drawLine(line, Offset(center.x, if (first) y else 0f), Offset(center.x, if (last) y else size.height), 1.5.dp.toPx())
            drawCircle(dot, 3.dp.toPx(), Offset(center.x, y))
        }
        Box(Modifier.weight(1f).padding(bottom = 10.dp)) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayHeader(state: HealthUiState, onJumpToToday: () -> Unit, onOpenProfile: () -> Unit) {
    var hour by remember { mutableIntStateOf(LocalTime.now().hour) }
    LaunchedEffect(Unit) {
        while (true) {
            hour = LocalTime.now().hour
            delay(60_000)
        }
    }
    val today = state.isTodaySelected
    val bothMet = state.waterGoalMet && state.exerciseGoalMet
    val title = if (today) {
        val name = state.goals.nickname.trim().ifEmpty { "轻律伙伴" }
        "${greeting(hour)}，$name"
    } else "${dateText(state.selectedDate)} · ${chineseWeekdayFull(state.selectedDate.dayOfWeek)}"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (today) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (bothMet) "运动、饮水双达标" else "每天，好一点。",
                        fontSize = 13.sp, lineHeight = 24.sp, color = QingLvColors.InkSecondary
                    )
                    if (state.totalLoggedDays > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(16.dp), tint = QingLvColors.PeachInk)
                            val streak = when {
                                state.streakDays == 0 -> "累计 ${state.totalLoggedDays} 天"
                                state.streakDays < state.totalLoggedDays -> "连续 ${state.streakDays} 天 · 共 ${state.totalLoggedDays} 天"
                                else -> "连续 ${state.streakDays} 天"
                            }
                            Text(streak, fontSize = 12.sp, lineHeight = 24.sp, color = QingLvColors.PeachInk)
                        }
                    }
                }
            } else {
                Text("历史记录 · 新增内容将补记到这一天", color = QingLvColors.InkSecondary, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.width(6.dp))
        if (today) {
            Box(
                Modifier.size(56.dp).clip(CircleShape)
                    .semantics { contentDescription = "打开个人资料" }
                    .bounceClickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center
            ) {
                if (state.dayWaterCups > 0 && !bothMet && state.dayWorkouts.isEmpty() && !state.anyTimerRunning) {
                    val sip = remember { Animatable(0f) }
                    LaunchedEffect(state.dayWaterCups) {
                        sip.snapTo(0f)
                        sip.animateTo(1f, tween(1320, easing = LinearEasing))
                    }
                    DrinkingPortrait(state.dayWaterCups, state.goals.dailyWaterCupsTarget.coerceAtLeast(1),
                        progress = { sip.value }, modifier = Modifier.fillMaxSize())
                } else {
                    val pose = when {
                        bothMet -> CharacterPose.Celebrate
                        state.anyTimerRunning || state.dayWorkouts.isNotEmpty() -> CharacterPose.Workout
                        else -> CharacterPose.Stretch
                    }
                    QingLvCharacter(Modifier.size(48.dp), pose = pose)
                }
            }
        } else {
            Text(
                "回今天", fontSize = 14.sp, color = QingLvColors.VioletPrimary, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).bounceClickable(onClick = onJumpToToday)
                    .padding(horizontal = 10.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun TodayCalendarSection(
    weekDates: List<LocalDate>,
    selectedDate: LocalDate,
    todayDate: LocalDate,
    loggedDates: Set<String>,
    canGoNextWeek: Boolean,
    weekStartsOnMonday: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    val today = todayDate
    val currentMonth = YearMonth.from(today)
    var isMonthView by remember { mutableStateOf(false) }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    LaunchedEffect(selectedDate) {
        displayedMonth = YearMonth.from(selectedDate)
        isMonthView = false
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
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth().then(swipeModifier).semantics {
            customActions = buildList {
                add(CustomAccessibilityAction(if (isMonthView) "上个月" else "上一周") { goPrev(); true })
                if (canGoNext) add(CustomAccessibilityAction(if (isMonthView) "下个月" else "下一周") { goNext(); true })
            }
        }
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp)) {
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
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier.width(48.dp).heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp)).background(QingLvColors.InputSurface)
                                    .semantics { contentDescription = "展开月历" }
                                    .bounceClickable {
                                        displayedMonth = YearMonth.from(selectedDate)
                                        isMonthView = true
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("${selectedDate.monthValue}月", color = QingLvColors.InkPrimary,
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Rounded.ExpandMore, null, Modifier.size(17.dp), tint = QingLvColors.InkSecondary)
                            }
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
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        .bounceClickable { isMonthView = false }.padding(start = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${month.year}年${month.monthValue}月", color = QingLvColors.InkPrimary,
                                        fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Rounded.ExpandLess, "收起月历", tint = QingLvColors.InkSecondary)
                                }
                                SoftIconButton(Icons.Rounded.ChevronLeft, "上个月", ::goPrev)
                                SoftIconButton(Icons.Rounded.ChevronRight, "下个月", ::goNext, enabled = canGoNext)
                            }
                            MonthCalendarGrid(
                                month = month,
                                selectedDate = selectedDate,
                                today = today,
                                loggedDates = loggedDates,
                                weekStartsOnMonday = weekStartsOnMonday
                            ) {
                                isMonthView = false
                                onSelectDate(it)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MonthCalendarGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    loggedDates: Set<String>,
    weekStartsOnMonday: Boolean = true,
    onSelectDate: (LocalDate) -> Unit
) {
    val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    val firstDayOfMonth = month.atDay(1)
    val weekdays = if (weekStartsOnMonday) {
        listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        )
    } else {
        listOf(
            DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
        )
    }
    val firstWeekday = if (weekStartsOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
    val startOffset = (firstDayOfMonth.dayOfWeek.value - firstWeekday.value + 7) % 7
    val daysInMonth = month.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    val gridStart = firstDayOfMonth.minusDays(startOffset.toLong())

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Weekday header
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { dow ->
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
            .heightIn(min = 48.dp)
            .semantics {
                selected = isSelected
                contentDescription = dateText(date) + chineseWeekdayFull(date.dayOfWeek) + if (hasLog) "，有记录" else ""
            }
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
            Spacer(modifier = Modifier.height(1.dp))
        }
        Box(
            modifier = Modifier
                .size(32.dp)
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
                    if (hasLog && isCurrentMonth) QingLvColors.VioletPrimary.copy(alpha = 0.60f)
                    else Color.Transparent
                )
        )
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
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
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
                        text = "睡眠与身体状态",
                        modifier = Modifier.weight(1f),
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
                    text = "记录睡眠、体脂率、腰围和心情",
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
