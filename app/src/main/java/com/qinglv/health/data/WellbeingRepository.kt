package com.qinglv.health.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun HealthRepository.getDailyStatus(date: String): DailyStatus {
    dbHelper.readableDatabase.rawQuery(
        "SELECT body_fat, waist_cm, sleep_hours, mood_tags, note FROM daily_status WHERE date = ?",
        arrayOf(date)
    ).use { c ->
        if (c.moveToFirst()) {
            val rawTags = c.getString(3)
            val tags = if (rawTags.isBlank()) emptyList() else rawTags.split("|").filter { it.isNotBlank() }
            return DailyStatus(
                date = date,
                bodyFatPercent = if (c.isNull(0)) null else c.getFloat(0),
                waistCm = if (c.isNull(1)) null else c.getFloat(1),
                sleepHours = if (c.isNull(2)) null else c.getFloat(2),
                moodTags = tags,
                note = c.getString(4)
            )
        }
    }
    return DailyStatus(date = date)
}

fun HealthRepository.getAllDailyStatuses(): List<DailyStatus> =
    dbHelper.readableDatabase.rawQuery(
        "SELECT date, body_fat, waist_cm, sleep_hours, mood_tags, note FROM daily_status ORDER BY date ASC", null
    ).use { c ->
        buildList {
            while (c.moveToNext()) add(DailyStatus(
                date = c.getString(0),
                bodyFatPercent = if (c.isNull(1)) null else c.getFloat(1),
                waistCm = if (c.isNull(2)) null else c.getFloat(2),
                sleepHours = if (c.isNull(3)) null else c.getFloat(3),
                moodTags = c.getString(4).split("|").filter { it.isNotBlank() },
                note = c.getString(5)
            ))
        }
    }

fun HealthRepository.saveDailyStatus(status: DailyStatus) {
    if (status.isEmpty) {
        dbHelper.writableDatabase.delete("daily_status", "date = ?", arrayOf(status.date))
        return
    }
    val values = ContentValues().apply {
        put("date", status.date)
        if (status.bodyFatPercent != null) put("body_fat", status.bodyFatPercent) else putNull("body_fat")
        if (status.waistCm != null) put("waist_cm", status.waistCm) else putNull("waist_cm")
        if (status.sleepHours != null) put("sleep_hours", status.sleepHours) else putNull("sleep_hours")
        put("mood_tags", status.moodTags.joinToString("|"))
        put("note", status.note.trim())
    }
    dbHelper.writableDatabase.insertWithOnConflict(
        "daily_status",
        null,
        values,
        SQLiteDatabase.CONFLICT_REPLACE
    )
}

// --- Water ---

fun HealthRepository.getWaterCups(date: String): Int {
    dbHelper.readableDatabase.rawQuery(
        "SELECT cups FROM water WHERE date = ?",
        arrayOf(date)
    ).use { c ->
        if (c.moveToFirst()) return c.getInt(0)
    }
    return 0
}

fun HealthRepository.setWaterCups(date: String, cups: Int) {
    val safeCups = cups.coerceIn(0, 30)
    val values = ContentValues().apply {
        put("date", date)
        put("cups", safeCups)
    }
    dbHelper.writableDatabase.insertWithOnConflict(
        "water",
        null,
        values,
        SQLiteDatabase.CONFLICT_REPLACE
    )
}

/** Atomic read/modify/write prevents fast repeated taps from losing cups. */
fun HealthRepository.adjustWaterCups(date: String, delta: Int): Int {
    val db = dbHelper.writableDatabase
    db.beginTransaction()
    try {
        val current = db.rawQuery("SELECT cups FROM water WHERE date = ?", arrayOf(date)).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        val next = (current.toLong() + delta.toLong()).coerceIn(0L, 30L).toInt()
        db.insertWithOnConflict(
            "water", null, ContentValues().apply { put("date", date); put("cups", next) },
            SQLiteDatabase.CONFLICT_REPLACE
        ).also { check(it != -1L) { "无法保存饮水记录" } }
        db.setTransactionSuccessful()
        return next
    } finally {
        db.endTransaction()
    }
}

