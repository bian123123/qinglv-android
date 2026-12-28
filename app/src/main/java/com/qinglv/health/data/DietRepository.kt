package com.qinglv.health.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase

fun HealthRepository.getMealsByDate(date: String): List<MealEntry> {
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

fun HealthRepository.getRecentMeals(limit: Int = 8): List<MealEntry> {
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

fun HealthRepository.addMeal(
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

fun HealthRepository.updateMeal(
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

fun HealthRepository.deleteMeal(id: Long) {
    dbHelper.writableDatabase.delete("meals", "id = ?", arrayOf(id.toString()))
}

// --- Custom Foods & Meal Templates ---

fun HealthRepository.getCustomFoods(): List<CustomFood> = readJsonModels("custom_foods").map(DietDataCodec::decodeCustomFood)
fun HealthRepository.saveCustomFood(food: CustomFood): Boolean =
    runCatching { saveJsonModel("custom_foods", food.id, DietDataCodec.encodeCustomFood(food)) }.getOrDefault(false)
fun HealthRepository.deleteCustomFood(id: String): Boolean =
    dbHelper.writableDatabase.delete("custom_foods", "id=?", arrayOf(id)) > 0

fun HealthRepository.getMealCombos(): List<MealCombo> = readJsonModels("meal_combos").map(DietDataCodec::decodeMealCombo)
fun HealthRepository.saveMealCombo(combo: MealCombo): Boolean =
    runCatching { saveJsonModel("meal_combos", combo.id, DietDataCodec.encodeMealCombo(combo)) }.getOrDefault(false)
fun HealthRepository.deleteMealCombo(id: String): Boolean =
    dbHelper.writableDatabase.delete("meal_combos", "id=?", arrayOf(id)) > 0

fun HealthRepository.addMealCombo(date: String, combo: MealCombo): Boolean = runCatching {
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

fun HealthRepository.getFavoriteFoods(): List<FavoriteFood> {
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

fun HealthRepository.toggleFavoriteFood(food: FavoriteFood): Boolean {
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

fun HealthRepository.getMealRecordDates(): Set<String> =
    dbHelper.readableDatabase.rawQuery("SELECT DISTINCT date FROM meals", null).use { c ->
        buildSet { while (c.moveToNext()) add(c.getString(0)) }
    }

// --- Weekly Summary ---
