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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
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
import com.qinglv.health.ui.components.PrimaryLimeButton
import com.qinglv.health.ui.components.QingLvBottomSheet
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.SoftSecondaryButton
import com.qinglv.health.ui.components.dietRecordDateLabel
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
    val today = LocalDate.now()
    val dateLabel = dietRecordDateLabel(uiState.selectedDate, today)
    var entryTarget by remember { mutableStateOf<Pair<LocalDate, MealType>?>(null) }
    var quickExpanded by remember { mutableStateOf(false) }
    var quickTab by remember { mutableStateOf(0) }
    var quickMeal by remember(uiState.selectedDate) {
        mutableStateOf(if (uiState.isTodaySelected) defaultMealTypeForNow() else MealType.BREAKFAST)
    }
    var quickFeedback by remember(uiState.selectedDate) { mutableStateOf<String?>(null) }

    fun openEntry(type: MealType = quickMeal) {
        entryTarget = uiState.selectedDate to type
    }
    fun quickReplay(name: String, calories: Int, protein: Int, carbs: Int, fat: Int) {
        if (replayBusy) return
        replayBusy = true
        onQuickAddFood(quickMeal, name, calories, protein, carbs, fat)
        quickFeedback = "已提交 ${name} · ${dateLabel} ${quickMeal.label}"
        scope.launch { delay(700L); replayBusy = false }
    }

    LaunchedEffect(repository, uiState.selectedDate, uiState.dayMeals) {
        dietIO { repository.getMealCombos() }
            .onSuccess { mealCombos = it }
            .onFailure { comboError = "常用餐组合读取失败，请重试。" }
    }

    val totalProtein = uiState.dayMeals.sumOf { it.proteinG }
    val totalCarbs = uiState.dayMeals.sumOf { it.carbsG }
    val totalFat = uiState.dayMeals.sumOf { it.fatG }
    val calorieTarget = uiState.goals.dailyCalorieTarget.coerceAtLeast(1)
    val rawProgress = (uiState.netCalories.coerceAtLeast(0).toFloat() / calorieTarget).coerceIn(0f, 1f)
    val overCalorieTarget = uiState.calorieExceeded > 0
    val warmAlertColor = Color(0xFFFFB07C)
    val groupedMeals = remember(uiState.dayMeals) { uiState.dayMeals.groupBy { it.mealType } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = mainTabBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val canGoNext = uiState.selectedDate.isBefore(today)
            val weekdayLabel = when (uiState.selectedDate.dayOfWeek.value) {
                1 -> "周一"; 2 -> "周二"; 3 -> "周三"; 4 -> "周四"
                5 -> "周五"; 6 -> "周六"; else -> "周日"
            }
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
                        text = if (uiState.isTodaySelected) {
                            "${today.monthValue}月${today.dayOfMonth}日 · $weekdayLabel"
                        } else {
                            "$dateLabel · $weekdayLabel · 点日期回今天"
                        },
                        fontSize = 12.sp,
                        color = if (uiState.isTodaySelected) QingLvColors.InkMuted else QingLvColors.VioletPrimary
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Sleek top-right date switcher capsule
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(QingLvColors.CardSurface)
                        .border(0.8.dp, QingLvColors.CardHairline, RoundedCornerShape(50))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .bounceClickable(pressedScale = 0.88f) {
                                onSelectDate(uiState.selectedDate.minusDays(1))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "前一天",
                            tint = QingLvColors.InkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (uiState.isTodaySelected) Color.Transparent
                                else QingLvColors.VioletSoft
                            )
                            .bounceClickable(
                                enabled = !uiState.isTodaySelected,
                                pressedScale = 0.94f
                            ) {
                                onSelectDate(today)
                            }
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.isTodaySelected) "今天"
                            else "${uiState.selectedDate.monthValue}/${uiState.selectedDate.dayOfMonth}",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (uiState.isTodaySelected) QingLvColors.InkPrimary else QingLvColors.VioletPrimary,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .bounceClickable(
                                enabled = canGoNext,
                                pressedScale = 0.88f
                            ) {
                                if (canGoNext) onSelectDate(uiState.selectedDate.plusDays(1))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "后一天",
                            tint = if (canGoNext) QingLvColors.InkSecondary else QingLvColors.InkMuted.copy(alpha = 0.32f),
                            modifier = Modifier.size(18.dp)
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
                    .padding(18.dp)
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
                                    fontSize = 30.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "kcal",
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

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("净摄入目标 $calorieTarget kcal", fontSize = 11.sp, color = QingLvColors.HeroSubtext)
                    Spacer(modifier = Modifier.height(4.dp))
                    SoftProgressBar(
                        progress = rawProgress,
                        height = 9.dp,
                        color = if (overCalorieTarget) warmAlertColor else QingLvColors.LimeAccent,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))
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

        item {
            PrimaryLimeButton(
                text = if (uiState.isTodaySelected) "+ 添加饮食记录" else "+ 补记 $dateLabel 饮食",
                onClick = { openEntry() }
            )
        }

        // One compact entry point for reuse; choose destination before replaying.
        item {
            CleanCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .bounceClickable { quickExpanded = !quickExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("快捷复录", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
                            Text("收藏 · 最近吃过 · 常用餐组合", fontSize = 12.sp, color = QingLvColors.InkMuted)
                        }
                        Icon(
                            imageVector = if (quickExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (quickExpanded) "收起" else "展开",
                            tint = QingLvColors.InkMuted
                        )
                    }
                    AnimatedVisibility(visible = quickExpanded) {
                        Column(
                            Modifier.padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.qinglv.health.ui.components.SoftSegmentedControl(
                                labels = listOf("收藏", "最近吃过", "常用组合"),
                                selectedIndex = quickTab,
                                onSelect = { index ->
                                    quickTab = index
                                    quickFeedback = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                height = 36.dp,
                                fontSize = 12.sp
                            )
                            if (quickTab != 2) {
                                Text(
                                    "复录到 $dateLabel · ${quickMeal.label}",
                                    color = QingLvColors.VioletPrimary, fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MealType.entries.forEach { type ->
                                        SoftChip(type.label, type == quickMeal, onClick = { quickMeal = type })
                                    }
                                }
                                Text("点选下方食物即可按原热量和营养素记录。", fontSize = 12.sp, color = QingLvColors.InkMuted)
                                if (quickTab == 0 && uiState.favoriteFoods.isEmpty()) {
                                    Text("食物库中的收藏会出现在这里。", fontSize = 13.sp, color = QingLvColors.InkMuted)
                                } else if (quickTab == 1 && uiState.recentMeals.isEmpty()) {
                                    Text("记录过的食物会出现在这里。", fontSize = 13.sp, color = QingLvColors.InkMuted)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (quickTab == 0) {
                                        uiState.favoriteFoods.forEach { fav ->
                                            QuickFoodAction(fav.name, fav.calories, enabled = !replayBusy) {
                                                quickReplay(fav.name, fav.calories, fav.proteinG, fav.carbsG, fav.fatG)
                                            }
                                        }
                                    } else {
                                        uiState.recentMeals.forEach { meal ->
                                            QuickFoodAction(meal.name, meal.calories, enabled = !replayBusy) {
                                                quickReplay(meal.name, meal.calories, meal.proteinG, meal.carbsG, meal.fatG)
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    "复录到 $dateLabel · 沿用每个组合的餐次",
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.VioletPrimary
                                )
                                if (mealCombos.isEmpty()) {
                                    Text("录入一餐后，点分餐明细里的「存组合」即可一键复录。", fontSize = 12.sp, color = QingLvColors.InkMuted)
                                }
                                mealCombos.forEach { combo ->
                                    MealComboCard(
                                        combo = combo,
                                        dateLabel = dateLabel,
                                        enabled = !busyCombos && !replayBusy,
                                        onAdd = {
                                            if (!replayBusy && !busyCombos) {
                                                replayBusy = true
                                                onAddMealCombo(combo)
                                                quickFeedback = "已提交 ${combo.name} · $dateLabel ${combo.mealType.label}"
                                                scope.launch { delay(700L); replayBusy = false }
                                            }
                                        },
                                        onRename = { comboDialog = combo },
                                        onDelete = { pendingDelete = combo }
                                    )
                                }
                            }
                            quickFeedback?.let {
                                Text(it, fontSize = 12.sp, color = QingLvColors.VioletPrimary)
                            }
                        }
                    }
                }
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
                    text = "分餐记录",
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
                                    .heightIn(min = 48.dp)
                                    .bounceClickable(enabled = itemsForGroup.isNotEmpty(), pressedScale = 0.98f) {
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
                                    onClick = { openEntry(type) }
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
                                text = if (uiState.isTodaySelected) "今日饮水 " else "所选日饮水 ",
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
                            iconSize = 18.dp,
                            onClick = { onAdjustWater(-1) }
                        )
                        SoftIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "增加一杯",
                            tint = QingLvColors.OnVioletPrimary,
                            containerColor = QingLvColors.VioletPrimary,
                            iconSize = 18.dp,
                            onClick = { onAdjustWater(1) }
                        )
                    }
                }
            }
        }

    }
    entryTarget?.let { (recordDate, initialType) ->
        var chosen by remember(recordDate, initialType) { mutableStateOf(initialType) }
        fun chooseMethod(open: (MealType) -> Unit) {
            entryTarget = null
            if (recordDate == uiState.selectedDate) open(chosen)
            else comboError = "所选日期已变化，请重新选择记录日期。"
        }
        QingLvBottomSheet(onDismissRequest = { entryTarget = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("添加饮食记录", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
                Text("记录到 ${dietRecordDateLabel(recordDate, today)} · ${chosen.label}", fontSize = 14.sp, color = QingLvColors.VioletPrimary, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealType.entries.forEach { type ->
                        SoftChip(type.label, chosen == type, onClick = { chosen = type })
                    }
                }
                PrimaryLimeButton("食物库 · 按份量录入", onClick = { chooseMethod(onOpenFoodSearch) })
                SoftSecondaryButton("AI 估算 · 文字或图片", icon = Icons.Rounded.AutoAwesome, modifier = Modifier.fillMaxWidth(), onClick = { chooseMethod(onOpenAiEstimate) })
                SoftSecondaryButton("手动录入 · 已知热量", icon = Icons.Rounded.Add, modifier = Modifier.fillMaxWidth(), onClick = { chooseMethod(onAddCustomMeal) })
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
private fun QuickFoodAction(name: String, calories: Int, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .background(QingLvColors.InputSurface)
            .bounceClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("+ $name · $calories kcal", color = QingLvColors.InkPrimary,
            fontWeight = FontWeight.Medium, fontSize = 12.sp)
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
