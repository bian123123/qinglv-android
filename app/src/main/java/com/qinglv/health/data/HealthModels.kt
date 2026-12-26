package com.qinglv.health.data

import java.util.Locale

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

data class UserGoals(
    val heightCm: Float = 170f,
    val targetWeightKg: Float = 60.0f,
    val dailyCalorieTarget: Int = 1800,
    val dailyExerciseMinutesTarget: Int = 30,
    val dailyWaterCupsTarget: Int = 8,
    val badgeChar: String = "律",
    val weightUnit: WeightUnit = WeightUnit.KG
)

data class PresetWorkout(
    val title: String,
    val subtitle: String,
    val category: WorkoutCategory,
    val defaultMinutes: Int,
    val estimatedCalories: Int
)

data class PresetFood(
    val name: String,
    val mealType: MealType,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int
)

object HealthPresets {
    val workouts = listOf(
        PresetWorkout("腰背舒缓拉伸", "仰卧 · 温和放松脊柱", WorkoutCategory.STRETCH, 10, 40),
        PresetWorkout("户外轻松慢跑", "配速舒适 · 心肺有氧", WorkoutCategory.CARDIO, 30, 270),
        PresetWorkout("核心稳定训练", "平板支撑 · 卷腹组合", WorkoutCategory.STRENGTH, 15, 95),
        PresetWorkout("饭后散步快走", "步履轻盈 · 促进消化", WorkoutCategory.WALK, 25, 125),
        PresetWorkout("全身舒展瑜伽", "呼吸配合 · 改善体态", WorkoutCategory.STRETCH, 20, 80),
        PresetWorkout("居家哑铃塑形", "上肢与肩背线条", WorkoutCategory.STRENGTH, 25, 160)
    )

    val foods = listOf(
        PresetFood("燕麦牛奶配蓝莓", MealType.BREAKFAST, 320, 14, 48, 8),
        PresetFood("水煮蛋 + 全麦吐司", MealType.BREAKFAST, 280, 16, 30, 10),
        PresetFood("煎鸡胸藜麦沙拉", MealType.LUNCH, 480, 42, 38, 14),
        PresetFood("番茄牛肉杂粮饭", MealType.LUNCH, 560, 32, 66, 16),
        PresetFood("清蒸鲈鱼 + 西兰花", MealType.DINNER, 390, 36, 18, 14),
        PresetFood("虾仁豆腐菌菇汤", MealType.DINNER, 310, 28, 22, 10),
        PresetFood("无糖希腊酸奶", MealType.SNACK, 130, 12, 9, 4),
        PresetFood("混合原味坚果一小把", MealType.SNACK, 160, 5, 6, 14)
    )
}
