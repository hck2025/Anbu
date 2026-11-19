package com.kghc4232.anbu.notify

import com.kghc4232.anbu.data.db.AlertLog
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ResponseStore {
    suspend fun open(): AlertLog?
    /** Atomically checks the latest row, resolves/late-acks, and applies feedback once. */
    suspend fun apply(id: Long, source: ResponseSource, now: Long): AlertLog?
    suspend fun saveActivity(now: Long)
}

/** The same mutex serializes response with the SMS stage. Never calls SMS itself. */
class AlertResponses(private val store: ResponseStore, private val alarms: LadderAlarms,
    private val notices: NotificationGateway, private val clock: Clock, private val mutex: Mutex,
    private val collectorActivity: suspend (Long) -> Unit, private val reschedule: () -> Unit) {
    suspend fun button(id: Long): Boolean = mutex.withLock { apply(id, ResponseSource.BUTTON, clock.nowMillis()) }

    /** CollectorEngine already owns mutex here; reacquiring it would deadlock. */
    suspend fun passiveWithinCollectorLock(expectedAlertAt: Long, at: Long) {
        val alert = store.open() ?: return
        if (alert.triggeredAt == expectedAlertAt) apply(alert.id, ResponseSource.PASSIVE, at)
    }

    private suspend fun apply(id: Long, source: ResponseSource, now: Long): Boolean {
        if (id <= 0) return false
        val changed = store.apply(id, source, now) ?: return false
        store.saveActivity(now)
        if (source == ResponseSource.BUTTON) collectorActivity(now)
        // A late acknowledgement of an older alert must not cancel a newer open ladder.
        if (store.open() == null) {
            alarms.stages(changed)
            notices.dismiss()
        }
        reschedule()
        return true
    }
}
