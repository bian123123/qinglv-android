package com.qinglv.health.ui.screens

import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.HealthUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal data class WeightOverview(
    val latest: WeightEntry?,
    val previous: WeightEntry?,
    val week: List<Float?>
)

// getAllWeights is ordered by record date, then creation time. Keep empty days in the chart.
internal fun weightOverview(weights: List<WeightEntry>, date: LocalDate): WeightOverview {
    val end = date.toString()
    val start = date.minusDays(6)
    val latest = weights.indexOfLast { it.date <= end }
    val week = MutableList<Float?>(7) { null }
    val firstDay = start.toString()
    for (index in latest downTo 0) {
        val entry = weights[index]
        if (entry.date < firstDay) break
        val day = (LocalDate.parse(entry.date).toEpochDay() - start.toEpochDay()).toInt()
        if (week[day] == null) week[day] = entry.weightKg
    }
    return WeightOverview(weights.getOrNull(latest), weights.getOrNull(latest - 1), week)
}

internal sealed class TimelineEntry(val key: String, val createdAt: Long) {
    class Weight(val value: WeightEntry) : TimelineEntry("weight-${value.id}", value.createdAt)
    class Workout(val value: WorkoutEntry) : TimelineEntry("workout-${value.id}", value.createdAt)
    class Meal(val value: MealEntry) : TimelineEntry("meal-${value.id}", value.createdAt)
}

internal fun HealthUiState.timeline(latestFirst: Boolean = true): List<TimelineEntry> {
    val entries = buildList<TimelineEntry> {
        dayWeights.mapTo(this) { TimelineEntry.Weight(it) }
        dayWorkouts.mapTo(this) { TimelineEntry.Workout(it) }
        dayMeals.mapTo(this) { TimelineEntry.Meal(it) }
    }
    return if (latestFirst) entries.sortedByDescending { it.createdAt }
    else entries.sortedBy { it.createdAt }
}

private val timeFormat24 = DateTimeFormatter.ofPattern("HH:mm")
private val timeFormat12 = DateTimeFormatter.ofPattern("h:mm a")

// A backfilled entry's creation time isn't the time the activity took place.
internal fun TimelineEntry.timeLabel(
    date: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
    format24h: Boolean = true
): String {
    if (createdAt <= 0) return "未标时"
    val time = Instant.ofEpochMilli(createdAt).atZone(zone)
    return if (time.toLocalDate() == date) {
        time.format(if (format24h) timeFormat24 else timeFormat12)
    } else "补记"
}

internal fun greeting(hour: Int): String = when (hour) {
    in 5..10 -> "早上好"
    in 11..13 -> "中午好"
    in 14..17 -> "下午好"
    else -> "晚上好"
}
