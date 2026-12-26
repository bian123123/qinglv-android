package com.qinglv.health.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qinglv.health.data.HealthRepository
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class HealthUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekDates: List<LocalDate> = (6L downTo 0L).map { LocalDate.now().minusDays(it) },
    val dayWeights: List<WeightEntry> = emptyList(),
    val dayWorkouts: List<WorkoutEntry> = emptyList(),
    val dayMeals: List<MealEntry> = emptyList(),
    val dayWaterCups: Int = 0,
    val allWeights: List<WeightEntry> = emptyList(),
    val allWorkouts: List<WorkoutEntry> = emptyList(),
    val loggedDates: Set<String> = emptySet(),
    val goals: UserGoals = UserGoals()
) {
    val selectedDateStr: String
        get() = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)

    val latestWeightKg: Float?
        get() = dayWeights.firstOrNull()?.weightKg ?: allWeights.lastOrNull()?.weightKg

    val totalCaloriesIn: Int
        get() = dayMeals.sumOf { it.calories }

    val totalCaloriesBurned: Int
        get() = dayWorkouts.sumOf { it.caloriesBurned }

    val totalExerciseMinutes: Int
        get() = dayWorkouts.sumOf { it.durationMinutes }

    val totalLoggedDays: Int
        get() = loggedDates.size

    val bmi: Float?
        get() {
            val w = latestWeightKg ?: return null
            val hMeters = goals.heightCm / 100f
            if (hMeters <= 0f) return null
            return w / (hMeters * hMeters)
        }
}

class HealthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HealthRepository(application)
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val _uiState = MutableStateFlow(HealthUiState())
    val uiState: StateFlow<HealthUiState> = _uiState.asStateFlow()

    init {
        refresh(_uiState.value.selectedDate)
    }

    fun selectDate(date: LocalDate) {
        refresh(date)
    }

    fun addWeight(weightKg: Float, note: String) {
        val dateStr = _uiState.value.selectedDate.format(dateFormatter)
        viewModelScope.launch(Dispatchers.IO) {
            repository.addWeight(dateStr, weightKg, note)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    fun deleteWeight(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWeight(id)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    fun addWorkout(
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        note: String = ""
    ) {
        val dateStr = _uiState.value.selectedDate.format(dateFormatter)
        viewModelScope.launch(Dispatchers.IO) {
            repository.addWorkout(dateStr, title, category, durationMinutes, caloriesBurned, note)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    fun deleteWorkout(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWorkout(id)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    fun addMeal(
        mealType: MealType,
        name: String,
        calories: Int,
        proteinG: Int = 0,
        carbsG: Int = 0,
        fatG: Int = 0
    ) {
        val dateStr = _uiState.value.selectedDate.format(dateFormatter)
        viewModelScope.launch(Dispatchers.IO) {
            repository.addMeal(dateStr, mealType, name, calories, proteinG, carbsG, fatG)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    fun deleteMeal(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteMeal(id)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    fun adjustWater(delta: Int) {
        val dateStr = _uiState.value.selectedDate.format(dateFormatter)
        val newCups = (_uiState.value.dayWaterCups + delta).coerceIn(0, 30)
        viewModelScope.launch(Dispatchers.IO) {
            repository.setWaterCups(dateStr, newCups)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    fun updateGoals(goals: UserGoals) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveGoals(goals)
            refreshSync(_uiState.value.selectedDate)
        }
    }

    private fun refresh(date: LocalDate) {
        viewModelScope.launch(Dispatchers.IO) {
            refreshSync(date)
        }
    }

    private fun refreshSync(date: LocalDate) {
        val dateStr = date.format(dateFormatter)
        val today = LocalDate.now()
        val weekDates = (6L downTo 0L).map { today.minusDays(it) }
        val newState = HealthUiState(
            selectedDate = date,
            weekDates = weekDates,
            dayWeights = repository.getWeightsByDate(dateStr),
            dayWorkouts = repository.getWorkoutsByDate(dateStr),
            dayMeals = repository.getMealsByDate(dateStr),
            dayWaterCups = repository.getWaterCups(dateStr),
            allWeights = repository.getAllWeights(),
            allWorkouts = repository.getAllWorkouts(),
            loggedDates = repository.getLoggedDates(),
            goals = repository.getGoals()
        )
        _uiState.value = newState
    }
}
