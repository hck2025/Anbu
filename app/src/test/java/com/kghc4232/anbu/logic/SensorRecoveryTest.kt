package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorRecoveryTest {
    @Test fun ut05_stepBaselineRebootDecreaseAndIncrement() {
        assertEquals(0, stepDelta(100, -1, false))
        assertEquals(0, stepDelta(100, -1, true))
        assertEquals(5, stepDelta(5, 100, true))
        assertEquals(5, stepDelta(5, 100, false))
        assertEquals(0, stepDelta(100, 100, false))
        assertEquals(30, stepDelta(130, 100, false))
    }

    @Test fun ut05_bootStampToleranceBothDirections() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val baseline = clock.nowMillis()
        val tolerance = Params.STEP_REBOOT_TOLERANCE_MS.toLong()
        assertFalse(isRebooted(baseline, 0, tolerance))
        assertFalse(isRebooted(baseline + tolerance, baseline, tolerance))
        assertFalse(isRebooted(baseline - tolerance, baseline, tolerance))
        assertTrue(isRebooted(baseline + tolerance + 1, baseline, tolerance))
        assertTrue(isRebooted(baseline - tolerance - 1, baseline, tolerance))
    }

    @Test fun ut06_allEightSignalCombinations() {
        val combinations = listOf(
            Triple(false, false, false) to SignalLevel.MINIMAL,
            Triple(false, false, true) to SignalLevel.BASIC,
            Triple(false, true, false) to SignalLevel.BASIC,
            Triple(false, true, true) to SignalLevel.BASIC,
            Triple(true, false, false) to SignalLevel.FULL,
            Triple(true, false, true) to SignalLevel.FULL,
            Triple(true, true, false) to SignalLevel.FULL,
            Triple(true, true, true) to SignalLevel.FULL
        )
        combinations.forEach { (flags, expected) ->
            assertEquals(flags.toString(), expected, detectSignalLevel(flags.first, flags.second, flags.third))
        }
    }

    @Test fun ut07_insecureScreenOnBoundary() {
        assertFalse(shouldCountScreenOffAsUnlock(false, 59_999))
        assertTrue(shouldCountScreenOffAsUnlock(false, 60_000))
        assertTrue(shouldCountScreenOffAsUnlock(false, 60_001))
        assertFalse(shouldCountScreenOffAsUnlock(true, 59_999))
        assertFalse(shouldCountScreenOffAsUnlock(true, 60_000))
        assertFalse(shouldCountScreenOffAsUnlock(true, 600_000))
    }

    @Test fun ut08_firstRunNormalBoundaryAndClockChange() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val last = clock.nowMillis()
        assertEquals(RecoveryAssessment.FirstRun, RecoveryPlanner.assess(last, 0, RecoveryTrigger.BOOT, last))
        assertEquals(RecoveryAssessment.Normal, RecoveryPlanner.assess(last, last, RecoveryTrigger.SERVICE_START, 0))
        clock.advanceMinutes(40)
        assertEquals(RecoveryAssessment.Normal, RecoveryPlanner.assess(clock.nowMillis(), last, RecoveryTrigger.WORKER, 0))
        clock.time = last - 1
        assertEquals(RecoveryAssessment.ClockChanged, RecoveryPlanner.assess(clock.nowMillis(), last, RecoveryTrigger.ALARM, last))
    }

    @Test fun ut08_workersAndAlarmsRespectAliveService() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val last = clock.nowMillis()
        clock.advanceMinutes(40)
        clock.time += 1
        for (trigger in listOf(RecoveryTrigger.WORKER, RecoveryTrigger.ALARM)) {
            assertEquals(RecoveryAssessment.ServiceAliveNoGap, RecoveryPlanner.assess(clock.nowMillis(), last, trigger, last))
            assertEquals(RecoveryAssessment.Gap(GapReason.SUSPECTED_PROCESS_TERMINATION),
                RecoveryPlanner.assess(clock.nowMillis(), last, trigger, 0))
        }
    }

    @Test fun ut08_serviceStartAndBootAlwaysUseElapsedGap() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val last = clock.nowMillis()
        clock.advanceMinutes(180)
        for (alive in listOf(0L, last)) {
            assertEquals(RecoveryAssessment.Gap(GapReason.REBOOT),
                RecoveryPlanner.assess(clock.nowMillis(), last, RecoveryTrigger.BOOT, alive))
            assertEquals(RecoveryAssessment.Gap(GapReason.SUSPECTED_PROCESS_TERMINATION),
                RecoveryPlanner.assess(clock.nowMillis(), last, RecoveryTrigger.SERVICE_START, alive))
        }
    }

    @Test fun ut08_recoveryEvidenceAndAllSignalLevels() {
        assertEquals(RecoveryDecision.KEEP_WITH_NO_ACTIVITY_EVIDENCE, decideRecovery(0, SignalLevel.FULL))
        assertEquals(RecoveryDecision.KEEP_WITH_NO_ACTIVITY_EVIDENCE, decideRecovery(29, SignalLevel.FULL))
        assertEquals(RecoveryDecision.RESET_WITH_ACTIVITY_EVIDENCE, decideRecovery(30, SignalLevel.FULL))
        assertEquals(RecoveryDecision.RESET_WITH_ACTIVITY_EVIDENCE, decideRecovery(31, SignalLevel.FULL))
        assertEquals(RecoveryDecision.RESET_WITHOUT_EVIDENCE, decideRecovery(-1, SignalLevel.FULL))
        for (level in listOf(SignalLevel.BASIC, SignalLevel.MINIMAL)) {
            for (steps in listOf(-1, 0, 29, 30, 100)) {
                assertEquals(RecoveryDecision.RESET_WITHOUT_EVIDENCE, decideRecovery(steps, level))
            }
        }
    }
}
