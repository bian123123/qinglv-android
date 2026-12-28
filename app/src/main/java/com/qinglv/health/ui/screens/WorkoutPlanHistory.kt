package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.data.WorkoutPlan
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.QingLvMotion
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.flow.first
import java.time.LocalDate

internal data class WorkoutCategoryVisuals(
    val icon: ImageVector,
    val ink: Color,
    val soft: Color
)

@Composable
internal fun workoutCategoryVisuals(category: WorkoutCategory): WorkoutCategoryVisuals = when (category) {
    WorkoutCategory.CARDIO -> WorkoutCategoryVisuals(
        Icons.AutoMirrored.Rounded.DirectionsRun, QingLvColors.MintInk, QingLvColors.MintSoft
    )
    WorkoutCategory.STRENGTH -> WorkoutCategoryVisuals(
        Icons.Rounded.FitnessCenter, QingLvColors.VioletPrimary, QingLvColors.VioletSoft
    )
    WorkoutCategory.STRETCH -> WorkoutCategoryVisuals(
        Icons.Rounded.SelfImprovement, QingLvColors.SkyInk, QingLvColors.SkySoft
    )
    WorkoutCategory.WALK -> WorkoutCategoryVisuals(
        Icons.AutoMirrored.Rounded.DirectionsWalk, QingLvColors.PeachInk, QingLvColors.PeachSoft
    )
}

