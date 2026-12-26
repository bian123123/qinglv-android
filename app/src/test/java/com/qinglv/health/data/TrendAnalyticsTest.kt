package com.qinglv.health.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrendAnalyticsTest {
    private val today = LocalDate.parse("2026-12-26")
    private fun weight(date: String, kg: Float, createdAt: Long = 100L, id: Long = 1L) =
        WeightEntry(id = id, date = date, weightKg = kg, createdAt = createdAt)

    @Test
    fun distinctLatestDailyWeightsExcludeFutureAndInvalidRecords() {
        val input = listOf(
            weight("2026-12-20", 72f, 1L), weight("2026-12-20", 71f, 2L),
            weight("2026-12-26", 70f, 5L, 1L), weight("2026-12-26", 69f, 5L, 2L),
            weight("2026-12-27", 12f), weight("invalid", 50f), weight("2026-12-25", Float.NaN)
        )
        val result = TrendAnalytics.dailyWeights(input, today)
        assertEquals(listOf(71f, 69f), result.map { it.kg })
        assertEquals(today, result.last().date)
    }

    @Test
    fun sevenDayMeanCountsDistinctRecordedCalendarDaysAndNotSevenEntries() {
        val daily = TrendAnalytics.dailyWeights(listOf(
            weight("2026-12-15", 90f),
            weight("2026-12-19", 80f),
            weight("2026-12-20", 76f),
            weight("2026-12-24", 74f),
            weight("2026-12-26", 72f)
        ), today)
        val mean = TrendAnalytics.meanAt(daily, today)!!
        assertEquals(3, mean.count)
        assertEquals(74f, mean.kg, 0.001f)
        // Window starts before the visible graph range.
        val visible = daily.filter { it.date >= LocalDate.parse("2026-12-24") }
        val firstMean = TrendAnalytics.movingMeans(daily, visible)[visible.first().date]!!
        assertEquals(3, firstMean.count)
        assertEquals((80f + 76f + 74f) / 3f, firstMean.kg, 0.001f)
        assertNull(TrendAnalytics.meanAt(daily, today.plusDays(8)))
    }

    @Test
    fun calendarWindowAndGoalProgressWorkInBothDirections() {
        val gain = TrendAnalytics.dailyWeights(listOf(
            weight("2026-11-20", 60f), weight("2026-12-10", 62f), weight("2026-12-26", 65f)
        ), today)
        assertEquals(3f, TrendAnalytics.weightChange(gain, 30, today)!!, 0.001f)
        assertNull(TrendAnalytics.weightChange(gain, 7, today))
        assertEquals(0.5f, TrendAnalytics.goalProgress(gain, 70f)!!.fraction, 0.001f)
        assertNull(TrendAnalytics.goalProgress(gain, 60f))
        val loss = TrendAnalytics.dailyWeights(listOf(weight("2026-12-10", 70f), weight("2026-12-26", 65f)), today)
        assertEquals(0.5f, TrendAnalytics.goalProgress(loss, 60f)!!.fraction, 0.001f)
        assertEquals(1f, TrendAnalytics.goalProgress(loss, 67f)!!.fraction, 0.001f)
        assertEquals(0f, TrendAnalytics.goalProgress(loss, 75f)!!.fraction, 0.001f)
        assertEquals(0.25f, TrendAnalytics.xFraction(today.minusDays(3), today.minusDays(4), today), 0.001f)
    }

    @Test
    fun bodySeriesIgnoresUnrecordedAndOutOfRangeValuesButKeepsExplicitZeroSleep() {
        val entries = listOf(
            DailyStatus("2026-12-20", sleepHours = 0f),
            DailyStatus("2026-12-21", bodyFatPercent = 20f),
            DailyStatus("2026-12-23", sleepHours = 7.5f, bodyFatPercent = 21f, waistCm = 78f),
            DailyStatus("2026-12-24", sleepHours = 26f, bodyFatPercent = Float.NaN),
            DailyStatus("2026-12-27", sleepHours = 8f, waistCm = 80f)
        )
        assertEquals(listOf(0f, 7.5f), TrendAnalytics.bodySeries(entries, TrendAnalytics.BodyMetric.SLEEP, today).map { it.value })
        assertEquals(listOf(20f, 21f), TrendAnalytics.bodySeries(entries, TrendAnalytics.BodyMetric.BODY_FAT, today).map { it.value })
        assertEquals(listOf(78f), TrendAnalytics.bodySeries(entries, TrendAnalytics.BodyMetric.WAIST, today).map { it.value })
    }

    @Test
    fun weeklyCoverageDoesNotTreatMissingOrZeroAsGoalFailuresOrSuccesses() {
        val weights = TrendAnalytics.dailyWeights(listOf(weight("2026-12-20", 70f), weight("2026-12-26", 69f)), today)
        val rows = listOf(
            WeeklyDaySummary("2026-12-20", "日", 1400, 45, 100, 8),
            WeeklyDaySummary("2026-12-21", "一", 0, 0, 0, 0),
            WeeklyDaySummary("2026-12-22", "二", 2000, 15, 60, 4),
            WeeklyDaySummary("2026-12-26", "六", 0, 0, 0, 8),
            WeeklyDaySummary("2026-12-27", "日", 1800, 45, 100, 8)
        )
        val coverage = TrendAnalytics.weeklyCoverage(
            setOf("2026-12-20", "2026-12-21", "2026-12-26", "2026-12-27"),
            weights, listOf(DailyStatus("2026-12-21", sleepHours = 7f), DailyStatus("2026-12-23")),
            rows, UserGoals(), today, setOf("2026-12-21")
        )
        assertEquals(3, coverage.recordedDays)
        assertEquals(2, coverage.weightDays)
        assertEquals(1, coverage.bodyStatusDays)
        assertEquals(3, coverage.mealDays)
        assertEquals(2, coverage.waterGoalDays)
        assertEquals(1, coverage.exerciseGoalDays)
        assertEquals(2, coverage.calorieRecordedDays)
        assertEquals(1, coverage.calorieTargetDays)
        assertEquals(3, coverage.waterRecordedDays)
        assertTrue(coverage.exerciseRecordedDays > 0)
    }
}
