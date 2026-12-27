package com.qinglv.health.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DietRecordDateTest {
    private val today = LocalDate.of(2026, 1, 1)

    @Test
    fun sameYearDestinationKeepsShortLabel() {
        assertEquals("1月1日", dietRecordDateLabel(today, today))
        assertEquals("1月2日", dietRecordDateLabel(today.plusDays(1), today))
    }

    @Test
    fun previousYearDestinationIncludesActualYear() {
        assertEquals("2025年12月31日", dietRecordDateLabel(today.minusDays(1), today))
    }
}
