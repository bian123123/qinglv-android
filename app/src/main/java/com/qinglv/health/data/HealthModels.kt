package com.qinglv.health.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

fun effectiveLogDate(
    now: LocalDateTime = LocalDateTime.now(),
    dayStartHour: Int = 0
): LocalDate = now.minusHours(dayStartHour.coerceIn(0, 12).toLong()).toLocalDate()

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("柔光浅色"),
    DARK("深暮夜间")
}

enum class WeightUnit(val symbol: String, val label: String) {
    KG("kg", "千克 (kg)"),
    JIN("斤", "斤")
}

object WeightConverter {
    fun kgToDisplay(kg: Float, unit: WeightUnit): Float =
        if (unit == WeightUnit.JIN) kg * 2f else kg

    fun displayToKg(displayValue: Float, unit: WeightUnit): Float =
        if (unit == WeightUnit.JIN) displayValue / 2f else displayValue

    fun formatValue(kg: Float, unit: WeightUnit): String =
        String.format(Locale.US, "%.1f", kgToDisplay(kg, unit))

    fun formatWithUnit(kg: Float, unit: WeightUnit): String =
        "${formatValue(kg, unit)} ${unit.symbol}"
}

enum class TrendRange(val label: String, val days: Int?) {
    DAYS_7("7天", 7),
    DAYS_30("30天", 30),
    ALL("全部", null)
}

enum class WorkoutCategory(val label: String, val kcalPerMin: Int) {
    CARDIO("有氧燃脂", 9),
    STRENGTH("力量塑形", 6),
    STRETCH("舒缓拉伸", 4),
    WALK("日常步行", 5)
}

enum class MealType(val label: String) {
    BREAKFAST("早餐"),
    LUNCH("午餐"),
    DINNER("晚餐"),
    SNACK("加餐")
}

enum class MealDefaultMode(val label: String, val mealType: MealType?) {
    AUTO("自动判断", null),
    BREAKFAST("早餐", MealType.BREAKFAST),
    LUNCH("午餐", MealType.LUNCH),
    DINNER("晚餐", MealType.DINNER),
    SNACK("加餐", MealType.SNACK)
}

enum class HomeTabPreference(val label: String) {
    TODAY("今日"),
    WORKOUT("运动"),
    DIET("饮食")
}

enum class MacroRatioPreset(
    val label: String,
    val proteinRatio: Float,
    val carbsRatio: Float,
    val fatRatio: Float
) {
    BALANCED("均衡", 0.20f, 0.50f, 0.30f),
    HIGH_PROTEIN("高蛋白", 0.30f, 0.40f, 0.30f),
    LOW_CARB("低碳", 0.25f, 0.30f, 0.45f)
}

