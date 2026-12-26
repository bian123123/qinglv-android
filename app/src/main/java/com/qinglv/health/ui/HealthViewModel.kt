package com.qinglv.health.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.AppUpdateInfo
import com.qinglv.health.data.AppUpdater
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.HealthRepository
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.PresetWorkout
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed interface DeletedRecord {
    val label: String
    data class Weight(val entry: WeightEntry, override val label: String) : DeletedRecord
    data class Workout(val entry: WorkoutEntry, override val label: String) : DeletedRecord
    data class Meal(val entry: MealEntry, override val label: String) : DeletedRecord
}

data class HealthUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekOffset: Int = 0,
    val weekDates: List<LocalDate> = (6L downTo 0L).map { LocalDate.now().minusDays(it) },
    val dayWeights: List<WeightEntry> = emptyList(),
    val dayWorkouts: List<WorkoutEntry> = emptyList(),
    val dayMeals: List<MealEntry> = emptyList(),
    val dayWaterCups: Int = 0,
    val allWeights: List<WeightEntry> = emptyList(),
    val allWorkouts: List<WorkoutEntry> = emptyList(),
    val recentMeals: List<MealEntry> = emptyList(),
    val loggedDates: Set<String> = emptySet(),
    val streakDays: Int = 0,
    val goals: UserGoals = UserGoals(),
    // Background-safe workout timer state
    val activeTimerPreset: PresetWorkout = HealthPresets.workouts.first(),
    val timerIsRunning: Boolean = false,
    val timerElapsedSeconds: Int = 0,
    // In-app update state
    val updateState: UpdateState = UpdateState.Idle
) {
    val isTodaySelected: Boolean
        get() = selectedDate == LocalDate.now()

    val canGoNextWeek: Boolean
        get() = weekOffset < 0

    val weightUnit: WeightUnit
        get() = goals.weightUnit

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

    val waterGoalMet: Boolean
        get() = dayWaterCups >= goals.dailyWaterCupsTarget && goals.dailyWaterCupsTarget > 0

    val exerciseGoalMet: Boolean
        get() = totalExerciseMinutes >= goals.dailyExerciseMinutesTarget && goals.dailyExerciseMinutesTarget > 0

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

    private var lastDeleted: DeletedRecord? = null

    // Timestamp-based timer so tab switches or lock screen never lose elapsed time
    private var timerAccumulatedMs: Long = 0L
    private var timerStartedAtMs: Long? = null
    private var timerJob: Job? = null

    init {
        refresh(_uiState.value.selectedDate, 0)
    }

    fun selectDate(date: LocalDate) {
        refresh(date, _uiState.value.weekOffset)
    }

    fun previousWeek() {
        val newOffset = _uiState.value.weekOffset - 1
        val newDate = _uiState.value.selectedDate.minusDays(7)
        refresh(newDate, newOffset)
    }

    fun nextWeek() {
        if (_uiState.value.weekOffset >= 0) return
        val newOffset = (_uiState.value.weekOffset + 1).coerceAtMost(0)
        val today = LocalDate.now()
        val candidate = _uiState.value.selectedDate.plusDays(7)
        val newDate = if (candidate.isAfter(today)) today else candidate
        refresh(newDate, newOffset)
    }

    fun jumpToToday() {
        refresh(LocalDate.now(), 0)
    }

    fun toggleWeightUnit() {
        val current = _uiState.value.goals
        val nextUnit = if (current.weightUnit == WeightUnit.KG) WeightUnit.JIN else WeightUnit.KG
        updateGoals(current.copy(weightUnit = nextUnit))
    }

    fun addWeight(weightKg: Float, note: String) {
        val dateStr = _uiState.value.selectedDate.format(dateFormatter)
        viewModelScope.launch(Dispatchers.IO) {
            repository.addWeight(dateStr, weightKg, note)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun updateWeight(id: Long, weightKg: Float, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateWeight(id, weightKg, note)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun deleteWeightEntry(entry: WeightEntry, label: String) {
        lastDeleted = DeletedRecord.Weight(entry, label)
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWeight(entry.id)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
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
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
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
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateWorkout(id, title, category, durationMinutes, caloriesBurned, note)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun deleteWorkoutEntry(entry: WorkoutEntry) {
        lastDeleted = DeletedRecord.Workout(entry, entry.title)
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWorkout(entry.id)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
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
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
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
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateMeal(id, mealType, name, calories, proteinG, carbsG, fatG)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun deleteMealEntry(entry: MealEntry) {
        lastDeleted = DeletedRecord.Meal(entry, entry.name)
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteMeal(entry.id)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun undoLastDelete() {
        val record = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch(Dispatchers.IO) {
            when (record) {
                is DeletedRecord.Weight -> repository.addWeight(
                    record.entry.date,
                    record.entry.weightKg,
                    record.entry.note,
                    record.entry.createdAt
                )
                is DeletedRecord.Workout -> repository.addWorkout(
                    record.entry.date,
                    record.entry.title,
                    record.entry.category,
                    record.entry.durationMinutes,
                    record.entry.caloriesBurned,
                    record.entry.note,
                    record.entry.createdAt
                )
                is DeletedRecord.Meal -> repository.addMeal(
                    record.entry.date,
                    record.entry.mealType,
                    record.entry.name,
                    record.entry.calories,
                    record.entry.proteinG,
                    record.entry.carbsG,
                    record.entry.fatG,
                    record.entry.createdAt
                )
            }
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun adjustWater(delta: Int) {
        val dateStr = _uiState.value.selectedDate.format(dateFormatter)
        val newCups = (_uiState.value.dayWaterCups + delta).coerceIn(0, 30)
        viewModelScope.launch(Dispatchers.IO) {
            repository.setWaterCups(dateStr, newCups)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun updateGoals(goals: UserGoals) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveGoals(goals)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    // --- Background-safe workout timer ---

    fun selectTimerPreset(preset: PresetWorkout) {
        timerJob?.cancel()
        timerAccumulatedMs = 0L
        timerStartedAtMs = null
        _uiState.update {
            it.copy(
                activeTimerPreset = preset,
                timerIsRunning = false,
                timerElapsedSeconds = 0
            )
        }
    }

    fun toggleTimer() {
        if (_uiState.value.timerIsRunning) {
            // Pause
            val started = timerStartedAtMs
            if (started != null) {
                timerAccumulatedMs += (System.currentTimeMillis() - started).coerceAtLeast(0L)
            }
            timerStartedAtMs = null
            timerJob?.cancel()
            _uiState.update {
                it.copy(
                    timerIsRunning = false,
                    timerElapsedSeconds = (timerAccumulatedMs / 1000L).toInt()
                )
            }
        } else {
            // Start / Resume
            timerStartedAtMs = System.currentTimeMillis()
            _uiState.update { it.copy(timerIsRunning = true) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    val started = timerStartedAtMs ?: break
                    val totalMs = timerAccumulatedMs + (System.currentTimeMillis() - started)
                    _uiState.update { it.copy(timerElapsedSeconds = (totalMs / 1000L).toInt()) }
                    delay(500L)
                }
            }
        }
    }

    fun finishTimerAndLog() {
        val started = timerStartedAtMs
        if (started != null) {
            timerAccumulatedMs += (System.currentTimeMillis() - started).coerceAtLeast(0L)
        }
        val totalSeconds = (timerAccumulatedMs / 1000L).toInt()
        val preset = _uiState.value.activeTimerPreset
        resetTimer()
        if (totalSeconds > 0) {
            val mins = (totalSeconds / 60).coerceAtLeast(1)
            val kcal = mins * preset.category.kcalPerMin
            addWorkout(preset.title, preset.category, mins, kcal, "计时跟练完成")
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerAccumulatedMs = 0L
        timerStartedAtMs = null
        _uiState.update {
            it.copy(timerIsRunning = false, timerElapsedSeconds = 0)
        }
    }

    // --- Backup / Restore ---

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        repository.exportBackupJson()
    }

    fun importBackupJson(jsonString: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = repository.importBackupJson(jsonString)
            if (ok) {
                refreshSync(LocalDate.now(), 0)
            }
            withContext(Dispatchers.Main) {
                onResult(ok)
            }
        }
    }

    // --- In-app Update ---

    fun checkForUpdate(silent: Boolean = false, onManualMessage: ((String) -> Unit)? = null) {
        if (_uiState.value.updateState is UpdateState.Checking ||
            _uiState.value.updateState is UpdateState.Downloading
        ) return

        if (!silent) {
            _uiState.update { it.copy(updateState = UpdateState.Checking) }
        }
        viewModelScope.launch {
            val result = AppUpdater.checkForUpdate(BuildConfig.VERSION_CODE)
            result.onSuccess { info ->
                if (info != null) {
                    _uiState.update { it.copy(updateState = UpdateState.Available(info)) }
                } else {
                    _uiState.update { it.copy(updateState = if (silent) UpdateState.Idle else UpdateState.UpToDate) }
                    if (!silent) onManualMessage?.invoke("当前已是最新版本 v${BuildConfig.VERSION_NAME}")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(updateState = UpdateState.Idle) }
                if (!silent) {
                    onManualMessage?.invoke(err.message ?: "检查更新失败，请检查网络")
                }
            }
        }
    }

    fun startDownloadAndInstall(info: AppUpdateInfo) {
        if (_uiState.value.updateState is UpdateState.Downloading) return
        _uiState.update { it.copy(updateState = UpdateState.Downloading(info, 0)) }
        viewModelScope.launch {
            val result = AppUpdater.downloadAndVerifyApk(
                context = getApplication(),
                info = info,
                onProgress = { pct ->
                    _uiState.update { it.copy(updateState = UpdateState.Downloading(info, pct)) }
                }
            )
            result.onSuccess { apkFile ->
                val launched = AppUpdater.triggerInstall(getApplication(), apkFile)
                _uiState.update {
                    it.copy(
                        updateState = UpdateState.ReadyToInstall(
                            info = info,
                            apkFile = apkFile,
                            needsPermissionHint = !launched
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        updateState = UpdateState.Error(
                            message = err.message ?: "下载失败，请稍后重试",
                            info = info
                        )
                    )
                }
            }
        }
    }

    fun retryInstall() {
        val current = _uiState.value.updateState
        if (current is UpdateState.ReadyToInstall) {
            val launched = AppUpdater.triggerInstall(getApplication(), current.apkFile)
            _uiState.update {
                it.copy(updateState = current.copy(needsPermissionHint = !launched))
            }
        }
    }

    fun dismissUpdateDialog() {
        if (_uiState.value.updateState !is UpdateState.Downloading) {
            _uiState.update { it.copy(updateState = UpdateState.Idle) }
        }
    }

    private fun refresh(date: LocalDate, weekOffset: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            refreshSync(date, weekOffset)
        }
    }

    private fun refreshSync(date: LocalDate, weekOffset: Int) {
        val dateStr = date.format(dateFormatter)
        val anchorEnd = LocalDate.now().plusDays(weekOffset.toLong() * 7L)
        val weekDates = (6L downTo 0L).map { anchorEnd.minusDays(it) }
        val loggedDates = repository.getLoggedDates()
        val streak = calculateStreak(loggedDates)
        val current = _uiState.value

        _uiState.value = current.copy(
            selectedDate = date,
            weekOffset = weekOffset,
            weekDates = weekDates,
            dayWeights = repository.getWeightsByDate(dateStr),
            dayWorkouts = repository.getWorkoutsByDate(dateStr),
            dayMeals = repository.getMealsByDate(dateStr),
            dayWaterCups = repository.getWaterCups(dateStr),
            allWeights = repository.getAllWeights(),
            allWorkouts = repository.getAllWorkouts(),
            recentMeals = repository.getRecentMeals(8),
            loggedDates = loggedDates,
            streakDays = streak,
            goals = repository.getGoals()
        )
    }

    private fun calculateStreak(loggedDates: Set<String>): Int {
        if (loggedDates.isEmpty()) return 0
        val today = LocalDate.now()
        var cursor = if (loggedDates.contains(today.format(dateFormatter))) {
            today
        } else if (loggedDates.contains(today.minusDays(1).format(dateFormatter))) {
            today.minusDays(1)
        } else {
            return 0
        }
        var count = 0
        while (loggedDates.contains(cursor.format(dateFormatter))) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }
}
