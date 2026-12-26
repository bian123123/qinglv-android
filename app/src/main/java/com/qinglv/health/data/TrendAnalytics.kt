package com.qinglv.health.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Actual recorded values only; no fill-in, forecast, or health assessment. */
object TrendAnalytics {
    data class DailyWeight(val date: LocalDate, val entry: WeightEntry) {
        val kg get() = entry.weightKg
    }

    data class MeanWeight(val kg: Float, val count: Int)
    data class GoalProgress(val fraction: Float, val initialKg: Float)
    data class MetricPoint(val date: LocalDate, val value: Float)

    enum class BodyMetric(val label: String, val unit: String, val value: (DailyStatus) -> Float?) {
        SLEEP("睡眠", "小时", { it.sleepHours }),
        BODY_FAT("体脂", "%", { it.bodyFatPercent }),
        WAIST("腰围", "cm", { it.waistCm })
    }

    data class WeeklyCoverage(
        val totalDays: Int,
        val recordedDays: Int,
        val weightDays: Int,
        val bodyStatusDays: Int,
        val mealDays: Int,
        val waterGoalDays: Int?,
        val exerciseGoalDays: Int?,
        val calorieTargetDays: Int?,
        val calorieRecordedDays: Int,
        val waterRecordedDays: Int,
        val exerciseRecordedDays: Int
    )

    private fun dateOrNull(text: String): LocalDate? =
        runCatching { LocalDate.parse(text) }.getOrNull()

    /** Keep the latest entry of each local calendar day so frequent weigh-ins don't bias averages. */
    fun dailyWeights(entries: List<WeightEntry>, through: LocalDate): List<DailyWeight> =
        entries.mapNotNull { entry ->
            val date = dateOrNull(entry.date) ?: return@mapNotNull null
            if (date > through || !entry.weightKg.isFinite() || entry.weightKg <= 0f) null
            else DailyWeight(date, entry)
        }.groupBy { it.date }
            .map { (_, records) ->
                records.maxWithOrNull(compareBy<DailyWeight>({ it.entry.createdAt }, { it.entry.id }))!!
            }.sortedBy { it.date }

    /** Past N calendar dates, inclusive of `through`, not the last N data points. */
    fun <T> inRange(entries: List<T>, days: Int?, through: LocalDate, date: (T) -> LocalDate): List<T> {
        val start = days?.takeIf { it > 0 }?.let { through.minusDays(it.toLong() - 1) }
        return entries.filter { date(it) <= through && (start == null || date(it) >= start) }
    }

    fun meanAt(weights: List<DailyWeight>, date: LocalDate): MeanWeight? {
        val window = inRange(weights, 7, date) { it.date }
        return if (window.isEmpty()) null else MeanWeight(window.map { it.kg }.average().toFloat(), window.size)
    }

    /** Keys are recorded dates. Pre-range actual entries contribute to the trailing window. */
    fun movingMeans(weights: List<DailyWeight>, visible: List<DailyWeight>): Map<LocalDate, MeanWeight> {
        val sorted = weights.sortedBy { it.date }
        val orderedVisible = visible.sortedBy { it.date }
        var left = 0
        var right = 0
        var sum = 0.0
        val result = linkedMapOf<LocalDate, MeanWeight>()
        for (entry in orderedVisible) {
            while (right < sorted.size && sorted[right].date <= entry.date) {
                sum += sorted[right].kg
                right++
            }
            val start = entry.date.minusDays(6)
            while (left < right && sorted[left].date < start) {
                sum -= sorted[left].kg
                left++
            }
            val n = right - left
            if (n > 0) result[entry.date] = MeanWeight((sum / n).toFloat(), n)
        }
        return result
    }

    fun weightChange(weights: List<DailyWeight>, days: Int, through: LocalDate): Float? {
        val window = inRange(weights, days, through) { it.date }
        return if (window.size < 2) null else window.last().kg - window.first().kg
    }

    /** Direction works for both gain and loss. No percentage if the initial weight equals the current goal. */
    fun goalProgress(weights: List<DailyWeight>, targetKg: Float): GoalProgress? {
        val first = weights.firstOrNull()?.kg ?: return null
        val latest = weights.last().kg
        val distance = targetKg - first
        if (weights.size < 2 || !targetKg.isFinite() || targetKg <= 0f || abs(distance) < 0.05f) return null
        return GoalProgress(((latest - first) / distance).coerceIn(0f, 1f), first)
    }

    fun xFraction(date: LocalDate, start: LocalDate, end: LocalDate): Float {
        val duration = ChronoUnit.DAYS.between(start, end)
        if (duration <= 0) return 0.5f
        return (ChronoUnit.DAYS.between(start, date).toDouble() / duration).toFloat().coerceIn(0f, 1f)
    }

    fun bodySeries(statuses: List<DailyStatus>, metric: BodyMetric, through: LocalDate): List<MetricPoint> =
        statuses.mapNotNull { status ->
            val date = dateOrNull(status.date) ?: return@mapNotNull null
            val value = metric.value(status) ?: return@mapNotNull null
            val plausible = when (metric) {
                BodyMetric.SLEEP -> value in 0f..24f
                BodyMetric.BODY_FAT -> value > 0f && value <= 100f
                BodyMetric.WAIST -> value > 0f
            }
            if (date <= through && value.isFinite() && plausible) MetricPoint(date, value) else null
        }.distinctBy { it.date }.sortedBy { it.date }

    fun weeklyCoverage(
        loggedDates: Set<String>,
        weights: List<DailyWeight>,
        statuses: List<DailyStatus>,
        summaries: List<WeeklyDaySummary>,
        goals: UserGoals,
        today: LocalDate,
        mealRecordDates: Set<String> = emptySet()
    ): WeeklyCoverage {
        val start = today.minusDays(6)
        val dates = (0L..6L).map { start.plusDays(it).toString() }.toSet()
        val rows = summaries.filter { it.date in dates }.distinctBy { it.date }
        val mealDays = (rows.filter { it.caloriesIn > 0 }.map { it.date } + mealRecordDates).toSet().intersect(dates)
        val waterRows = rows.filter { it.waterCups > 0 }
        val exerciseRows = rows.filter { it.exerciseMinutes > 0 }
        val statusesDays = statuses.filter { !it.isEmpty && it.date in dates }.map { it.date }.toSet()
        return WeeklyCoverage(
            totalDays = 7,
            recordedDays = loggedDates.intersect(dates).size,
            weightDays = weights.count { it.date.toString() in dates },
            bodyStatusDays = statusesDays.size,
            mealDays = mealDays.size,
            waterGoalDays = goals.dailyWaterCupsTarget.takeIf { it > 0 }?.let { target -> waterRows.count { it.waterCups >= target } },
            exerciseGoalDays = goals.dailyExerciseMinutesTarget.takeIf { it > 0 }?.let { target -> exerciseRows.count { it.exerciseMinutes >= target } },
            calorieTargetDays = goals.dailyCalorieTarget.takeIf { it > 0 }?.let { target ->
                rows.count { it.date in mealDays && it.caloriesIn in 1..target }
            },
            calorieRecordedDays = rows.count { it.caloriesIn > 0 },
            waterRecordedDays = waterRows.size,
            exerciseRecordedDays = exerciseRows.size
        )
    }
}
