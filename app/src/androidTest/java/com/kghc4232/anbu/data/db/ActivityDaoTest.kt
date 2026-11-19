package com.kghc4232.anbu.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActivityDaoTest {
    @Test fun recipientRoundTripRetriesAndDuplicateSnapshotDoNotResetResults() = runBlocking {
        val id = dao.insertAlert(alert(1000))
        val failed = AlertRecipient(id, 1, "test1", "01000000001", result = 1, attempts = 1, sentAt = 2000, retryAt = 5000)
        dao.insertRecipient(failed)
        dao.insertRecipient(AlertRecipient(id, 2, "test2", "01000000002", result = 4, attempts = 1, sentAt = 2000))
        assertEquals(listOf(failed), dao.dueRecipients(5000))
        assertEquals(emptyList<AlertRecipient>(), dao.dueRecipients(4999))
        assertEquals(5000L, dao.nextRecipientRetry())
        dao.insertRecipient(AlertRecipient(id, 1, "changed", "01000000003"))
        assertEquals(failed, dao.recipients(id).first())
        dao.updateRecipient(failed.copy(attempts = 2, retryAt = 8000))
        assertEquals(emptyList<AlertRecipient>(), dao.dueRecipients(9000))
        assertNull(dao.nextRecipientRetry())
        assertEquals(1, dao.recipients(id)[1].attempts)
    }
    @Test fun recipientForeignKeyCascadesWithAlertAndCancelClearsRetries() = runBlocking {
        val id = dao.insertAlert(alert(1000))
        dao.insertRecipient(AlertRecipient(id, 1, "test", "01000000001", 1, 1, 2000, 5000))
        dao.cancelRecipientRetries(); assertNull(dao.recipients(id).single().retryAt)
        database.openHelper.writableDatabase.execSQL("DELETE FROM alert_log WHERE id = ?", arrayOf(id))
        assertEquals(emptyList<AlertRecipient>(), dao.recipients(id))
    }
    private lateinit var database: AppDatabase
    private lateinit var dao: ActivityDao

    @Before fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        dao = database.activityDao()
    }

    @After fun closeDatabase() { database.close() }

    @Test fun it01_unreliableGapsAreExcluded() = runBlocking {
        dao.insertGap(gap(60, reliable = false))
        dao.insertGap(gap(120))
        assertEquals(listOf(120), dao.gapMinutesSince(0, 0))
    }

    @Test fun it01_triggeredGapsAreExcludedAndSamplesAreSorted() = runBlocking {
        dao.insertGap(gap(60, triggered = true))
        dao.insertGap(gap(180))
        dao.insertGap(gap(120))
        assertEquals(listOf(120, 180), dao.gapMinutesSince(0, 0))
        assertEquals(emptyList<Int>(), dao.gapMinutesSince(1, 0))
        assertEquals(emptyList<Int>(), dao.gapMinutesSince(0, 2001))
    }

    @Test fun it01_openAlertIsLatestUnresolved() = runBlocking {
        assertNull(dao.openAlert())
        dao.insertAlert(alert(1000))
        val latest = dao.insertAlert(alert(2000))
        dao.insertAlert(alert(3000).copy(resolvedAt = 3100))
        assertEquals(latest, dao.openAlert()?.id)
    }

    @Test fun it01_monitoringOverlapUsesStrictBoundaries() = runBlocking {
        dao.insertMonitoringGap(MonitoringGap(startTs = 1000, endTs = 2000, reason = 0, stepEvidence = -1, recoveredAs = 2))
        assertEquals(0, dao.overlapsMonitoringGap(0, 1000))
        assertEquals(0, dao.overlapsMonitoringGap(2000, 3000))
        assertEquals(1, dao.overlapsMonitoringGap(999, 1001))
        assertEquals(1, dao.overlapsMonitoringGap(1999, 2001))
        assertEquals(1, dao.overlapsMonitoringGap(1000, 2000))
        assertEquals(0L, dao.unmonitoredMillisSince(2001))
        assertEquals(1000L, dao.unmonitoredMillisSince(2000))
    }

    @Test fun it01_smsAttemptsLateAckAndResolutionFourRoundTrip() = runBlocking {
        val id = dao.insertAlert(alert(1000))
        val stored = requireNotNull(dao.getAlert(id))
        assertEquals(0, stored.smsAttempts)
        assertNull(stored.lateAckAt)
        val updated = stored.copy(smsAttempts = 2, lateAckAt = 4000, resolvedAt = 3000,
            resolution = AlertResolution.NOTIFICATION_BLOCKED)
        dao.updateAlert(updated)
        assertEquals(updated, dao.getAlert(id))
        assertEquals(4, dao.getAlert(id)?.resolution)
        assertNull(dao.openAlert())
        assertEquals(3000L, dao.lastResolvedAlertTs())
        assertEquals(1, dao.countAlertsSince(1000))
        assertEquals(0, dao.countAlertsSince(1001))
    }

    @Test fun it01_slotThresholdAndPurgeQueries() = runBlocking {
        val slot = SlotSummary(1, 2, 0, 0, 0)
        dao.insertSlotIfAbsent(slot)
        dao.insertSlotIfAbsent(slot)
        dao.bumpSlot(1, 2, 2, 30)
        val initial = PersonalThreshold(0, 360, 8, 0, 1000)
        dao.saveThreshold(initial)
        dao.saveThreshold(initial.copy(learnedMin = 400))
        assertEquals(400, dao.threshold(0)?.learnedMin)
        dao.insertEvent(ActivityEvent(ts = 1000, type = EventType.UNLOCK))
        dao.insertGap(gap(60))
        dao.insertMonitoringGap(MonitoringGap(startTs = 1000, endTs = 2000, reason = 0, stepEvidence = 0, recoveredAs = 0))
        dao.purgeEvents(2000)
        dao.purgeSlots(2)
        dao.purgeGaps(2001)
        dao.purgeMonitoringGaps(2001)
        assertEquals(emptyList<Int>(), dao.gapMinutesSince(0, 0))
        assertEquals(0, dao.overlapsMonitoringGap(1000, 2000))
    }

    @Test fun it02_databaseVersionAndSevenTableNames() {
        val db = database.openHelper.readableDatabase
        assertEquals(2, db.version)
        val names = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) names += cursor.getString(0)
        }
        val expected = setOf("activity_event", "slot_summary", "gap_log", "monitoring_gap", "alert_log", "personal_threshold", "alert_recipient")
        assertEquals(expected, names.intersect(expected))
    }

    private fun gap(minutes: Int, reliable: Boolean = true, triggered: Boolean = false) =
        GapLog(startTs = 1000, endTs = 2000, gapMin = minutes, dayType = 0, triggeredAlert = triggered, reliable = reliable)

    private fun alert(ts: Long) = AlertLog(triggeredAt = ts, gapMin = 360, thresholdMin = 360,
        thresholdSource = 0, signalLevel = 0, plannedSoundAt = ts + 90_000, plannedSmsAt = ts + 180_000, stage = 0)
}