data class WeightEntry(
    val id: Long = 0L,
    val date: String,
    val weightKg: Float,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class WorkoutEntry(
    val id: Long = 0L,
    val date: String,
    val title: String,
    val category: WorkoutCategory,
    val durationMinutes: Int,
    val caloriesBurned: Int,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class MealEntry(
    val id: Long = 0L,
    val date: String,
    val mealType: MealType,
    val name: String,
    val calories: Int,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class DailyStatus(
    val date: String,
    val bodyFatPercent: Float? = null,
    val waistCm: Float? = null,
    val sleepHours: Float? = null,
    val moodTags: List<String> = emptyList(),
    val note: String = ""
) {
    val isEmpty: Boolean
        get() = bodyFatPercent == null && waistCm == null && sleepHours == null && moodTags.isEmpty() && note.isBlank()
}

data class FavoriteFood(
    val name: String,
    val servingDesc: String,
    val mealType: MealType,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int
)

data class ReminderItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean
) {
    val formattedTime: String
        get() = String.format(Locale.US, "%02d:%02d", hour, minute)
}

enum class Gender(val label: String) {
    UNSPECIFIED("未设置"),
    FEMALE("女"),
    MALE("男")
}

enum class ActivityLevel(val shortLabel: String, val label: String, val factor: Float) {
    SEDENTARY("久坐", "久坐办公", 1.2f),
    LIGHT("轻度", "轻度活动", 1.375f),
    MODERATE("中度", "中度运动", 1.55f),
    ACTIVE("高频", "高频训练", 1.725f)
}

data class UserGoals(
    val heightCm: Float = 170f,
    val targetWeightKg: Float = 60.0f,
    val dailyCalorieTarget: Int = 1800,
    val dailyExerciseMinutesTarget: Int = 30,
    val dailyWaterCupsTarget: Int = 8,
    val badgeChar: String = "律",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingDone: Boolean = false,
    val avatarId: String = "sprout",
    val nickname: String = "轻律伙伴",
    val hapticsEnabled: Boolean = true,
    val gender: Gender = Gender.UNSPECIFIED,
    val birthYear: Int? = null,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val waterCupMl: Int = 250,
    val weekStartsOnMonday: Boolean = true,
    val defaultHomeTab: HomeTabPreference = HomeTabPreference.TODAY,
    val defaultMealMode: MealDefaultMode = MealDefaultMode.AUTO,
    val guidedValidSeconds: Int = 15,
    val defaultGuidedWorkSeconds: Int = 40,
    val defaultGuidedRestSeconds: Int = 15,
    val autoSaveGuided: Boolean = true,
    val guidedSoundEnabled: Boolean = true,
    val defaultWorkoutCategory: WorkoutCategory = WorkoutCategory.CARDIO,
    val defaultWorkoutMinutes: Int = 30,
    val weightDefaultNote: String = "晨起空腹称重",
    val waterCelebrationEnabled: Boolean = true,
    val waterGoalHapticEnabled: Boolean = true,
    val dayStartHour: Int = 0,
    val returnToTodayOnOpen: Boolean = true,
    val timelineLatestFirst: Boolean = true,
    val timeFormat24h: Boolean = true,
    val homeShowHero: Boolean = true,
    val homeShowQuickRecords: Boolean = true,
    val homeShowDailyStatus: Boolean = true,
    val macroPreset: MacroRatioPreset = MacroRatioPreset.BALANCED
)

data class PresetWorkout(
    val title: String,
    val subtitle: String,
    val category: WorkoutCategory,
    val defaultMinutes: Int,
    val estimatedCalories: Int
)

data class GuidedExercise(
    val id: String,
    val title: String,
    val posture: String,
    val category: WorkoutCategory,
    val workSeconds: Int = 40,
    val restSeconds: Int = 15,
    val selected: Boolean = true
) {
    val isCustom: Boolean
        get() = id.startsWith(CUSTOM_ID_PREFIX)

    companion object {
        const val CUSTOM_ID_PREFIX = "custom_"
    }
}

data class WeeklyDaySummary(
    val date: String,
    val shortLabel: String,
    val caloriesIn: Int,
    val exerciseMinutes: Int,
    val caloriesBurned: Int,
    val waterCups: Int
)

object HealthPresets {
    val moodTags = listOf(
        "睡得好",
        "状态佳",
        "轻断食",
        "聚餐放纵",
        "生理期",
        "压力偏大",
        "肌肉酸痛",
        "元气满满"
    )

    val workouts = listOf(
        PresetWorkout("腰背舒缓拉伸", "仰卧 · 温和放松脊柱", WorkoutCategory.STRETCH, 10, 40),
        PresetWorkout("户外轻松慢跑", "配速舒适 · 心肺有氧", WorkoutCategory.CARDIO, 30, 270),
        PresetWorkout("核心稳定训练", "平板支撑 · 卷腹组合", WorkoutCategory.STRENGTH, 15, 95),
        PresetWorkout("饭后散步快走", "步履轻盈 · 促进消化", WorkoutCategory.WALK, 25, 125),
        PresetWorkout("全身舒展瑜伽", "呼吸配合 · 改善体态", WorkoutCategory.STRETCH, 20, 80),
        PresetWorkout("居家哑铃塑形", "上肢与肩背线条", WorkoutCategory.STRENGTH, 25, 160)
    )

    val guidedExercises = listOf(
        GuidedExercise("g1", "双脚转圈热身", "仰卧 · 激活踝关节与小腿", WorkoutCategory.STRETCH, 30, 10, true),
        GuidedExercise("g2", "猫牛式脊柱放松", "四点跪姿 · 配合深呼吸", WorkoutCategory.STRETCH, 45, 15, true),
        GuidedExercise("g3", "臀桥核心激活", "仰卧屈膝 · 缓慢抬臀收紧", WorkoutCategory.STRENGTH, 45, 15, true),
        GuidedExercise("g4", "平板支撑", "俯卧撑地 · 保持核心绷直", WorkoutCategory.STRENGTH, 40, 15, true),
        GuidedExercise("g5", "死虫式抗旋转", "仰卧交替伸展 · 保护腰椎", WorkoutCategory.STRENGTH, 45, 15, true),
        GuidedExercise("g6", "婴儿式腰背拉伸", "跪姿前伸 · 彻底舒缓放松", WorkoutCategory.STRETCH, 40, 10, true),
        GuidedExercise("g7", "开合跳热身", "站立轻跳 · 快速提升心率", WorkoutCategory.CARDIO, 45, 15, false),
        GuidedExercise("g8", "徒手标准深蹲", "双脚与肩同宽 · 重心后坐", WorkoutCategory.STRENGTH, 45, 15, false),
        GuidedExercise("g9", "高抬腿燃脂", "原地交替提膝 · 保持节奏", WorkoutCategory.CARDIO, 35, 15, false),
        GuidedExercise("g10", "肩颈绕环舒缓", "站立放松 · 缓解久坐僵硬", WorkoutCategory.STRETCH, 30, 10, false),
        GuidedExercise("g11", "标准俯卧撑", "双手略宽于肩 · 胸口贴近地面", WorkoutCategory.STRENGTH, 40, 15, false),
        GuidedExercise("g12", "经典卷腹", "仰卧屈膝 · 呼气卷起上背", WorkoutCategory.STRENGTH, 40, 15, false),
        GuidedExercise("g13", "交替箭步蹲", "迈步下蹲 · 保持躯干挺直", WorkoutCategory.STRENGTH, 45, 15, false),
        GuidedExercise("g14", "靠墙静蹲", "背部贴墙 · 大腿与地面平行", WorkoutCategory.STRENGTH, 45, 15, false),
        GuidedExercise("g15", "登山跑燃脂", "俯撑交替提膝 · 稳定核心", WorkoutCategory.CARDIO, 35, 15, false),
        GuidedExercise("g16", "波比跳", "下蹲后撑再起跳 · 全身燃脂", WorkoutCategory.CARDIO, 30, 20, false),
        GuidedExercise("g17", "原地跳绳", "前脚掌轻盈落地 · 保持节奏", WorkoutCategory.CARDIO, 60, 15, false),
        GuidedExercise("g18", "原地快走踏步", "自然摆臂 · 轻松保持步频", WorkoutCategory.WALK, 60, 10, false)
    )

    val defaultReminders = listOf(
        ReminderItem(
            id = "morning_weight",
            title = "晨起称重提醒",
            subtitle = "空腹称重数据最准确，顺便喝杯温水",
            hour = 7,
            minute = 30,
            enabled = false
        ),
        ReminderItem(
            id = "water_check",
            title = "午后饮水提醒",
            subtitle = "补一杯 250ml 温水，保持代谢活力",
            hour = 14,
            minute = 30,
            enabled = false
        ),
        ReminderItem(
            id = "evening_review",
            title = "晚间运动与复盘",
            subtitle = "给身体一点温柔的坚持，记录今天吧",
            hour = 20,
            minute = 30,
            enabled = false
        )
    )
}
