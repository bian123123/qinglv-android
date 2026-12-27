package com.qinglv.health.ui.screens

import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.HealthUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class DietSummaryTest {
    private val meal = MealEntry(date = "2026-01-02", mealType = MealType.LUNCH, name = "午餐", calories = 600)
    private val workout = WorkoutEntry(date = meal.date, title = "步行", category = WorkoutCategory.WALK,
        durationMinutes = 20, caloriesBurned = 100)
    private val state = HealthUiState(goals = UserGoals(dailyCalorieTarget = 1800))

    @Test fun progressUsesNetCaloriesAndMatchesHomeBalance() {
        val day = state.copy(dayMeals = listOf(meal.copy(calories = 1610)), dayWorkouts = listOf(workout))
        assertEquals(1510f / 1800, day.netCalorieProgress, 0.0001f)
        assertEquals(290, day.calorieRemaining)
    }

    @Test fun visualProgressIsBoundedWithoutChangingTheUnderlyingBalance() {
        val empty = state.copy(dayWorkouts = listOf(workout))
        assertEquals(0f, empty.netCalorieProgress, 0f)
        assertEquals(-100, empty.netCalories)
        val over = state.copy(dayMeals = listOf(meal.copy(calories = 2200)))
        assertEquals(1f, over.netCalorieProgress, 0f)
        assertEquals(400, over.calorieExceeded)
    }

    @Test fun missingNutritionIsNotDisplayedAsZeroGrams() {
        listOf(emptyList(), listOf(meal)).forEach { foods ->
            val totals = foods.nutrition()
            assertEquals("—", totals.grams(totals.protein))
        }
    }

    @Test fun knownMacroTotalsRetainCoverageAndZeroValues() {
        val totals = listOf(meal, meal.copy(proteinG = 12, fatG = 4), meal.copy(proteinG = 8)).nutrition()
        assertEquals(MealNutrition(20, 0, 4, reported = 2, count = 3), totals)
        assertEquals("0 g", totals.grams(totals.carbs))
    }
}
