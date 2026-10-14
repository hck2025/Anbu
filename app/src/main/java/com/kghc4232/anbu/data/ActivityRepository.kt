package com.kghc4232.anbu.data

import com.kghc4232.anbu.data.db.ActivityDao
import com.kghc4232.anbu.data.db.ActivityEvent
import com.kghc4232.anbu.data.db.AlertLog
import com.kghc4232.anbu.data.db.GapLog
import com.kghc4232.anbu.data.db.MonitoringGap
import com.kghc4232.anbu.data.db.PersonalThreshold
import com.kghc4232.anbu.data.db.SlotSummary
import com.kghc4232.anbu.logic.DayType

/** DB boundary: callers pass primitive samples/results into pure logic functions. */
class ActivityRepository(private val dao: ActivityDao) {
    suspend fun insertEvent(event: ActivityEvent) { dao.insertEvent(event) }
    suspend fun insertSlotIfAbsent(slot: SlotSummary) { dao.insertSlotIfAbsent(slot) }
    suspend fun bumpSlot(dayKey: Int, slot: Int, events: Int, steps: Int) { dao.bumpSlot(dayKey, slot, events, steps) }
    suspend fun insertGap(gap: GapLog) { dao.insertGap(gap) }
    suspend fun gapMinutesSince(dayType: DayType, sinceTs: Long): List<Int> = dao.gapMinutesSince(dayType.code(), sinceTs)
    suspend fun insertMonitoringGap(gap: MonitoringGap) { dao.insertMonitoringGap(gap) }
    suspend fun overlapsMonitoringGap(startTs: Long, endTs: Long): Int = dao.overlapsMonitoringGap(startTs, endTs)
    suspend fun unmonitoredMillisSince(sinceTs: Long): Long = dao.unmonitoredMillisSince(sinceTs)
    suspend fun insertAlert(alert: AlertLog): Long = dao.insertAlert(alert)
    suspend fun updateAlert(alert: AlertLog) { dao.updateAlert(alert) }
    suspend fun openAlert(): AlertLog? = dao.openAlert()
    suspend fun getAlert(id: Long): AlertLog? = dao.getAlert(id)
    suspend fun countAlertsSince(ts: Long): Int = dao.countAlertsSince(ts)
    suspend fun lastResolvedAlertTs(): Long? = dao.lastResolvedAlertTs()
    suspend fun threshold(dayType: DayType): PersonalThreshold? = dao.threshold(dayType.code())
    suspend fun saveThreshold(threshold: PersonalThreshold) { dao.saveThreshold(threshold) }
    suspend fun purgeEvents(ts: Long) { dao.purgeEvents(ts) }
    suspend fun purgeSlots(dayKey: Int) { dao.purgeSlots(dayKey) }
    suspend fun purgeGaps(ts: Long) { dao.purgeGaps(ts) }
    suspend fun purgeMonitoringGaps(ts: Long) { dao.purgeMonitoringGaps(ts) }

    private fun DayType.code(): Int = when (this) {
        DayType.WEEKDAY -> 0
        DayType.WEEKEND -> 1
    }
}
