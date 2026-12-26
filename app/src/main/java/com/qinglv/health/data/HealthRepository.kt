package com.qinglv.health.data

import android.content.ContentValues
import android.content.Context

class HealthRepository(context: Context) {
    private val dbHelper = HealthDatabaseHelper(context.applicationContext)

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

    fun addWeight(date: String, weightKg: Float, note: String): Long {
        val values = ContentValues().apply {
            put("date", date)
            put("weight_kg", weightKg)
            put("note", note.trim())
            put("created_at", System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.insert("weights", null, values)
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
        note: String = ""
    ): Long {
        val values = ContentValues().apply {
            put("date", date)
            put("title", title.trim())
            put("category", category.name)
            put("duration_minutes", durationMinutes)
            put("calories_burned", caloriesBurned)
            put("note", note.trim())
            put("created_at", System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.insert("workouts", null, values)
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

    fun addMeal(
        date: String,
        mealType: MealType,
        name: String,
        calories: Int,
        proteinG: Int = 0,
        carbsG: Int = 0,
        fatG: Int = 0
    ): Long {
        val values = ContentValues().apply {
            put("date", date)
            put("meal_type", mealType.name)
            put("name", name.trim())
            put("calories", calories)
            put("protein_g", proteinG)
            put("carbs_g", carbsG)
            put("fat_g", fatG)
            put("created_at", System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.insert("meals", null, values)
    }

    fun deleteMeal(id: Long) {
        dbHelper.writableDatabase.delete("meals", "id = ?", arrayOf(id.toString()))
    }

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
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getLoggedDates(): Set<String> {
        val dates = mutableSetOf<String>()
        val queries = listOf(
            "SELECT DISTINCT date FROM weights",
            "SELECT DISTINCT date FROM workouts",
            "SELECT DISTINCT date FROM meals",
            "SELECT DISTINCT date FROM water WHERE cups > 0"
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
            "SELECT height_cm, target_weight_kg, daily_calorie_target, daily_exercise_minutes_target, daily_water_cups_target, badge_char FROM goals WHERE id = 1",
            null
        ).use { c ->
            if (c.moveToFirst()) {
                return UserGoals(
                    heightCm = c.getFloat(0),
                    targetWeightKg = c.getFloat(1),
                    dailyCalorieTarget = c.getInt(2),
                    dailyExerciseMinutesTarget = c.getInt(3),
                    dailyWaterCupsTarget = c.getInt(4),
                    badgeChar = c.getString(5).ifBlank { "律" }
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
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            "goals",
            null,
            values,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }
}
