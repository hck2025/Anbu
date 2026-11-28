package com.kghc4232.anbu.collector

import androidx.room.withTransaction
import com.kghc4232.anbu.data.db.*
import com.kghc4232.anbu.data.settings.SettingsRepository
import com.kghc4232.anbu.logic.SignalLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class RoomCollectorStore(private val db: AppDatabase, private val settings: SettingsRepository,
    private val activityLogs: com.kghc4232.anbu.data.ActivityLogRepository,
    private val passiveResponse: suspend (Long, Long) -> Unit) : CollectorStore {
    private val dao get() = db.activityDao()
    override suspend fun settings() = settings.settings.first()
    override suspend fun movementUnits(day: Int) = dao.observeSlots().first()
        .filter { it.dayKey == day }.sumOf { it.stepSum }
    override suspend fun saveState(activity: Long, raw: Int, boot: Long, heartbeat: Long) =
        settings.saveCollectorState(activity, raw, boot, heartbeat)
    override suspend fun saveMovement(at: Long) = settings.setLastMovementTs(at)
    override suspend fun saveLevel(level: SignalLevel, lockSecure: Boolean) {
        settings.setSignalLevel(level)
        settings.setLockSecure(lockSecure)
    }
    override suspend fun insertEvent(event: ActivityEvent) { activityLogs.insert(event) }
    override suspend fun insertGap(gap: GapLog) { dao.insertGap(gap) }
    override suspend fun hasMonitoringGap(start: Long, end: Long) = dao.overlapsMonitoringGap(start, end) > 0
    override suspend fun openAlertTime() = dao.openAlert()?.triggeredAt
    override suspend fun confirmPassive(expectedAlertAt: Long, at: Long) {
        passiveResponse(expectedAlertAt, at)
    }
    override suspend fun addSlot(slot: SlotSummary) {
        db.withTransaction {
            dao.insertSlotIfAbsent(slot.copy(eventCount = 0, stepSum = 0))
            dao.bumpSlot(slot.dayKey, slot.slot, slot.eventCount, slot.stepSum)
        }
    }
    override suspend fun rawEventCount(): Int = withContext(Dispatchers.IO) {
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM activity_event").use {
            it.moveToFirst()
            it.getInt(0)
        }
    }
}
