package com.kghc4232.anbu.recovery

import com.kghc4232.anbu.data.db.MonitoringGap
import com.kghc4232.anbu.data.settings.SettingsSnapshot
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class RecoveryCoordinatorTest {
    private class FakeClock(var now: Long = 1_800_000_000_000L) : Clock {
        override fun nowMillis() = now
    }
    private class Store(var saved: SettingsSnapshot) : RecoveryStore {
        val gaps = mutableListOf<MonitoringGap>()
        override suspend fun snapshot() = saved
        override suspend fun heartbeat(at: Long) { saved = saved.copy(lastHeartbeatTs = at) }
        override suspend fun safetyNetRun(at: Long) { saved = saved.copy(lastSafetyNetRunTs = at) }
        override suspend fun saveRecovery(activity: Long, raw: Int, boot: Long, heartbeat: Long) {
            saved = saved.copy(lastActivityTs = activity, lastStepRaw = raw, lastBootStamp = boot, lastHeartbeatTs = heartbeat)
        }
        override suspend fun recordGap(gap: MonitoringGap) { gaps += gap }
        override suspend fun noticeShown(at: Long) { saved = saved.copy(lastGapNoticeTs = at) }
    }
    private class Fixture {
        val clock = FakeClock()
        var boot = 1_700_000_000_000L
        val store = Store(SettingsSnapshot(monitoringEnabled = true, lastActivityTs = clock.now - 3_600_000,
            lastHeartbeatTs = clock.now - 15 * 60_000, lastStepRaw = 100, lastBootStamp = boot))
        val alive = ServiceAliveTracker()
        var sample: RecoveryStepSample? = null
        var notices = 0
        var notificationAllowed = true
        val heartbeats = mutableListOf<Boolean>()
        val recovery = RecoveryCoordinator(store, { sample }, { notices++; notificationAllowed }, clock,
            { boot }, alive, Mutex(), { heartbeats += it })
        fun gap() { store.saved = store.saved.copy(lastHeartbeatTs = clock.now - 41 * 60_000) }
    }

    @Test fun deadWorkerPreservesObservationUntilGapThreshold() = runTest {
        val f = Fixture(); val observed = f.store.saved.lastHeartbeatTs
        assertEquals(RecoveryOutcome.WAITING, f.recovery.recover(RecoveryTrigger.WORKER))
        assertEquals(observed, f.store.saved.lastHeartbeatTs)
        assertEquals(f.clock.now, f.store.saved.lastSafetyNetRunTs)
        f.clock.now += 26 * 60_000
        assertEquals(RecoveryOutcome.GAP_RECORDED, f.recovery.recover(RecoveryTrigger.WORKER))
        assertEquals(observed, f.store.gaps.single().startTs)
        assertEquals(0, f.store.gaps.single().reason)
    }
    @Test fun delayedDozeWorkerWithLiveServiceDoesNotInventGapAndFlushes() = runTest {
        val f = Fixture(); f.gap(); f.alive.started(f.clock.now - 60 * 60_000)
        assertEquals(RecoveryOutcome.HEARTBEAT, f.recovery.recover(RecoveryTrigger.WORKER))
        assertTrue(f.store.gaps.isEmpty())
        assertEquals(listOf(false), f.heartbeats)
        assertEquals(f.clock.now, f.store.saved.lastHeartbeatTs)
    }
    @Test fun zeroStepsKeepActivityWhileThirtyStepsReset() = runTest {
        for (delta in listOf(0, 29, 30)) {
            val f = Fixture(); f.gap(); val activity = f.store.saved.lastActivityTs
            f.sample = RecoveryStepSample(100 + delta, f.boot)
            f.recovery.recover(RecoveryTrigger.SERVICE_START)
            assertEquals(delta, f.store.gaps.single().stepEvidence)
            assertEquals(if (delta < 30) 0 else 1, f.store.gaps.single().recoveredAs)
            assertEquals(if (delta < 30) activity else f.clock.now, f.store.saved.lastActivityTs)
        }
    }
    @Test fun missingSensorOrNonFullLevelResetsWithoutEvidence() = runTest {
        for (level in SignalLevel.entries) {
            val f = Fixture(); f.gap(); f.store.saved = f.store.saved.copy(signalLevel = level)
            if (level != SignalLevel.FULL) f.sample = RecoveryStepSample(130, f.boot)
            f.recovery.recover(RecoveryTrigger.SERVICE_START)
            assertEquals(-1, f.store.gaps.single().stepEvidence)
            assertEquals(2, f.store.gaps.single().recoveredAs)
            assertEquals(f.clock.now, f.store.saved.lastActivityTs)
        }
    }
    @Test fun rebootIsRecognizedEvenWhenPeriodicWorkerWinsRace() = runTest {
        val f = Fixture(); f.gap(); f.boot += 1_000_000
        f.sample = RecoveryStepSample(3, f.boot)
        f.recovery.recover(RecoveryTrigger.WORKER)
        assertEquals(1, f.store.gaps.single().reason)
        // The approved pure function counts the post-reboot raw value as the delta.
        assertEquals(3, f.store.gaps.single().stepEvidence)
        assertEquals(0, f.store.gaps.single().recoveredAs)
        assertEquals(f.boot, f.store.saved.lastBootStamp)
    }
    @Test fun backwardClockRecordsReasonThreeAndSynchronizesLiveEngine() = runTest {
        val f = Fixture(); f.alive.started(f.clock.now - 1000)
        f.store.saved = f.store.saved.copy(lastHeartbeatTs = f.clock.now + 60_000)
        f.recovery.recover(RecoveryTrigger.WORKER)
        assertEquals(3, f.store.gaps.single().reason)
        assertEquals(2, f.store.gaps.single().recoveredAs)
        assertEquals(listOf(true), f.heartbeats)
    }
    @Test fun noticeIsDailyAndDeniedPermissionDoesNotConsumeQuota() = runTest {
        val f = Fixture(); f.notificationAllowed = false
        f.recovery.recover(RecoveryTrigger.WORKER)
        assertEquals(0L, f.store.saved.lastGapNoticeTs)
        f.notificationAllowed = true
        f.recovery.recover(RecoveryTrigger.WORKER)
        f.recovery.recover(RecoveryTrigger.WORKER)
        assertEquals(2, f.notices)
        f.clock.now += 24 * 60 * 60_000L + 1
        f.recovery.recover(RecoveryTrigger.WORKER)
        assertEquals(3, f.notices)
    }
    @Test fun disabledAndTransitionDoNotRecoverOrNotify() = runTest {
        val f = Fixture(); f.gap(); f.store.saved = f.store.saved.copy(monitoringEnabled = false)
        assertEquals(RecoveryOutcome.DISABLED, f.recovery.recover(RecoveryTrigger.BOOT))
        f.store.saved = f.store.saved.copy(monitoringEnabled = true); f.alive.beginStart()
        assertEquals(RecoveryOutcome.TRANSITION, f.recovery.recover(RecoveryTrigger.WORKER))
        assertTrue(f.store.gaps.isEmpty()); assertEquals(0, f.notices)
    }
    @Test fun firstServiceStartCreatesBaselineAndNormalStopPreventsLiveShortcut() = runTest {
        val f = Fixture(); f.store.saved = f.store.saved.copy(lastHeartbeatTs = 0)
        f.recovery.recover(RecoveryTrigger.SERVICE_START)
        assertEquals(f.clock.now, f.store.saved.lastHeartbeatTs)
        assertEquals(-1, f.store.saved.lastStepRaw)
        f.alive.started(f.clock.now); f.alive.beginStop(); f.alive.stopped(); f.gap()
        f.recovery.recover(RecoveryTrigger.WORKER)
        assertEquals(1, f.store.gaps.size)
    }
}
