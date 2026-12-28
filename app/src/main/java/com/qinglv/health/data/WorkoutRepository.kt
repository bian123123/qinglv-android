package com.qinglv.health.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject

fun HealthRepository.getWorkoutsByDate(date: String): List<WorkoutEntry> {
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

fun HealthRepository.getAllWorkouts(): List<WorkoutEntry> {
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

fun HealthRepository.addWorkout(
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
fun HealthRepository.addTimedWorkoutOnce(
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

fun HealthRepository.updateWorkout(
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

fun HealthRepository.deleteWorkout(id: Long) {
    dbHelper.writableDatabase.delete("workouts", "id = ?", arrayOf(id.toString()))
}

fun HealthRepository.getWorkoutPlansJson(): String? =
    dbHelper.readableDatabase.rawQuery("SELECT json FROM workout_plans WHERE id=1", null).use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }

fun HealthRepository.saveWorkoutPlansJson(json: String): Boolean = runCatching {
    WorkoutPlanCodec.validate(json)
    dbHelper.writableDatabase.insertWithOnConflict(
        "workout_plans", null, ContentValues().apply { put("id", 1); put("json", json) },
        SQLiteDatabase.CONFLICT_REPLACE
    ) != -1L
}.getOrDefault(false)

data class GuidedDraft(
    val exercises: List<GuidedExercise>,
    val activePlanId: String?
)

private const val WORKOUT_DRAFT_PREFS = "qinglv_workout_draft"
private const val KEY_GUIDED_DRAFT = "guided_draft_json"
private const val KEY_CUSTOM_GUIDED_EXERCISES = "custom_guided_exercises_json"

fun HealthRepository.getGuidedDraft(): GuidedDraft? = runCatching {
    val prefs = appContext.getSharedPreferences(WORKOUT_DRAFT_PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_GUIDED_DRAFT, null) ?: return null
    val obj = JSONObject(raw)
    val exercises = WorkoutPlanCodec.decodeExercises(obj.getJSONArray("exercises"))
    val activePlanId = obj.optString("activePlanId").takeIf { it.isNotBlank() }
    GuidedDraft(exercises = exercises, activePlanId = activePlanId)
}.getOrNull()

fun HealthRepository.saveGuidedDraft(exercises: List<GuidedExercise>, activePlanId: String?) {
    runCatching {
        val prefs = appContext.getSharedPreferences(WORKOUT_DRAFT_PREFS, Context.MODE_PRIVATE)
        val obj = JSONObject()
            .put("exercises", WorkoutPlanCodec.encodeExercises(exercises))
            .put("activePlanId", activePlanId.orEmpty())
        prefs.edit().putString(KEY_GUIDED_DRAFT, obj.toString()).apply()
    }
}

fun HealthRepository.getCustomGuidedExercises(): List<GuidedExercise> = runCatching {
    val prefs = appContext.getSharedPreferences(WORKOUT_DRAFT_PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_CUSTOM_GUIDED_EXERCISES, null) ?: return emptyList()
    val arr = org.json.JSONArray(raw)
    if (arr.length() == 0) emptyList() else WorkoutPlanCodec.decodeExercises(arr)
}.getOrDefault(emptyList())

fun HealthRepository.saveCustomGuidedExercises(exercises: List<GuidedExercise>): Boolean = runCatching {
    val prefs = appContext.getSharedPreferences(WORKOUT_DRAFT_PREFS, Context.MODE_PRIVATE)
    val customOnly = exercises.filter { it.isCustom }.take(50)
    prefs.edit()
        .putString(KEY_CUSTOM_GUIDED_EXERCISES, WorkoutPlanCodec.encodeExercises(customOnly).toString())
        .apply()
    true
}.getOrDefault(false)

// --- Favorite Foods ---
