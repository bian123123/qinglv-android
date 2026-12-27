package com.qinglv.health.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.AtomicFile
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class HealthRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbHelper = HealthDatabaseHelper(appContext)

    fun close() { dbHelper.close() }

    fun getAllWeights(): List<WeightEntry> {
        val list = mutableListOf<WeightEntry>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, date, weight_kg, note, created_at FROM weights ORDER BY date ASC, created_at ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += WeightEntry(
                    id = c.getLong(0),
                    date = c.getString(1),
                    weightKg = c.getFloat(2),
                    note = c.getString(3),
                    createdAt = c.getLong(4)
                )
            }
        }
        return list
    }

    fun getWeightsByDate(date: String): List<WeightEntry> {
        val list = mutableListOf<WeightEntry>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, date, weight_kg, note, created_at FROM weights WHERE date = ? ORDER BY created_at DESC",
            arrayOf(date)
        ).use { c ->
            while (c.moveToNext()) {
                list += WeightEntry(
                    id = c.getLong(0),
                    date = c.getString(1),
                    weightKg = c.getFloat(2),
                    note = c.getString(3),
                    createdAt = c.getLong(4)
                )
            }
        }
        return list
    }

    fun addWeight(date: String, weightKg: Float, note: String, createdAt: Long = System.currentTimeMillis()): Long {
        val values = ContentValues().apply {
            put("date", date)
            put("weight_kg", weightKg)
            put("note", note.trim())
            put("created_at", createdAt)
        }
        return dbHelper.writableDatabase.insert("weights", null, values)
    }

    fun updateWeight(id: Long, weightKg: Float, note: String) {
        val values = ContentValues().apply {
            put("weight_kg", weightKg)
            put("note", note.trim())
        }
        dbHelper.writableDatabase.update("weights", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteWeight(id: Long) {
        dbHelper.writableDatabase.delete("weights", "id = ?", arrayOf(id.toString()))
    }

    fun getWorkoutsByDate(date: String): List<WorkoutEntry> {
        val list = mutableListOf<WorkoutEntry>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, date, title, category, duration_minutes, calories_burned, note, created_at FROM workouts WHERE date = ? ORDER BY created_at DESC",
            arrayOf(date)
        ).use { c ->
            while (c.moveToNext()) {
                val category = runCatching { WorkoutCategory.valueOf(c.getString(3)) }
                    .getOrDefault(WorkoutCategory.CARDIO)
                list += WorkoutEntry(
                    id = c.getLong(0),
                    date = c.getString(1),
                    title = c.getString(2),
                    category = category,
                    durationMinutes = c.getInt(4),
                    caloriesBurned = c.getInt(5),
                    note = c.getString(6),
                    createdAt = c.getLong(7)
                )
            }
        }
        return list
    }

    fun getAllWorkouts(): List<WorkoutEntry> {
        val list = mutableListOf<WorkoutEntry>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, date, title, category, duration_minutes, calories_burned, note, created_at FROM workouts ORDER BY date DESC, created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val category = runCatching { WorkoutCategory.valueOf(c.getString(3)) }
                    .getOrDefault(WorkoutCategory.CARDIO)
                list += WorkoutEntry(
                    id = c.getLong(0),
                    date = c.getString(1),
                    title = c.getString(2),
                    category = category,
                    durationMinutes = c.getInt(4),
                    caloriesBurned = c.getInt(5),
                    note = c.getString(6),
                    createdAt = c.getLong(7)
                )
            }
        }
        return list
    }

    fun addWorkout(
        date: String,
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        note: String = "",
        createdAt: Long = System.currentTimeMillis()
    ): Long {
        val values = ContentValues().apply {
            put("date", date)
            put("title", title.trim())
            put("category", category.name)
            put("duration_minutes", durationMinutes)
            put("calories_burned", caloriesBurned)
            put("note", note.trim())
            put("created_at", createdAt)
        }
        return dbHelper.writableDatabase.insert("workouts", null, values)
    }

    // Completion delivered by an OS service may be retried after process death.
    // Match the stable session timestamp and metadata within a single transaction.
    fun addTimedWorkoutOnce(
        date: String,
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        note: String,
        createdAt: Long
    ) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val exists = db.rawQuery(
                "SELECT id FROM workouts WHERE created_at=? AND date=? AND title=? AND note=? LIMIT 1",
                arrayOf(createdAt.toString(), date, title.trim(), note.trim())
            ).use { it.moveToFirst() }
            if (!exists) {
                db.insertOrThrow("workouts", null, ContentValues().apply {
                    put("date", date)
                    put("title", title.trim())
                    put("category", category.name)
                    put("duration_minutes", durationMinutes)
                    put("calories_burned", caloriesBurned)
                    put("note", note.trim())
                    put("created_at", createdAt)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateWorkout(
        id: Long,
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        note: String
    ) {
        val values = ContentValues().apply {
            put("title", title.trim())
            put("category", category.name)
            put("duration_minutes", durationMinutes)
            put("calories_burned", caloriesBurned)
            put("note", note.trim())
        }
        dbHelper.writableDatabase.update("workouts", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteWorkout(id: Long) {
        dbHelper.writableDatabase.delete("workouts", "id = ?", arrayOf(id.toString()))
    }

    fun getMealsByDate(date: String): List<MealEntry> {
        val list = mutableListOf<MealEntry>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, date, meal_type, name, calories, protein_g, carbs_g, fat_g, created_at FROM meals WHERE date = ? ORDER BY created_at DESC",
            arrayOf(date)
        ).use { c ->
            while (c.moveToNext()) {
                val mealType = runCatching { MealType.valueOf(c.getString(2)) }
                    .getOrDefault(MealType.LUNCH)
                list += MealEntry(
                    id = c.getLong(0),
                    date = c.getString(1),
                    mealType = mealType,
                    name = c.getString(3),
                    calories = c.getInt(4),
                    proteinG = c.getInt(5),
                    carbsG = c.getInt(6),
                    fatG = c.getInt(7),
                    createdAt = c.getLong(8)
                )
            }
        }
        return list
    }

    fun getRecentMeals(limit: Int = 8): List<MealEntry> {
        val seenNames = mutableSetOf<String>()
        val result = mutableListOf<MealEntry>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, date, meal_type, name, calories, protein_g, carbs_g, fat_g, created_at FROM meals ORDER BY created_at DESC LIMIT 40",
            null
        ).use { c ->
            while (c.moveToNext() && result.size < limit) {
                val name = c.getString(3)
                if (seenNames.add(name)) {
                    val mealType = runCatching { MealType.valueOf(c.getString(2)) }
                        .getOrDefault(MealType.LUNCH)
                    result += MealEntry(
                        id = c.getLong(0),
                        date = c.getString(1),
                        mealType = mealType,
                        name = name,
                        calories = c.getInt(4),
                        proteinG = c.getInt(5),
                        carbsG = c.getInt(6),
                        fatG = c.getInt(7),
                        createdAt = c.getLong(8)
                    )
                }
            }
        }
        return result
    }

    fun addMeal(
        date: String,
        mealType: MealType,
        name: String,
        calories: Int,
        proteinG: Int = 0,
        carbsG: Int = 0,
        fatG: Int = 0,
        createdAt: Long = System.currentTimeMillis()
    ): Long {
        val values = ContentValues().apply {
            put("date", date)
            put("meal_type", mealType.name)
            put("name", name.trim())
            put("calories", calories)
            put("protein_g", proteinG)
            put("carbs_g", carbsG)
            put("fat_g", fatG)
            put("created_at", createdAt)
        }
        return dbHelper.writableDatabase.insert("meals", null, values)
    }

    fun updateMeal(
        id: Long,
        mealType: MealType,
        name: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int
    ) {
        val values = ContentValues().apply {
            put("meal_type", mealType.name)
            put("name", name.trim())
            put("calories", calories)
            put("protein_g", proteinG)
            put("carbs_g", carbsG)
            put("fat_g", fatG)
        }
        dbHelper.writableDatabase.update("meals", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteMeal(id: Long) {
        dbHelper.writableDatabase.delete("meals", "id = ?", arrayOf(id.toString()))
    }

    // --- Custom Foods & Meal Templates ---
    private fun readJsonModels(table: String): List<JSONObject> {
        return dbHelper.readableDatabase.rawQuery("SELECT json FROM $table ORDER BY rowid ASC", null).use { c ->
            buildList { while (c.moveToNext()) add(JSONObject(c.getString(0))) }
        }
    }

    private fun saveJsonModel(table: String, id: String, json: JSONObject): Boolean =
        dbHelper.writableDatabase.insertWithOnConflict(
            table, null, ContentValues().apply { put("id", id); put("json", json.toString()) },
            SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L

    fun getCustomFoods(): List<CustomFood> = readJsonModels("custom_foods").map(DietDataCodec::decodeCustomFood)
    fun saveCustomFood(food: CustomFood): Boolean =
        runCatching { saveJsonModel("custom_foods", food.id, DietDataCodec.encodeCustomFood(food)) }.getOrDefault(false)
    fun deleteCustomFood(id: String): Boolean =
        dbHelper.writableDatabase.delete("custom_foods", "id=?", arrayOf(id)) > 0

    fun getMealCombos(): List<MealCombo> = readJsonModels("meal_combos").map(DietDataCodec::decodeMealCombo)
    fun saveMealCombo(combo: MealCombo): Boolean =
        runCatching { saveJsonModel("meal_combos", combo.id, DietDataCodec.encodeMealCombo(combo)) }.getOrDefault(false)
    fun deleteMealCombo(id: String): Boolean =
        dbHelper.writableDatabase.delete("meal_combos", "id=?", arrayOf(id)) > 0

    fun addMealCombo(date: String, combo: MealCombo): Boolean = runCatching {
        DietDataCodec.encodeMealCombo(combo) // validates all items before writing
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            combo.items.forEach { item ->
                db.insertOrThrow("meals", null, ContentValues().apply {
                    put("date", date)
                    put("meal_type", combo.mealType.name)
                    put("name", item.name)
                    put("calories", item.calories)
                    put("protein_g", item.proteinG)
                    put("carbs_g", item.carbsG)
                    put("fat_g", item.fatG)
                    put("created_at", System.currentTimeMillis())
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        true
    }.getOrDefault(false)

    fun getWorkoutPlansJson(): String? =
        dbHelper.readableDatabase.rawQuery("SELECT json FROM workout_plans WHERE id=1", null).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    fun saveWorkoutPlansJson(json: String): Boolean = runCatching {
        WorkoutPlanCodec.validate(json)
        dbHelper.writableDatabase.insertWithOnConflict(
            "workout_plans", null, ContentValues().apply { put("id", 1); put("json", json) },
            SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L
    }.getOrDefault(false)

    // --- Favorite Foods ---

    fun getFavoriteFoods(): List<FavoriteFood> {
        val list = mutableListOf<FavoriteFood>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT name, serving_desc, meal_type, calories, protein_g, carbs_g, fat_g FROM favorite_foods ORDER BY name ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val mealType = runCatching { MealType.valueOf(c.getString(2)) }
                    .getOrDefault(MealType.LUNCH)
                list += FavoriteFood(
                    name = c.getString(0),
                    servingDesc = c.getString(1),
                    mealType = mealType,
                    calories = c.getInt(3),
                    proteinG = c.getInt(4),
                    carbsG = c.getInt(5),
                    fatG = c.getInt(6)
                )
            }
        }
        return list
    }

    fun toggleFavoriteFood(food: FavoriteFood): Boolean {
        val exists = dbHelper.readableDatabase.rawQuery(
            "SELECT 1 FROM favorite_foods WHERE name = ?",
            arrayOf(food.name)
        ).use { it.moveToFirst() }
        return if (exists) {
            dbHelper.writableDatabase.delete("favorite_foods", "name = ?", arrayOf(food.name))
            false
        } else {
            dbHelper.writableDatabase.insertWithOnConflict(
                "favorite_foods",
                null,
                ContentValues().apply {
                    put("name", food.name)
                    put("serving_desc", food.servingDesc)
                    put("meal_type", food.mealType.name)
                    put("calories", food.calories)
                    put("protein_g", food.proteinG)
                    put("carbs_g", food.carbsG)
                    put("fat_g", food.fatG)
                },
                SQLiteDatabase.CONFLICT_REPLACE
            )
            true
        }
    }

    // --- Daily Body & Wellness Status ---

    fun getDailyStatus(date: String): DailyStatus {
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

    fun getAllDailyStatuses(): List<DailyStatus> =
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

    fun saveDailyStatus(status: DailyStatus) {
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

    fun getWaterCups(date: String): Int {
        dbHelper.readableDatabase.rawQuery(
            "SELECT cups FROM water WHERE date = ?",
            arrayOf(date)
        ).use { c ->
            if (c.moveToFirst()) return c.getInt(0)
        }
        return 0
    }

    fun setWaterCups(date: String, cups: Int) {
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
    fun adjustWaterCups(date: String, delta: Int): Int {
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

    fun getMealRecordDates(): Set<String> =
        dbHelper.readableDatabase.rawQuery("SELECT DISTINCT date FROM meals", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }

    // --- Weekly Summary ---

    fun getWeeklySummaries(endDate: LocalDate = LocalDate.now()): List<WeeklyDaySummary> {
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

    fun getReminders(): List<ReminderItem> {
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

    fun saveReminder(item: ReminderItem) {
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

    fun getLoggedDates(): Set<String> {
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

    fun getGoals(): UserGoals {
        dbHelper.readableDatabase.rawQuery(
            "SELECT height_cm, target_weight_kg, daily_calorie_target, daily_exercise_minutes_target, daily_water_cups_target, badge_char, weight_unit, theme_mode, onboarding_done, avatar_id, nickname, haptics_enabled, gender, birth_year, activity_level FROM goals WHERE id = 1",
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
                    activityLevel = activity
                )
            }
        }
        return UserGoals()
    }

    fun saveGoals(goals: UserGoals) {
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
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            "goals",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        ).also { check(it != -1L) { "无法保存健康目标" } }
    }

    fun exportBackupJson(): String {
        val db = dbHelper.writableDatabase
        db.beginTransactionNonExclusive()
        return try {
            exportBackupSnapshot().also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
    }

    private fun exportBackupSnapshot(): String {
        val root = JSONObject()
        root.put("app", "QingLv")
        root.put("schemaVersion", 5)
        root.put("exportedAt", System.currentTimeMillis())

        val goals = getGoals()
        root.put("goals", JSONObject().apply {
            put("heightCm", goals.heightCm.toDouble())
            put("targetWeightKg", goals.targetWeightKg.toDouble())
            put("dailyCalorieTarget", goals.dailyCalorieTarget)
            put("dailyExerciseMinutesTarget", goals.dailyExerciseMinutesTarget)
            put("dailyWaterCupsTarget", goals.dailyWaterCupsTarget)
            put("badgeChar", goals.badgeChar)
            put("weightUnit", goals.weightUnit.name)
            put("themeMode", goals.themeMode.name)
            put("onboardingDone", goals.onboardingDone)
            put("avatarId", goals.avatarId)
            put("nickname", goals.nickname)
            put("hapticsEnabled", goals.hapticsEnabled)
            put("gender", goals.gender.name)
            if (goals.birthYear != null) put("birthYear", goals.birthYear)
            put("activityLevel", goals.activityLevel.name)
        })

        val weightsArr = JSONArray()
        getAllWeights().forEach { w ->
            weightsArr.put(JSONObject().apply {
                put("date", w.date)
                put("weightKg", w.weightKg.toDouble())
                put("note", w.note)
                put("createdAt", w.createdAt)
            })
        }
        root.put("weights", weightsArr)

        val workoutsArr = JSONArray()
        getAllWorkouts().forEach { ex ->
            workoutsArr.put(JSONObject().apply {
                put("date", ex.date)
                put("title", ex.title)
                put("category", ex.category.name)
                put("durationMinutes", ex.durationMinutes)
                put("caloriesBurned", ex.caloriesBurned)
                put("note", ex.note)
                put("createdAt", ex.createdAt)
            })
        }
        root.put("workouts", workoutsArr)

        val mealsArr = JSONArray()
        dbHelper.readableDatabase.rawQuery(
            "SELECT date, meal_type, name, calories, protein_g, carbs_g, fat_g, created_at FROM meals ORDER BY date ASC, created_at ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                mealsArr.put(JSONObject().apply {
                    put("date", c.getString(0))
                    put("mealType", c.getString(1))
                    put("name", c.getString(2))
                    put("calories", c.getInt(3))
                    put("proteinG", c.getInt(4))
                    put("carbsG", c.getInt(5))
                    put("fatG", c.getInt(6))
                    put("createdAt", c.getLong(7))
                })
            }
        }
        root.put("meals", mealsArr)

        val waterArr = JSONArray()
        dbHelper.readableDatabase.rawQuery("SELECT date, cups FROM water", null).use { c ->
            while (c.moveToNext()) {
                waterArr.put(JSONObject().apply {
                    put("date", c.getString(0))
                    put("cups", c.getInt(1))
                })
            }
        }
        root.put("water", waterArr)

        val statusArr = JSONArray()
        dbHelper.readableDatabase.rawQuery(
            "SELECT date, body_fat, waist_cm, sleep_hours, mood_tags, note FROM daily_status",
            null
        ).use { c ->
            while (c.moveToNext()) {
                statusArr.put(JSONObject().apply {
                    put("date", c.getString(0))
                    if (!c.isNull(1)) put("bodyFat", c.getFloat(1).toDouble())
                    if (!c.isNull(2)) put("waistCm", c.getFloat(2).toDouble())
                    if (!c.isNull(3)) put("sleepHours", c.getFloat(3).toDouble())
                    put("moodTags", c.getString(4))
                    put("note", c.getString(5))
                })
            }
        }
        root.put("dailyStatus", statusArr)

        val favArr = JSONArray()
        getFavoriteFoods().forEach { f ->
            favArr.put(JSONObject().apply {
                put("name", f.name)
                put("servingDesc", f.servingDesc)
                put("mealType", f.mealType.name)
                put("calories", f.calories)
                put("proteinG", f.proteinG)
                put("carbsG", f.carbsG)
                put("fatG", f.fatG)
            })
        }
        root.put("favoriteFoods", favArr)

        root.put("reminders", JSONArray().apply {
            getReminders().forEach { r -> put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("subtitle", r.subtitle)
                put("hour", r.hour)
                put("minute", r.minute)
                put("enabled", r.enabled)
            }) }
        })
        root.put("customFoods", JSONArray().apply {
            getCustomFoods().forEach { put(DietDataCodec.encodeCustomFood(it)) }
        })
        root.put("mealCombos", JSONArray().apply {
            getMealCombos().forEach { put(DietDataCodec.encodeMealCombo(it)) }
        })
        root.put("workoutPlans", getWorkoutPlansJson() ?: "[]")
        return root.toString(2)
    }

    fun previewBackupJson(jsonString: String): Result<BackupPreview> =
        runCatching { BackupValidator.validate(jsonString).preview }

    private fun preRestoreBackupFile(): AtomicFile =
        AtomicFile(File(appContext.noBackupFilesDir, "qinglv-before-restore.json"))

    /** The newest pre-restore snapshot is kept in private local storage. */
    fun readPreRestoreBackupJson(): String? = runCatching {
        preRestoreBackupFile().openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    private fun writePreRestoreBackup(json: String) {
        val file = preRestoreBackupFile()
        val stream = file.startWrite()
        try {
            stream.write(json.toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Throwable) {
            file.failWrite(stream)
            throw error
        }
    }

    fun importBackupJson(jsonString: String): Boolean = runCatching {
        val validated = BackupValidator.validate(jsonString) // no database writes before validation
        val root = validated.root
        val db = dbHelper.writableDatabase
        var previousReminderIds = emptySet<String>()
        db.beginTransaction()
        try {
            // Abort and keep every original row if saving the recovery snapshot fails.
            val recoverySnapshot = exportBackupSnapshot()
            // Verify recovery is readable by the same restore path before proceeding.
            BackupValidator.validate(recoverySnapshot)
            writePreRestoreBackup(recoverySnapshot)
            previousReminderIds = getReminders().map { it.id }.toSet()
            db.delete("weights", null, null)
            db.delete("workouts", null, null)
            db.delete("meals", null, null)
            db.delete("water", null, null)
            // Legacy backups did not know newer tables; keep the current data in
            // categories absent from that version rather than erase it.
            if (root.has("dailyStatus")) db.delete("daily_status", null, null)
            if (root.has("favoriteFoods")) db.delete("favorite_foods", null, null)
            if (root.has("reminders")) db.delete("reminders", null, null)
            if (root.has("customFoods")) db.delete("custom_foods", null, null)
            if (root.has("mealCombos")) db.delete("meal_combos", null, null)
            if (root.has("workoutPlans")) db.delete("workout_plans", null, null)

            root.optJSONObject("goals")?.let { g ->
                val unit = runCatching { WeightUnit.valueOf(g.optString("weightUnit", "KG")) }
                    .getOrDefault(WeightUnit.KG)
                val theme = if (g.has("themeMode")) ThemeMode.valueOf(g.getString("themeMode")) else getGoals().themeMode
                val gender = runCatching { Gender.valueOf(g.optString("gender", Gender.UNSPECIFIED.name)) }
                    .getOrDefault(Gender.UNSPECIFIED)
                val birthYear = if (g.has("birthYear") && !g.isNull("birthYear")) g.optInt("birthYear") else null
                val activity = runCatching { ActivityLevel.valueOf(g.optString("activityLevel", ActivityLevel.LIGHT.name)) }
                    .getOrDefault(ActivityLevel.LIGHT)
                saveGoals(
                    UserGoals(
                        heightCm = g.optDouble("heightCm", 170.0).toFloat(),
                        targetWeightKg = g.optDouble("targetWeightKg", 60.0).toFloat(),
                        dailyCalorieTarget = g.optInt("dailyCalorieTarget", 1800),
                        dailyExerciseMinutesTarget = g.optInt("dailyExerciseMinutesTarget", 30),
                        dailyWaterCupsTarget = g.optInt("dailyWaterCupsTarget", 8),
                        badgeChar = g.optString("badgeChar", "律").ifBlank { "律" },
                        weightUnit = unit,
                        themeMode = theme,
                        onboardingDone = g.optBoolean("onboardingDone", true),
                        avatarId = g.optString("avatarId", "sprout").ifBlank { "sprout" },
                        nickname = g.optString("nickname", "轻律伙伴").ifBlank { "轻律伙伴" },
                        hapticsEnabled = g.optBoolean("hapticsEnabled", true),
                        gender = gender,
                        birthYear = birthYear,
                        activityLevel = activity
                    )
                )
            }

            root.optJSONArray("weights")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insertOrThrow("weights", null, ContentValues().apply {
                        put("date", o.getString("date"))
                        put("weight_kg", o.getDouble("weightKg").toFloat())
                        put("note", o.optString("note", ""))
                        put("created_at", o.optLong("createdAt", System.currentTimeMillis()))
                    })
                }
            }

            root.optJSONArray("workouts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insertOrThrow("workouts", null, ContentValues().apply {
                        put("date", o.getString("date"))
                        put("title", o.getString("title"))
                        put("category", o.optString("category", WorkoutCategory.CARDIO.name))
                        put("duration_minutes", o.optInt("durationMinutes", 15))
                        put("calories_burned", o.optInt("caloriesBurned", 100))
                        put("note", o.optString("note", ""))
                        put("created_at", o.optLong("createdAt", System.currentTimeMillis()))
                    })
                }
            }

            root.optJSONArray("meals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insertOrThrow("meals", null, ContentValues().apply {
                        put("date", o.getString("date"))
                        put("meal_type", o.optString("mealType", MealType.LUNCH.name))
                        put("name", o.getString("name"))
                        put("calories", o.optInt("calories", 0))
                        put("protein_g", o.optInt("proteinG", 0))
                        put("carbs_g", o.optInt("carbsG", 0))
                        put("fat_g", o.optInt("fatG", 0))
                        put("created_at", o.optLong("createdAt", System.currentTimeMillis()))
                    })
                }
            }

            root.optJSONArray("water")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insertOrThrow(
                        "water",
                        null,
                        ContentValues().apply {
                            put("date", o.getString("date"))
                            put("cups", o.optInt("cups", 0))
                        }
                    )
                }
            }

            root.optJSONArray("dailyStatus")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insertOrThrow(
                        "daily_status",
                        null,
                        ContentValues().apply {
                            put("date", o.getString("date"))
                            if (o.has("bodyFat")) put("body_fat", o.getDouble("bodyFat").toFloat())
                            if (o.has("waistCm")) put("waist_cm", o.getDouble("waistCm").toFloat())
                            if (o.has("sleepHours")) put("sleep_hours", o.getDouble("sleepHours").toFloat())
                            put("mood_tags", o.optString("moodTags", ""))
                            put("note", o.optString("note", ""))
                        }
                    )
                }
            }

            root.optJSONArray("favoriteFoods")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insertOrThrow(
                        "favorite_foods",
                        null,
                        ContentValues().apply {
                            put("name", o.getString("name"))
                            put("serving_desc", o.optString("servingDesc", ""))
                            put("meal_type", o.optString("mealType", MealType.LUNCH.name))
                            put("calories", o.optInt("calories", 0))
                            put("protein_g", o.optInt("proteinG", 0))
                            put("carbs_g", o.optInt("carbsG", 0))
                            put("fat_g", o.optInt("fatG", 0))
                        }
                    )
                }
            }

            root.optJSONArray("reminders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insertOrThrow("reminders", null, ContentValues().apply {
                        put("id", o.getString("id"))
                        put("title", o.getString("title"))
                        put("subtitle", o.getString("subtitle"))
                        put("hour", o.getInt("hour"))
                        put("minute", o.getInt("minute"))
                        put("enabled", if (o.getBoolean("enabled")) 1 else 0)
                    })
                }
            }
            root.optJSONArray("customFoods")?.let { arr ->
                for (i in 0 until arr.length()) {
                    check(saveCustomFood(DietDataCodec.decodeCustomFood(arr.getJSONObject(i))))
                }
            }
            root.optJSONArray("mealCombos")?.let { arr ->
                for (i in 0 until arr.length()) {
                    check(saveMealCombo(DietDataCodec.decodeMealCombo(arr.getJSONObject(i))))
                }
            }
            if (root.has("workoutPlans")) check(saveWorkoutPlansJson(root.getString("workoutPlans")))

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        // Scheduling is a side effect after commit. Failure must not claim that
        // the data restore rolled back; startup and boot will retry scheduling.
        runCatching {
            val reminders = getReminders()
            (previousReminderIds - reminders.map { it.id }.toSet()).forEach { ReminderManager.cancel(appContext, it) }
            ReminderManager.syncAll(appContext, reminders)
        }
        true
    }.getOrDefault(false)
}
