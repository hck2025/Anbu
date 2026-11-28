package com.kghc4232.anbu.collector

import com.kghc4232.anbu.data.db.*
import com.kghc4232.anbu.data.settings.SettingsSnapshot
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class CollectorEngineTest {
    @Test fun settingsRefreshUsesNewSleepAndThresholdWithoutLosingActivity() = runTest {
        val store=FakeStore(); val clock=FakeClock()
        val states=mutableListOf<CollectorState>()
        val configured=CollectorEngine(store,clock,ZoneId.of("Asia/Seoul"),PreviewAlarmGateway(),false,{states+=it})
        configured.start(false,true,true,true)
        val activity=store.snapshot.lastActivityTs
        store.snapshot=store.snapshot.copy(baseThresholdMin=540,sleepStartMin=1380,sleepEndMin=420)
        configured.refreshSettings()
        assertEquals(540,states.last().thresholdMinutes)
        assertEquals(activity,states.last().lastActivity)
        configured.stop()
        assertEquals(activity,store.snapshot.lastActivityTs)
    }
    @Test fun secureScreenUseDoesNotConfirmAndAlertGapRemainsExcludedFromLearning() = runTest {
        val clock=FakeClock(); val store=FakeStore(SettingsSnapshot(lastActivityTs=clock.now-180*60_000L,sleepStartMin=0,sleepEndMin=0))
        val engine=engine(store,clock); engine.start(false,true,true)
        store.alertAt=clock.now-20_000
        engine.signal(SignalType.SCREEN_ON); clock.now+=60_000; engine.signal(SignalType.SCREEN_OFF)
        assertNull(store.confirmedAt)
        engine.signal(SignalType.USER_PRESENT)
        assertEquals(clock.now,store.confirmedAt)
        assertTrue(store.gaps.single().triggeredAlert)
    }
    @Test fun responseActivitySurvivesLaterHeartbeatAndStopFlushes() = runTest {
        val store=FakeStore(); val clock=FakeClock(); val engine=engine(store,clock)
        engine.start(false,true,true)
        clock.now += 100_000; engine.confirmedActivity(clock.now)
        val confirmed=clock.now
        clock.now += 100_000; engine.heartbeat(false); engine.stop()
        assertEquals(confirmed,store.snapshot.lastActivityTs)
    }
    @Test fun passiveUnlockAndMovementRequireStrongPostAlertEvidence() = runTest {
        val store=FakeStore(); val clock=FakeClock(); val engine=engine(store,clock)
        engine.start(false,true,true,true)
        store.alertAt=clock.now
        engine.signal(SignalType.MOTION); engine.signal(SignalType.CHARGE_ON)
        assertNull(store.confirmedAt)
        engine.signal(SignalType.MOTION_WINDOW) // window starts before alert, excluded
        assertNull(store.confirmedAt)
        clock.now += 60_000; engine.signal(SignalType.MOTION_WINDOW)
        assertNull(store.confirmedAt)
        clock.now += 60_000; engine.signal(SignalType.MOTION_WINDOW)
        assertEquals(clock.now,store.confirmedAt)
        store.confirmedAt=null; store.alertAt=clock.now
        engine.signal(SignalType.USER_PRESENT)
        assertEquals(clock.now,store.confirmedAt)
    }
    @Test fun strongMovementConfirmsWithoutStepsAndDoesNotDoubleCountCounter() = runTest {
        val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock)
        engine.start(true, true, false, true)
        store.alertAt = clock.now - 20_000
        engine.signal(SignalType.MOTION)
        assertNull(store.confirmedAt)
        engine.signal(SignalType.STEP_DELTA, 100)
        engine.signal(SignalType.STEP_DELTA, 103)
        engine.signal(SignalType.MOTION_WINDOW)
        assertNull(store.confirmedAt)
        clock.now += 60_000
        engine.signal(SignalType.MOTION_WINDOW)
        assertEquals(clock.now, store.confirmedAt)
        engine.flush()
        assertEquals(20, store.slots.sumOf { it.stepSum })
    }
    @Test fun workerHeartbeatFlushesBufferAndAdoptsClockRecoveryBeforeSaving() = runTest {
        val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock)
        engine.start(false, false, false)
        engine.signal(SignalType.MOTION)
        assertTrue(store.slots.isEmpty())
        engine.heartbeat(false)
        assertEquals(1, store.slots.sumOf { it.eventCount })
        clock.now -= 60_000
        store.snapshot = store.snapshot.copy(lastActivityTs = clock.now, lastHeartbeatTs = clock.now)
        engine.heartbeat(true)
        assertEquals(clock.now, store.snapshot.lastActivityTs)
        engine.stop()
        assertEquals(clock.now, store.snapshot.lastActivityTs)
    }
    private class FakeClock(var now: Long = Instant.parse("2026-10-16T03:29:00Z").toEpochMilli()) : Clock {
        override fun nowMillis() = now
    }
    private class FakeStore(var snapshot: SettingsSnapshot = SettingsSnapshot(sleepStartMin = 0, sleepEndMin = 0)) : CollectorStore {
        val events = mutableListOf<ActivityEvent>()
        val gaps = mutableListOf<GapLog>()
        val slots = mutableListOf<SlotSummary>()
        var alertAt: Long? = null
        var confirmedAt: Long? = null
        var monitoringGap = false
        override suspend fun settings() = snapshot
        override suspend fun movementUnits(day: Int) = slots.filter { it.dayKey == day }.sumOf { it.stepSum }
        override suspend fun saveState(activity: Long, raw: Int, boot: Long, heartbeat: Long) {
            snapshot = snapshot.copy(lastActivityTs = activity, lastStepRaw = raw, lastBootStamp = boot, lastHeartbeatTs = heartbeat)
        }
        override suspend fun saveMovement(at: Long) { snapshot = snapshot.copy(lastMovementTs = at) }
        override suspend fun saveLevel(level: SignalLevel, lockSecure: Boolean) { snapshot = snapshot.copy(signalLevel = level, lockSecure = lockSecure) }
        override suspend fun insertEvent(event: ActivityEvent) { events += event }
        override suspend fun insertGap(gap: GapLog) { gaps += gap }
        override suspend fun hasMonitoringGap(start: Long, end: Long) = monitoringGap
        override suspend fun openAlertTime() = alertAt
        override suspend fun confirmPassive(expectedAlertAt: Long, at: Long) { confirmedAt = at; alertAt = null }
        override suspend fun addSlot(slot: SlotSummary) { slots += slot }
        override suspend fun rawEventCount() = events.size
    }
    private fun engine(store: FakeStore, clock: FakeClock, raw: Boolean = true) = CollectorEngine(
        store, clock, ZoneId.of("Asia/Seoul"), PreviewAlarmGateway(), raw, {})

    @Test fun movementTimestampUpdatesImmediatelyWithoutWaitingForLearningFlush() = runTest {
        val store = FakeStore(); val clock = FakeClock(); var live = CollectorState()
        val engine = CollectorEngine(store, clock, ZoneId.of("Asia/Seoul"), PreviewAlarmGateway(), false, { live = it })
        engine.start(true, true, true, true)
        engine.signal(SignalType.STEP_DELTA, 100)
        assertEquals(0L, store.snapshot.lastMovementTs)
        clock.now += 1_000
        engine.signal(SignalType.STEP_DELTA, 101)
        assertEquals(clock.now, live.lastActivity)
        assertEquals(clock.now, live.lastMovement)
        assertEquals(clock.now, store.snapshot.lastMovementTs)
        assertTrue(store.slots.isEmpty())
        clock.now += 1_000
        engine.signal(SignalType.MOTION)
        val movementAt = clock.now
        assertEquals(movementAt, store.snapshot.lastMovementTs)
        clock.now += 1_000
        engine.signal(SignalType.CHARGE_ON)
        assertEquals(movementAt, store.snapshot.lastMovementTs)
        val restarted = engine(store, clock, false)
        restarted.start(true, true, true, true)
        assertEquals(movementAt, store.snapshot.lastMovementTs)
    }

    @Test fun rareActivitiesPersistImmediatelyInDebugAndRelease() = runTest {
        for (raw in listOf(true, false)) {
            val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock, raw)
            engine.start(false, true, true)
            for (type in listOf(SignalType.USER_PRESENT, SignalType.CHARGE_ON, SignalType.CHARGE_OFF)) {
                clock.now += 1_000
                engine.signal(type)
                assertEquals(clock.now, store.snapshot.lastActivityTs)
            }
            assertEquals(3, store.slots.sumOf { it.eventCount })
            assertEquals(3, store.events.size)
        }
    }

    @Test fun liveMovementIncludesSavedBaselineWithoutWaitingForFlushOrCountingStepsTwice() = runTest {
        val store = FakeStore(); val clock = FakeClock()
        val today = dayKey(clock.now, ZoneId.of("Asia/Seoul"))
        store.slots += SlotSummary(today, 0, 0, 1, 30)
        var live = CollectorState()
        val engine = CollectorEngine(store, clock, ZoneId.of("Asia/Seoul"), PreviewAlarmGateway(), false, { live = it })
        engine.start(true, true, true, true)
        clock.now += 1_000
        engine.signal(SignalType.STEP_DELTA, 100)
        engine.signal(SignalType.STEP_DELTA, 102)
        assertEquals(30, live.movementUnits)
        engine.signal(SignalType.MOTION_WINDOW)
        assertEquals(40, live.movementUnits)
        assertEquals(30, store.slots.sumOf { it.stepSum })
        assertEquals(2, live.bufferedEvents)
        engine.flush()
        assertEquals(40, live.movementUnits)
        assertEquals(40, store.slots.sumOf { it.stepSum })
        clock.now += 86_400_000L
        engine.signal(SignalType.MOTION_WINDOW)
        assertEquals(dayKey(clock.now, ZoneId.of("Asia/Seoul")), live.movementDay)
        assertEquals(10, live.movementUnits)
    }

    @Test fun stepOnlyLiveMovementKeepsExistingFlushCadence() = runTest {
        val store = FakeStore(); val clock = FakeClock(); var live = CollectorState()
        val engine = CollectorEngine(store, clock, ZoneId.of("Asia/Seoul"), PreviewAlarmGateway(), false, { live = it })
        engine.start(true, false, true)
        engine.signal(SignalType.STEP_DELTA, 100)
        clock.now += 1_000
        engine.signal(SignalType.STEP_DELTA, 103)
        assertEquals(3, live.movementUnits)
        assertTrue(store.slots.isEmpty())
        clock.now += 300_000
        engine.signal(SignalType.STEP_DELTA, 104)
        assertEquals(4, live.movementUnits)
        assertEquals(4, store.slots.sumOf { it.stepSum })
    }

    @Test fun screenOnAloneAndShortScreenSessionsDoNotCount() = runTest {
        val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock)
        engine.start(false, false, false)
        assertEquals(SignalLevel.MINIMAL, store.snapshot.signalLevel)
        engine.signal(SignalType.SCREEN_ON)
        clock.now += 5_000
        engine.signal(SignalType.SCREEN_OFF)
        assertTrue(store.events.isEmpty())
        engine.signal(SignalType.SCREEN_ON)
        clock.now += 20_000
        engine.signal(SignalType.SCREEN_OFF)
        assertEquals(EventType.SCREEN_USE, store.events.single().type)
        assertEquals(clock.now, store.snapshot.lastActivityTs)
        assertEquals(1, store.slots.sumOf { it.eventCount })
    }

    @Test fun alertTriggeredScreenDoesNotBecomeAnUnlock() = runTest {
        val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock)
        engine.start(false, true, false)
        store.alertAt = clock.now - 9_000
        engine.signal(SignalType.SCREEN_ON)
        clock.now += 60_000
        engine.signal(SignalType.SCREEN_OFF)
        assertTrue(store.events.isEmpty())
        assertEquals(SignalLevel.BASIC, store.snapshot.signalLevel)
    }

    @Test fun rebootedCounterUsesPureDeltaAndPersistsBaseline() = runTest {
        val store = FakeStore(SettingsSnapshot(lastStepRaw = 100, lastBootStamp = 1_000_000))
        val clock = FakeClock(); val engine = engine(store, clock)
        engine.start(true, true, true)
        engine.signal(SignalType.STEP_DELTA, 3, 2_000_000)
        engine.signal(SignalType.STEP_DELTA, 5, 2_000_000)
        engine.flush()
        assertEquals(listOf(3, 2), store.events.filter { it.type < 0 }.map { it.value })
        assertEquals(1, store.events.count { it.type == EventType.MOTION })
        assertEquals(5, store.slots.sumOf { it.stepSum })
        assertEquals(5, store.snapshot.lastStepRaw)
        assertEquals(2_000_000L, store.snapshot.lastBootStamp)
        assertEquals(SignalLevel.FULL, store.snapshot.signalLevel)
    }

    @Test fun firstCounterSampleIsNotActivityAndFiveMinuteFlushIsEventDriven() = runTest {
        val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock)
        engine.start(true, false, true)
        engine.signal(SignalType.STEP_DELTA, 120, 2_000_000)
        assertTrue(store.events.isEmpty())
        clock.now += 300_000
        engine.signal(SignalType.STEP_DELTA, 122, 2_000_000)
        assertEquals(2, store.slots.single().stepSum)
        assertEquals(122, store.snapshot.lastStepRaw)
    }

    @Test fun flushRetainsSlotBoundariesAndReleaseStoresUserEventsWithoutRawDetails() = runTest {
        val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock, raw = false)
        engine.start(false, false, true)
        engine.signal(SignalType.USER_PRESENT)
        clock.now += 60_000
        engine.signal(SignalType.CHARGE_ON)
        engine.stop()
        assertEquals(listOf(EventType.UNLOCK, EventType.CHARGE_ON), store.events.map { it.type })
        assertEquals(2, store.slots.size)
        assertNotEquals(store.slots[0].slot, store.slots[1].slot)
        assertEquals(2, store.slots.sumOf { it.eventCount })
        assertEquals(clock.now, store.snapshot.lastActivityTs)
    }

    @Test fun gapReliabilityAndTriggeredAlertArePreserved() = runTest {
        val clock = FakeClock()
        val store = FakeStore(SettingsSnapshot(lastActivityTs = clock.now - 3_600_000, sleepStartMin = 0, sleepEndMin = 0))
        store.monitoringGap = true; store.alertAt = clock.now - 120_000
        val engine = engine(store, clock)
        engine.start(false, true, true)
        engine.signal(SignalType.MOTION)
        assertEquals(60, store.gaps.single().gapMin)
        assertFalse(store.gaps.single().reliable)
        assertTrue(store.gaps.single().triggeredAlert)
    }

    @Test fun screenUsePersistsAtFifteenSecondsWithOrWithoutSecureLock() = runTest {
        for (secure in listOf(true, false)) {
            val clock = FakeClock(); val store = FakeStore(); val engine = engine(store, clock, false)
            engine.start(false, false, secure)
            engine.signal(SignalType.SCREEN_OFF) // Unknown pre-start session must not count.
            engine.signal(SignalType.SCREEN_ON)
            clock.now += 5_000
            engine.signal(SignalType.SCREEN_OFF)
            assertTrue(store.events.isEmpty())
            engine.signal(SignalType.SCREEN_ON)
            clock.now += 15_000
            engine.signal(SignalType.SCREEN_OFF)
            assertEquals(EventType.SCREEN_USE, store.events.single().type)
            assertEquals(clock.now, store.snapshot.lastActivityTs)
            assertNull(store.confirmedAt)
        }
    }

    @Test fun movementIsOneUserRowPerFlushInBothBuildsAndOnlyDebugKeepsDetails() = runTest {
        for (raw in listOf(false, true)) {
            val store = FakeStore(); val clock = FakeClock(); val engine = engine(store, clock, raw)
            engine.start(true, true, true, true)
            engine.signal(SignalType.STEP_DELTA, 100)
            clock.now += 1_000
            engine.signal(SignalType.STEP_DELTA, 101)
            engine.signal(SignalType.MOTION)
            engine.signal(SignalType.MOTION_WINDOW)
            assertTrue(store.events.none { it.type > 0 })
            val movementAt = clock.now
            clock.now += 300_000
            engine.flush()
            assertEquals(listOf(EventType.MOTION), store.events.filter { it.type > 0 }.map { it.type })
            assertEquals(movementAt, store.events.single { it.type > 0 }.ts)
            assertEquals(if (raw) 3 else 0, store.events.count { it.type < 0 })
            engine.flush()
            assertEquals(1, store.events.count { it.type > 0 })
        }
    }
}