fun HealthRepository.getWeeklySummaries(endDate: LocalDate = LocalDate.now()): List<WeeklyDaySummary> {
    val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    val dates = (6L downTo 0L).map { endDate.minusDays(it) }
    val startStr = dates.first().format(formatter)
    val endStr = dates.last().format(formatter)

    val caloriesMap = mutableMapOf<String, Int>()
    dbHelper.readableDatabase.rawQuery(
        "SELECT date, SUM(calories) FROM meals WHERE date BETWEEN ? AND ? GROUP BY date",
        arrayOf(startStr, endStr)
    ).use { c ->
        while (c.moveToNext()) caloriesMap[c.getString(0)] = c.getInt(1)
    }

    val minutesMap = mutableMapOf<String, Int>()
    val burnedMap = mutableMapOf<String, Int>()
    dbHelper.readableDatabase.rawQuery(
        "SELECT date, SUM(duration_minutes), SUM(calories_burned) FROM workouts WHERE date BETWEEN ? AND ? GROUP BY date",
        arrayOf(startStr, endStr)
    ).use { c ->
        while (c.moveToNext()) {
            minutesMap[c.getString(0)] = c.getInt(1)
            burnedMap[c.getString(0)] = c.getInt(2)
        }
    }

    val waterMap = mutableMapOf<String, Int>()
    dbHelper.readableDatabase.rawQuery(
        "SELECT date, cups FROM water WHERE date BETWEEN ? AND ?",
        arrayOf(startStr, endStr)
    ).use { c ->
        while (c.moveToNext()) waterMap[c.getString(0)] = c.getInt(1)
    }

    return dates.map { d ->
        val key = d.format(formatter)
        WeeklyDaySummary(
            date = key,
            shortLabel = when (d.dayOfWeek) {
                DayOfWeek.MONDAY -> "一"
                DayOfWeek.TUESDAY -> "二"
                DayOfWeek.WEDNESDAY -> "三"
                DayOfWeek.THURSDAY -> "四"
                DayOfWeek.FRIDAY -> "五"
                DayOfWeek.SATURDAY -> "六"
                DayOfWeek.SUNDAY -> "日"
            },
            caloriesIn = caloriesMap[key] ?: 0,
            exerciseMinutes = minutesMap[key] ?: 0,
            caloriesBurned = burnedMap[key] ?: 0,
            waterCups = waterMap[key] ?: 0
        )
    }
}

// --- Reminders ---

fun HealthRepository.getReminders(): List<ReminderItem> {
    val list = mutableListOf<ReminderItem>()
    dbHelper.readableDatabase.rawQuery(
        "SELECT id, title, subtitle, hour, minute, enabled FROM reminders ORDER BY hour ASC, minute ASC",
        null
    ).use { c ->
        while (c.moveToNext()) {
            list += ReminderItem(
                id = c.getString(0),
                title = c.getString(1),
                subtitle = c.getString(2),
                hour = c.getInt(3),
                minute = c.getInt(4),
                enabled = c.getInt(5) == 1
            )
        }
    }
    return list.ifEmpty { HealthPresets.defaultReminders }
}

fun HealthRepository.saveReminder(item: ReminderItem) {
    dbHelper.writableDatabase.insertWithOnConflict(
        "reminders",
        null,
        ContentValues().apply {
            put("id", item.id)
            put("title", item.title)
            put("subtitle", item.subtitle)
            put("hour", item.hour.coerceIn(0, 23))
            put("minute", item.minute.coerceIn(0, 59))
            put("enabled", if (item.enabled) 1 else 0)
        },
        SQLiteDatabase.CONFLICT_REPLACE
    )
}

fun HealthRepository.getLoggedDates(): Set<String> {
    val dates = mutableSetOf<String>()
    val queries = listOf(
        "SELECT DISTINCT date FROM weights",
        "SELECT DISTINCT date FROM workouts",
        "SELECT DISTINCT date FROM meals",
        "SELECT DISTINCT date FROM water WHERE cups > 0",
        "SELECT DISTINCT date FROM daily_status"
    )
    queries.forEach { sql ->
        dbHelper.readableDatabase.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                dates += c.getString(0)
            }
        }
    }
    return dates
}

