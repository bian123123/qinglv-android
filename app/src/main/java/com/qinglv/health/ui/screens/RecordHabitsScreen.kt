package com.qinglv.health.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.HomeTabPreference
import com.qinglv.health.data.MacroRatioPreset
import com.qinglv.health.data.MealDefaultMode
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WATER_CUP_OPTIONS
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftSwitch
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors

private fun workoutCategoryShortLabel(category: WorkoutCategory): String = when (category) {
    WorkoutCategory.CARDIO -> "有氧"
    WorkoutCategory.STRENGTH -> "力量"
    WorkoutCategory.STRETCH -> "拉伸"
    WorkoutCategory.WALK -> "步行"
}

@Composable
fun RecordHabitsScreen(
    uiState: HealthUiState,
    onBack: () -> Unit,
    onUpdateGoals: (UserGoals) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val goals = uiState.goals
    val cupOptions = WATER_CUP_OPTIONS
    val waterGoalOptions = (listOf(4, 6, 8, 10, 12) + goals.dailyWaterCupsTarget).distinct().sorted()
    val dayStartOptions = listOf(0, 2, 4, 6)
    val validSecondsOptions = listOf(15, 30, 60)
    val guidedWorkOptions = listOf(20, 30, 40, 45, 60, 90)
    val guidedRestOptions = listOf(10, 15, 20, 30, 45)
    val workoutMinutesOptions = listOf(15, 30, 45, 60)
    val workoutCategories = WorkoutCategory.entries
    val weightNoteLabels = listOf("晨起空腹", "睡前称重", "运动后", "不填")
    val weightNoteValues = listOf("晨起空腹称重", "睡前称重", "运动后称重", "")

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .bounceClickable(pressedScale = 0.90f, onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = QingLvColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "记录习惯",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
            }
        }

        item {
            HabitCard("饮食与饮水") {
                SettingsChoiceRow(
                    icon = Icons.Rounded.WaterDrop,
                    iconBg = QingLvColors.SkySoft,
                    iconTint = QingLvColors.SkyInk,
                    title = "饮水杯容量",
                    subtitle = "每杯 ${goals.waterCupMl} ml · 影响饮水换算",
                    options = cupOptions.map { "$it" },
                    selectedIndex = cupOptions.indexOf(goals.waterCupMl).coerceAtLeast(0),
                    onSelect = { idx ->
                        val next = cupOptions[idx]
                        if (next != goals.waterCupMl) onUpdateGoals(goals.copy(waterCupMl = next))
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.WaterDrop,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = "每日饮水目标",
                    subtitle = "每天 ${goals.dailyWaterCupsTarget} 杯",
                    options = waterGoalOptions.map { "$it" },
                    selectedIndex = waterGoalOptions.indexOf(goals.dailyWaterCupsTarget).coerceAtLeast(0),
                    onSelect = { idx ->
                        val next = waterGoalOptions[idx]
                        if (next != goals.dailyWaterCupsTarget) {
                            onUpdateGoals(goals.copy(dailyWaterCupsTarget = next))
                        }
                    }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.WaterDrop,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "饮水庆祝动画",
                    subtitle = "喝水后显示角色饮水动画",
                    checked = goals.waterCelebrationEnabled,
                    onCheckedChange = { onUpdateGoals(goals.copy(waterCelebrationEnabled = it)) }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.WaterDrop,
                    iconBg = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    title = "饮水达标震动",
                    subtitle = "刚好完成每日饮水目标时轻震提醒",
                    checked = goals.waterGoalHapticEnabled,
                    onCheckedChange = { onUpdateGoals(goals.copy(waterGoalHapticEnabled = it)) }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.Restaurant,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "营养素目标比例",
                    subtitle = "当前：${goals.macroPreset.label}",
                    options = MacroRatioPreset.entries.map { it.label },
                    selectedIndex = MacroRatioPreset.entries.indexOf(goals.macroPreset).coerceAtLeast(0),
                    onSelect = { idx ->
                        val preset = MacroRatioPreset.entries[idx]
                        if (preset != goals.macroPreset) onUpdateGoals(goals.copy(macroPreset = preset))
                    }
                )
            }
        }

        item {
            HabitCard("日期与时间") {
                SettingsChoiceRow(
                    icon = Icons.Rounded.CalendarMonth,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "一周起始日",
                    subtitle = "日历与周视图从${if (goals.weekStartsOnMonday) "周一" else "周日"}开始",
                    options = listOf("周一", "周日"),
                    selectedIndex = if (goals.weekStartsOnMonday) 0 else 1,
                    onSelect = { idx ->
                        val monday = idx == 0
                        if (monday != goals.weekStartsOnMonday) {
                            onUpdateGoals(goals.copy(weekStartsOnMonday = monday))
                        }
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.Timer,
                    iconBg = QingLvColors.SkySoft,
                    iconTint = QingLvColors.SkyInk,
                    title = "每日开始时间",
                    subtitle = "凌晨记录归属到前一天 · 当前 ${goals.dayStartHour} 点",
                    options = dayStartOptions.map { "${it}点" },
                    selectedIndex = dayStartOptions.indexOf(goals.dayStartHour).coerceAtLeast(0),
                    onSelect = { idx ->
                        val hour = dayStartOptions[idx]
                        if (hour != goals.dayStartHour) onUpdateGoals(goals.copy(dayStartHour = hour))
                    }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.Home,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = "打开应用回到今天",
                    subtitle = "关闭后重新打开会保留上次查看的日期",
                    checked = goals.returnToTodayOnOpen,
                    onCheckedChange = { onUpdateGoals(goals.copy(returnToTodayOnOpen = it)) }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.CalendarMonth,
                    iconBg = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    title = "时间线排序",
                    subtitle = if (goals.timelineLatestFirst) "最新的记录显示在最上面" else "最早的记录显示在最上面",
                    options = listOf("最新在前", "最早在前"),
                    selectedIndex = if (goals.timelineLatestFirst) 0 else 1,
                    onSelect = { idx ->
                        val latest = idx == 0
                        if (latest != goals.timelineLatestFirst) {
                            onUpdateGoals(goals.copy(timelineLatestFirst = latest))
                        }
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.CalendarMonth,
                    iconBg = QingLvColors.SkySoft,
                    iconTint = QingLvColors.SkyInk,
                    title = "记录时间格式",
                    subtitle = if (goals.timeFormat24h) "24 小时制 · 14:30" else "12 小时制 · 2:30 下午",
                    options = listOf("24 小时", "12 小时"),
                    selectedIndex = if (goals.timeFormat24h) 0 else 1,
                    onSelect = { idx ->
                        val format24 = idx == 0
                        if (format24 != goals.timeFormat24h) {
                            onUpdateGoals(goals.copy(timeFormat24h = format24))
                        }
                    }
                )
            }
        }

        item {
            HabitCard("运动与跟练") {
                SettingsChoiceRow(
                    icon = Icons.Rounded.Timer,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "跟练有效记录时长",
                    subtitle = "低于 ${goals.guidedValidSeconds} 秒不自动写入记录",
                    options = validSecondsOptions.map { "${it}秒" },
                    selectedIndex = validSecondsOptions.indexOf(goals.guidedValidSeconds).coerceAtLeast(0),
                    onSelect = { idx ->
                        val seconds = validSecondsOptions[idx]
                        if (seconds != goals.guidedValidSeconds) {
                            onUpdateGoals(goals.copy(guidedValidSeconds = seconds))
                        }
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.Timer,
                    iconBg = QingLvColors.SkySoft,
                    iconTint = QingLvColors.SkyInk,
                    title = "默认训练时长",
                    subtitle = "新建自定义动作时默认 ${goals.defaultGuidedWorkSeconds} 秒",
                    options = guidedWorkOptions.map { "$it" },
                    selectedIndex = guidedWorkOptions.indexOf(goals.defaultGuidedWorkSeconds).coerceAtLeast(0),
                    onSelect = { idx ->
                        val seconds = guidedWorkOptions[idx]
                        if (seconds != goals.defaultGuidedWorkSeconds) {
                            onUpdateGoals(goals.copy(defaultGuidedWorkSeconds = seconds))
                        }
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.Timer,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "默认休息时长",
                    subtitle = "新建自定义动作时默认休息 ${goals.defaultGuidedRestSeconds} 秒",
                    options = guidedRestOptions.map { "$it" },
                    selectedIndex = guidedRestOptions.indexOf(goals.defaultGuidedRestSeconds).coerceAtLeast(0),
                    onSelect = { idx ->
                        val seconds = guidedRestOptions[idx]
                        if (seconds != goals.defaultGuidedRestSeconds) {
                            onUpdateGoals(goals.copy(defaultGuidedRestSeconds = seconds))
                        }
                    }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.Timer,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = "跟练结束自动保存",
                    subtitle = "关闭后跟练完成不写入运动日志",
                    checked = goals.autoSaveGuided,
                    onCheckedChange = { onUpdateGoals(goals.copy(autoSaveGuided = it)) }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.Timer,
                    iconBg = QingLvColors.SkySoft,
                    iconTint = QingLvColors.SkyInk,
                    title = "跟练提示音",
                    subtitle = "阶段切换和最后 3 秒提示音",
                    checked = goals.guidedSoundEnabled,
                    onCheckedChange = { onUpdateGoals(goals.copy(guidedSoundEnabled = it)) }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.FitnessCenter,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "默认运动时长",
                    subtitle = "手动记录运动时默认 ${goals.defaultWorkoutMinutes} 分钟",
                    options = workoutMinutesOptions.map { "$it" },
                    selectedIndex = workoutMinutesOptions.indexOf(goals.defaultWorkoutMinutes).coerceAtLeast(0),
                    onSelect = { idx ->
                        val minutes = workoutMinutesOptions[idx]
                        if (minutes != goals.defaultWorkoutMinutes) {
                            onUpdateGoals(goals.copy(defaultWorkoutMinutes = minutes))
                        }
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.FitnessCenter,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = "默认运动分类",
                    subtitle = "当前默认：${workoutCategoryShortLabel(goals.defaultWorkoutCategory)}",
                    options = workoutCategories.map { workoutCategoryShortLabel(it) },
                    selectedIndex = workoutCategories.indexOf(goals.defaultWorkoutCategory).coerceAtLeast(0),
                    onSelect = { idx ->
                        val category = workoutCategories[idx]
                        if (category != goals.defaultWorkoutCategory) {
                            onUpdateGoals(goals.copy(defaultWorkoutCategory = category))
                        }
                    }
                )
            }
        }

        item {
            HabitCard("记录入口与显示") {
                SettingsChoiceRow(
                    icon = Icons.Rounded.Home,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = "默认首页",
                    subtitle = "下次启动默认进入「${goals.defaultHomeTab.label}」",
                    options = HomeTabPreference.entries.map { it.label },
                    selectedIndex = HomeTabPreference.entries.indexOf(goals.defaultHomeTab).coerceAtLeast(0),
                    onSelect = { idx ->
                        val tab = HomeTabPreference.entries[idx]
                        if (tab != goals.defaultHomeTab) onUpdateGoals(goals.copy(defaultHomeTab = tab))
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.Restaurant,
                    iconBg = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    title = "快速记录默认餐次",
                    subtitle = "当前：${goals.defaultMealMode.label}",
                    options = MealDefaultMode.entries.map { it.label },
                    selectedIndex = MealDefaultMode.entries.indexOf(goals.defaultMealMode).coerceAtLeast(0),
                    onSelect = { idx ->
                        val mode = MealDefaultMode.entries[idx]
                        if (mode != goals.defaultMealMode) onUpdateGoals(goals.copy(defaultMealMode = mode))
                    }
                )
                HabitDivider()
                SettingsChoiceRow(
                    icon = Icons.Rounded.Edit,
                    iconBg = QingLvColors.SkySoft,
                    iconTint = QingLvColors.SkyInk,
                    title = "体重默认备注",
                    subtitle = "记录体重时自动填入：${goals.weightDefaultNote.ifBlank { "不填" }}",
                    options = weightNoteLabels,
                    selectedIndex = weightNoteValues.indexOf(goals.weightDefaultNote).coerceAtLeast(0),
                    onSelect = { idx ->
                        val note = weightNoteValues[idx]
                        if (note != goals.weightDefaultNote) onUpdateGoals(goals.copy(weightDefaultNote = note))
                    }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.Home,
                    iconBg = QingLvColors.VioletSoft,
                    iconTint = QingLvColors.VioletPrimary,
                    title = "首页显示健康卡片",
                    subtitle = "今日页顶部健康概览卡片",
                    checked = goals.homeShowHero,
                    onCheckedChange = { onUpdateGoals(goals.copy(homeShowHero = it)) }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.Home,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = "首页显示快捷记录",
                    subtitle = "今日页快速记体重、运动、饮食、喝水",
                    checked = goals.homeShowQuickRecords,
                    onCheckedChange = { onUpdateGoals(goals.copy(homeShowQuickRecords = it)) }
                )
                HabitDivider()
                HabitSwitchRow(
                    icon = Icons.Rounded.Home,
                    iconBg = QingLvColors.PeachSoft,
                    iconTint = QingLvColors.PeachInk,
                    title = "首页显示每日状态",
                    subtitle = "今日页心情、睡眠、身体状态卡片",
                    checked = goals.homeShowDailyStatus,
                    onCheckedChange = { onUpdateGoals(goals.copy(homeShowDailyStatus = it)) }
                )
            }
        }
    }
}

@Composable
private fun HabitCard(
    title: String,
    content: @Composable () -> Unit
) {
    CleanCard(
        cornerRadius = 24.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 2.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkMuted
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                content = { content() }
            )
        }
    }
}

@Composable
private fun HabitDivider() {
    HorizontalDivider(
        color = QingLvColors.DividerLight,
        modifier = Modifier.padding(start = 50.dp)
    )
}

@Composable
private fun HabitSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = QingLvColors.InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        SoftSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
