package com.qinglv.health.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class FoodMeasureUnit(val symbol: String) {
    GRAM("g"),
    MILLILITER("ml")
}

data class CustomFood(
    val id: String,
    val name: String,
    val baseUnit: FoodMeasureUnit,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int
) {
    val isValid: Boolean
        get() = validDietId(id) && name.isNotBlank() && name.length <= 100 &&
            calories in 0..1000 && proteinG in 0..100 && carbsG in 0..100 && fatG in 0..100

    fun toLibraryFood() = FoodLibraryItem(
        name, FoodCategory.DISH, MealType.LUNCH, "100${baseUnit.symbol}",
        calories, proteinG, carbsG, fatG, ""
    )
}

data class ComboFood(
    val name: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int
) {
    val isValid: Boolean
        get() = name.isNotBlank() && name.length <= 160 && calories in 0..50_000 &&
            proteinG in 0..5_000 && carbsG in 0..5_000 && fatG in 0..5_000

    companion object {
        fun fromMeal(entry: MealEntry) = ComboFood(
            name = entry.name, calories = entry.calories, proteinG = entry.proteinG,
            carbsG = entry.carbsG, fatG = entry.fatG
        )
    }
}

data class MealCombo(
    val id: String,
    val name: String,
    val mealType: MealType,
    val items: List<ComboFood>
) {
    val isValid: Boolean
        get() = validDietId(id) && name.isNotBlank() && name.length <= 60 &&
            items.size in 1..100 && items.all { it.isValid }

    val calories: Int get() = items.sumOf { it.calories }
}

private fun validDietId(id: String): Boolean = id.matches(Regex("[-_a-zA-Z0-9]{1,96}"))

data class FoodMeasure(val amount: Double, val unit: FoodMeasureUnit)

/**
 * Recognize only explicit g/ml reference quantities. Serving descriptions such
 * as "1碗" without weight do not imply a mass; 250 ml is not treated as 250 g.
 */
object FoodPortions {
    private val amountPattern = Regex("(?<![\\d.])(\\d+(?:\\.\\d+)?)\\s*(ml|g)(?![a-z])", RegexOption.IGNORE_CASE)

    fun measureFor(servingDescription: String): FoodMeasure? {
        val allMatches = amountPattern.findAll(servingDescription).toList()
        if (allMatches.size != 1) return null
        val match = allMatches.single()
        // Skip ranges rather than silently using one endpoint.
        val prefix = servingDescription.substring(0, match.range.first).trimEnd()
        if (prefix.endsWith("-") || prefix.endsWith("–") || prefix.endsWith("~") || prefix.endsWith("至")) return null
        val amount = match.groupValues[1].toDoubleOrNull() ?: return null
        if (!amount.isFinite() || amount !in 0.1..5000.0) return null
        val unit = if (match.groupValues[2].equals("g", ignoreCase = true)) FoodMeasureUnit.GRAM
        else FoodMeasureUnit.MILLILITER
        return FoodMeasure(amount, unit)
    }

    /** Convert an exact mass/volume to portion multiplier for the same unit only. */
    fun multiplierFor(measure: FoodMeasure, input: String): Double? {
        val amount = input.trim().toDoubleOrNull() ?: return null
        if (!amount.isFinite() || amount !in 0.1..5000.0) return null
        if (!measure.amount.isFinite() || measure.amount <= 0.0) return null
        return (amount / measure.amount).takeIf { it.isFinite() && it in 0.00001..500.0 }
    }

    fun scale(item: FoodLibraryItem, multiplier: Double, label: String = item.name): ComboFood? {
        if (!multiplier.isFinite() || multiplier !in 0.00001..500.0) return null
        return ComboFood(
            label.trim(), (item.calories * multiplier).roundToInt(),
            (item.proteinG * multiplier).roundToInt(),
            (item.carbsG * multiplier).roundToInt(),
            (item.fatG * multiplier).roundToInt()
        ).takeIf { it.isValid }
    }
}

/** Stable, strict serialization for database storage and portable backups. */
object DietDataCodec {
    fun encodeCustomFood(food: CustomFood): JSONObject {
        require(food.isValid)
        return JSONObject()
            .put("id", food.id).put("name", food.name).put("baseUnit", food.baseUnit.name)
            .put("calories", food.calories).put("proteinG", food.proteinG)
            .put("carbsG", food.carbsG).put("fatG", food.fatG)
    }

    fun decodeCustomFood(json: JSONObject): CustomFood = CustomFood(
        id = requiredString(json, "id"),
        name = requiredString(json, "name"),
        baseUnit = FoodMeasureUnit.valueOf(requiredString(json, "baseUnit")),
        calories = requiredInt(json, "calories"), proteinG = requiredInt(json, "proteinG"),
        carbsG = requiredInt(json, "carbsG"), fatG = requiredInt(json, "fatG")
    ).also { require(it.isValid) }

    fun encodeMealCombo(combo: MealCombo): JSONObject {
        require(combo.isValid)
        val foods = JSONArray()
        combo.items.forEach { food ->
            foods.put(JSONObject().put("name", food.name).put("calories", food.calories)
                .put("proteinG", food.proteinG).put("carbsG", food.carbsG).put("fatG", food.fatG))
        }
        return JSONObject().put("id", combo.id).put("name", combo.name)
            .put("mealType", combo.mealType.name).put("items", foods)
    }

    fun decodeMealCombo(json: JSONObject): MealCombo {
        val foods = json.getJSONArray("items")
        require(foods.length() in 1..100)
        val items = (0 until foods.length()).map { i ->
            val item = foods.getJSONObject(i)
            ComboFood(
                requiredString(item, "name"), requiredInt(item, "calories"),
                requiredInt(item, "proteinG"), requiredInt(item, "carbsG"), requiredInt(item, "fatG")
            ).also { require(it.isValid) }
        }
        return MealCombo(
            requiredString(json, "id"), requiredString(json, "name"),
            MealType.valueOf(requiredString(json, "mealType")), items
        ).also { require(it.isValid) }
    }

    private fun requiredString(json: JSONObject, key: String): String {
        return (json.get(key) as? String)?.takeIf { it.isNotBlank() } ?: error("Invalid $key")
    }

    private fun requiredInt(json: JSONObject, key: String): Int {
        val number = json.get(key) as? Number ?: error("Invalid $key")
        val value = number.toDouble()
        require(value.isFinite() && value in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() &&
            value == value.toInt().toDouble())
        return value.toInt()
    }
}
