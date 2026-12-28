package com.qinglv.health.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.time.LocalDate
import java.util.UUID
import kotlin.math.ceil

data class WorkoutPlan(val id: String = UUID.randomUUID().toString(), val name: String, val exercises: List<GuidedExercise>)

object WorkoutPlanCodec {
    fun encode(plans: List<WorkoutPlan>): String = JSONArray().apply {
        plans.forEach { plan ->
            put(JSONObject().put("id", plan.id).put("name", plan.name).put("exercises", encodeExercises(plan.exercises)))
        }
    }.toString()

    fun decode(json: String): List<WorkoutPlan> {
        val parser = JSONTokener(json)
        val array = parser.nextValue() as? JSONArray ?: throw IllegalArgumentException("Invalid plan array")
        require(parser.nextClean() == 0.toChar())
        require(array.length() <= 50)
        return (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            WorkoutPlan(
                id = strictText(obj, "id", 80),
                name = strictText(obj, "name", 80),
                exercises = decodeExercises(obj.getJSONArray("exercises"))
            )
        }.also { plans -> require(plans.map { it.id }.distinct().size == plans.size) }
    }

    private fun strictText(obj: JSONObject, key: String, max: Int, allowBlank: Boolean = false): String {
        val text = obj.opt(key) as? String ?: throw IllegalArgumentException("Invalid $key")
        require(text.length <= max && (allowBlank || text.isNotBlank()))
        return text
    }

    private fun strictInteger(obj: JSONObject, key: String, range: IntRange): Int {
        val number = obj.opt(key) as? Number ?: throw IllegalArgumentException("Invalid $key")
        val value = number.toDouble()
        require(value.isFinite() && value == value.toInt().toDouble() && value.toInt() in range)
        return value.toInt()
    }

    fun validate(json: String) { decode(json) }

    internal fun encodeExercises(items: List<GuidedExercise>): JSONArray = JSONArray().apply {
        items.forEach {
            put(JSONObject().put("id", it.id).put("title", it.title).put("posture", it.posture)
                .put("category", it.category.name).put("workSeconds", it.workSeconds)
                .put("restSeconds", it.restSeconds).put("selected", it.selected))
        }
    }

    internal fun decodeExercises(arr: JSONArray): List<GuidedExercise> {
        require(arr.length() in 1..100)
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            GuidedExercise(
                id = strictText(obj, "id", 80),
                title = strictText(obj, "title", 80),
                posture = strictText(obj, "posture", 300, allowBlank = true),
                category = WorkoutCategory.valueOf(strictText(obj, "category", 80)),
                workSeconds = strictInteger(obj, "workSeconds", 15..180),
                restSeconds = strictInteger(obj, "restSeconds", 5..60),
                selected = obj.opt("selected") as? Boolean ?: throw IllegalArgumentException("selected must be Boolean")
            )
        }.also { require(it.map { ex -> ex.id }.distinct().size == it.size) }
    }
}

internal enum class WorkoutTimerMode { FREE, GUIDED }

internal data class WorkoutTimerState(
    val mode: WorkoutTimerMode,
    val preset: PresetWorkout,
    val exercises: List<GuidedExercise> = emptyList(),
    val running: Boolean = true,
    val index: Int = 0,
    val isRest: Boolean = false,
    val phaseRemainingMs: Long = 0,
    val activeMs: Long = 0,
    val exerciseWorkMs: List<Long> = emptyList(),
    val phaseAnchorMs: Long,
    val sessionDate: String,
    val createdAt: Long,
    val bootCount: Int,
    val completed: Boolean = false
) {
    val phaseLengthSeconds: Int
        get() = exercises.getOrNull(index)?.let { if (isRest) it.restSeconds else it.workSeconds } ?: 1
    val remainingSeconds: Int get() = ceil(phaseRemainingMs / 1000.0).toInt().coerceAtLeast(0)
}

