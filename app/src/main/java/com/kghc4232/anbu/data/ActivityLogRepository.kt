package com.kghc4232.anbu.data

import androidx.room.withTransaction
import com.kghc4232.anbu.data.db.ActivityEvent
import com.kghc4232.anbu.data.db.AppDatabase
import com.kghc4232.anbu.logic.*
import java.time.ZoneId

class ActivityLogRepository(private val db: AppDatabase, private val clock: Clock) {
    private val dao get() = db.activityDao()
    val events = dao.observeActivityEvents()

    suspend fun insert(event: ActivityEvent) = db.withTransaction {
        dao.insertEvent(event)
        trimEvents()
    }

    private suspend fun trimEvents() {
        dao.purgeEvents(ActivityLogPolicy.cutoffs(clock.nowMillis(), ZoneId.systemDefault()).events)
        dao.trimActivityEvents(ActivityLogPolicy.MAX_ROWS)
    }

    suspend fun clear() { dao.clearActivityEvents() }

    /** Startup, service startup and weekly worker all use the same retention boundary. */
    suspend fun weeklyMaintenance() = db.withTransaction {
        val cutoffs = ActivityLogPolicy.cutoffs(clock.nowMillis(), ZoneId.systemDefault())
        trimEvents()
        dao.purgeSlots(cutoffs.slots)
        dao.purgeGaps(cutoffs.gaps)
        dao.purgeMonitoringGaps(cutoffs.gaps)
        dao.alertRetentionEntries(cutoffs.alerts)
            .filter { shouldPurgeAlert(it.triggeredAt, it.resolvedAt, cutoffs.alerts) }
            .map { it.id }.chunked(500).forEach { dao.deleteAlerts(it) }
    }
}
