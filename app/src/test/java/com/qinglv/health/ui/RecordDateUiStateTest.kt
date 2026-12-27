package com.qinglv.health.ui

import com.qinglv.health.data.WeightEntry
import com.qinglv.health.ui.components.recordDateLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RecordDateUiStateTest {
    @Test fun historyNeverBorrowsAFutureWeight() {
        val before = WeightEntry(date = "2026-12-20", weightKg = 70f)
        val after = WeightEntry(date = "2026-12-24", weightKg = 68f)
        val state = HealthUiState(selectedDate = LocalDate.parse("2026-12-22"),
            allWeights = listOf(before, after))
        assertEquals(before, state.latestWeightEntry)
        assertEquals(70f, state.latestWeightKg!!, 0f)
    }

    @Test fun unrecordedHistoryDoesNotShowLaterWeight() {
        val state = HealthUiState(selectedDate = LocalDate.parse("2026-12-19"),
            allWeights = listOf(WeightEntry(date = "2026-12-20", weightKg = 70f)))
        assertNull(state.latestWeightEntry)
    }

    @Test fun recordDateLabelDistinguishesTodayAndDifferentYear() {
        val today = LocalDate.parse("2026-12-27")
        assertEquals("今天 · 12月27日", recordDateLabel(today, today))
        assertEquals("历史日期 · 12月26日", recordDateLabel(today.minusDays(1), today))
        assertEquals("历史日期 · 2025年12月27日", recordDateLabel(today.minusYears(1), today))
    }
}