/** Advances using Android's monotonic elapsed time, never local wall-clock time. */
internal object WorkoutClock {
    fun advance(old: WorkoutTimerState, now: Long): WorkoutTimerState {
        if (!old.running || old.completed) return old
        val elapsed = (now - old.phaseAnchorMs).coerceAtLeast(0)
        if (old.mode == WorkoutTimerMode.FREE) {
            val accumulated = (old.activeMs + elapsed).coerceAtMost(MAX_MS)
            return old.copy(activeMs = accumulated, running = accumulated < MAX_MS, phaseAnchorMs = now)
        }
        var s = old.copy(phaseAnchorMs = now)
        var remainingDelta = elapsed
        while (remainingDelta > 0 && !s.completed) {
            val used = remainingDelta.coerceAtMost(s.phaseRemainingMs)
            remainingDelta -= used
            val detailed = if (s.isRest) s.exerciseWorkMs else {
                val durations = s.exerciseWorkMs.takeIf { it.size == s.exercises.size }
                    ?.toMutableList() ?: MutableList(s.exercises.size) { 0L }
                durations[s.index] = durations[s.index] + used
                durations.toList()
            }
            s = s.copy(
                phaseRemainingMs = s.phaseRemainingMs - used,
                activeMs = s.activeMs + if (s.isRest) 0 else used,
                exerciseWorkMs = detailed
            )
            if (s.phaseRemainingMs == 0L) s = advancePhase(s)
        }
        return s
    }

    fun skip(old: WorkoutTimerState, now: Long): WorkoutTimerState {
        val s = advance(old, now)
        if (s.completed || s.mode != WorkoutTimerMode.GUIDED) return s
        return advancePhase(s).copy(phaseAnchorMs = now)
    }

    private fun advancePhase(s: WorkoutTimerState): WorkoutTimerState {
        val ex = s.exercises.getOrNull(s.index) ?: return s.copy(completed = true, running = false)
        return when {
            s.isRest -> {
                val next = s.exercises.getOrNull(s.index + 1)
                    ?: return s.copy(completed = true, running = false, phaseRemainingMs = 0)
                s.copy(index = s.index + 1, isRest = false, phaseRemainingMs = next.workSeconds * 1000L)
            }
            s.index == s.exercises.lastIndex -> s.copy(completed = true, running = false, phaseRemainingMs = 0)
            else -> s.copy(isRest = true, phaseRemainingMs = ex.restSeconds * 1000L)
        }
    }

    const val MAX_MS = 24 * 60 * 60 * 1000L
}

internal data class PendingWorkout(
    val sessionDate: String,
    val title: String,
    val category: WorkoutCategory,
    val minutes: Int,
    val calories: Int,
    val note: String,
    val createdAt: Long
)

