package com.qinglv.health.ui.components

import java.time.LocalDate

/** Keep historical destinations unambiguous across year boundaries. */
internal fun dietRecordDateLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String {
    val day = "${date.monthValue}月${date.dayOfMonth}日"
    return if (date.year == today.year) day else "${date.year}年$day"
}
