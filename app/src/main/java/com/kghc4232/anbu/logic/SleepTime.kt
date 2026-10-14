package com.kghc4232.anbu.logic

import java.time.Instant
import java.time.ZoneId

private const val MILLIS_PER_MINUTE = 60_000L

fun sleepOverlapMinutes(
    startTs: Long,
    endTs: Long,
    sleepStartMin: Int,
    sleepEndMin: Int,
    zone: ZoneId
): Int {
    if (sleepStartMin == sleepEndMin || endTs <= startTs) return 0
    var date = Instant.ofEpochMilli(startTs).atZone(zone).toLocalDate().minusDays(1)
    val endDate = Instant.ofEpochMilli(endTs).atZone(zone).toLocalDate()
    var overlapMillis = 0L
    while (!date.isAfter(endDate)) {
        val endDay = if (sleepEndMin < sleepStartMin) date.plusDays(1) else date
        val sleepStart = date.atTime(sleepStartMin / 60, sleepStartMin % 60)
            .atZone(zone).toInstant().toEpochMilli()
        val sleepEnd = endDay.atTime(sleepEndMin / 60, sleepEndMin % 60)
            .atZone(zone).toInstant().toEpochMilli()
        overlapMillis += (minOf(endTs, sleepEnd) - maxOf(startTs, sleepStart)).coerceAtLeast(0L)
        date = date.plusDays(1)
    }
    return (overlapMillis / MILLIS_PER_MINUTE).toInt()
}

fun isInSleepWindow(ts: Long, sleepStartMin: Int, sleepEndMin: Int, zone: ZoneId): Boolean {
    val localTime = Instant.ofEpochMilli(ts).atZone(zone).toLocalTime()
    val minute = localTime.hour * 60 + localTime.minute
    return when {
        sleepStartMin == sleepEndMin -> false
        sleepStartMin < sleepEndMin -> minute >= sleepStartMin && minute < sleepEndMin
        else -> minute >= sleepStartMin || minute < sleepEndMin
    }
}

fun computeDeadline(
    lastActivityTs: Long,
    thresholdMin: Int,
    sleepStartMin: Int,
    sleepEndMin: Int,
    zone: ZoneId
): Long {
    val baseDeadline = lastActivityTs + thresholdMin * MILLIS_PER_MINUTE
    var deadline = baseDeadline
    repeat(4) {
        val overlap = sleepOverlapMinutes(lastActivityTs, deadline, sleepStartMin, sleepEndMin, zone)
        val nextDeadline = baseDeadline + overlap * MILLIS_PER_MINUTE
        if (nextDeadline == deadline) return deadline
        deadline = nextDeadline
    }
    return deadline
}
