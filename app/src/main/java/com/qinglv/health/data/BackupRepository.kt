package com.qinglv.health.data

import android.content.ContentValues
import android.util.AtomicFile
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

fun HealthRepository.exportBackupJson(): String {
    val db = dbHelper.writableDatabase
    db.beginTransactionNonExclusive()
    return try {
        exportBackupSnapshot().also { db.setTransactionSuccessful() }
    } finally {
        db.endTransaction()
    }
}

private fun HealthRepository.exportBackupSnapshot(): String {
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
        put("waterCupMl", goals.waterCupMl)
        put("weekStartsOnMonday", goals.weekStartsOnMonday)
        put("defaultHomeTab", goals.defaultHomeTab.name)
        put("defaultMealMode", goals.defaultMealMode.name)
        put("guidedValidSeconds", goals.guidedValidSeconds)
        put("defaultGuidedWorkSeconds", goals.defaultGuidedWorkSeconds)
        put("defaultGuidedRestSeconds", goals.defaultGuidedRestSeconds)
        put("autoSaveGuided", goals.autoSaveGuided)
        put("guidedSoundEnabled", goals.guidedSoundEnabled)
        put("defaultWorkoutCategory", goals.defaultWorkoutCategory.name)
        put("defaultWorkoutMinutes", goals.defaultWorkoutMinutes)
        put("weightDefaultNote", goals.weightDefaultNote)
        put("waterCelebrationEnabled", goals.waterCelebrationEnabled)
        put("waterGoalHapticEnabled", goals.waterGoalHapticEnabled)
        put("dayStartHour", goals.dayStartHour)
        put("returnToTodayOnOpen", goals.returnToTodayOnOpen)
        put("timelineLatestFirst", goals.timelineLatestFirst)
        put("timeFormat24h", goals.timeFormat24h)
        put("homeShowHero", goals.homeShowHero)
        put("homeShowQuickRecords", goals.homeShowQuickRecords)
        put("homeShowDailyStatus", goals.homeShowDailyStatus)
        put("macroPreset", goals.macroPreset.name)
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

fun HealthRepository.previewBackupJson(jsonString: String): Result<BackupPreview> =
    runCatching { BackupValidator.validate(jsonString).preview }

private fun HealthRepository.preRestoreBackupFile(): AtomicFile =
    AtomicFile(File(appContext.noBackupFilesDir, "qinglv-before-restore.json"))

/** The newest pre-restore snapshot is kept in private local storage. */
fun HealthRepository.readPreRestoreBackupJson(): String? = runCatching {
    preRestoreBackupFile().openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
}.getOrNull()

private fun HealthRepository.writePreRestoreBackup(json: String) {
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

fun HealthRepository.importBackupJson(jsonString: String): Boolean = runCatching {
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
            val cupMl = g.optInt("waterCupMl", 250).let { if (it in WATER_CUP_OPTIONS) it else 250 }
            val homeTab = runCatching { HomeTabPreference.valueOf(g.optString("defaultHomeTab", HomeTabPreference.TODAY.name)) }
                .getOrDefault(HomeTabPreference.TODAY)
            val mealMode = runCatching { MealDefaultMode.valueOf(g.optString("defaultMealMode", MealDefaultMode.AUTO.name)) }
                .getOrDefault(MealDefaultMode.AUTO)
            val guidedValid = g.optInt("guidedValidSeconds", 15).let { if (it in listOf(15, 30, 60)) it else 15 }
            val defaultCategory = runCatching {
                WorkoutCategory.valueOf(g.optString("defaultWorkoutCategory", WorkoutCategory.CARDIO.name))
            }.getOrDefault(WorkoutCategory.CARDIO)
            val defaultMinutes = g.optInt("defaultWorkoutMinutes", 30).let { if (it in listOf(15, 30, 45, 60)) it else 30 }
            val dayStart = g.optInt("dayStartHour", 0).coerceIn(0, 6)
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
                    activityLevel = activity,
                    waterCupMl = cupMl,
                    weekStartsOnMonday = g.optBoolean("weekStartsOnMonday", true),
                    defaultHomeTab = homeTab,
                    defaultMealMode = mealMode,
                    guidedValidSeconds = guidedValid,
                    defaultGuidedWorkSeconds = g.optInt("defaultGuidedWorkSeconds", 40).coerceIn(15, 180),
                    defaultGuidedRestSeconds = g.optInt("defaultGuidedRestSeconds", 15).coerceIn(5, 60),
                    autoSaveGuided = g.optBoolean("autoSaveGuided", true),
                    guidedSoundEnabled = g.optBoolean("guidedSoundEnabled", true),
                    defaultWorkoutCategory = defaultCategory,
                    defaultWorkoutMinutes = defaultMinutes,
                    weightDefaultNote = g.optString("weightDefaultNote", "晨起空腹称重"),
                    waterCelebrationEnabled = g.optBoolean("waterCelebrationEnabled", true),
                    waterGoalHapticEnabled = g.optBoolean("waterGoalHapticEnabled", true),
                    dayStartHour = dayStart,
                    returnToTodayOnOpen = g.optBoolean("returnToTodayOnOpen", true),
                    timelineLatestFirst = g.optBoolean("timelineLatestFirst", true),
                    timeFormat24h = g.optBoolean("timeFormat24h", true),
                    homeShowHero = g.optBoolean("homeShowHero", true),
                    homeShowQuickRecords = g.optBoolean("homeShowQuickRecords", true),
                    homeShowDailyStatus = g.optBoolean("homeShowDailyStatus", true),
                    macroPreset = runCatching {
                        MacroRatioPreset.valueOf(g.optString("macroPreset", MacroRatioPreset.BALANCED.name))
                    }.getOrDefault(MacroRatioPreset.BALANCED)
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
