package com.qinglv.health.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject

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
            "SELECT height_cm, target_weight_kg, daily_calorie_target, daily_exercise_minutes_target, daily_water_cups_target, badge_char, weight_unit FROM goals WHERE id = 1",
            null
        ).use { c ->
            if (c.moveToFirst()) {
                val unit = runCatching { WeightUnit.valueOf(c.getString(6)) }
                    .getOrDefault(WeightUnit.KG)
                return UserGoals(
                    heightCm = c.getFloat(0),
                    targetWeightKg = c.getFloat(1),
                    dailyCalorieTarget = c.getInt(2),
                    dailyExerciseMinutesTarget = c.getInt(3),
                    dailyWaterCupsTarget = c.getInt(4),
                    badgeChar = c.getString(5).ifBlank { "律" },
                    weightUnit = unit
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
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            "goals",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "QingLv")
        root.put("schemaVersion", 3)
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

        return root.toString(2)
    }

    fun importBackupJson(jsonString: String): Boolean = runCatching {
        val root = JSONObject(jsonString)
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("weights", null, null)
            db.delete("workouts", null, null)
            db.delete("meals", null, null)
            db.delete("water", null, null)

            root.optJSONObject("goals")?.let { g ->
                val unit = runCatching { WeightUnit.valueOf(g.optString("weightUnit", "KG")) }
                    .getOrDefault(WeightUnit.KG)
                saveGoals(
                    UserGoals(
                        heightCm = g.optDouble("heightCm", 170.0).toFloat(),
                        targetWeightKg = g.optDouble("targetWeightKg", 60.0).toFloat(),
                        dailyCalorieTarget = g.optInt("dailyCalorieTarget", 1800),
                        dailyExerciseMinutesTarget = g.optInt("dailyExerciseMinutesTarget", 30),
                        dailyWaterCupsTarget = g.optInt("dailyWaterCupsTarget", 8),
                        badgeChar = g.optString("badgeChar", "律").ifBlank { "律" },
                        weightUnit = unit
                    )
                )
            }

            root.optJSONArray("weights")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insert("weights", null, ContentValues().apply {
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
                    db.insert("workouts", null, ContentValues().apply {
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
                    db.insert("meals", null, ContentValues().apply {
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
                    db.insertWithOnConflict(
                        "water",
                        null,
                        ContentValues().apply {
                            put("date", o.getString("date"))
                            put("cups", o.optInt("cups", 0))
                        },
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        true
    }.getOrDefault(false)
}
