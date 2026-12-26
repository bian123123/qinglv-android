package com.qinglv.health.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.AppUpdateInfo
import com.qinglv.health.data.AppUpdater
import com.qinglv.health.data.DailyStatus
import com.qinglv.health.data.FavoriteFood
import com.qinglv.health.data.GuidedExercise
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.HealthRepository
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.PresetWorkout
import com.qinglv.health.data.ReminderItem
import com.qinglv.health.data.ReminderManager
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.UserGoals
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.data.WeeklyDaySummary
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

enum class GuidedPhase { WORK, REST }

data class GuidedSessionState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val queue: List<GuidedExercise> = emptyList(),
    val currentIndex: Int = 0,
    val phase: GuidedPhase = GuidedPhase.WORK,
    val remainingSeconds: Int = 0,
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
    val timerElapsedSeconds: Int = 0,
    // Guided interval workout plan & session
    val guidedExercises: List<GuidedExercise> = HealthPresets.guidedExercises,
    val guidedSession: GuidedSessionState = GuidedSessionState(),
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

    val netCalories: Int
        get() = totalCaloriesIn - totalCaloriesBurned

    val calorieRemaining: Int
        get() = (goals.dailyCalorieTarget - netCalories).coerceAtLeast(0)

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

    val anyTimerRunning: Boolean
        get() = timerIsRunning || (guidedSession.isActive && !guidedSession.isPaused)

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

    // Timestamp-based stopwatch timer
    private var timerAccumulatedMs: Long = 0L
    private var timerStartedAtMs: Long? = null
    private var timerJob: Job? = null

    // Guided interval countdown job
    private var guidedJob: Job? = null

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

    fun updateThemeMode(mode: ThemeMode) {
        updateGoals(_uiState.value.goals.copy(themeMode = mode))
    }

    fun completeOnboarding(goals: UserGoals, initialWeightKg: Float?) {
        val todayStr = LocalDate.now().format(dateFormatter)
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveGoals(goals.copy(onboardingDone = true))
            if (initialWeightKg != null && initialWeightKg in 20f..300f) {
                repository.addWeight(todayStr, initialWeightKg, "初始体重记录")
            }
            refreshSync(LocalDate.now(), 0)
        }
    }

    // --- Weight CRUD ---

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

    // --- Workout CRUD ---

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

    // --- Meal & Favorite CRUD ---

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

    fun toggleFavoriteFood(food: FavoriteFood) {
        viewModelScope.launch(Dispatchers.IO) {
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
    ) {
        val dateStr = _uiState.value.selectedDate.format(dateFormatter)
        viewModelScope.launch(Dispatchers.IO) {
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

    // --- Water & Goals ---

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

    // --- Reminders ---

    fun updateReminder(item: ReminderItem) {
        viewModelScope.launch(Dispatchers.IO) {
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

    // --- Free Stopwatch Timer ---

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
            addWorkout(preset.title, preset.category, mins, kcal, "自由计时完成")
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

    // --- Guided Interval Training Plan ---

    fun toggleGuidedExercise(id: String) {
        _uiState.update { state ->
            state.copy(
                guidedExercises = state.guidedExercises.map { ex ->
                    if (ex.id == id) ex.copy(selected = !ex.selected) else ex
                }
            )
        }
    }

    fun adjustGuidedExerciseDurations(id: String, workSeconds: Int, restSeconds: Int) {
        _uiState.update { state ->
            state.copy(
                guidedExercises = state.guidedExercises.map { ex ->
                    if (ex.id == id) ex.copy(
                        workSeconds = workSeconds.coerceIn(15, 180),
                        restSeconds = restSeconds.coerceIn(5, 60)
                    ) else ex
                }
            )
        }
    }

    fun startGuidedSession(onCompleted: (String) -> Unit) {
        val queue = _uiState.value.guidedExercises.filter { it.selected }
        if (queue.isEmpty()) return
        guidedJob?.cancel()
        val first = queue.first()
        _uiState.update {
            it.copy(
                guidedSession = GuidedSessionState(
                    isActive = true,
                    isPaused = false,
                    queue = queue,
                    currentIndex = 0,
                    phase = GuidedPhase.WORK,
                    remainingSeconds = first.workSeconds,
                    phaseTotalSeconds = first.workSeconds,
                    elapsedWorkSeconds = 0
                )
            )
        }
        cueTransition(strong = false)
        launchGuidedLoop(onCompleted)
    }

    fun togglePauseGuided(onCompleted: (String) -> Unit) {
        val session = _uiState.value.guidedSession
        if (!session.isActive) return
        if (session.isPaused) {
            _uiState.update { it.copy(guidedSession = session.copy(isPaused = false)) }
            launchGuidedLoop(onCompleted)
        } else {
            guidedJob?.cancel()
            _uiState.update { it.copy(guidedSession = session.copy(isPaused = true)) }
        }
    }

    fun skipGuidedPhase(onCompleted: (String) -> Unit) {
        val session = _uiState.value.guidedSession
        if (!session.isActive) return
        advanceGuidedStep(onCompleted)
    }

    fun stopGuidedSession(logIfProgressed: Boolean, onCompleted: (String) -> Unit) {
        guidedJob?.cancel()
        val session = _uiState.value.guidedSession
        _uiState.update { it.copy(guidedSession = GuidedSessionState()) }
        if (logIfProgressed && session.elapsedWorkSeconds >= 15) {
            val mins = ((session.elapsedWorkSeconds + 59) / 60).coerceAtLeast(1)
            val kcal = (mins * 5).coerceAtLeast(10)
            addWorkout("轻律跟练计划", WorkoutCategory.STRETCH, mins, kcal, "完成 ${session.currentIndex + 1} 个动作")
            onCompleted("已记录跟练计划 ${mins} 分钟")
        }
    }

    private fun launchGuidedLoop(onCompleted: (String) -> Unit) {
        guidedJob?.cancel()
        guidedJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _uiState.value.guidedSession
                if (!s.isActive || s.isPaused) break
                val nextRemaining = s.remainingSeconds - 1
                val nextElapsedWork = if (s.phase == GuidedPhase.WORK) s.elapsedWorkSeconds + 1 else s.elapsedWorkSeconds
                if (nextRemaining > 0) {
                    if (nextRemaining <= 3) cueTick()
                    _uiState.update {
                        it.copy(
                            guidedSession = s.copy(
                                remainingSeconds = nextRemaining,
                                elapsedWorkSeconds = nextElapsedWork
                            )
                        )
                    }
                } else {
                    _uiState.update { it.copy(guidedSession = s.copy(elapsedWorkSeconds = nextElapsedWork)) }
                    advanceGuidedStep(onCompleted)
                }
            }
        }
    }

    private fun advanceGuidedStep(onCompleted: (String) -> Unit) {
        val s = _uiState.value.guidedSession
        val currentEx = s.currentExercise ?: return
        if (s.phase == GuidedPhase.WORK) {
            if (s.currentIndex >= s.queue.lastIndex) {
                // Finished all exercises!
                guidedJob?.cancel()
                cueTransition(strong = true)
                val mins = ((s.elapsedWorkSeconds + 59) / 60).coerceAtLeast(1)
                val kcal = (mins * 6).coerceAtLeast(15)
                _uiState.update { it.copy(guidedSession = GuidedSessionState()) }
                addWorkout(
                    title = "轻律跟练计划 (${s.queue.size}动作)",
                    category = currentEx.category,
                    durationMinutes = mins,
                    caloriesBurned = kcal,
                    note = "完整跟练打卡"
                )
                onCompleted("太棒了！跟练计划已完成并自动记录")
            } else {
                // Enter REST phase
                cueTransition(strong = false)
                _uiState.update {
                    it.copy(
                        guidedSession = s.copy(
                            phase = GuidedPhase.REST,
                            remainingSeconds = currentEx.restSeconds,
                            phaseTotalSeconds = currentEx.restSeconds
                        )
                    )
                }
            }
        } else {
            // Move to next exercise WORK phase
            val nextIdx = s.currentIndex + 1
            val nextEx = s.queue.getOrNull(nextIdx) ?: return
            cueTransition(strong = false)
            _uiState.update {
                it.copy(
                    guidedSession = s.copy(
                        currentIndex = nextIdx,
                        phase = GuidedPhase.WORK,
                        remainingSeconds = nextEx.workSeconds,
                        phaseTotalSeconds = nextEx.workSeconds
                    )
                )
            }
        }
    }

    private fun cueTick() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
            viewModelScope.launch {
                delay(120)
                runCatching { tg.release() }
            }
        }
    }

    private fun cueTransition(strong: Boolean) {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65)
            tg.startTone(
                if (strong) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2,
                if (strong) 260 else 150
            )
            viewModelScope.launch {
                delay(350)
                runCatching { tg.release() }
            }
        }
        runCatching {
            val app = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (app.getSystemService(VibratorManager::class.java))?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
            vibrator?.vibrate(
                VibrationEffect.createOneShot(
                    if (strong) 180L else 70L,
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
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
        val reminders = repository.getReminders()
        val current = _uiState.value

        _uiState.value = current.copy(
            isLoaded = true,
            selectedDate = date,
            weekOffset = weekOffset,
            weekDates = weekDates,
            dayWeights = repository.getWeightsByDate(dateStr),
            dayWorkouts = repository.getWorkoutsByDate(dateStr),
            dayMeals = repository.getMealsByDate(dateStr),
            dayWaterCups = repository.getWaterCups(dateStr),
            dayStatus = repository.getDailyStatus(dateStr),
            allWeights = repository.getAllWeights(),
            allWorkouts = repository.getAllWorkouts(),
            recentMeals = repository.getRecentMeals(8),
            favoriteFoods = repository.getFavoriteFoods(),
            reminders = reminders,
            weeklySummaries = repository.getWeeklySummaries(LocalDate.now()),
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
