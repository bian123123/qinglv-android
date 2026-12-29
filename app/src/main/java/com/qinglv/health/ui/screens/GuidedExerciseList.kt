package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.GuidedExercise
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.ExercisePoseBadge
import com.qinglv.health.ui.components.PrimaryLimeButton
import com.qinglv.health.ui.components.QingLvBottomSheet
import com.qinglv.health.ui.components.QingLvMotion
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.SoftInputField
import com.qinglv.health.ui.components.SoftSecondaryButton
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors

internal fun guidedCategoryShortLabel(category: WorkoutCategory): String = when (category) {
    WorkoutCategory.CARDIO -> "有氧"
    WorkoutCategory.STRENGTH -> "力量"
    WorkoutCategory.STRETCH -> "拉伸"
    WorkoutCategory.WALK -> "步行"
}

/** Horizontally scrolling pill filter (全部 / 有氧 / 力量 ...). */
@Composable
internal fun WorkoutFilterPills(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(labels) { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) QingLvColors.InkPrimary else QingLvColors.CardSurface,
                animationSpec = tween(180),
                label = "filterPillBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) QingLvColors.Background else QingLvColors.InkSecondary,
                animationSpec = tween(180),
                label = "filterPillFg"
            )
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .border(
                        1.dp,
                        if (selected) Color.Transparent else QingLvColors.CardHairline,
                        RoundedCornerShape(50)
                    )
                    .semantics { this.selected = selected; role = Role.Tab }
                    .bounceClickable(pressedScale = 0.94f) { onSelect(idx) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun GuidedExerciseListCard(
    allExercises: List<GuidedExercise>,
    filterKeys: List<String>,
    selectedFilterIndex: Int,
    onToggleSelect: (GuidedExercise) -> Unit,
    onEditClick: (GuidedExercise) -> Unit
) {
    CleanCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = selectedFilterIndex,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = {
                val forward = targetState >= initialState
                val enterOffset: (Int) -> Int = { if (forward) it / 8 else -it / 8 }
                val exitOffset: (Int) -> Int = { if (forward) -it / 10 else it / 10 }
                (fadeIn(tween(220, delayMillis = 40, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing), enterOffset) togetherWith
                    fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(tween(180, easing = FastOutSlowInEasing), exitOffset))
                    .using(SizeTransform(clip = true) { _, _ -> QingLvMotion.size() })
            },
            label = "guidedExerciseCategoryList"
        ) { filterIdx ->
            val filterKey = filterKeys.getOrElse(filterIdx) { "ALL" }
            val exercises = remember(allExercises, filterKey) {
                when (filterKey) {
                    "ALL" -> allExercises
                    "CUSTOM" -> allExercises.filter { it.isCustom }
                    else -> allExercises.filter { it.category.name == filterKey }
                }
            }
            if (exercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (filterKey == "CUSTOM") "还没有自定义动作，点上方「+ 自定义」添加" else "该分类下暂无训练动作",
                        fontSize = 13.sp,
                        color = QingLvColors.InkMuted
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    exercises.forEachIndexed { idx, exercise ->
                        key(exercise.id) {
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = QingLvColors.DividerLight,
                                    modifier = Modifier.padding(start = 70.dp, end = 14.dp)
                                )
                            }
                            GuidedExerciseRow(
                                exercise = exercise,
                                onToggleSelect = { onToggleSelect(exercise) },
                                onEditClick = { onEditClick(exercise) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidedExerciseRow(
    exercise: GuidedExercise,
    onToggleSelect: () -> Unit,
    onEditClick: () -> Unit
) {
    val selected = exercise.selected
    val checkBg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else Color.Transparent,
        animationSpec = tween(160),
        label = "guidedRowCheckBg"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted.copy(alpha = 0.35f),
        animationSpec = tween(160),
        label = "guidedRowCheckBorder"
    )
    val poseBg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletSoft else QingLvColors.InputSurface,
        animationSpec = tween(160),
        label = "guidedRowPoseBg"
    )
    val poseTint by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
        animationSpec = tween(160),
        label = "guidedRowPoseTint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected; role = Role.Checkbox }
            .bounceClickable(pressedScale = 0.985f, onClick = onToggleSelect)
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExercisePoseBadge(
            exerciseId = exercise.id,
            tint = poseTint,
            containerColor = poseBg,
            size = 44.dp,
            cornerRadius = 14.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = exercise.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) QingLvColors.InkPrimary else QingLvColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (exercise.isCustom) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(QingLvColors.VioletSoft)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "自定义",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${guidedCategoryShortLabel(exercise.category)} · ${exercise.posture}",
                fontSize = 12.sp,
                color = QingLvColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        // Tap-to-edit duration pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(QingLvColors.InputSurface)
                .bounceClickable(pressedScale = 0.9f, onClick = onEditClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${exercise.workSeconds}s",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) QingLvColors.InkPrimary else QingLvColors.InkMuted,
                    fontFeatureSettings = "tnum"
                )
            )
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "调整${exercise.title}时长",
                tint = QingLvColors.InkMuted,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(checkBg)
                .border(1.5.dp, checkBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = QingLvColors.OnVioletPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
internal fun GuidedExerciseEditorSheet(
    exercise: GuidedExercise,
    selectedCount: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit,
    onApplyToSelected: (Int, Int) -> Unit
) {
    var workSeconds by remember(exercise.id) { mutableIntStateOf(exercise.workSeconds) }
    var restSeconds by remember(exercise.id) { mutableIntStateOf(exercise.restSeconds) }
    val applyTargetCount = if (exercise.selected) selectedCount else selectedCount + 1

    QingLvBottomSheet(
        onDismissRequest = onDismiss,
        contentHorizontalPadding = 20.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExercisePoseBadge(
                exerciseId = exercise.id,
                tint = QingLvColors.VioletPrimary,
                containerColor = QingLvColors.VioletSoft,
                size = 52.dp,
                cornerRadius = 16.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = "${exercise.category.label} · ${exercise.posture}",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "取消",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .bounceClickable(pressedScale = 0.94f, onClick = onDismiss)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        GuidedDurationSection(
            title = "训练时长",
            seconds = workSeconds,
            accent = QingLvColors.VioletPrimary,
            presets = listOf(20, 30, 40, 45, 60, 90),
            min = 15,
            max = 180,
            onChange = { workSeconds = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        GuidedDurationSection(
            title = "休息时长",
            seconds = restSeconds,
            accent = QingLvColors.SkyInk,
            presets = listOf(5, 10, 15, 20, 30, 45),
            min = 5,
            max = 60,
            onChange = { restSeconds = it }
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (applyTargetCount > 1) {
                Box(modifier = Modifier.weight(1f)) {
                    SoftSecondaryButton(
                        text = if (exercise.selected) "应用到已选($selectedCount)" else "应用到已选+本项",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onApplyToSelected(workSeconds.coerceIn(15, 180), restSeconds.coerceIn(5, 60))
                            onDismiss()
                        }
                    )
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                PrimaryLimeButton(
                    text = "完成",
                    onClick = {
                        onSave(workSeconds, restSeconds)
                        onDismiss()
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun GuidedDurationSection(
    title: String,
    seconds: Int,
    accent: Color,
    presets: List<Int>,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Text(
                text = "$seconds 秒",
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { preset ->
                val selected = seconds == preset
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) accent.copy(alpha = 0.16f) else QingLvColors.InputSurface
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) accent.copy(alpha = 0.45f) else QingLvColors.CardHairline,
                            shape = RoundedCornerShape(50)
                        )
                        .bounceClickable(pressedScale = 0.94f) {
                            onChange(preset.coerceIn(min, max))
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${preset}s",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) accent else QingLvColors.InkSecondary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GuidedStepButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "${title}减5秒",
                enabled = seconds > min,
                onClick = { onChange((seconds - 5).coerceIn(min, max)) }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(QingLvColors.InputSurface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$seconds 秒",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            GuidedStepButton(
                icon = Icons.Rounded.Add,
                contentDescription = "${title}加5秒",
                enabled = seconds < max,
                onClick = { onChange((seconds + 5).coerceIn(min, max)) }
            )
        }
    }
}

@Composable
private fun GuidedStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(QingLvColors.InputSurface)
            .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(14.dp))
            .bounceClickable(enabled = enabled, pressedScale = 0.92f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) QingLvColors.InkPrimary else QingLvColors.InkMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomGuidedExerciseSheet(
    editing: GuidedExercise?,
    onDismiss: () -> Unit,
    onSave: (title: String, posture: String, category: WorkoutCategory, workSeconds: Int, restSeconds: Int) -> Unit,
    onDelete: (() -> Unit)? = null,
    defaultWorkSeconds: Int = 40,
    defaultRestSeconds: Int = 15
) {
    var title by remember(editing?.id) { mutableStateOf(editing?.title.orEmpty()) }
    var posture by remember(editing?.id) { mutableStateOf(editing?.posture.orEmpty()) }
    var category by remember(editing?.id) { mutableStateOf(editing?.category ?: WorkoutCategory.STRENGTH) }
    var workSeconds by remember(editing?.id) { mutableIntStateOf(editing?.workSeconds ?: defaultWorkSeconds) }
    var restSeconds by remember(editing?.id) { mutableIntStateOf(editing?.restSeconds ?: defaultRestSeconds) }

    QingLvBottomSheet(
        onDismissRequest = onDismiss,
        contentHorizontalPadding = 20.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (editing == null) "新建自定义动作" else "编辑自定义动作",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = "加入跟练清单后可自由勾选、计时与保存计划",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
            Text(
                text = "取消",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .bounceClickable(pressedScale = 0.94f, onClick = onDismiss)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SoftInputField(
            value = title,
            onValueChange = { title = it.take(40) },
            label = "动作名称",
            placeholder = "如：哑铃推举、俄罗斯转体、跳绳"
        )

        Spacer(modifier = Modifier.height(10.dp))

        SoftInputField(
            value = posture,
            onValueChange = { posture = it.take(120) },
            label = "动作要领（可选）",
            placeholder = "如：收紧核心 · 匀速控制下放"
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "运动分类",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = QingLvColors.InkMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkoutCategory.entries.forEach { cat ->
                SoftChip(
                    label = "${cat.label} · ${cat.kcalPerMin}千卡/分",
                    selected = cat == category,
                    onClick = { category = cat }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        GuidedDurationSection(
            title = "默认训练时长",
            seconds = workSeconds,
            accent = QingLvColors.VioletPrimary,
            presets = listOf(20, 30, 40, 45, 60, 90),
            min = 15,
            max = 180,
            onChange = { workSeconds = it }
        )

        Spacer(modifier = Modifier.height(14.dp))

        GuidedDurationSection(
            title = "默认休息时长",
            seconds = restSeconds,
            accent = QingLvColors.SkyInk,
            presets = listOf(5, 10, 15, 20, 30, 45),
            min = 5,
            max = 60,
            onChange = { restSeconds = it }
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (editing != null && onDelete != null) {
                Box(
                    modifier = Modifier
                        .height(50.dp)
                        .clip(RoundedCornerShape(50))
                        .background(QingLvColors.PeachSoft)
                        .bounceClickable(pressedScale = 0.95f, onClick = onDelete)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除动作",
                            tint = QingLvColors.PeachInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "删除",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.PeachInk
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                PrimaryLimeButton(
                    text = if (editing == null) "添加到动作清单" else "保存修改",
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSave(title.trim(), posture.trim(), category, workSeconds, restSeconds)
                        onDismiss()
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}



