package com.kghc4232.anbu.notify

import com.kghc4232.anbu.data.db.*
import com.kghc4232.anbu.data.settings.*
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class LadderCoordinatorTest {
    @Test fun responseBeforeSmsPreventsDryRunEvenWhenTheOldAlarmArrivesLate() = runTest {
        val f=Fixture(); f.start(); val alert=f.store.alerts.getValue(1)
        f.clock.now += 30_000
        f.store.update(alert.copy(resolvedAt=f.clock.now,resolution=0))
        f.store.saved=f.store.saved.copy(lastActivityTs=f.clock.now)
        f.clock.now=alert.plannedSmsAt+60_000
        f.coordinator.check(forceReschedule=true)
        assertTrue(f.calls.isEmpty()); assertTrue(f.store.rows.isEmpty())
        assertEquals(0,f.store.alerts.getValue(1).resolution)
    }
    @Test fun sleepEndRechecksActualGapBeforeStartingAndPauseHasAResumeAlarm() = runTest {
        val f = Fixture()
        f.clock.now = Instant.parse("2026-11-18T22:00:00Z").toEpochMilli() // 07:00 KST
        f.store.saved = f.store.saved.copy(lastActivityTs = f.clock.now - (14*60-6)*60_000L,
            baseThresholdMin = 360, sleepStartMin = 23*60, sleepEndMin = 7*60)
        f.coordinator.check(forceReschedule = true)
        assertTrue(f.store.alerts.isEmpty())
        assertEquals(f.clock.now + 6*60_000L, f.alarms.deadlines.last())
        f.clock.now += 6*60_000L; f.coordinator.check()
        assertEquals(360, f.store.alerts.getValue(1).gapMin)
        f.store.saved = f.store.saved.copy(pausedUntilTs = f.clock.now + 60*60_000L)
        f.coordinator.check()
        assertEquals(f.store.saved.pausedUntilTs, f.alarms.deadlines.last())
        assertEquals(3, f.store.alerts.getValue(1).resolution)
    }
    @Test fun storedGapMinutesExcludeTheConfiguredSleepInterval() = runTest {
        val f = Fixture()
        f.store.saved = f.store.saved.copy(lastActivityTs = f.clock.now - 19 * 60 * 60_000L,
            sleepStartMin = 23*60, sleepEndMin = 7*60)
        f.coordinator.check()
        assertEquals(660, f.store.alerts.getValue(1).gapMin)
    }
    private class FakeClock(var now: Long = Instant.parse("2026-11-18T06:00:00Z").toEpochMilli()) : Clock { override fun nowMillis() = now }
    private class Store(val clock: FakeClock) : LadderStore {
        var saved = SettingsSnapshot(monitoringEnabled = true, sleepStartMin = 0, sleepEndMin = 0,
            baseThresholdMin = 180, lastActivityTs = clock.now,
            guardianName = "test1", guardianPhone = "01000000001", guardianName2 = "test2", guardianPhone2 = "01000000002",
            guardianName3 = "test3", guardianPhone3 = "01000000003")
        val alerts = linkedMapOf<Long, AlertLog>()
        val rows = linkedMapOf<Pair<Long,Int>, AlertRecipient>()
        var countOverride: Int? = null
        override suspend fun settings() = saved
        override suspend fun open() = alerts.values.lastOrNull { it.resolvedAt == null }
        override suspend fun alert(id: Long) = alerts[id]
        override suspend fun insert(alert: AlertLog): Long { val id = (alerts.size + 1).toLong(); alerts[id] = alert.copy(id = id); return id }
        override suspend fun update(alert: AlertLog) { alerts[alert.id] = alert }
        override suspend fun countSince(at: Long) = countOverride ?: alerts.values.count { it.triggeredAt >= at }
        override suspend fun lastResolved() = alerts.values.mapNotNull { it.resolvedAt }.maxOrNull()
        override suspend fun recipients(id: Long) = rows.values.filter { it.alertId == id }.sortedBy { it.ordinal }
        override suspend fun snapshotRecipients(id: Long, guardians: List<Guardian>) {
            if (recipients(id).isEmpty()) guardians.forEachIndexed { i,g -> rows[id to i+1] = AlertRecipient(id,i+1,g.name,g.phone) }
        }
        override suspend fun recipient(row: AlertRecipient) { rows[row.alertId to row.ordinal] = row }
        override suspend fun dueRetries(now: Long) = rows.values.filter { it.retryAt != null && it.retryAt <= now && it.result == 1 && it.attempts < 2 }
        override suspend fun nextRetry() = rows.values.filter { it.result == 1 && it.attempts < 2 }.mapNotNull { it.retryAt }.minOrNull()
        override suspend fun cancelRetries() { rows.replaceAll { _,r -> r.copy(retryAt = null) } }
        override suspend fun scheduled(at: Long) { saved = saved.copy(lastScheduledDeadlineTs = at) }
    }
    private class Alarms : LadderAlarms {
        val deadlines = mutableListOf<Long>(); val stages = mutableListOf<AlertLog>(); val retries = mutableListOf<Long>(); var cancelled = false
        override fun deadline(at: Long) { deadlines += at }
        override fun stages(alert: AlertLog) { stages += alert }
        override fun retry(at: Long) { retries += at }
        override fun cancel() { cancelled = true }
    }
    private class Notices : NotificationGateway {
        var enabled = true; val phases = mutableListOf<Int>(); val failures = mutableListOf<Boolean>(); var cleared = false
        override fun allowed() = enabled
        override fun quiet(alert: AlertLog) { if(enabled) phases += 0 }
        override fun sound(alert: AlertLog) { if(enabled) phases += 1 }
        override fun failure(partial: Boolean) { failures += partial }
        override fun clearFailure() { cleared = true }
    }
    private class Fixture(policy: NotificationBlockedPolicy = NotificationBlockedPolicy.CONTINUE_AFTER_WAIT) {
        val clock = FakeClock(); val store = Store(clock); val alarms = Alarms(); val notices = Notices()
        val calls = mutableListOf<Pair<String,String>>()
        var result: suspend (Guardian) -> SmsOutcome = { SmsOutcome.DRY_RUN }
        val coordinator = LadderCoordinator(store, alarms, notices, object : SmsGateway {
            override suspend fun send(recipient: Guardian, message: String): SmsOutcome { calls += recipient.phone to message; return result(recipient) }
        }, clock, { ZoneId.of("Asia/Seoul") }, Mutex(), { "same DryRun message" }, true, policy)
        suspend fun start() = coordinator.check(scenario = true)
        fun smsTime() { clock.now = store.alerts.getValue(1).plannedSmsAt }
    }
    @Test fun beforeDeadlineOnlySchedulesAndDeadlineStartsQuiet() = runTest {
        val f = Fixture(); f.coordinator.check()
        val at = f.clock.now + 180*60_000
        assertEquals(at, f.alarms.deadlines.single()); assertTrue(f.store.alerts.isEmpty())
        f.clock.now = at - 1; f.coordinator.check(); assertTrue(f.store.alerts.isEmpty())
        f.clock.now++; f.coordinator.check(); assertEquals(listOf(0), f.notices.phases)
    }
    @Test fun delayedAlarmCatchesBothStagesAndPreservesPlannedTimes() = runTest {
        val f = Fixture(); f.start(); val planned = f.store.alerts.getValue(1)
        f.clock.now = planned.plannedSmsAt + 60_000; f.coordinator.check()
        val actual = f.store.alerts.getValue(1)
        assertEquals(listOf(0,1), f.notices.phases); assertEquals(2, actual.stage)
        assertEquals(planned.plannedSoundAt, actual.plannedSoundAt); assertEquals(planned.plannedSmsAt, actual.plannedSmsAt)
        assertEquals(f.clock.now, actual.soundAt); assertEquals(f.clock.now, actual.smsSentAt)
        assertEquals(3,f.calls.size); assertEquals(1, f.calls.map { it.second }.distinct().size)
        f.coordinator.check(); assertEquals(3,f.calls.size)
    }
    @Test fun soundBoundaryDoesNotSendEarly() = runTest {
        val f=Fixture(); f.start(); f.clock.now=f.store.alerts.getValue(1).plannedSoundAt
        f.coordinator.check(); assertEquals(1,f.store.alerts.getValue(1).stage); assertTrue(f.calls.isEmpty())
    }
    @Test fun blockedNotificationsStillReachDryRunWithDefaultPolicy() = runTest {
        val f=Fixture(); f.notices.enabled=false; f.start(); f.smsTime(); f.coordinator.check()
        assertTrue(f.notices.phases.isEmpty()); assertEquals(3,f.calls.size); assertEquals(2,f.store.alerts.getValue(1).stage)
    }
    @Test fun blockedNotificationsSkipOnlyWithExplicitSkipPolicy() = runTest {
        val f=Fixture(NotificationBlockedPolicy.SKIP_AND_WARN); f.notices.enabled=false; f.start()
        assertEquals(4,f.store.alerts.getValue(1).resolution); assertTrue(f.calls.isEmpty()); assertTrue(f.alarms.stages.isEmpty())
    }
    @Test fun exceptionIsolationAndRetriesOnlyFailedRecipients() = runTest {
        val f=Fixture(); f.result={ if(it.name=="test1") error("synthetic failure") else if(it.name=="test3") SmsOutcome.FAILED else SmsOutcome.DRY_RUN }
        f.start(); f.smsTime(); f.coordinator.check()
        assertEquals(3,f.calls.size); assertEquals(listOf(true),f.notices.failures)
        f.clock.now += Params.SMS_RETRY_DELAY_MIN*60_000L - 1; f.coordinator.check(); assertEquals(3,f.calls.size)
        f.result={SmsOutcome.DRY_RUN}; f.clock.now++; f.coordinator.check()
        assertEquals(5,f.calls.size); assertEquals(listOf(2,1,2),f.store.recipients(1).map{it.attempts})
        assertEquals(4,f.store.alerts.getValue(1).smsResult); assertTrue(f.notices.cleared)
        f.clock.now += 10*60_000; f.coordinator.check(); assertEquals(5,f.calls.size)
    }
    @Test fun allFailedNoticeAndPerRecipientAttemptLimit() = runTest {
        val f=Fixture(); f.result={SmsOutcome.FAILED}; f.start(); f.smsTime(); f.coordinator.check()
        assertEquals(false,f.notices.failures.last()); f.clock.now += 5*60_000; f.coordinator.check()
        assertEquals(6,f.calls.size); assertNull(f.store.nextRetry()); assertTrue(f.store.recipients(1).all{it.attempts==2})
    }
    @Test fun permissionFailureIsNotRetried() = runTest {
        val f=Fixture(); f.result={SmsOutcome.PERMISSION_DENIED}; f.start(); f.smsTime(); f.coordinator.check()
        assertNull(f.store.nextRetry()); f.clock.now += 5*60_000; f.coordinator.check(); assertEquals(3,f.calls.size)
    }
    @Test fun lateAckStopsRetriesForTheWholeAlert() = runTest {
        val f=Fixture(); f.result={SmsOutcome.FAILED}; f.start(); f.smsTime(); f.coordinator.check()
        f.store.update(f.store.alerts.getValue(1).copy(lateAckAt=f.clock.now)); f.clock.now += 5*60_000; f.coordinator.check()
        assertEquals(3,f.calls.size); assertNull(f.store.nextRetry())
    }
    @Test fun restartDoesNotRepeatReservedOrCompletedRecipients() = runTest {
        val f=Fixture(); f.start(); f.smsTime(); f.result={throw CancellationException("interrupted")}
        try { f.coordinator.check(); fail("expected interruption") } catch (_:CancellationException) { }
        f.result={SmsOutcome.DRY_RUN}; f.coordinator.check()
        assertEquals(3,f.calls.size); assertEquals(listOf(3,4,4),f.store.recipients(1).map{it.result})
        assertEquals(3,f.store.alerts.getValue(1).smsResult)
    }
    @Test fun forcedRescheduleAndExistingTenMinuteMinimum() = runTest {
        val f=Fixture(); f.coordinator.check(); val first=f.alarms.deadlines.single()
        f.coordinator.check(); assertEquals(1,f.alarms.deadlines.size)
        f.coordinator.check(forceReschedule=true); assertEquals(2,f.alarms.deadlines.size)
        f.coordinator.scheduleFromActivity(first+9*60_000); assertEquals(2,f.alarms.deadlines.size)
        f.coordinator.scheduleFromActivity(first+10*60_000); assertEquals(3,f.alarms.deadlines.size)
    }
    @Test fun disabledMonitoringCancelsAndBudgetDoesNotStartAnotherAlert() = runTest {
        val f=Fixture(); f.start(); f.store.saved=f.store.saved.copy(monitoringEnabled=false); f.coordinator.check()
        assertTrue(f.alarms.cancelled); assertEquals(3,f.store.alerts.getValue(1).resolution); assertTrue(f.calls.isEmpty())
        val budget=Fixture(); budget.store.countOverride=3; budget.start(); assertTrue(budget.store.alerts.isEmpty())
    }
    @Test fun exactPermissionFallbackSelectionHasNoTimingMagic() {
        assertEquals(AlarmDelivery.INEXACT_IDLE, chooseAlarmDelivery(false,true))
        assertEquals(AlarmDelivery.ALARM_CLOCK, chooseAlarmDelivery(true,true))
        assertEquals(AlarmDelivery.EXACT_IDLE, chooseAlarmDelivery(true,false))
    }
}
