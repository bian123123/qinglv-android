package com.qinglv.health.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.qinglv.health.MainActivity
import com.qinglv.health.R
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One process-wide runtime shared by the foreground service and ViewModel.
 * All transitions run on the main thread; database writes run off the main thread.
 */
internal class WorkoutRuntime private constructor(context: Context) {
    private val app = context.applicationContext
    private val store = WorkoutStateStore(app)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val stateFlow = MutableStateFlow(store.load())
    val state: StateFlow<WorkoutTimerState?> = stateFlow.asStateFlow()
    private val eventFlow = MutableStateFlow<Pair<Long, String>?>(null)
    val event: StateFlow<Pair<Long, String>?> = eventFlow.asStateFlow()
    private var pending = store.pending()
    private var writeJob: Job? = null
    private var lastCheckpoint = SystemClock.elapsedRealtime()
    private var ticker: Job? = null
    private var cueSecond = -1
    @Volatile var hapticsEnabled: Boolean = true
    @Volatile var soundEnabled: Boolean = true
    @Volatile var guidedValidMs: Long = 15_000L
    @Volatile var autoSaveGuided: Boolean = true
    @Volatile var dayStartHour: Int = 0

    init {
        if (stateFlow.value?.completed == true && pending == null) finish(log = true)
        else if (stateFlow.value?.running == true) startTicking()
        if (pending != null) flushPending()
    }

    fun startFree(preset: PresetWorkout) {
        if (!canStart()) return
        set(WorkoutTimerState(
            mode = WorkoutTimerMode.FREE, preset = preset,
            phaseAnchorMs = SystemClock.elapsedRealtime(),
            sessionDate = effectiveLogDate(dayStartHour = dayStartHour).toString(),
            createdAt = System.currentTimeMillis(), bootCount = store.bootCount()
        ))
        startTicking()
    }

    fun startGuided(exercises: List<GuidedExercise>) {
        if (exercises.isEmpty() || !canStart()) return
        set(WorkoutTimerState(
            mode = WorkoutTimerMode.GUIDED, preset = HealthPresets.workouts.first(),
            exercises = exercises.toList(), phaseRemainingMs = exercises.first().workSeconds * 1000L,
            phaseAnchorMs = SystemClock.elapsedRealtime(),
            sessionDate = effectiveLogDate(dayStartHour = dayStartHour).toString(),
            createdAt = System.currentTimeMillis(), bootCount = store.bootCount()
        ))
        cue(strong = false)
        startTicking()
    }

    private fun canStart(): Boolean {
        if (stateFlow.value != null) {
            message("请先结束当前运动计时")
            return false
        }
        if (pending != null) {
            flushPending()
            message("正在保存上一项运动，请稍后重试")
            return false
        }
        return true
    }

    fun togglePause() {
        val current = stateFlow.value ?: return
        val now = SystemClock.elapsedRealtime()
        val s = WorkoutClock.advance(current, now)
        if (s.completed) {
            set(s)
            finish(log = true)
            return
        }
        val next = s.copy(running = !s.running, phaseAnchorMs = now, bootCount = store.bootCount())
        set(next)
        if (next.running) startTicking() else { ticker?.cancel(); ticker = null }
    }

    fun skip() {
        val current = stateFlow.value ?: return
        if (current.mode != WorkoutTimerMode.GUIDED) return
        val s = WorkoutClock.skip(current, SystemClock.elapsedRealtime())
        set(s)
        if (s.completed) finish(log = true) else cue(strong = false)
    }

