package com.qinglv.health.ui.screens

import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.HealthUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TodayOverviewTest {
    private val date = LocalDate.of(2026, 1, 3)
    private val midnight = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun weight(days: Long, kg: Float, time: Long = 0L) =
        WeightEntry(1, date.plusDays(days).toString(), kg, createdAt = midnight + time)

    @Test fun chartPreservesGapsAndUsesLastDailyReadingAcrossYears() {
        val weights = listOf(weight(-7, 72f), weight(-6, 71f), weight(-3, 70f),
            weight(0, 69f, 100), weight(0, 68f, 200), weight(1, 67f))
        val overview = weightOverview(weights, date)
        assertEquals(listOf(71f, null, null, 70f, null, null, 68f), overview.week)
        assertEquals(weights[4], overview.latest)
        assertEquals(weights[3], overview.previous)
    }

    @Test fun priorWeightCanBeOlderThanChartWithoutFabricatingSamples() {
        val entry = weight(-9, 72f)
        val overview = weightOverview(listOf(entry), date)
        assertEquals(entry, overview.latest)
        assertNull(overview.previous)
        assertEquals(List<Float?>(7) { null }, overview.week)
    }

    @Test fun unrecordedDateDoesNotBorrowLaterWeights() {
        val overview = weightOverview(listOf(weight(1, 75f)), date)
        assertNull(overview.latest)
        assertNull(overview.previous)
        assertEquals(7, overview.week.count { it == null })
    }

    @Test fun timelineInterleavesTypesAndDistinguishesOverlappingIds() {
        val state = HealthUiState(
            selectedDate = date,
            dayWeights = listOf(weight(0, 70f, 3_600_000)),
            dayMeals = listOf(MealEntry(1, date.toString(), MealType.LUNCH, "午饭", 400, createdAt = midnight + 5_400_000)),
            dayWorkouts = listOf(WorkoutEntry(1, date.toString(), "步行", WorkoutCategory.WALK, 20, 100, createdAt = midnight))
        )
        val timeline = state.timeline()
        assertEquals(listOf("meal-1", "weight-1", "workout-1"), timeline.map { it.key })
        assertEquals(listOf("01:30", "01:00", "00:00"), timeline.map { it.timeLabel(date, ZoneOffset.UTC) })
    }

    @Test fun backfillDoesNotClaimTheTimeOfDayItWasEntered() {
        val record = TimelineEntry.Weight(weight(-1, 70f))
        assertEquals("补记", record.timeLabel(date.minusDays(1), ZoneOffset.UTC))
    }

    @Test fun greetingFollowsTimeOfDay() {
        assertEquals(listOf("早上好", "中午好", "下午好", "晚上好"), listOf(7, 12, 15, 21).map(::greeting))
    }
}
