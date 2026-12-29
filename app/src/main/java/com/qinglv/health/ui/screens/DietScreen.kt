package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.*
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.MealComboCard
import com.qinglv.health.ui.components.MealComboNameDialog
import com.qinglv.health.ui.components.QingLvBottomSheet
import com.qinglv.health.ui.components.QingLvDialog
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftSegmentedControl
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.defaultMealTypeForNow
import com.qinglv.health.ui.components.dietIO
import com.qinglv.health.ui.components.dietRecordDateLabel
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

@Composable
fun DietScreen(
    uiState: HealthUiState,
    onSelectDate: (LocalDate) -> Unit,
    onOpenFoodSearch: (MealType) -> Unit,
    onOpenAiEstimate: (MealType) -> Unit,
    onAddCustomMeal: (MealType) -> Unit,
    onQuickAddFood: (MealType, String, Int, Int, Int, Int) -> Unit,
    onEditMeal: (MealEntry) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit,
    onAdjustWater: (Int) -> Unit,
    onAddMealCombo: (MealCombo) -> Unit,
    onOpenTrends: () -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { HealthRepository(context) }
    val scope = rememberCoroutineScope()
    var mealCombos by remember { mutableStateOf<List<MealCombo>>(emptyList()) }
    var comboDialog by remember { mutableStateOf<MealCombo?>(null) }
    var pendingDelete by remember { mutableStateOf<MealCombo?>(null) }
    var busyCombos by remember { mutableStateOf(false) }
    var comboError by remember { mutableStateOf<String?>(null) }
    val date = uiState.selectedDate
    var entryMeal by remember(date) { mutableStateOf<MealType?>(null) }
    var showCalendar by remember { mutableStateOf(false) }

    fun suggestedMeal() = if (uiState.isTodaySelected) defaultMealTypeForNow(uiState.goals.defaultMealMode) else MealType.BREAKFAST

    fun saveCombo(type: MealType, items: List<MealEntry>) {
        val draft = MealCombo(
            id = UUID.randomUUID().toString(),
            name = "常吃${type.label}",
            mealType = type,
            items = items.map(ComboFood::fromMeal)
        )
        if (draft.isValid) comboDialog = draft
        else comboError = "这餐含过多项目或无效数值，暂时无法保存组合。"
    }

    LaunchedEffect(repository) {
        dietIO { repository.getMealCombos() }
            .onSuccess { mealCombos = it }
            .onFailure { comboError = "常用餐组合读取失败，请重试。" }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = mainTabBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { DiaryHeader(date, uiState.todayLogDate, onSelectDate, onCalendar = { showCalendar = true }) }
        item {
            AnimatedContent(
                targetState = uiState,
                contentKey = { it.selectedDate },
                transitionSpec = {
                    val forward = targetState.selectedDate.isAfter(initialState.selectedDate)
                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) {
                            if (forward) it / 4 else -it / 4
                        })
                        .togetherWith(
                            fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) {
                                    if (forward) -it / 6 else it / 6
                                }
                        )
                },
                label = "dietDayTransition"
            ) { dayState ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    DietSummary(dayState)
                    val currentMeal = if (dayState.isTodaySelected) {
                        defaultMealTypeForNow(dayState.goals.defaultMealMode)
                    } else null
                    val suggested = currentMeal ?: MealType.BREAKFAST
                    RecordActions(
                        onSearch = { onOpenFoodSearch(suggested) },
                        onAi = { onOpenAiEstimate(suggested) },
                        onManual = { onAddCustomMeal(suggested) },
                        onSaved = { entryMeal = suggested }
                    )
                    if (dayState.recentMeals.isNotEmpty()) {
                        RecentQuickAddRow(
                            recentMeals = dayState.recentMeals,
                            mealType = suggested,
                            onQuickAdd = { food ->
                                onQuickAddFood(
                                    suggested, food.name, food.calories,
                                    food.proteinG, food.carbsG, food.fatG
                                )
                            }
                        )
                    }
                    WaterTracker(
                        cups = dayState.dayWaterCups,
                        target = dayState.goals.dailyWaterCupsTarget,
                        cupSizeMl = dayState.goals.waterCupMl,
                        onAdjust = onAdjustWater
                    )
                    MealJournal(
                        meals = dayState.dayMeals, totalCalories = dayState.totalCaloriesIn,
                        canSave = !busyCombos, currentMeal = currentMeal, onAdd = { entryMeal = it },
                        onEdit = onEditMeal, onDelete = onDeleteMeal, onSave = ::saveCombo
                    )
                }
            }
        }
        item {
            WeeklyDietOverviewCard(state = uiState, onClick = onOpenTrends)
        }
    }

    if (showCalendar) {
        DiaryCalendar(
            date = date,
            today = uiState.todayLogDate,
            loggedDates = uiState.mealRecordDates,
            weekStartsOnMonday = uiState.goals.weekStartsOnMonday,
            onDismiss = { showCalendar = false }
        ) {
            showCalendar = false
            onSelectDate(it)
        }
    }

    entryMeal?.let { initial ->
        var chosen by remember(initial) { mutableStateOf(initial) }
        // Clear the sheet before handing off. The destination is scoped to the selected date.
        fun submit(action: () -> Unit) {
            if (entryMeal == null) return
            entryMeal = null
            action()
        }
        QingLvBottomSheet(onDismissRequest = { entryMeal = null }, contentHorizontalPadding = 18.dp) {
            MealPicker(date, chosen) { chosen = it }
            RecordActions(
                onSearch = { submit { onOpenFoodSearch(chosen) } },
                onAi = { submit { onOpenAiEstimate(chosen) } },
                onManual = { submit { onAddCustomMeal(chosen) } }
            )
            Spacer(Modifier.height(16.dp))
            SavedMeals(
                state = uiState, chosen = chosen, combos = mealCombos, busy = busyCombos,
                onFood = { food ->
                    submit { onQuickAddFood(chosen, food.name, food.calories, food.proteinG, food.carbsG, food.fatG) }
                },
                onCombo = { combo -> submit { onAddMealCombo(combo.copy(mealType = chosen)) } },
                onRename = { comboDialog = it }, onDelete = { pendingDelete = it }
            )
        }
    }
    comboDialog?.let { draft ->
        MealComboNameDialog(
            combo = draft,
            saving = busyCombos,
            onDismiss = { if (!busyCombos) comboDialog = null },
            onSave = { saved ->
                if (!busyCombos) {
                    busyCombos = true
                    scope.launch {
                        val result = dietIO {
                            check(repository.saveMealCombo(saved))
                            repository.getMealCombos()
                        }
                        busyCombos = false
                        result.onSuccess { mealCombos = it; comboDialog = null }
                            .onFailure { comboError = "组合保存失败，请重试。" }
                    }
                }
            }
        )
    }
    pendingDelete?.let { combo ->
        QingLvDialog(
            onDismissRequest = { if (!busyCombos) pendingDelete = null },
            title = "删除「${combo.name}」？",
            confirmText = "删除",
            confirmEnabled = !busyCombos,
            confirmDestructive = true,
            dismissEnabled = !busyCombos,
            onConfirm = {
                busyCombos = true
                scope.launch {
                    val result = dietIO {
                        check(repository.deleteMealCombo(combo.id))
                        repository.getMealCombos()
                    }
                    busyCombos = false
                    pendingDelete = null
                    result.onSuccess { mealCombos = it }
                        .onFailure { comboError = "删除组合失败，请重试。" }
                }
            }
        ) {
            Text("仅删除常用餐组合，已记录的饮食不受影响。", fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }
    comboError?.let { error ->
        QingLvDialog(
            onDismissRequest = { comboError = null },
            title = "提示",
            confirmText = "知道了",
            dismissText = null,
            onConfirm = { comboError = null }
        ) {
            Text(error, fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }
}

@Composable
private fun DiaryHeader(date: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit, onCalendar: () -> Unit) {
    val current = date == today
    val day = "一二三四五六日"[date.dayOfWeek.value - 1]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).bounceClickable(onClick = onCalendar)
        ) {
            Text("饮食日记", fontSize = 25.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${dietRecordDateLabel(date, today)} · 周$day",
                    color = if (current) QingLvColors.InkSecondary else QingLvColors.VioletPrimary,
                    fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f, false)
                )
                Icon(Icons.Rounded.ExpandMore, "展开月历", Modifier.size(17.dp), tint = QingLvColors.InkSecondary)
            }
        }
        CleanCard(cornerRadius = 24.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoftIconButton(Icons.Rounded.ChevronLeft, "前一天", { onSelect(date.minusDays(1)) })
                SoftTextAction(
                    if (current) "今天" else "回今天",
                    onClick = { if (current) onCalendar() else onSelect(today) },
                    horizontalPadding = 4.dp,
                    contentColor = if (current) QingLvColors.InkPrimary else QingLvColors.VioletPrimary
                )
                SoftIconButton(Icons.Rounded.ChevronRight, "后一天", { onSelect(date.plusDays(1)) }, enabled = date < today)
            }
        }
    }
}

