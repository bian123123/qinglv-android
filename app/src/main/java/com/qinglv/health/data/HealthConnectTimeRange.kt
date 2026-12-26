package com.qinglv.health.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Convert a local date into an elapsed-real-time interval, handling DST and today/future days. */
internal object HealthConnectTimeRange {
    fun forDate(
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
        now: Instant = Instant.now()
    ): Pair<Instant, Instant>? {
        val start = date.atStartOfDay(zone).toInstant()
        val end = minOf(date.plusDays(1).atStartOfDay(zone).toInstant(), now)
        if (!end.isAfter(start)) return null
        return start to end
    }
}
