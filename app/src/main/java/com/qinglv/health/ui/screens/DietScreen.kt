package com.qinglv.health.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DietScreen(
    uiState: HealthUiState,
    onAddCustomMeal: () -> Unit,
    onQuickAddFood: (MealType, String, Int, Int, Int, Int) -> Unit,
    onEditMeal: (MealEntry) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit,
    onAdjustWater: (Int) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<MealType?>(null) }

    val totalProtein = uiState.dayMeals.sumOf { it.proteinG }
    val totalCarbs = uiState.dayMeals.sumOf { it.carbsG }
    val totalFat = uiState.dayMeals.sumOf { it.fatG }
    val calorieTarget = uiState.goals.dailyCalorieTarget.coerceAtLeast(1)
    val rawProgress = (uiState.totalCaloriesIn.toFloat() / calorieTarget).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "calorieProgress"
    )
    val remaining = (calorieTarget - uiState.totalCaloriesIn).coerceAtLeast(0)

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
                        text = "NUTRITION · 轻律饮食",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = QingLvColors.VioletPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "饮食与饮水",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(pressedScale = 0.93f, onClick = onAddCustomMeal)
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
                            text = "记一餐",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                }
            }
        }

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
                                Text(
                                    text = "${uiState.totalCaloriesIn}",
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "/ $calorieTarget kcal",
                                    fontSize = 14.sp,
                                    color = QingLvColors.HeroSubtext,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "还可摄入 $remaining kcal",
                                fontSize = 12.sp,
                                color = QingLvColors.LimeAccent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = QingLvColors.LimeAccent,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPill("蛋白质", "${totalProtein}g")
                        MacroPill("碳水化合物", "${totalCarbs}g")
                        MacroPill("健康脂肪", "${totalFat}g")
                    }
                }
            }
        }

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
                        Text(
                            text = "当日饮水 ${uiState.dayWaterCups} / ${uiState.goals.dailyWaterCupsTarget} 杯",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = "约 ${uiState.dayWaterCups * 250} ml · 每杯 250 ml",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(QingLvColors.Background)
                                .bounceClickable(pressedScale = 0.86f) { onAdjustWater(-1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "减少一杯",
                                tint = QingLvColors.InkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(QingLvColors.VioletPrimary)
                                .bounceClickable(pressedScale = 0.86f) { onAdjustWater(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "增加一杯",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (uiState.recentMeals.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "最近吃过 · 点一下快速复录",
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
                                    text = "+ ${meal.name} (${meal.calories}kcal)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = QingLvColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column {
                Text(
                    text = "轻食快速打卡",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealFilterPill(
                        label = "全部",
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null }
                    )
                    MealType.entries.forEach { type ->
                        MealFilterPill(
                            label = type.label,
                            selected = selectedFilter == type,
                            onClick = { selectedFilter = type }
                        )
                    }
                }
            }
        }

        val filteredFoods = HealthPresets.foods.filter {
            selectedFilter == null || it.mealType == selectedFilter
        }
        items(filteredFoods) { food ->
            CleanCard(
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${food.mealType.label} · ${food.name}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${food.calories} kcal · 蛋白 ${food.proteinG}g / 碳水 ${food.carbsG}g / 脂肪 ${food.fatG}g",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(QingLvColors.PeachSoft)
                            .bounceClickable(pressedScale = 0.92f) {
                                onQuickAddFood(
                                    food.mealType,
                                    food.name,
                                    food.calories,
                                    food.proteinG,
                                    food.carbsG,
                                    food.fatG
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "+ 添加",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.PeachInk
                        )
                    }
                }
            }
        }

        if (uiState.dayMeals.isNotEmpty()) {
            item {
                Text(
                    text = "当日饮食明细",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(uiState.dayMeals, key = { "meal_${it.id}" }) { meal ->
                val macroSummary = if (meal.proteinG > 0 || meal.carbsG > 0 || meal.fatG > 0) {
                    " · 蛋白 ${meal.proteinG}g / 碳水 ${meal.carbsG}g"
                } else {
                    ""
                }
                RecordItemCard(
                    icon = Icons.Rounded.Restaurant,
                    iconBg = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    title = "${meal.mealType.label} · ${meal.name}",
                    subtitle = "${meal.calories} kcal$macroSummary",
                    onClick = { onEditMeal(meal) },
                    onDelete = { onDeleteMeal(meal) }
                )
            }
        }
    }
}

@Composable
private fun MealFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.CardSurface.copy(alpha = 0.85f),
        animationSpec = tween(200),
        label = "mealFilterBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else QingLvColors.InkSecondary,
        animationSpec = tween(200),
        label = "mealFilterText"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .bounceClickable(pressedScale = 0.92f, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
private fun MacroPill(label: String, value: String) {
    Column {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = QingLvColors.HeroSubtext
        )
    }
}