/** App-private checkpoint; saved exercise plans are in SQLite, active timers are not exported. */
internal class WorkoutStateStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("qinglv_active_workout", Context.MODE_PRIVATE)

    fun bootCount(): Int = runCatching {
        Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1)
    }.getOrDefault(-1)

    fun load(): WorkoutTimerState? = runCatching {
        val o = JSONObject(prefs.getString("session", null) ?: return null)
        val mode = WorkoutTimerMode.valueOf(o.getString("mode"))
        val preset = o.getJSONObject("preset").let {
            PresetWorkout(it.getString("title"), it.getString("subtitle"),
                WorkoutCategory.valueOf(it.getString("category")), it.getInt("defaultMinutes"),
                it.getInt("estimatedCalories"))
        }
        val exercises = if (mode == WorkoutTimerMode.GUIDED) WorkoutPlanCodec.decodeExercises(o.getJSONArray("queue")) else emptyList()
        val checkpoint = WorkoutTimerState(
            mode = mode,
            preset = preset,
            exercises = exercises,
            running = o.getBoolean("running"),
            index = o.getInt("index"),
            isRest = o.getBoolean("isRest"),
            phaseRemainingMs = o.getLong("remaining").coerceAtLeast(0),
            activeMs = o.getLong("active").coerceIn(0, WorkoutClock.MAX_MS),
            exerciseWorkMs = o.optJSONArray("exerciseWorkMs")?.let { arr ->
                require(arr.length() == exercises.size)
                (0 until arr.length()).map { i -> arr.getLong(i).coerceIn(0, exercises[i].workSeconds * 1000L) }
            }.orEmpty(),
            phaseAnchorMs = o.getLong("anchor").also { require(it >= 0) },
            sessionDate = LocalDate.parse(o.getString("date")).toString(),
            createdAt = o.getLong("createdAt").also { require(it > 0) },
            bootCount = o.getInt("boot"),
            completed = o.optBoolean("completed")
        )
        require(mode == WorkoutTimerMode.FREE || checkpoint.index in exercises.indices)
        val now = SystemClock.elapsedRealtime()
        val currentBoot = bootCount()
        // Never infer work during device reboot or when monotonic continuity is unknown.
        if (currentBoot < 0 || checkpoint.bootCount != currentBoot || now < checkpoint.phaseAnchorMs) {
            checkpoint.copy(running = false, phaseAnchorMs = now, bootCount = currentBoot)
        } else if (checkpoint.mode == WorkoutTimerMode.GUIDED && checkpoint.running &&
            now - checkpoint.phaseAnchorMs > 30_000L) {
            // Missed interval cues cannot establish exercise completion: resume from last reliable checkpoint.
            checkpoint.copy(running = false, phaseAnchorMs = now)
        } else WorkoutClock.advance(checkpoint, now)
    }.getOrNull()

    fun pending(): PendingWorkout? = runCatching {
        val o = JSONObject(prefs.getString("pending", null) ?: return null)
        PendingWorkout(LocalDate.parse(o.getString("date")).toString(), o.getString("title"),
            WorkoutCategory.valueOf(o.getString("category")), o.getInt("minutes"), o.getInt("calories"),
            o.getString("note"), o.getLong("createdAt"))
    }.getOrNull()

    fun save(state: WorkoutTimerState?) {
        val edit = prefs.edit()
        if (state == null) edit.remove("session") else edit.putString("session", stateJson(state).toString())
        edit.commit()
    }

    fun markFinished(pending: PendingWorkout) {
        // Pending completion and active session are changed together. Replaying a pending row is idempotent.
        check(prefs.edit().remove("session").putString("pending",
            JSONObject().put("date", pending.sessionDate).put("title", pending.title)
                .put("category", pending.category.name).put("minutes", pending.minutes)
                .put("calories", pending.calories).put("note", pending.note)
                .put("createdAt", pending.createdAt).toString()).commit())
    }

    fun clearPending() { check(prefs.edit().remove("pending").commit()) }

    private fun stateJson(s: WorkoutTimerState): JSONObject = JSONObject()
        .put("mode", s.mode.name).put("running", s.running).put("queue", WorkoutPlanCodec.encodeExercises(s.exercises))
        .put("preset", JSONObject().put("title", s.preset.title).put("subtitle", s.preset.subtitle)
            .put("category", s.preset.category.name).put("defaultMinutes", s.preset.defaultMinutes)
            .put("estimatedCalories", s.preset.estimatedCalories))
        .put("index", s.index).put("isRest", s.isRest).put("remaining", s.phaseRemainingMs)
        .put("active", s.activeMs).put("exerciseWorkMs", JSONArray(if (s.mode == WorkoutTimerMode.GUIDED && s.exerciseWorkMs.isEmpty()) List(s.exercises.size) { 0L } else s.exerciseWorkMs)).put("anchor", s.phaseAnchorMs).put("date", s.sessionDate)
        .put("createdAt", s.createdAt).put("boot", s.bootCount).put("completed", s.completed)
}
