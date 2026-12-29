package com.qinglv.health.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.*
import com.qinglv.health.widget.QingLvWidgetProvider
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

sealed interface DeletedRecord {
    val label: String
    data class Weight(val entry: WeightEntry, override val label: String) : DeletedRecord
    data class Workout(val entry: WorkoutEntry, override val label: String) : DeletedRecord
    data class Meal(val entry: MealEntry, override val label: String) : DeletedRecord
}

enum class GuidedPhase { WORK, REST }

data class GuidedSessionState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val queue: List<GuidedExercise> = emptyList(),
    val currentIndex: Int = 0,
    val phase: GuidedPhase = GuidedPhase.WORK,
    val remainingSeconds: Int = 0,
    val remainingMillis: Long = remainingSeconds * 1000L,
    val phaseTotalSeconds: Int = 1,
    val elapsedWorkSeconds: Int = 0
) {
    val currentExercise: GuidedExercise?
        get() = queue.getOrNull(currentIndex)

    val nextExercise: GuidedExercise?
        get() = queue.getOrNull(currentIndex + 1)
}

data class HealthUiState(
    val isLoaded: Boolean = false,
    val selectedDate: LocalDate = LocalDate.now(),
    val weekOffset: Int = 0,
    val weekDates: List<LocalDate> = (6L downTo 0L).map { LocalDate.now().minusDays(it) },
    val dayWeights: List<WeightEntry> = emptyList(),
    val dayWorkouts: List<WorkoutEntry> = emptyList(),
    val dayMeals: List<MealEntry> = emptyList(),
    val dayWaterCups: Int = 0,
    val dayStatus: DailyStatus = DailyStatus(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)),
    val allWeights: List<WeightEntry> = emptyList(),
    val allDailyStatuses: List<DailyStatus> = emptyList(),
    val mealRecordDates: Set<String> = emptySet(),
    val allWorkouts: List<WorkoutEntry> = emptyList(),
    val recentMeals: List<MealEntry> = emptyList(),
    val favoriteFoods: List<FavoriteFood> = emptyList(),
    val reminders: List<ReminderItem> = HealthPresets.defaultReminders,
    val weeklySummaries: List<WeeklyDaySummary> = emptyList(),
    val loggedDates: Set<String> = emptySet(),
    val streakDays: Int = 0,
    val goals: UserGoals = UserGoals(),
    // Free stopwatch timer state
    val activeTimerPreset: PresetWorkout = HealthPresets.workouts.first(),
    val timerIsRunning: Boolean = false,
    val timerHasSession: Boolean = false,
    val timerElapsedSeconds: Int = 0,
    // Guided interval workout plan & session
    val guidedExercises: List<GuidedExercise> = HealthPresets.guidedExercises,
    val guidedSession: GuidedSessionState = GuidedSessionState(),
    val workoutPlans: List<WorkoutPlan> = emptyList(),
    val activeWorkoutPlanId: String? = null,
    val workoutEvent: Pair<Long, String>? = null,
    // In-app update state
    val updateState: UpdateState = UpdateState.Idle
) {
    val todayLogDate: LocalDate
        get() = effectiveLogDate(dayStartHour = goals.dayStartHour)

    val isTodaySelected: Boolean
        get() = selectedDate == todayLogDate

    val canGoNextWeek: Boolean
        get() = weekOffset < 0

    val weightUnit: WeightUnit
        get() = goals.weightUnit

    val latestWeightEntry: WeightEntry?
        get() = dayWeights.firstOrNull() ?: allWeights.lastOrNull { it.date <= selectedDate.toString() }

    val latestWeightKg: Float?
        get() = latestWeightEntry?.weightKg

    val totalCaloriesIn: Int
        get() = dayMeals.sumOf { it.calories }

    val totalCaloriesBurned: Int
        get() = dayWorkouts.sumOf { it.caloriesBurned }

    val netCalories: Int
        get() = totalCaloriesIn - totalCaloriesBurned

    val calorieRemaining: Int
        get() = (goals.dailyCalorieTarget - netCalories).coerceAtLeast(0)

    val calorieExceeded: Int
        get() = (netCalories - goals.dailyCalorieTarget).coerceAtLeast(0)

    val totalExerciseMinutes: Int
        get() = dayWorkouts.sumOf { it.durationMinutes }

    val totalLoggedDays: Int
        get() = loggedDates.size

    val waterGoalMet: Boolean
        get() = dayWaterCups >= goals.dailyWaterCupsTarget && goals.dailyWaterCupsTarget > 0

    val exerciseGoalMet: Boolean
        get() = totalExerciseMinutes >= goals.dailyExerciseMinutesTarget && goals.dailyExerciseMinutesTarget > 0

    val selectedGuidedCount: Int
        get() = guidedExercises.count { it.selected }

    val selectedGuidedTotalMinutes: Int
        get() {
            val picked = guidedExercises.filter { it.selected }
            if (picked.isEmpty()) return 0
            val totalSec = picked.sumOf { it.workSeconds + it.restSeconds } - picked.last().restSeconds
            return ((totalSec + 59) / 60).coerceAtLeast(1)
        }

    val activeWorkoutPlan: WorkoutPlan?
        get() = activeWorkoutPlanId?.let { id -> workoutPlans.firstOrNull { it.id == id } }

    val isActivePlanModified: Boolean
        get() {
            val plan = activeWorkoutPlan ?: return false
            val current = guidedExercises.filter { it.selected }
            if (current.size != plan.exercises.size) return true
            return current.zip(plan.exercises).any { (a, b) ->
                a.id != b.id || a.workSeconds != b.workSeconds || a.restSeconds != b.restSeconds
            }
        }

    val anyTimerRunning: Boolean
        get() = timerIsRunning || (guidedSession.isActive && !guidedSession.isPaused)

    val bmi: Float?
        get() = BodyMetrics.bmi(latestWeightKg, goals.heightCm)

    val ageYears: Int?
        get() = BodyMetrics.ageFromBirthYear(goals.birthYear)

    val bmr: Int?
        get() {
            val w = latestWeightKg ?: return null
            val age = ageYears ?: BodyMetrics.DEFAULT_ESTIMATE_AGE
            return BodyMetrics.bmrMifflinStJeor(w, goals.heightCm, goals.gender, age).toInt()
        }

    val tdee: Int?
        get() {
            val w = latestWeightKg ?: return null
            val age = ageYears ?: BodyMetrics.DEFAULT_ESTIMATE_AGE
            return BodyMetrics.tdee(w, goals.heightCm, goals.gender, age, goals.activityLevel).toInt()
        }

    val recommendedDailyCalories: Int?
        get() {
            val w = latestWeightKg ?: return null
            val age = ageYears ?: BodyMetrics.DEFAULT_ESTIMATE_AGE
            return BodyMetrics.recommendedCalories(
                currentWeightKg = w,
                targetWeightKg = goals.targetWeightKg,
                heightCm = goals.heightCm,
                gender = goals.gender,
                ageYears = age,
                activityLevel = goals.activityLevel
            )
        }
}

class HealthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HealthRepository(application)
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    // All screen queries and record writes are serialized; a request never restores a stale date.
    private val dataDispatcher = Dispatchers.IO.limitedParallelism(1)
    private data class Selection(val date: LocalDate, val weekOffset: Int)
    private val initialGoals = runCatching { repository.getGoals() }.getOrDefault(UserGoals())
    private val initialLogDate = effectiveLogDate(dayStartHour = initialGoals.dayStartHour)
    private val selection = AtomicReference(Selection(initialLogDate, 0))
    private var lastKnownToday = initialLogDate

    private val _uiState = MutableStateFlow(
        HealthUiState(
            selectedDate = initialLogDate,
            dayStatus = DailyStatus(initialLogDate.format(dateFormatter)),
            goals = initialGoals
        )
    )
    val uiState: StateFlow<HealthUiState> = _uiState.asStateFlow()

    private var lastDeleted: DeletedRecord? = null
    private val navPrefs = application.getSharedPreferences("qinglv_nav_prefs", android.content.Context.MODE_PRIVATE)
    private val workoutRuntime = WorkoutRuntime.get(application)

    init {
        val savedDate = navPrefs.getString("last_selected_date", null)
        val restoredDate = if (!initialGoals.returnToTodayOnOpen && savedDate != null) {
            runCatching { LocalDate.parse(savedDate) }.getOrNull()?.takeIf { !it.isAfter(initialLogDate) }
        } else null
        val startDate = restoredDate ?: initialLogDate
        val offset = if (restoredDate != null) {
            (ChronoUnit.DAYS.between(
                startOfWeek(initialLogDate, initialGoals.weekStartsOnMonday),
                startOfWeek(startDate, initialGoals.weekStartsOnMonday)
            ) / 7L).toInt().coerceAtMost(0)
        } else 0
        selection.set(Selection(startDate, offset))
        refresh(startDate, offset)
        observeWorkoutRuntime()
        reloadWorkoutPlansAndDraft()
        if (workoutRuntime.state.value != null) WorkoutTimerService.ensureStarted(application)
        workoutRuntime.retryPending()
        viewModelScope.launch(dataDispatcher) {
            ReminderManager.syncAll(getApplication(), repository.getReminders())
        }
    }

    private fun startOfWeek(date: LocalDate, weekStartsOnMonday: Boolean): LocalDate {
        val firstDay = if (weekStartsOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        return date.with(TemporalAdjusters.previousOrSame(firstDay))
    }

    fun selectDate(date: LocalDate) {
        val today = _uiState.value.todayLogDate
        val safeDate = if (date.isAfter(today)) today else date
        val weekStartsMonday = _uiState.value.goals.weekStartsOnMonday
        val currentStart = startOfWeek(today, weekStartsMonday)
        val selectedStart = startOfWeek(safeDate, weekStartsMonday)
        val newOffset = (ChronoUnit.DAYS.between(currentStart, selectedStart) / 7L).toInt().coerceAtMost(0)
        refresh(safeDate, newOffset)
    }

    fun previousWeek() {
        val current = selection.get()
        val newOffset = current.weekOffset - 1
        val newDate = current.date.minusDays(7)
        refresh(newDate, newOffset)
    }

    fun nextWeek() {
        val current = selection.get()
        if (current.weekOffset >= 0) return
        val newOffset = (current.weekOffset + 1).coerceAtMost(0)
        val today = _uiState.value.todayLogDate
        val candidate = current.date.plusDays(7)
        val newDate = if (candidate.isAfter(today)) today else candidate
        refresh(newDate, newOffset)
    }

    fun jumpToToday() {
        refresh(_uiState.value.todayLogDate, 0)
    }

    // Also reload after returning from widgets, or crossing midnight while backgrounded.
    fun refreshCurrentData() {
        val current = selection.get()
        val today = effectiveLogDate(dayStartHour = _uiState.value.goals.dayStartHour)
        val followToday = _uiState.value.goals.returnToTodayOnOpen &&
            current.weekOffset == 0 && current.date == lastKnownToday
        lastKnownToday = today
        if (followToday) refresh(today, 0) else refresh(current.date, current.weekOffset)
    }

    fun toggleWeightUnit() {
        val current = _uiState.value.goals
        val nextUnit = if (current.weightUnit == WeightUnit.KG) WeightUnit.JIN else WeightUnit.KG
        updateGoals(current.copy(weightUnit = nextUnit))
    }

    fun updateThemeMode(mode: ThemeMode) {
        updateGoals(_uiState.value.goals.copy(themeMode = mode))
    }

    fun updateWaterCupMl(cupMl: Int) {
        val safe = if (cupMl in WATER_CUP_OPTIONS) cupMl else 250
        updateGoals(_uiState.value.goals.copy(waterCupMl = safe))
    }

    fun updateWeekStartsMonday(weekStartsOnMonday: Boolean) {
        updateGoals(_uiState.value.goals.copy(weekStartsOnMonday = weekStartsOnMonday))
    }

    fun updateDefaultHomeTab(tab: HomeTabPreference) {
        updateGoals(_uiState.value.goals.copy(defaultHomeTab = tab))
    }

    fun updateDefaultMealMode(mode: MealDefaultMode) {
        updateGoals(_uiState.value.goals.copy(defaultMealMode = mode))
    }

    fun completeOnboarding(goals: UserGoals, initialWeightKg: Float?) {
        val today = effectiveLogDate(dayStartHour = goals.dayStartHour)
        val todayStr = today.format(dateFormatter)
        viewModelScope.launch(dataDispatcher) {
            repository.saveGoals(goals.copy(onboardingDone = true))
            if (initialWeightKg != null && initialWeightKg in 20f..300f) {
                repository.addWeight(todayStr, initialWeightKg, "初始体重记录")
            }
            selection.set(Selection(today, 0))
            refreshSync(today, 0)
        }
    }

    // --- Weight CRUD ---

    fun addWeight(weightKg: Float, note: String, date: LocalDate = _uiState.value.selectedDate) {
        val dateStr = date.format(dateFormatter)
        viewModelScope.launch(dataDispatcher) {
            repository.addWeight(dateStr, weightKg, note)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun updateWeight(id: Long, weightKg: Float, note: String) {
        viewModelScope.launch(dataDispatcher) {
            repository.updateWeight(id, weightKg, note)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun deleteWeightEntry(entry: WeightEntry, label: String) {
        lastDeleted = DeletedRecord.Weight(entry, label)
        viewModelScope.launch(dataDispatcher) {
            repository.deleteWeight(entry.id)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    // --- Workout CRUD ---

    fun addWorkout(
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        note: String = ""
    ) = addWorkoutForDate(_uiState.value.selectedDate, title, category, durationMinutes, caloriesBurned, note)

    fun addWorkoutForDate(date: LocalDate, title: String, category: WorkoutCategory,
                         durationMinutes: Int, caloriesBurned: Int, note: String = "") {
        val dateStr = date.format(dateFormatter)
        viewModelScope.launch(dataDispatcher) {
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
        viewModelScope.launch(dataDispatcher) {
            repository.updateWorkout(id, title, category, durationMinutes, caloriesBurned, note)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun deleteWorkoutEntry(entry: WorkoutEntry) {
        lastDeleted = DeletedRecord.Workout(entry, entry.title)
        viewModelScope.launch(dataDispatcher) {
            repository.deleteWorkout(entry.id)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    // --- Meal & Favorite CRUD ---

    fun addMeal(
        mealType: MealType,
        name: String,
        calories: Int,
        proteinG: Int = 0,
        carbsG: Int = 0,
        fatG: Int = 0
    ) = addMealForDate(_uiState.value.selectedDate, mealType, name, calories, proteinG, carbsG, fatG)

    fun addMealForDate(date: LocalDate, mealType: MealType, name: String, calories: Int,
                       proteinG: Int = 0, carbsG: Int = 0, fatG: Int = 0,
                       onResult: (Boolean) -> Unit = {}) {
        val dateStr = date.format(dateFormatter)
        viewModelScope.launch(dataDispatcher) {
            val ok = runCatching {
                repository.addMeal(dateStr, mealType, name, calories, proteinG, carbsG, fatG) > 0L
            }.getOrDefault(false)
            if (ok) runCatching { refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset) }
            withContext(Dispatchers.Main) { onResult(ok) }
        }
    }

    fun addMealCombo(combo: MealCombo, onResult: (Boolean) -> Unit = {}) =
        addMealComboForDate(_uiState.value.selectedDate, combo, onResult)

    fun addMealComboForDate(date: LocalDate, combo: MealCombo, onResult: (Boolean) -> Unit = {}) {
        val dateStr = date.format(dateFormatter)
        viewModelScope.launch(dataDispatcher) {
            val ok = repository.addMealCombo(dateStr, combo)
            if (ok) refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
            withContext(Dispatchers.Main) { onResult(ok) }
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
        viewModelScope.launch(dataDispatcher) {
            repository.updateMeal(id, mealType, name, calories, proteinG, carbsG, fatG)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun deleteMealEntry(entry: MealEntry) {
        lastDeleted = DeletedRecord.Meal(entry, entry.name)
        viewModelScope.launch(dataDispatcher) {
            repository.deleteMeal(entry.id)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun toggleFavoriteFood(food: FavoriteFood) {
        viewModelScope.launch(dataDispatcher) {
            repository.toggleFavoriteFood(food)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    // --- Daily Body & Wellness Status ---

    fun saveDailyStatus(
        bodyFatPercent: Float?,
        waistCm: Float?,
        sleepHours: Float?,
        moodTags: List<String>,
        note: String
    ) = saveDailyStatusForDate(_uiState.value.selectedDate, bodyFatPercent, waistCm, sleepHours, moodTags, note)

    fun saveDailyStatusForDate(date: LocalDate, bodyFatPercent: Float?, waistCm: Float?, sleepHours: Float?,
                               moodTags: List<String>, note: String) {
        val dateStr = date.format(dateFormatter)
        viewModelScope.launch(dataDispatcher) {
            repository.saveDailyStatus(
                DailyStatus(
                    date = dateStr,
                    bodyFatPercent = bodyFatPercent,
                    waistCm = waistCm,
                    sleepHours = sleepHours,
                    moodTags = moodTags,
                    note = note
                )
            )
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    // --- Undo Delete ---

    fun undoLastDelete() {
        val record = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch(dataDispatcher) {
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

    // --- Water & Goals ---

    fun adjustWater(delta: Int) = adjustWaterForDate(_uiState.value.selectedDate, delta)

    fun adjustWaterForDate(date: LocalDate, delta: Int) {
        val dateStr = date.format(dateFormatter)
        viewModelScope.launch(dataDispatcher) {
            repository.adjustWaterCups(dateStr, delta)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun updateGoals(goals: UserGoals) {
        workoutRuntime.hapticsEnabled = goals.hapticsEnabled
        viewModelScope.launch(dataDispatcher) {
            repository.saveGoals(goals)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun updateHapticsEnabled(enabled: Boolean) {
        workoutRuntime.hapticsEnabled = enabled
        val updated = _uiState.value.goals.copy(hapticsEnabled = enabled)
        _uiState.update { it.copy(goals = updated) }
        viewModelScope.launch(dataDispatcher) {
            repository.saveGoals(updated)
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    // --- Reminders ---

    fun updateReminder(item: ReminderItem) {
        viewModelScope.launch(dataDispatcher) {
            repository.saveReminder(item)
            if (item.enabled) {
                ReminderManager.schedule(getApplication(), item)
            } else {
                ReminderManager.cancel(getApplication(), item.id)
            }
            refreshSync(_uiState.value.selectedDate, _uiState.value.weekOffset)
        }
    }

    fun sendTestReminderNotification() {
        ReminderManager.showNotificationNow(
            context = getApplication(),
            id = "test_ping",
            title = "轻律提醒已生效",
            subtitle = "每天，好一点。到点会温柔提醒你打卡哦。"
        )
    }

    // --- Free Stopwatch Timer & Guided Interval Training ---

    private fun observeWorkoutRuntime() {
        viewModelScope.launch {
            workoutRuntime.state.collect { state ->
                _uiState.update { ui ->
                    when (state?.mode) {
                        WorkoutTimerMode.FREE -> ui.copy(
                            activeTimerPreset = state.preset,
                            timerHasSession = true,
                            timerIsRunning = state.running,
                            timerElapsedSeconds = (state.activeMs / 1000L).toInt(),
                            guidedSession = GuidedSessionState()
                        )
                        WorkoutTimerMode.GUIDED -> ui.copy(
                            timerHasSession = false,
                            timerIsRunning = false,
                            timerElapsedSeconds = 0,
                            guidedSession = GuidedSessionState(
                                isActive = true,
                                isPaused = !state.running,
                                queue = state.exercises,
                                currentIndex = state.index,
                                phase = if (state.isRest) GuidedPhase.REST else GuidedPhase.WORK,
                                remainingSeconds = state.remainingSeconds,
                                remainingMillis = state.phaseRemainingMs,
                                phaseTotalSeconds = state.phaseLengthSeconds,
                                elapsedWorkSeconds = (state.activeMs / 1000L).toInt()
                            )
                        )
                        null -> ui.copy(
                            timerHasSession = false,
                            timerIsRunning = false,
                            timerElapsedSeconds = 0,
                            guidedSession = GuidedSessionState()
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            workoutRuntime.event.collect { event ->
                if (event != null) {
                    _uiState.update { it.copy(workoutEvent = event) }
                    refreshCurrentData()
                }
            }
        }
    }

    fun selectTimerPreset(preset: PresetWorkout) {
        if (workoutRuntime.state.value != null) return
        _uiState.update { it.copy(activeTimerPreset = preset) }
    }

    fun toggleTimer() {
        val existing = workoutRuntime.state.value
        when {
            existing == null -> workoutRuntime.startFree(_uiState.value.activeTimerPreset)
            existing.mode == WorkoutTimerMode.FREE -> workoutRuntime.togglePause()
            else -> return
        }
        if (workoutRuntime.state.value != null) WorkoutTimerService.ensureStarted(getApplication())
    }

    fun finishTimerAndLog() {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.FREE) workoutRuntime.finish(log = true)
    }

    fun resetTimer() {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.FREE) workoutRuntime.finish(log = false)
    }

    fun toggleGuidedExercise(id: String) {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) return
        _uiState.update { state ->
            state.copy(guidedExercises = state.guidedExercises.map { ex ->
                if (ex.id == id) ex.copy(selected = !ex.selected) else ex
            })
        }
        persistGuidedDraft()
    }

    fun adjustGuidedExerciseDurations(id: String, workSeconds: Int, restSeconds: Int) {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) return
        _uiState.update { state ->
            state.copy(guidedExercises = state.guidedExercises.map { ex ->
                if (ex.id == id) ex.copy(workSeconds = workSeconds.coerceIn(15, 180),
                    restSeconds = restSeconds.coerceIn(5, 60)) else ex
            })
        }
        persistGuidedDraft()
    }

    fun setAllGuidedSelected(selected: Boolean, targetIds: Set<String>? = null) {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) return
        _uiState.update { state ->
            state.copy(guidedExercises = state.guidedExercises.map { ex ->
                if (targetIds == null || ex.id in targetIds) ex.copy(selected = selected) else ex
            })
        }
        persistGuidedDraft()
    }

    fun applyGuidedDurationToSelected(workSeconds: Int, restSeconds: Int, targetId: String? = null) {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) return
        val clampedWork = workSeconds.coerceIn(15, 180)
        val clampedRest = restSeconds.coerceIn(5, 60)
        _uiState.update { state ->
            state.copy(guidedExercises = state.guidedExercises.map { ex ->
                if (ex.selected || ex.id == targetId) {
                    ex.copy(workSeconds = clampedWork, restSeconds = clampedRest)
                } else ex
            })
        }
        persistGuidedDraft()
    }

    fun addCustomGuidedExercise(
        title: String,
        posture: String,
        category: WorkoutCategory,
        workSeconds: Int,
        restSeconds: Int
    ): Boolean {
        val trimmedTitle = title.trim().take(40)
        if (trimmedTitle.isBlank() || workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) return false
        val currentCustomCount = _uiState.value.guidedExercises.count { it.isCustom }
        if (currentCustomCount >= 50) return false
        val exercise = GuidedExercise(
            id = "${GuidedExercise.CUSTOM_ID_PREFIX}${java.util.UUID.randomUUID().toString().take(8)}",
            title = trimmedTitle,
            posture = posture.trim().take(120).ifBlank { "自定义动作 · 注意呼吸与发力节奏" },
            category = category,
            workSeconds = workSeconds.coerceIn(15, 180),
            restSeconds = restSeconds.coerceIn(5, 60),
            selected = true
        )
        _uiState.update { state ->
            state.copy(guidedExercises = listOf(exercise) + state.guidedExercises)
        }
        persistGuidedCatalogAndDraft()
        return true
    }

    fun updateCustomGuidedExercise(
        id: String,
        title: String,
        posture: String,
        category: WorkoutCategory,
        workSeconds: Int,
        restSeconds: Int
    ): Boolean {
        val trimmedTitle = title.trim().take(40)
        if (!id.startsWith(GuidedExercise.CUSTOM_ID_PREFIX) || trimmedTitle.isBlank() ||
            workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) return false
        _uiState.update { state ->
            state.copy(guidedExercises = state.guidedExercises.map { ex ->
                if (ex.id == id) ex.copy(
                    title = trimmedTitle,
                    posture = posture.trim().take(120).ifBlank { "自定义动作 · 注意呼吸与发力节奏" },
                    category = category,
                    workSeconds = workSeconds.coerceIn(15, 180),
                    restSeconds = restSeconds.coerceIn(5, 60)
                ) else ex
            })
        }
        persistGuidedCatalogAndDraft()
        return true
    }

    fun deleteCustomGuidedExercise(id: String) {
        if (!id.startsWith(GuidedExercise.CUSTOM_ID_PREFIX) ||
            workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) return
        _uiState.update { state ->
            state.copy(guidedExercises = state.guidedExercises.filterNot { it.id == id })
        }
        persistGuidedCatalogAndDraft()
    }

    private fun persistGuidedDraft() {
        val snap = _uiState.value
        val exercises = snap.guidedExercises
        val planId = snap.activeWorkoutPlanId
        viewModelScope.launch(dataDispatcher) {
            repository.saveGuidedDraft(exercises, planId)
        }
    }

    private fun persistGuidedCatalogAndDraft() {
        val snap = _uiState.value
        val exercises = snap.guidedExercises
        val planId = snap.activeWorkoutPlanId
        viewModelScope.launch(dataDispatcher) {
            repository.saveCustomGuidedExercises(exercises)
            repository.saveGuidedDraft(exercises, planId)
        }
    }

    fun startGuidedSession(onCompleted: (String) -> Unit) {
        if (workoutRuntime.state.value != null) {
            onCompleted("请先结束当前运动计时")
            return
        }
        workoutRuntime.startGuided(_uiState.value.guidedExercises.filter { it.selected })
        if (workoutRuntime.state.value != null) WorkoutTimerService.ensureStarted(getApplication())
    }

    fun togglePauseGuided(onCompleted: (String) -> Unit) {
        if (workoutRuntime.state.value?.mode != WorkoutTimerMode.GUIDED) return
        workoutRuntime.togglePause()
        if (workoutRuntime.state.value != null) WorkoutTimerService.ensureStarted(getApplication())
    }

    fun skipGuidedPhase(onCompleted: (String) -> Unit) {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) workoutRuntime.skip()
    }

    fun stopGuidedSession(logIfProgressed: Boolean, onCompleted: (String) -> Unit) {
        if (workoutRuntime.state.value?.mode == WorkoutTimerMode.GUIDED) workoutRuntime.finish(logIfProgressed)
    }

    // --- Saved workout plans ---

    private fun reloadWorkoutPlansAndDraft() {
        viewModelScope.launch(dataDispatcher) {
            val plans = repository.getWorkoutPlansJson()?.let { runCatching { WorkoutPlanCodec.decode(it) }.getOrNull() }.orEmpty()
            val customExercises = repository.getCustomGuidedExercises()
            val catalog = customExercises + HealthPresets.guidedExercises
            val draft = repository.getGuidedDraft()
            val restoredExercises = if (draft != null) {
                val catalogMap = catalog.associateBy { it.id }
                val draftIds = draft.exercises.mapTo(HashSet()) { it.id }
                draft.exercises.mapNotNull { saved ->
                    catalogMap[saved.id]?.copy(
                        workSeconds = saved.workSeconds.coerceIn(15, 180),
                        restSeconds = saved.restSeconds.coerceIn(5, 60),
                        selected = saved.selected
                    )
                } + catalog.filterNot { it.id in draftIds }
            } else catalog
            val validPlanId = draft?.activePlanId?.takeIf { id -> plans.any { it.id == id } }
            _uiState.update { state ->
                state.copy(
                    workoutPlans = plans,
                    guidedExercises = restoredExercises,
                    activeWorkoutPlanId = validPlanId
                )
            }
        }
    }

    fun reloadWorkoutPlans() {
        viewModelScope.launch(dataDispatcher) {
            val plans = repository.getWorkoutPlansJson()?.let { runCatching { WorkoutPlanCodec.decode(it) }.getOrNull() }.orEmpty()
            _uiState.update { state ->
                val validPlanId = state.activeWorkoutPlanId?.takeIf { id -> plans.any { it.id == id } }
                state.copy(workoutPlans = plans, activeWorkoutPlanId = validPlanId)
            }
        }
    }

    fun saveWorkoutPlan(name: String, updatePlanId: String? = null) {
        val trimmed = name.trim().take(80)
        val exercises = _uiState.value.guidedExercises.filter { it.selected }
        if (trimmed.isBlank() || exercises.isEmpty() || workoutRuntime.state.value != null) return
        viewModelScope.launch(dataDispatcher) {
            val plans = repository.getWorkoutPlansJson()?.let { runCatching { WorkoutPlanCodec.decode(it) }.getOrNull() }.orEmpty()
            val existing = if (updatePlanId != null) {
                plans.firstOrNull { it.id == updatePlanId }
            } else {
                plans.firstOrNull { it.name == trimmed }
            }
            val newPlan = if (existing == null) WorkoutPlan(name = trimmed, exercises = exercises)
                else existing.copy(name = trimmed, exercises = exercises)
            val next = plans.filterNot { it.id == newPlan.id } + newPlan
            if (next.size <= 50 && repository.saveWorkoutPlansJson(WorkoutPlanCodec.encode(next))) {
                repository.saveGuidedDraft(_uiState.value.guidedExercises, newPlan.id)
                _uiState.update { it.copy(workoutPlans = next, activeWorkoutPlanId = newPlan.id) }
            }
        }
    }

    fun loadWorkoutPlan(plan: WorkoutPlan) {
        if (workoutRuntime.state.value != null) return
        _uiState.update { state ->
            val planIds = plan.exercises.map { it.id }.toSet()
            val customExtras = state.guidedExercises.filter { it.isCustom && it.id !in planIds }
                .map { it.copy(selected = false) }
            val presetExtras = HealthPresets.guidedExercises.filterNot { it.id in planIds }
                .map { it.copy(selected = false) }
            val merged = plan.exercises.map { it.copy(selected = true) } + customExtras + presetExtras
            state.copy(guidedExercises = merged, activeWorkoutPlanId = plan.id)
        }
        persistGuidedDraft()
    }

    fun applyAiGuidedPlan(
        items: List<com.qinglv.health.data.AiGuidedExerciseItem>,
        savePlanName: String? = null
    ) {
        if (workoutRuntime.state.value != null || items.isEmpty()) return
        val currentState = _uiState.value
        val catalogById = (currentState.guidedExercises + HealthPresets.guidedExercises).associateBy { it.id }
        val selectedList = items.mapNotNull { item ->
            catalogById[item.id]?.copy(
                workSeconds = item.workSeconds.coerceIn(15, 180),
                restSeconds = item.restSeconds.coerceIn(5, 60),
                selected = true
            )
        }
        if (selectedList.isEmpty()) return
        val selectedIds = selectedList.mapTo(HashSet()) { it.id }
        val customExtras = currentState.guidedExercises.filter { it.isCustom && it.id !in selectedIds }
            .map { it.copy(selected = false) }
        val presetExtras = HealthPresets.guidedExercises.filterNot { it.id in selectedIds }
            .map { it.copy(selected = false) }
        val merged = selectedList + customExtras + presetExtras
        _uiState.update { state ->
            state.copy(guidedExercises = merged, activeWorkoutPlanId = null)
        }
        if (!savePlanName.isNullOrBlank()) {
            saveWorkoutPlan(savePlanName, null)
        } else {
            persistGuidedDraft()
        }
    }

    fun deleteWorkoutPlan(id: String) {
        viewModelScope.launch(dataDispatcher) {
            val plans = repository.getWorkoutPlansJson()?.let { runCatching { WorkoutPlanCodec.decode(it) }.getOrNull() }.orEmpty()
            val next = plans.filterNot { it.id == id }
            if (repository.saveWorkoutPlansJson(WorkoutPlanCodec.encode(next))) {
                val clearedActive = _uiState.value.activeWorkoutPlanId == id
                if (clearedActive) {
                    repository.saveGuidedDraft(_uiState.value.guidedExercises, null)
                }
                _uiState.update { state ->
                    state.copy(
                        workoutPlans = next,
                        activeWorkoutPlanId = if (clearedActive) null else state.activeWorkoutPlanId
                    )
                }
            }
        }
    }

    // --- Backup / Restore ---

    suspend fun exportBackupJson(): String = withContext(dataDispatcher) {
        repository.exportBackupJson()
    }

    suspend fun previewBackupJson(jsonString: String) = withContext(dataDispatcher) {
        repository.previewBackupJson(jsonString)
    }

    suspend fun readPreRestoreBackupJson(): String? = withContext(dataDispatcher) {
        repository.readPreRestoreBackupJson()
    }

    fun importBackupJson(jsonString: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(dataDispatcher) {
            val ok = repository.importBackupJson(jsonString)
            if (ok) {
                val today = effectiveLogDate(dayStartHour = repository.getGoals().dayStartHour)
                selection.set(Selection(today, 0))
                refreshSync(today, 0)
                reloadWorkoutPlans()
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
        selection.set(Selection(date, weekOffset))
        navPrefs.edit().putString("last_selected_date", date.toString()).apply()
        viewModelScope.launch(dataDispatcher) {
            refreshSync(date, weekOffset)
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun refreshSync(date: LocalDate, weekOffset: Int) {
        val target = selection.get()
        val dateStr = target.date.format(dateFormatter)
        val goals = repository.getGoals()
        val today = effectiveLogDate(dayStartHour = goals.dayStartHour)
        val weekStart = startOfWeek(today, goals.weekStartsOnMonday)
            .plusDays(target.weekOffset.toLong() * 7L)
        val weekDates = (0L..6L).map { weekStart.plusDays(it) }
        val loggedDates = repository.getLoggedDates()
        val streak = calculateStreak(loggedDates, today)
        val reminders = repository.getReminders()
        val dayWeights = repository.getWeightsByDate(dateStr)
        val dayWorkouts = repository.getWorkoutsByDate(dateStr)
        val dayMeals = repository.getMealsByDate(dateStr)
        val dayWaterCups = repository.getWaterCups(dateStr)
        val dayStatus = repository.getDailyStatus(dateStr)
        val allWeights = repository.getAllWeights()
        val allWorkouts = repository.getAllWorkouts()
        val allDailyStatuses = repository.getAllDailyStatuses()
        val mealRecordDates = repository.getMealRecordDates()
        val recentMeals = repository.getRecentMeals(8)
        val favoriteFoods = repository.getFavoriteFoods()
        val weeklySummaries = repository.getWeeklySummaries(today)
        workoutRuntime.hapticsEnabled = goals.hapticsEnabled
        workoutRuntime.soundEnabled = goals.guidedSoundEnabled
        workoutRuntime.guidedValidMs = goals.guidedValidSeconds * 1000L
        workoutRuntime.autoSaveGuided = goals.autoSaveGuided
        workoutRuntime.dayStartHour = goals.dayStartHour

        _uiState.update { live ->
            if (selection.get() != target) live else live.copy(
                isLoaded = true, selectedDate = target.date, weekOffset = target.weekOffset,
                weekDates = weekDates, dayWeights = dayWeights, dayWorkouts = dayWorkouts,
                dayMeals = dayMeals, dayWaterCups = dayWaterCups, dayStatus = dayStatus,
                allWeights = allWeights, allWorkouts = allWorkouts, allDailyStatuses = allDailyStatuses, mealRecordDates = mealRecordDates,
                recentMeals = recentMeals, favoriteFoods = favoriteFoods, reminders = reminders,
                weeklySummaries = weeklySummaries, loggedDates = loggedDates, streakDays = streak, goals = goals
            )
        }
        runCatching { QingLvWidgetProvider.refreshAll(getApplication()) }
    }

    private fun calculateStreak(loggedDates: Set<String>, today: LocalDate): Int {
        if (loggedDates.isEmpty()) return 0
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