    fun finish(log: Boolean) {
        val current = stateFlow.value ?: return
        val s = WorkoutClock.advance(current, SystemClock.elapsedRealtime())
        val autoSaveDisabled = s.mode == WorkoutTimerMode.GUIDED && !autoSaveGuided
        val threshold = if (s.mode == WorkoutTimerMode.GUIDED && !s.completed) guidedValidMs else 1_000L
        val shouldLog = log && !autoSaveDisabled
        if (shouldLog && s.activeMs >= threshold) {
            val mins = ((s.activeMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
            val free = s.mode == WorkoutTimerMode.FREE
            val category = if (free) s.preset.category else s.exercises.indices.maxByOrNull { s.exerciseWorkMs.getOrElse(it) { 0L } }
                ?.let { s.exercises[it].category } ?: WorkoutCategory.STRETCH
            val actionDetails = if (free) "" else s.exercises.mapIndexedNotNull { i, ex ->
                val seconds = s.exerciseWorkMs.getOrElse(i) { 0L } / 1000
                if (seconds > 0) "${ex.title} ${seconds}秒" else null
            }.joinToString("、")
            val estimatedCalories = if (free) ((s.activeMs / 60_000.0) * category.kcalPerMin).toInt()
                else s.exercises.mapIndexed { i, ex -> s.exerciseWorkMs.getOrElse(i) { 0L } / 60_000.0 * ex.category.kcalPerMin }.sum().toInt()
            val item = PendingWorkout(
                sessionDate = s.sessionDate,
                title = if (free) s.preset.title else "轻律跟练计划",
                category = category,
                minutes = mins,
                calories = estimatedCalories.coerceAtLeast(0),
                note = if (free) "自由计时完成" else (
                    if (s.completed) "跟练计划结束" else "跟练打卡 · 提前结束"
                ) + actionDetails.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                createdAt = s.createdAt
            )
            try {
                store.markFinished(item)
                pending = item
            } catch (_: Exception) {
                set(s.copy(running = false, completed = false))
                message("无法保存计时，请检查存储空间后重试")
                return
            }
            stateFlow.value = null
            ticker?.cancel(); ticker = null
            flushPending()
            if (s.completed) cue(strong = true)
        } else {
            set(null)
            ticker?.cancel(); ticker = null
            if (shouldLog) message("有效运动时间过短，未自动记录")
        }
    }

    private fun set(s: WorkoutTimerState?) {
        store.save(s)
        lastCheckpoint = SystemClock.elapsedRealtime()
        stateFlow.value = s
        cueSecond = -1
    }

    private fun startTicking() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                val old = stateFlow.value ?: break
                if (!old.running) break
                val now = SystemClock.elapsedRealtime()
                val next = WorkoutClock.advance(old, now)
                stateFlow.value = next
                val transition = old.index != next.index || old.isRest != next.isRest
                if (transition || now - lastCheckpoint >= 5_000L) {
                    store.save(next)
                    lastCheckpoint = now
                }
                if (next.completed) {
                    finish(log = true)
                    break
                }
                if (transition) { cue(strong = false); cueSecond = -1 }
                if (next.mode == WorkoutTimerMode.GUIDED &&
                    next.remainingSeconds in 1..3 && cueSecond != next.remainingSeconds) {
                    cueSecond = next.remainingSeconds
                    tone(ToneGenerator.TONE_PROP_BEEP, 90, 45)
                }
                delay(500L)
            }
        }
    }

    private fun flushPending() {
        val item = pending ?: return
        if (writeJob?.isActive == true) return
        writeJob = scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    HealthRepository(app).addTimedWorkoutOnce(
                        item.sessionDate, item.title, item.category, item.minutes,
                        item.calories, item.note, item.createdAt
                    )
                    store.clearPending()
                }.isSuccess
            }
            if (ok) {
                pending = null
                message("已记录 ${item.title} · ${item.minutes} 分钟")
            } else message("运动记录暂未保存，下次打开轻律会自动重试")
        }
    }

    fun retryPending() { flushPending() }

    private var eventId = System.nanoTime()
    private fun message(text: String) { eventFlow.value = ++eventId to text }

    private fun tone(type: Int, duration: Int, volume: Int) {
        if (!soundEnabled) return
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
            tg.startTone(type, duration)
            scope.launch { delay(duration + 100L); runCatching { tg.release() } }
        }
    }

    private fun cue(strong: Boolean) {
        tone(if (strong) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2,
            if (strong) 260 else 150, 65)
        if (!hapticsEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(
                if (strong) 180L else 70L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    companion object {
        @Volatile private var instance: WorkoutRuntime? = null
        fun get(context: Context): WorkoutRuntime = instance ?: synchronized(this) {
            instance ?: WorkoutRuntime(context).also { instance = it }
        }
    }
}

/** User-started foreground timer for background/lock-screen controls. */
class WorkoutTimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var runtime: WorkoutRuntime
    private var observer: Job? = null
    private var lastNotificationKey = ""
    private var wakeLock: PowerManager.WakeLock? = null
    private val nm get() = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    override fun onCreate() {
        super.onCreate()
        runtime = WorkoutRuntime.get(this)
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL, "运动计时", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "轻律运动计时与锁屏控制"; setShowBadge(false) })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initial = runtime.state.value
        startForeground(NOTIFICATION_ID, notification(initial))
        when (intent?.action) {
            ACTION_PAUSE -> runtime.togglePause()
            ACTION_SKIP -> runtime.skip()
            ACTION_FINISH -> runtime.finish(log = true)
        }
        observer?.cancel()
        observer = scope.launch {
            runtime.state.collect { state ->
                updateWakeLock(state)
                if (state == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    val key = "${state.mode}:${state.running}:${state.index}:${state.isRest}:${state.activeMs / 1000}:${state.remainingSeconds}"
                    if (key != lastNotificationKey) {
                        lastNotificationKey = key
                        nm.notify(NOTIFICATION_ID, notification(state))
                    }
                }
            }
        }
        return if (runtime.state.value == null) START_NOT_STICKY else START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        wakeLock?.let { if (it.isHeld) it.release() }
        scope.cancel()
        super.onDestroy()
    }

    private fun updateWakeLock(state: WorkoutTimerState?) {
        val needed = state?.mode == WorkoutTimerMode.GUIDED && state.running
        if (needed) {
            runCatching {
                val lock = wakeLock ?: (getSystemService(Context.POWER_SERVICE) as PowerManager)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "QingLv:guidedTimer")
                    .apply { setReferenceCounted(false) }.also { wakeLock = it }
                // At most four hours: the largest allowed plan (50 × 4 min) fits in this bound.
                if (!lock.isHeld) lock.acquire(4 * 60 * 60 * 1000L)
            }
        } else wakeLock?.let { if (it.isHeld) it.release() }
    }

    private fun notification(s: WorkoutTimerState?): Notification {
        val open = PendingIntent.getActivity(this, 90, Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_workout_timer)
            .setContentTitle("轻律 · 运动计时")
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setOngoing(s != null)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (s == null) return builder.setContentText("正在保存运动记录").build()
        val text = if (s.mode == WorkoutTimerMode.FREE) s.preset.title + " · " + display(s.activeMs / 1000)
        else (if (s.isRest) "休息" else s.exercises.getOrNull(s.index)?.title.orEmpty()) + " · " + display(s.remainingSeconds.toLong())
        builder.setContentText(text + if (s.running) "" else " · 已暂停")
        builder.addAction(0, if (s.running) "暂停" else "继续", action(ACTION_PAUSE, 91))
        if (s.mode == WorkoutTimerMode.GUIDED) builder.addAction(0, "下一步", action(ACTION_SKIP, 92))
        builder.addAction(0, "结束并记录", action(ACTION_FINISH, 93))
        return builder.build()
    }

    private fun action(action: String, code: Int) = PendingIntent.getService(this, code,
        Intent(this, WorkoutTimerService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun display(seconds: Long): String = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)

    companion object {
        private const val CHANNEL = "qinglv_workout_timer"
        private const val NOTIFICATION_ID = 7481
        private const val ACTION_PAUSE = "com.qinglv.health.timer.TOGGLE"
        private const val ACTION_SKIP = "com.qinglv.health.timer.SKIP"
        private const val ACTION_FINISH = "com.qinglv.health.timer.FINISH"
        /** Called only from the visible app following a user action / restored active timer. */
        fun ensureStarted(context: Context) {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, WorkoutTimerService::class.java)) }
        }
    }
}