/** "我的计划" row: saved plan chips with a trailing save chip, plus an inline manage toggle. */
@Composable
internal fun SavedPlansSection(
    plans: List<WorkoutPlan>,
    activePlanId: String?,
    isActivePlanModified: Boolean,
    canSaveCurrent: Boolean,
    canLoad: Boolean,
    onAiPlanClick: () -> Unit,
    onSaveClick: () -> Unit,
    onLoadPlan: (WorkoutPlan) -> Unit,
    onDeletePlan: (WorkoutPlan) -> Unit
) {
    var manageMode by remember { mutableStateOf(false) }
    LaunchedEffect(plans.size) {
        if (plans.isEmpty()) manageMode = false
    }
    val saveLabel = if (activePlanId != null && isActivePlanModified) "更新/另存" else "存为计划"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "我的计划",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkSecondary,
                modifier = Modifier.weight(1f)
            )
            if (plans.isNotEmpty()) {
                Text(
                    text = if (manageMode) "完成" else "管理",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (manageMode) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .bounceClickable(pressedScale = 0.92f) { manageMode = !manageMode }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "ai_plan_chip") {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(QingLvColors.VioletSoft)
                        .border(1.dp, QingLvColors.VioletPrimary.copy(alpha = 0.28f), RoundedCornerShape(50))
                        .bounceClickable(enabled = canLoad, pressedScale = 0.95f, onClick = onAiPlanClick)
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "AI 编排",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.VioletPrimary
                    )
                }
            }

            items(plans, key = { "plan_${it.id}" }) { plan ->
                val isActive = plan.id == activePlanId
                val chipBg by animateColorAsState(
                    targetValue = if (isActive) QingLvColors.VioletSoft else QingLvColors.CardSurface,
                    animationSpec = tween(160),
                    label = "planChipBg"
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (isActive) QingLvColors.VioletPrimary.copy(alpha = 0.45f) else QingLvColors.CardHairline,
                    animationSpec = tween(160),
                    label = "planChipBorder"
                )
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(chipBg)
                        .border(1.dp, chipBorder, RoundedCornerShape(50))
                        .bounceClickable(enabled = canLoad && !manageMode, pressedScale = 0.96f) {
                            onLoadPlan(plan)
                        }
                        .padding(start = 14.dp, end = if (manageMode) 6.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isActive && isActivePlanModified) {
                        StatusDot(color = QingLvColors.VioletPrimary)
                    }
                    Text(
                        text = plan.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isActive) QingLvColors.VioletPrimary else QingLvColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${plan.exercises.size}",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isActive) QingLvColors.VioletPrimary.copy(alpha = 0.7f) else QingLvColors.InkMuted,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    AnimatedVisibility(visible = manageMode) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(QingLvColors.InputSurface)
                                .bounceClickable(pressedScale = 0.88f) { onDeletePlan(plan) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "删除计划${plan.name}",
                                tint = QingLvColors.InkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            item(key = "save_plan_chip") {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (canSaveCurrent) QingLvColors.InputSurface else QingLvColors.InputSurface.copy(alpha = 0.5f))
                        .bounceClickable(enabled = canSaveCurrent, pressedScale = 0.95f, onClick = onSaveClick)
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = if (canSaveCurrent) QingLvColors.VioletPrimary else QingLvColors.InkMuted.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = saveLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canSaveCurrent) QingLvColors.VioletPrimary else QingLvColors.InkMuted.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

/** Records for the selected day, with an inline empty state. */
@Composable
internal fun WorkoutDayRecordsCard(
    title: String,
    workouts: List<WorkoutEntry>,
    onAdd: () -> Unit,
    onEdit: (WorkoutEntry) -> Unit,
    onDelete: (WorkoutEntry) -> Unit
) {
    CleanCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (workouts.isNotEmpty()) {
                    Text(
                        text = "${workouts.size} 项 · ${workouts.sumOf { it.durationMinutes }} 分钟",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            if (workouts.isEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(pressedScale = 0.98f, onClick = onAdd)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "还没有运动记录",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkSecondary
                        )
                        Text(
                            text = "完成跟练或计时会自动记录，也可以手动补记",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(QingLvColors.CardSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "手动记录",
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                workouts.forEachIndexed { idx, workout ->
                    key(workout.id) {
                        WorkoutLogRow(
                            workout = workout,
                            showDate = false,
                            onEdit = { onEdit(workout) },
                            onDelete = { onDelete(workout) },
                            showTopDivider = idx > 0
                        )
                    }
                }
            }
        }
    }
}

/** Collapsible list of previous days' workouts. */
@Composable
internal fun WorkoutHistoryCard(
    history: List<WorkoutEntry>,
    expanded: Boolean,
    limit: Int,
    onToggleExpanded: () -> Unit,
    onLoadMore: () -> Unit,
    onEdit: (WorkoutEntry) -> Unit,
    onDelete: (WorkoutEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    CleanCard(cornerRadius = 22.dp, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClickable(pressedScale = 0.98f, onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "历史记录",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "共 ${history.size} 条",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = QingLvColors.InkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(QingLvMotion.size()) + fadeIn(tween(180)),
                exit = shrinkVertically(QingLvMotion.size()) + fadeOut(tween(120))
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    history.take(limit).forEachIndexed { idx, workout ->
                        key(workout.id) {
                            WorkoutLogRow(
                                workout = workout,
                                showDate = true,
                                onEdit = { onEdit(workout) },
                                onDelete = { onDelete(workout) },
                                showTopDivider = idx > 0
                            )
                        }
                    }
                    if (history.size > limit) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            SoftTextAction(
                                text = "加载更多（${history.size - limit}）",
                                containerColor = QingLvColors.InputSurface,
                                contentColor = QingLvColors.VioletPrimary,
                                fontSize = 12.sp,
                                horizontalPadding = 16.dp,
                                verticalPadding = 8.dp,
                                onClick = onLoadMore
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun friendlyDate(raw: String): String = runCatching {
    val date = LocalDate.parse(raw)
    val today = LocalDate.now()
    when (date) {
        today.minusDays(1) -> "昨天"
        today.minusDays(2) -> "前天"
        else -> if (date.year == today.year) "${date.monthValue}月${date.dayOfMonth}日"
        else "${date.year}/${date.monthValue}/${date.dayOfMonth}"
    }
}.getOrDefault(raw)

@Composable
internal fun WorkoutLogRow(
    workout: WorkoutEntry,
    showDate: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showTopDivider: Boolean = false
) {
    val visuals = workoutCategoryVisuals(workout.category)
    val visibleState = remember(workout.id) { MutableTransitionState(true) }
    LaunchedEffect(workout.id) {
        snapshotFlow {
            visibleState.isIdle && !visibleState.currentState && !visibleState.targetState
        }.first { it }
        onDelete()
    }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(160))
    ) {
        Column {
            if (showTopDivider) {
                HorizontalDivider(
                    color = QingLvColors.DividerLight,
                    modifier = Modifier.padding(start = 52.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .bounceClickable(pressedScale = 0.985f, onClick = onEdit)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(visuals.soft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visuals.icon,
                        contentDescription = null,
                        tint = visuals.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workout.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            if (showDate) append("${friendlyDate(workout.date)} · ")
                            append("${workout.durationMinutes} 分钟 · ${workout.caloriesBurned} 千卡")
                        },
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SoftIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除${workout.title}",
                    tint = QingLvColors.InkMuted,
                    touchSize = 36.dp,
                    iconSize = 18.dp,
                    onClick = { visibleState.targetState = false }
                )
            }
        }
    }
}
