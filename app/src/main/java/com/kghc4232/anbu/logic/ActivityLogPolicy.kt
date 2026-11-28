package com.kghc4232.anbu.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ActivityLogPolicy {
    const val ACTIVITY_LOG_RETENTION_DAYS = 28
    const val MAX_ROWS = 5_000
    const val SLOT_RETENTION_DAYS = 90
    const val GAP_RETENTION_DAYS = 56
    const val ALERT_RETENTION_DAYS = 90
    private const val DAY_MS = 86_400_000L

    data class Cutoffs(val events: Long, val slots: Int, val gaps: Long, val alerts: Long)

    fun cutoffs(now: Long, zone: ZoneId) = Cutoffs(
        now - ACTIVITY_LOG_RETENTION_DAYS * DAY_MS,
        dayKey(now, zone) - SLOT_RETENTION_DAYS,
        now - GAP_RETENTION_DAYS * DAY_MS,
        now - ALERT_RETENTION_DAYS * DAY_MS
    )
}

/** Keep unresolved alerts and old alerts answered recently (including the cooldown window). */
fun shouldPurgeAlert(triggeredAt: Long, resolvedAt: Long?, cutoff: Long): Boolean =
    triggeredAt < cutoff && resolvedAt != null && resolvedAt < cutoff

data class AlertRetentionEntry(val id: Long, val triggeredAt: Long, val resolvedAt: Long?)

fun <T> groupActivityByDate(rows: List<T>, zone: ZoneId, timestamp: (T) -> Long): Map<LocalDate, List<T>> =
    rows.sortedByDescending(timestamp).groupBy { Instant.ofEpochMilli(timestamp(it)).atZone(zone).toLocalDate() }

fun detectionServiceRunning(running: Boolean, heartbeat: Long, now: Long): Boolean =
    running && heartbeat > 0 && now - heartbeat in 0..Params.HEARTBEAT_TOLERANCE_MIN * 60_000L