@Composable
private fun DiaryCalendar(
    date: LocalDate,
    today: LocalDate,
    loggedDates: Set<String>,
    weekStartsOnMonday: Boolean,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit
) {
    var month by remember(date) { mutableStateOf(YearMonth.from(date)) }
    QingLvBottomSheet(onDismissRequest = onDismiss, contentHorizontalPadding = 14.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SoftIconButton(Icons.Rounded.ChevronLeft, "上个月", { month = month.minusMonths(1) })
            Text(
                "${month.year}年${month.monthValue}月", Modifier.weight(1f), textAlign = TextAlign.Center,
                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary
            )
            SoftIconButton(Icons.Rounded.ChevronRight, "下个月", { month = month.plusMonths(1) },
                enabled = month < YearMonth.from(today))
        }
        MonthCalendarGrid(month, date, today, loggedDates, weekStartsOnMonday, onSelect)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("圆点表示当天有饮食记录", Modifier.weight(1f), color = QingLvColors.InkMuted, fontSize = 12.sp)
            SoftTextAction("回今天", { onSelect(today) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordActions(
    onSearch: () -> Unit, onAi: () -> Unit, onManual: () -> Unit, onSaved: (() -> Unit)? = null
) {
    val columns = if (onSaved == null) 3 else 4
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val large = maxWidth < (columns * 74).dp * LocalDensity.current.fontScale
        FlowRow(
            Modifier.fillMaxWidth(), maxItemsInEachRow = if (large) 2 else columns,
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Action("食物库", Icons.Rounded.Search, Modifier.weight(1f), onSearch, primary = true)
            Action("AI 拍照", Icons.Rounded.AutoAwesome, Modifier.weight(1f), onAi)
            Action("手动记", Icons.Rounded.Edit, Modifier.weight(1f), onManual)
            if (onSaved != null) Action("常吃", Icons.Rounded.Bookmarks, Modifier.weight(1f), onSaved)
        }
    }
}

@Composable
private fun Action(
    label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit, primary: Boolean = false
) {
    val tint = if (primary) QingLvColors.InkOnLime else QingLvColors.VioletPrimary
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(if (primary) QingLvColors.LimeAccent else QingLvColors.CardSurface)
            .bounceClickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = tint)
        Spacer(Modifier.height(5.dp))
        Text(label, color = if (primary) tint else QingLvColors.InkPrimary, fontSize = 13.sp,
            lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealPicker(date: LocalDate, chosen: MealType, onChoose: (MealType) -> Unit) {
    Text(
        "${dietRecordDateLabel(date)} · 记录${chosen.label}",
        fontSize = 19.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary
    )
    FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MealType.entries.forEach { type ->
            SoftChip(type.label, type == chosen, onClick = { onChoose(type) })
        }
    }
}

@Composable
private fun SavedMeals(
    state: HealthUiState, chosen: MealType, combos: List<MealCombo>, busy: Boolean,
    onFood: (ComboFood) -> Unit, onCombo: (MealCombo) -> Unit,
    onRename: (MealCombo) -> Unit, onDelete: (MealCombo) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    SoftSegmentedControl(
        labels = listOf("最近吃过", "收藏", "常用组合"), selectedIndex = tab,
        onSelect = { tab = it }, modifier = Modifier.fillMaxWidth(), height = 44.dp, fontSize = 13.sp
    )
    Spacer(Modifier.height(12.dp))
    AnimatedContent(
        targetState = tab,
        transitionSpec = {
            val forward = targetState > initialState
            (fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) {
                    if (forward) it / 8 else -it / 8
                })
                .togetherWith(
                    fadeOut(tween(120)) +
                        slideOutHorizontally(tween(160)) { if (forward) -it / 12 else it / 12 }
                )
        },
        label = "savedMealsContent"
    ) { selectedTab ->
        val foods = when (selectedTab) {
            0 -> state.recentMeals.map { ComboFood.fromMeal(it) to "" }
            1 -> state.favoriteFoods.map {
                ComboFood(it.name, it.calories, it.proteinG, it.carbsG, it.fatG) to it.servingDesc
            }
            else -> emptyList()
        }
        Column(Modifier.fillMaxWidth()) {
            when {
                selectedTab == 2 && combos.isEmpty() -> EmptyHint("展开一餐，点「存为常用餐」就能在这里整餐添加。")
                selectedTab == 2 -> combos.forEach { combo ->
                    MealComboCard(
                        combo = combo, dateLabel = dietRecordDateLabel(state.selectedDate), destination = chosen,
                        enabled = !busy, onAdd = { onCombo(combo) },
                        onRename = { onRename(combo) }, onDelete = { onDelete(combo) }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                foods.isEmpty() -> EmptyHint(if (selectedTab == 0) "记录过的食物会出现在这里。" else "在食物库里收藏的食物会出现在这里。")
                else -> foods.forEachIndexed { index, (food, serving) ->
                    if (index > 0) HorizontalDivider(color = QingLvColors.DividerLight)
                    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(food.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
                            Text(
                                listOf(serving, "${food.calories} kcal").filter { it.isNotBlank() }.joinToString(" · "),
                                fontSize = 12.sp, color = QingLvColors.InkSecondary
                            )
                        }
                        SoftIconButton(Icons.Rounded.Add, "把${food.name}添加到${chosen.label}", { onFood(food) },
                            tint = QingLvColors.VioletPrimary, containerColor = QingLvColors.VioletSoft, enabled = !busy)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentQuickAddRow(
    recentMeals: List<MealEntry>,
    mealType: MealType,
    onQuickAdd: (MealEntry) -> Unit
) {
    val recent = remember(recentMeals) {
        recentMeals.distinctBy { it.name.trim().lowercase() }.take(5)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(QingLvColors.CardSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "最近常吃 · 点一下记入${mealType.label}",
                fontSize = 11.sp,
                color = QingLvColors.InkMuted,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(7.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            recent.forEach { food ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(pressedScale = 0.94f) { onQuickAdd(food) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = food.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = QingLvColors.InkPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "${food.calories}",
                        fontSize = 10.sp,
                        color = QingLvColors.InkMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyDietOverviewCard(state: HealthUiState, onClick: () -> Unit) {
    val today = state.todayLogDate
    val start = today.minusDays(6).toString()
    val weekRows = remember(state.weeklySummaries, today) {
        state.weeklySummaries.filter { it.date >= start && it.date <= today.toString() }
    }
    val loggedDays = weekRows.filter { it.caloriesIn > 0 || it.date in state.mealRecordDates }
    val avgCalories = if (loggedDays.isNotEmpty()) loggedDays.sumOf { it.caloriesIn } / loggedDays.size else 0
    CleanCard(
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .bounceClickable(pressedScale = 0.985f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(QingLvColors.VioletSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "本周饮食概览",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = if (loggedDays.isEmpty()) {
                        "近 7 天还没有饮食记录"
                    } else {
                        "记录 ${loggedDays.size} 天 · 日均 $avgCalories kcal"
                    },
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "查看趋势",
                tint = QingLvColors.InkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyHint(message: String) {
    Text(message, Modifier.fillMaxWidth().padding(vertical = 24.dp),
        textAlign = TextAlign.Center, color = QingLvColors.InkSecondary, fontSize = 14.sp)
}
