package com.qinglv.health.data

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DietEnhancementsTest {
    @Test fun referenceMassAndVolumeAreDistinct() {
        val rice = FoodPortions.measureFor("1小碗 (150g)")!!
        assertEquals(150.0, rice.amount, 0.0)
        assertEquals(FoodMeasureUnit.GRAM, rice.unit)
        val milk = FoodPortions.measureFor("1盒 (250ml)")!!
        assertEquals(250.0, milk.amount, 0.0)
        assertEquals(FoodMeasureUnit.MILLILITER, milk.unit)
        assertEquals(FoodMeasure(120.0, FoodMeasureUnit.GRAM), FoodPortions.measureFor("1根 (120g可食)"))
    }

    @Test fun unknownOrAmbiguousReferenceDoesNotInventWeight() {
        assertNull(FoodPortions.measureFor("一大碗"))
        assertNull(FoodPortions.measureFor("10个"))
        assertNull(FoodPortions.measureFor("100–150g"))
        assertNull(FoodPortions.measureFor("150g / 250ml"))
        assertNull(FoodPortions.measureFor("100mg"))
    }

    @Test fun measuredPortionScalesRelativeToReference() {
        val rice = FoodDatabase.allFoods.first { it.name == "白米饭" }
        val measure = FoodPortions.measureFor(rice.servingDesc)!!
        val quantity = FoodPortions.multiplierFor(measure, "75")!!
        assertEquals(0.5, quantity, 1e-9)
        val meal = FoodPortions.scale(rice, quantity, "白米饭 · 75g")!!
        assertEquals(87, meal.calories)
        assertEquals(2, meal.proteinG)
        assertEquals(20, meal.carbsG)
        assertNull(FoodPortions.multiplierFor(measure, "0"))
        assertNull(FoodPortions.multiplierFor(measure, "NaN"))
        assertNull(FoodPortions.multiplierFor(measure, "Infinity"))
        assertNull(FoodPortions.scale(rice, -0.5))
    }

    @Test fun customFoodAndComboRoundTrip() {
        val custom = CustomFood("food-1", "自制豆浆", FoodMeasureUnit.MILLILITER, 32, 3, 2, 1)
        val combo = MealCombo("meal-1", "早餐", MealType.BREAKFAST,
            listOf(ComboFood("自制豆浆 · 200ml", 64, 6, 4, 2)))
        assertEquals(custom, DietDataCodec.decodeCustomFood(DietDataCodec.encodeCustomFood(custom)))
        assertEquals(combo, DietDataCodec.decodeMealCombo(DietDataCodec.encodeMealCombo(combo)))
        val corrupt = JSONObject(DietDataCodec.encodeCustomFood(custom).toString()).put("calories", 12.5)
        assertTrue(runCatching { DietDataCodec.decodeCustomFood(corrupt) }.isFailure)
        assertTrue(runCatching { DietDataCodec.decodeMealCombo(JSONObject("{}")) }.isFailure)
    }

    @Test fun customFoodAndSavedCombinationValidate() {
        val custom = CustomFood("custom-1", "我的酸奶", FoodMeasureUnit.GRAM, 120, 8, 12, 4)
        assertTrue(custom.isValid)
        assertFalse(custom.copy(calories = -1).isValid)
        val snack = FoodPortions.scale(custom.toLibraryFood(), 1.5)!!
        val template = MealCombo("breakfast-1", "我的早餐", MealType.BREAKFAST, listOf(snack))
        assertTrue(template.isValid)
        assertEquals(180, template.calories)
        assertFalse(template.copy(items = emptyList()).isValid)
        assertFalse(template.copy(items = listOf(snack.copy(fatG = -1))).isValid)
    }
}
