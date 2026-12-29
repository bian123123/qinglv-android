package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import androidx.compose.foundation.layout.height
import com.qinglv.health.ui.components.AnimatedCounterText
import com.qinglv.health.ui.components.AnimatedNumberText
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.QingLvMotion
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import kotlin.math.roundToInt

private data class MealStyle(val icon: ImageVector, val background: Color, val tint: Color)

@Composable
private fun mealStyle(type: MealType) = when (type) {
    MealType.BREAKFAST -> MealStyle(Icons.Rounded.WbSunny, QingLvColors.PeachSoft, QingLvColors.PeachInk)
    MealType.LUNCH -> MealStyle(Icons.Rounded.LunchDining, QingLvColors.MintSoft, QingLvColors.MintInk)
    MealType.DINNER -> MealStyle(Icons.Rounded.NightsStay, QingLvColors.VioletSoft, QingLvColors.VioletPrimary)
    MealType.SNACK -> MealStyle(Icons.Rounded.Cookie, QingLvColors.SkySoft, QingLvColors.SkyInk)
}

private fun recommendedMealShare(type: MealType): Int = when (type) {
    MealType.BREAKFAST -> 25
    MealType.LUNCH -> 35
    MealType.DINNER -> 30
    MealType.SNACK -> 10
}

@Composable
private fun MealDistributionBar(
    groups: Map<MealType, List<MealEntry>>
) {
    val shares = MealType.entries.map { type ->
        type to groups[type].orEmpty().sumOf { it.calories }
    }
    val total = shares.sumOf { it.second }
    if (total <= 0) return
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(QingLvColors.InputSurface),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            shares.forEach { (type, calories) ->
                if (calories > 0) {
                    Box(
                        modifier = Modifier
                            .weight(calories.toFloat())
                            .height(8.dp)
                            .background(mealStyle(type).tint)
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            shares.forEach { (type, calories) ->
                if (calories > 0) {
                    Text(
                        text = "${type.label} ${(100f * calories / total).roundToInt()}%",
                        fontSize = 10.sp,
                        color = QingLvColors.InkMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MealJournal(
    meals: List<MealEntry>,
    totalCalories: Int,
    canSave: Boolean,
    currentMeal: MealType? = null,
    onAdd: (MealType) -> Unit,
    onEdit: (MealEntry) -> Unit,
    onDelete: (MealEntry) -> Unit,
    onSave: (MealType, List<MealEntry>) -> Unit
) {
    val groups = remember(meals) { meals.groupBy { it.mealType } }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("分餐记录", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
        AnimatedCounterText(
            text = "${meals.size} 项 · $totalCalories kcal",
            fontSize = 13.sp,
            color = QingLvColors.InkSecondary,
            fontWeight = FontWeight.Normal
        )
    }
    MealDistributionBar(groups)
    CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 23.dp) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 3.dp)) {
            MealType.entries.forEachIndexed { index, type ->
                val foods = groups[type].orEmpty()
                val subtotal = foods.sumOf { it.calories }
                val isCurrentMeal = currentMeal == type
                var expanded by rememberSaveable(foods.isEmpty(), isCurrentMeal) {
                    mutableStateOf(isCurrentMeal && foods.isNotEmpty())
                }
                var reveal by remember { mutableStateOf(false) }
                if (index > 0) HorizontalDivider(color = QingLvColors.DividerLight)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MealHeader(
                        type, foods, subtotal, expanded,
                        recommendedPercent = recommendedMealShare(type),
                        isCurrentMeal = isCurrentMeal,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (foods.isEmpty()) onAdd(type) else {
                                expanded = !expanded
                                reveal = expanded
                            }
                        }
                    )
                    SoftIconButton(Icons.Rounded.Add, "添加${type.label}", { onAdd(type) },
                        tint = QingLvColors.VioletPrimary, containerColor = QingLvColors.VioletSoft,
                        touchSize = 32.dp, iconSize = 20.dp)
                }
                AnimatedVisibility(
                    visible = expanded && foods.isNotEmpty(),
                    enter = expandVertically(QingLvMotion.size()) + fadeIn(tween(180)),
                    exit = shrinkVertically(QingLvMotion.size()) + fadeOut(tween(120))
                ) {
                    val request = remember { BringIntoViewRequester() }
                    var detailsHeight by remember { mutableIntStateOf(0) }
                    val inset = mainTabBottomPadding()
                    val density = LocalDensity.current
                    // Only reveal on an explicit tap, not on scroll or state restoration.
                    if (reveal && transition.currentState == EnterExitState.Visible && detailsHeight > 0) {
                        LaunchedEffect(Unit) {
                            val bottom = with(density) { minOf(detailsHeight.toFloat(), 240.dp.toPx()) + inset.toPx() }
                            request.bringIntoView(Rect(0f, 0f, 1f, bottom))
                            reveal = false
                        }
                    }
                    Column(Modifier.bringIntoViewRequester(request).onSizeChanged { detailsHeight = it.height }
                        .animateContentSize(QingLvMotion.size(), alignment = Alignment.TopStart)
                        .padding(bottom = 5.dp)) {
                        if (foods.size > 1) {
                            val sum = foods.nutrition()
                            AnimatedCounterText(
                                text = "本餐合计 · ${sum.description()}" +
                                    if (sum.reported in 1 until sum.count) "（部分）" else "",
                                fontSize = 12.sp,
                                color = QingLvColors.InkSecondary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        AnimatedContent(
                            targetState = foods,
                            transitionSpec = {
                                (fadeIn(tween(190)) togetherWith fadeOut(tween(120)))
                            },
                            label = "mealFoodLines_${type.name}"
                        ) { visibleFoods ->
                            Column(Modifier.fillMaxWidth()) {
                                visibleFoods.forEach { entry ->
                                    FoodLine(entry, showCalories = visibleFoods.size > 1, onEdit, onDelete)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            val share = if (totalCalories > 0) (100f * subtotal / totalCalories).roundToInt() else null
                            AnimatedCounterText(
                                text = if (share == null) "${foods.size} 项食物" else "占当日摄入 $share%",
                                fontSize = 12.sp,
                                color = QingLvColors.InkSecondary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            SoftTextAction("存为常用餐", onClick = { onSave(type, foods) }, enabled = canSave)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MealHeader(
    type: MealType, foods: List<MealEntry>, subtotal: Int, expanded: Boolean,
    recommendedPercent: Int, isCurrentMeal: Boolean,
    modifier: Modifier, onClick: () -> Unit
) {
    val style = mealStyle(type)
    val preview = when {
        foods.isEmpty() && isCurrentMeal -> "当前餐次 · 点击记录"
        foods.isEmpty() -> "点击记录${type.label}"
        expanded -> "${foods.size} 项食物"
        else -> foods.take(3).joinToString("、") { it.name } + if (foods.size > 3) " 等" else ""
    }
    Row(
        modifier.clip(RoundedCornerShape(14.dp))
            .semantics { stateDescription = if (foods.isEmpty()) "添加" else if (expanded) "已展开" else "已收起" }
            .bounceClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).background(style.background, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(style.icon, null, Modifier.size(21.dp), tint = style.tint)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(type.label, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
                if (isCurrentMeal) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(QingLvColors.VioletSoft)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text("当前", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.VioletPrimary)
                    }
                }
                Text(
                    text = "建议 $recommendedPercent%",
                    fontSize = 10.sp,
                    color = QingLvColors.InkMuted
                )
                if (foods.isNotEmpty()) {
                    val arrowRotation by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = tween(200),
                        label = "mealArrow_${type.name}"
                    )
                    Icon(
                        Icons.Rounded.ExpandMore,
                        null,
                        Modifier.size(17.dp).graphicsLayer { rotationZ = arrowRotation },
                        tint = QingLvColors.InkMuted
                    )
                }
            }
            AnimatedContent(
                targetState = preview,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "mealPreview_${type.name}"
            ) { previewText ->
                Text(previewText, fontSize = 12.sp, lineHeight = 18.sp, color = QingLvColors.InkSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (foods.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedNumberText(
                    value = subtotal.toFloat(),
                    fontSize = 13.sp,
                    color = QingLvColors.InkPrimary,
                    fontWeight = FontWeight.SemiBold,
                    format = { it.roundToInt().toString() }
                )
                Spacer(Modifier.width(3.dp))
                Text("kcal", fontSize = 10.sp, color = QingLvColors.InkMuted, modifier = Modifier.padding(bottom = 1.5.dp))
            }
        }
    }
}

@Composable
private fun FoodLine(entry: MealEntry, showCalories: Boolean, onEdit: (MealEntry) -> Unit, onDelete: (MealEntry) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp)
            .clip(RoundedCornerShape(14.dp)).background(QingLvColors.InputSurface),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f).bounceClickable { onEdit(entry) }.heightIn(min = 48.dp).padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.name, Modifier.weight(1f, fill = false), fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.Edit, "编辑食物", Modifier.size(14.dp), tint = QingLvColors.InkMuted)
            }
            Text(
                (if (showCalories) "${entry.calories} kcal · " else "") + listOf(entry).nutrition().description(),
                color = QingLvColors.InkSecondary, fontSize = 12.sp, lineHeight = 18.sp
            )
        }
        SoftIconButton(Icons.Rounded.DeleteOutline, "删除${entry.name}", { onDelete(entry) }, tint = QingLvColors.InkMuted)
    }
}
