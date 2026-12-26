package com.qinglv.health.data

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HealthConnectTimeRangeTest {
    private val zone = ZoneId.of("America/New_York")

    @Test fun springDayHasTwentyThreeHours() {
        val bounds = HealthConnectTimeRange.forDate(
            LocalDate.of(2025, 3, 9), zone, Instant.parse("2025-03-11T00:00:00Z")
        )!!
        assertEquals(23L, Duration.between(bounds.first, bounds.second).toHours())
    }

    @Test fun autumnDayHasTwentyFiveHours() {
        val bounds = HealthConnectTimeRange.forDate(
            LocalDate.of(2025, 11, 2), zone, Instant.parse("2025-11-04T00:00:00Z")
        )!!
        assertEquals(25L, Duration.between(bounds.first, bounds.second).toHours())
    }

    @Test fun todayStopsAtNowAndFutureReturnsNoInterval() {
        val utc = ZoneId.of("UTC")
        val now = Instant.parse("2025-06-01T10:00:00Z")
        val bounds = HealthConnectTimeRange.forDate(LocalDate.of(2025, 6, 1), utc, now)!!
        assertEquals(Instant.parse("2025-06-01T00:00:00Z"), bounds.first)
        assertEquals(now, bounds.second)
        assertNull(HealthConnectTimeRange.forDate(LocalDate.of(2025, 6, 2), utc, now))
    }
}
