package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.ComboFood
import com.qinglv.health.data.HealthRepository
import com.qinglv.health.data.MealCombo
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.AnimatedCounterText
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.MealComboCard
import com.qinglv.health.ui.components.MealComboNameDialog
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.defaultMealTypeForNow
import com.qinglv.health.ui.components.dietIO
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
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
    onAddMealCombo: (MealCombo) -> Unit
) {
    val expandedGroups = remember {
        mutableStateMapOf(
            MealType.BREAKFAST to true,
            MealType.LUNCH to true,
            MealType.DINNER to true,
            MealType.SNACK to true
        )
    }

    val context = LocalContext.current.applicationContext
    val repository = remember(context) { HealthRepository(context) }
    val scope = rememberCoroutineScope()
    var mealCombos by remember { mutableStateOf<List<MealCombo>>(emptyList()) }
    var comboDialog by remember { mutableStateOf<MealCombo?>(null) }
    var pendingDelete by remember { mutableStateOf<MealCombo?>(null) }
    var busyCombos by remember { mutableStateOf(false) }
    var replayBusy by remember { mutableStateOf(false) }
    var comboError by remember { mutableStateOf<String?>(null) }
    val today = remember { LocalDate.now() }
    val dateLabel = "${uiState.selectedDate.monthValue}月${uiState.selectedDate.dayOfMonth}日"

    LaunchedEffect(repository, uiState.selectedDate, uiState.dayMeals) {
        dietIO { repository.getMealCombos() }
            .onSuccess { mealCombos = it }
            .onFailure { comboError = "常用餐组合读取失败，请重试。" }
    }

    val totalProtein = uiState.dayMeals.sumOf { it.proteinG }
    val totalCarbs = uiState.dayMeals.sumOf { it.carbsG }
    val totalFat = uiState.dayMeals.sumOf { it.fatG }
    val calorieTarget = uiState.goals.dailyCalorieTarget.coerceAtLeast(1)
    val rawProgress = (uiState.totalCaloriesIn.toFloat() / calorieTarget).coerceIn(0f, 1f)
    val overCalorieTarget = uiState.calorieExceeded > 0
    val warmAlertColor = Color(0xFFFFB07C)
    val groupedMeals = remember(uiState.dayMeals) { uiState.dayMeals.groupBy { it.mealType } }

    LazyColumn(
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "饮食与饮水",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = if (uiState.isTodaySelected) "今日饮食记录 · 热量与营养素参考"
                        else "${dateLabel}饮食记录 · 历史日期",
                        fontSize = 12.sp,
                        color = if (uiState.isTodaySelected) QingLvColors.InkMuted else QingLvColors.VioletPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(pressedScale = 0.93f) { onAddCustomMeal(defaultMealTypeForNow()) }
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
                            text = "自定义",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                }
            }
        }

        // Compact Date Switcher inside DietScreen so users can browse past days directly
        item {
            val canGoNext = uiState.selectedDate.isBefore(today)
            val weekdayLabel = when (uiState.selectedDate.dayOfWeek.value) {
                1 -> "周一"; 2 -> "周二"; 3 -> "周三"; 4 -> "周四"
                5 -> "周五"; 6 -> "周六"; else -> "周日"
            }
            CleanCard(
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "前一天",
                        tint = QingLvColors.InkSecondary,
                        touchSize = 34.dp,
                        iconSize = 19.dp,
                        onClick = { onSelectDate(uiState.selectedDate.minusDays(1)) }
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$dateLabel · $weekdayLabel",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.InkPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        if (uiState.isTodaySelected) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(QingLvColors.VioletSoft)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "今天",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QingLvColors.VioletPrimary
                                )
                            }
                        } else {
                            SoftTextAction(
                                text = "回今天",
                                containerColor = QingLvColors.VioletSoft,
                                contentColor = QingLvColors.VioletPrimary,
                                fontSize = 10.sp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 2.dp,
                                onClick = { onSelectDate(today) }
                            )
                        }
                    }

                    SoftIconButton(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = "后一天",
                        enabled = canGoNext,
                        tint = if (canGoNext) QingLvColors.InkSecondary else QingLvColors.DividerLight,
                        touchSize = 34.dp,
                        iconSize = 19.dp,
                        onClick = {
                            if (canGoNext) onSelectDate(uiState.selectedDate.plusDays(1))
                        }
                    )
                }
            }
        }

        // Prominent Offline 100+ Food Library Search Bar + DeepSeek AI Estimate
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .weight(1f)
                        .bounceClickable(pressedScale = 0.98f) { onOpenFoodSearch(defaultMealTypeForNow()) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "搜索食物库 · 按克数录入",
                            fontSize = 13.sp,
                            color = QingLvColors.InkMuted,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(QingLvColors.VioletSoft)
                        .border(
                            1.dp,
                            QingLvColors.VioletPrimary.copy(alpha = 0.28f),
                            RoundedCornerShape(18.dp)
                        )
                        .bounceClickable(pressedScale = 0.94f) {
                            onOpenAiEstimate(defaultMealTypeForNow())
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "AI 估算",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Calorie & Macro Plum Hero Card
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
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "当日已摄入",
                                fontSize = 13.sp,
                                color = QingLvColors.HeroSubtext
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                AnimatedCounterText(
                                    text = "${uiState.totalCaloriesIn}",
                                    fontSize = 34.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "/ $calorieTarget kcal",
                                    fontSize = 14.sp,
                                    color = QingLvColors.HeroSubtext,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (overCalorieTarget) warmAlertColor.copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.14f)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (overCalorieTarget) "超出目标 ${uiState.calorieExceeded} kcal"
                                else "目标余量 ${uiState.calorieRemaining} kcal",
                                fontSize = 12.sp,
                                color = if (overCalorieTarget) warmAlertColor else QingLvColors.LimeAccent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (uiState.totalCaloriesBurned > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "运动估算消耗 ${uiState.totalCaloriesBurned} kcal · 净摄入参考 ${uiState.netCalories} kcal",
                            fontSize = 11.sp,
                            color = QingLvColors.HeroSubtext
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SoftProgressBar(
                        progress = rawProgress,
                        height = 9.dp,
                        color = if (overCalorieTarget) warmAlertColor else QingLvColors.LimeAccent,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPill("蛋白质", "${totalProtein}g")
                        MacroPill("碳水化合物", "${totalCarbs}g")
                        MacroPill("脂肪", "${totalFat}g")
                    }
                }
            }
        }

        // Hydration Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(QingLvColors.SkySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalDrink,
                            contentDescription = null,
                            tint = QingLvColors.SkyInk,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "当日饮水 ",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.InkPrimary
                            )
                            AnimatedCounterText(
                                text = "${uiState.dayWaterCups}",
                                fontSize = 16.sp,
                                color = QingLvColors.VioletPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = " / ${uiState.goals.dailyWaterCupsTarget} 杯",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.InkPrimary
                            )
                        }
                        Text(
                            text = "约 ${uiState.dayWaterCups * 250} ml · 每杯 250 ml",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftIconButton(
                            icon = Icons.Rounded.Remove,
                            contentDescription = "减少一杯",
                            tint = QingLvColors.InkSecondary,
                            containerColor = QingLvColors.InputSurface,
                            touchSize = 38.dp,
                            iconSize = 18.dp,
                            onClick = { onAdjustWater(-1) }
                        )
                        SoftIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "增加一杯",
                            tint = QingLvColors.OnVioletPrimary,
                            containerColor = QingLvColors.VioletPrimary,
                            touchSize = 38.dp,
                            iconSize = 18.dp,
                            onClick = { onAdjustWater(1) }
                        )
                    }
                }
            }
        }

        // Favorite foods quick reuse
        if (uiState.favoriteFoods.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "我的常吃收藏",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.favoriteFoods.forEach { fav ->
                            CleanCard(
                                cornerRadius = 14.dp,
                                modifier = Modifier.bounceClickable(pressedScale = 0.94f) {
                                    onQuickAddFood(
                                        fav.mealType,
                                        fav.name,
                                        fav.calories,
                                        fav.proteinG,
                                        fav.carbsG,
                                        fav.fatG
                                    )
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = QingLvColors.PeachInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "${fav.name} · ${fav.calories}",
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = QingLvColors.PeachInk,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently eaten 1-tap reuse
        if (uiState.recentMeals.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "最近吃过 · 点一下复录",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.recentMeals.forEach { meal ->
                            CleanCard(
                                cornerRadius = 14.dp,
                                modifier = Modifier.bounceClickable(pressedScale = 0.94f) {
                                    onQuickAddFood(
                                        meal.mealType,
                                        meal.name,
                                        meal.calories,
                                        meal.proteinG,
                                        meal.carbsG,
                                        meal.fatG
                                    )
                                }
                            ) {
                                Text(
                                    text = "+ ${meal.name} (${meal.calories} kcal)",
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = QingLvColors.InkPrimary,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Saved meal combinations, replay exact recorded quantities as separate items.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "常用餐组合",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                if (mealCombos.isEmpty()) {
                    CleanCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("把常吃的一餐存下来", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("录入一餐后，在分餐明细中点「保存组合」，以后整餐一键复录。", fontSize = 12.sp, color = QingLvColors.InkMuted)
                        }
                    }
                }
            }
        }
        mealCombos.forEach { combo ->
            item(key = "combo_${combo.id}") {
                MealComboCard(
                    combo = combo,
                    dateLabel = dateLabel,
                    enabled = !busyCombos && !replayBusy,
                    onAdd = {
                        if (!replayBusy && !busyCombos) {
                            replayBusy = true
                            onAddMealCombo(combo)
                            scope.launch {
                                delay(700L)
                                replayBusy = false
                            }
                        }
                    },
                    onRename = { comboDialog = combo },
                    onDelete = { pendingDelete = combo }
                )
            }
        }

        // Grouped Meals by MealType (早餐 / 午餐 / 晚餐 / 加餐)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "分餐记录明细",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = "${uiState.dayMeals.size} 项记录 · 共 ${uiState.totalCaloriesIn} kcal",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        MealType.entries.forEach { type ->
            item(key = "group_${type.name}") {
                val itemsForGroup = groupedMeals[type].orEmpty()
                val subtotal = itemsForGroup.sumOf { it.calories }
                val groupProtein = itemsForGroup.sumOf { it.proteinG }
                val groupCarbs = itemsForGroup.sumOf { it.carbsG }
                val groupFat = itemsForGroup.sumOf { it.fatG }
                val shareFraction = (subtotal.toFloat() / calorieTarget).coerceIn(0f, 1f)
                val sharePercent = ((subtotal.toFloat() / calorieTarget) * 100f).toInt().coerceAtMost(999)
                val isExpanded = expandedGroups[type] ?: true

                val (mealIcon, accentColor, softBgColor) = when (type) {
                    MealType.BREAKFAST -> Triple(
                        Icons.Rounded.WbSunny,
                        Color(0xFFD9822B),
                        if (QingLvColors.isDark) Color(0xFF3A2A1A) else Color(0xFFFFF3E2)
                    )
                    MealType.LUNCH -> Triple(
                        Icons.Rounded.LunchDining,
                        QingLvColors.PeachInk,
                        QingLvColors.PeachSoft
                    )
                    MealType.DINNER -> Triple(
                        Icons.Rounded.NightsStay,
                        QingLvColors.VioletPrimary,
                        QingLvColors.VioletSoft
                    )
                    MealType.SNACK -> Triple(
                        Icons.Rounded.Cookie,
                        QingLvColors.MintInk,
                        QingLvColors.MintSoft
                    )
                }

                CleanCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClickable(pressedScale = 0.98f) {
                                        if (itemsForGroup.isNotEmpty()) {
                                            expandedGroups[type] = !isExpanded
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(softBgColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = mealIcon,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = type.label,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = QingLvColors.InkPrimary
                                        )
                                        if (itemsForGroup.isNotEmpty()) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(softBgColor)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${sharePercent}%",
                                                    style = TextStyle(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentColor,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = QingLvColors.InkMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (itemsForGroup.isNotEmpty()) {
                                            "$subtotal kcal · ${itemsForGroup.size} 项"
                                        } else {
                                            "尚未记录"
                                        },
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (itemsForGroup.isNotEmpty()) accentColor else QingLvColors.InkMuted,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (itemsForGroup.isNotEmpty()) {
                                    SoftTextAction(
                                        text = "存组合",
                                        enabled = !busyCombos,
                                        containerColor = QingLvColors.VioletSoft,
                                        contentColor = QingLvColors.VioletPrimary,
                                        fontSize = 11.sp,
                                        horizontalPadding = 9.dp,
                                        verticalPadding = 6.dp,
                                        onClick = {
                                            val draft = MealCombo(
                                                id = UUID.randomUUID().toString(),
                                                name = "常吃${type.label}",
                                                mealType = type,
                                                items = itemsForGroup.map { ComboFood.fromMeal(it) }
                                            )
                                            if (draft.isValid) comboDialog = draft
                                            else comboError = "这餐含过多项目或无效数值，暂时无法保存组合。"
                                        }
                                    )
                                }
                                SoftTextAction(
                                    text = "+ 添加",
                                    containerColor = softBgColor,
                                    contentColor = accentColor,
                                    fontSize = 11.sp,
                                    horizontalPadding = 10.dp,
                                    verticalPadding = 6.dp,
                                    onClick = { onOpenFoodSearch(type) }
                                )
                            }
                        }

                        if (itemsForGroup.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SoftProgressBar(
                                progress = shareFraction,
                                color = accentColor,
                                trackColor = QingLvColors.InputSurface,
                                height = 5.dp
                            )
                            if (groupProtein > 0 || groupCarbs > 0 || groupFat > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "蛋 ${groupProtein}g",
                                        "碳 ${groupCarbs}g",
                                        "脂 ${groupFat}g"
                                    ).forEach { label ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(QingLvColors.InputSurface)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = TextStyle(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = QingLvColors.InkSecondary,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(QingLvColors.InputSurface.copy(alpha = 0.65f))
                                    .bounceClickable(pressedScale = 0.98f) { onOpenFoodSearch(type) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "点击这里或右上角「+ 添加」，记录今日${type.label}",
                                    fontSize = 12.sp,
                                    color = QingLvColors.InkMuted
                                )
                            }
                        }

                        AnimatedVisibility(visible = isExpanded && itemsForGroup.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(QingLvColors.InputSurface.copy(alpha = 0.55f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                itemsForGroup.forEachIndexed { idx, meal ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = QingLvColors.DividerLight,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }
                                    val macroParts = buildList {
                                        if (meal.proteinG > 0) add("蛋${meal.proteinG}g")
                                        if (meal.carbsG > 0) add("碳${meal.carbsG}g")
                                        if (meal.fatG > 0) add("脂${meal.fatG}g")
                                    }
                                    val macroText = if (macroParts.isNotEmpty()) {
                                        macroParts.joinToString(" · ")
                                    } else {
                                        "未填写三大营养素"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .bounceClickable(pressedScale = 0.98f) { onEditMeal(meal) }
                                            .padding(horizontal = 4.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(accentColor.copy(alpha = 0.85f))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = meal.name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = QingLvColors.InkPrimary
                                            )
                                            Text(
                                                text = macroText,
                                                style = TextStyle(
                                                    fontSize = 11.sp,
                                                    color = QingLvColors.InkMuted,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(QingLvColors.CardSurface)
                                                .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${meal.calories} kcal",
                                                style = TextStyle(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = QingLvColors.InkPrimary,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(2.dp))
                                        SoftIconButton(
                                            icon = Icons.Rounded.DeleteOutline,
                                            contentDescription = "删除",
                                            tint = QingLvColors.InkMuted,
                                            touchSize = 36.dp,
                                            iconSize = 18.dp,
                                            onClick = { onDeleteMeal(meal) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
        com.qinglv.health.ui.components.QingLvDialog(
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
        com.qinglv.health.ui.components.QingLvDialog(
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
private fun MacroPill(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontFeatureSettings = "tnum"
            )
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = QingLvColors.HeroSubtext
        )
    }
}