fun HealthRepository.getGoals(): UserGoals {
    dbHelper.readableDatabase.rawQuery(
        "SELECT height_cm, target_weight_kg, daily_calorie_target, daily_exercise_minutes_target, daily_water_cups_target, badge_char, weight_unit, theme_mode, onboarding_done, avatar_id, nickname, haptics_enabled, gender, birth_year, activity_level, water_cup_ml, week_starts_on_monday, default_home_tab, default_meal_mode, guided_valid_seconds, default_guided_work_seconds, default_guided_rest_seconds, auto_save_guided, guided_sound_enabled, default_workout_category, default_workout_minutes, weight_default_note, water_celebration_enabled, water_goal_haptic_enabled, day_start_hour, return_to_today_on_open, timeline_latest_first, time_format_24h, home_show_hero, home_show_quick_records, home_show_daily_status, macro_preset FROM goals WHERE id = 1",
        null
    ).use { c ->
        if (c.moveToFirst()) {
            val unit = runCatching { WeightUnit.valueOf(c.getString(6)) }
                .getOrDefault(WeightUnit.KG)
            val theme = runCatching { ThemeMode.valueOf(c.getString(7)) }
                .getOrDefault(ThemeMode.SYSTEM)
            val gender = runCatching { Gender.valueOf(c.getString(12)) }
                .getOrDefault(Gender.UNSPECIFIED)
            val birthYear = if (c.isNull(13)) null else c.getInt(13)
            val activity = runCatching { ActivityLevel.valueOf(c.getString(14)) }
                .getOrDefault(ActivityLevel.LIGHT)
            val cupMl = c.getInt(15).let { if (it in WATER_CUP_OPTIONS) it else 250 }
            val weekStartsMonday = c.getInt(16) == 1
            val homeTab = runCatching { HomeTabPreference.valueOf(c.getString(17)) }
                .getOrDefault(HomeTabPreference.TODAY)
            val mealMode = runCatching { MealDefaultMode.valueOf(c.getString(18)) }
                .getOrDefault(MealDefaultMode.AUTO)
            val guidedValid = c.getInt(19).let { if (it in listOf(15, 30, 60)) it else 15 }
            val defaultGuidedWork = c.getInt(20).coerceIn(15, 180)
            val defaultGuidedRest = c.getInt(21).coerceIn(5, 60)
            val defaultCategory = runCatching { WorkoutCategory.valueOf(c.getString(24)) }
                .getOrDefault(WorkoutCategory.CARDIO)
            val defaultMinutes = c.getInt(25).let { if (it in listOf(15, 30, 45, 60)) it else 30 }
            val dayStart = c.getInt(29).let { if (it in 0..6) it else 0 }
            return UserGoals(
                heightCm = c.getFloat(0),
                targetWeightKg = c.getFloat(1),
                dailyCalorieTarget = c.getInt(2),
                dailyExerciseMinutesTarget = c.getInt(3),
                dailyWaterCupsTarget = c.getInt(4),
                badgeChar = c.getString(5).ifBlank { "律" },
                weightUnit = unit,
                themeMode = theme,
                onboardingDone = c.getInt(8) == 1,
                avatarId = c.getString(9).ifBlank { "sprout" },
                nickname = c.getString(10).ifBlank { "轻律伙伴" },
                hapticsEnabled = c.getInt(11) == 1,
                gender = gender,
                birthYear = birthYear,
                activityLevel = activity,
                waterCupMl = cupMl,
                weekStartsOnMonday = weekStartsMonday,
                defaultHomeTab = homeTab,
                defaultMealMode = mealMode,
                guidedValidSeconds = guidedValid,
                defaultGuidedWorkSeconds = defaultGuidedWork,
                defaultGuidedRestSeconds = defaultGuidedRest,
                autoSaveGuided = c.getInt(22) == 1,
                guidedSoundEnabled = c.getInt(23) == 1,
                defaultWorkoutCategory = defaultCategory,
                defaultWorkoutMinutes = defaultMinutes,
                weightDefaultNote = c.getString(26).orEmpty(),
                waterCelebrationEnabled = c.getInt(27) == 1,
                waterGoalHapticEnabled = c.getInt(28) == 1,
                dayStartHour = dayStart,
                returnToTodayOnOpen = c.getInt(30) == 1,
                timelineLatestFirst = c.getInt(31) == 1,
                timeFormat24h = c.getInt(32) == 1,
                homeShowHero = c.getInt(33) == 1,
                homeShowQuickRecords = c.getInt(34) == 1,
                homeShowDailyStatus = c.getInt(35) == 1,
                macroPreset = runCatching { MacroRatioPreset.valueOf(c.getString(36)) }
                    .getOrDefault(MacroRatioPreset.BALANCED)
            )
        }
    }
    return UserGoals()
}

