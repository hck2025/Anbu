package com.kghc4232.anbu.notify

import androidx.room.withTransaction
import com.kghc4232.anbu.data.db.*
import com.kghc4232.anbu.data.settings.SettingsRepository
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.flow.first
import java.time.ZoneId

class RoomResponseStore(private val db: AppDatabase, private val settings: SettingsRepository,
    private val zone: () -> ZoneId) : ResponseStore {
    private val dao get() = db.activityDao()
    override suspend fun open() = dao.openAlert()
    override suspend fun saveActivity(now: Long) = settings.setLastActivityTs(now)
    override suspend fun apply(id: Long, source: ResponseSource, now: Long): AlertLog? = db.withTransaction {
        val alert = dao.getAlert(id) ?: return@withTransaction null
        val changed = when (responseChange(alert.stage, alert.resolvedAt != null, alert.lateAckAt != null, source)) {
            ResponseChange.NONE -> return@withTransaction null
            ResponseChange.LATE_ACK -> alert.copy(lateAckAt = now)
            ResponseChange.RESOLVE -> {
                val day = dayTypeOf(alert.triggeredAt, zone()).ordinal
                val previous = dao.threshold(day) ?: PersonalThreshold(day, settings.settings.first().baseThresholdMin, 0, 0, now)
                dao.saveThreshold(previous.copy(feedbackAdjustMin = applyFeedback(previous.feedbackAdjustMin), updatedAt = now))
                alert.copy(resolvedAt = now, resolution = if (source == ResponseSource.BUTTON) 0 else 1)
            }
        }
        dao.updateAlert(changed)
        dao.cancelRecipientRetriesForAlert(id)
        changed
    }
}