val WATER_CUP_OPTIONS = listOf(200, 250, 300, 500)

fun HealthRepository.saveGoals(goals: UserGoals) {
    val values = ContentValues().apply {
        put("id", 1)
        put("height_cm", goals.heightCm)
        put("target_weight_kg", goals.targetWeightKg)
        put("daily_calorie_target", goals.dailyCalorieTarget)
        put("daily_exercise_minutes_target", goals.dailyExerciseMinutesTarget)
        put("daily_water_cups_target", goals.dailyWaterCupsTarget)
        put("badge_char", goals.badgeChar.take(1).ifBlank { "律" })
        put("weight_unit", goals.weightUnit.name)
        put("theme_mode", goals.themeMode.name)
        put("onboarding_done", if (goals.onboardingDone) 1 else 0)
        put("avatar_id", goals.avatarId.ifBlank { "sprout" })
        put("nickname", goals.nickname.trim().ifBlank { "轻律伙伴" })
        put("haptics_enabled", if (goals.hapticsEnabled) 1 else 0)
        put("gender", goals.gender.name)
        if (goals.birthYear != null) put("birth_year", goals.birthYear) else putNull("birth_year")
        put("activity_level", goals.activityLevel.name)
        put("water_cup_ml", if (goals.waterCupMl in WATER_CUP_OPTIONS) goals.waterCupMl else 250)
        put("week_starts_on_monday", if (goals.weekStartsOnMonday) 1 else 0)
        put("default_home_tab", goals.defaultHomeTab.name)
        put("default_meal_mode", goals.defaultMealMode.name)
        put("guided_valid_seconds", if (goals.guidedValidSeconds in listOf(15, 30, 60)) goals.guidedValidSeconds else 15)
        put("default_guided_work_seconds", goals.defaultGuidedWorkSeconds.coerceIn(15, 180))
        put("default_guided_rest_seconds", goals.defaultGuidedRestSeconds.coerceIn(5, 60))
        put("auto_save_guided", if (goals.autoSaveGuided) 1 else 0)
        put("guided_sound_enabled", if (goals.guidedSoundEnabled) 1 else 0)
        put("default_workout_category", goals.defaultWorkoutCategory.name)
        put("default_workout_minutes", if (goals.defaultWorkoutMinutes in listOf(15, 30, 45, 60)) goals.defaultWorkoutMinutes else 30)
        put("weight_default_note", goals.weightDefaultNote)
        put("water_celebration_enabled", if (goals.waterCelebrationEnabled) 1 else 0)
        put("water_goal_haptic_enabled", if (goals.waterGoalHapticEnabled) 1 else 0)
        put("day_start_hour", goals.dayStartHour.coerceIn(0, 6))
        put("return_to_today_on_open", if (goals.returnToTodayOnOpen) 1 else 0)
        put("timeline_latest_first", if (goals.timelineLatestFirst) 1 else 0)
        put("time_format_24h", if (goals.timeFormat24h) 1 else 0)
        put("home_show_hero", if (goals.homeShowHero) 1 else 0)
        put("home_show_quick_records", if (goals.homeShowQuickRecords) 1 else 0)
        put("home_show_daily_status", if (goals.homeShowDailyStatus) 1 else 0)
        put("macro_preset", goals.macroPreset.name)
    }
    dbHelper.writableDatabase.insertWithOnConflict(
        "goals",
        null,
        values,
        SQLiteDatabase.CONFLICT_REPLACE
    ).also { check(it != -1L) { "无法保存健康目标" } }
}
