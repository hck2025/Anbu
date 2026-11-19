package com.kghc4232.anbu.logic

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class MovementClassifierTest {
    private fun samples(frequency: Double, amplitude: Double = 1.0): List<MovementSample> {
        val clock = FakeClock(1_000_000L)
        return List(200) { i -> clock.time += 40; MovementSample(clock.nowMillis(), 9.81 + amplitude * sin(2*PI*frequency*i/25)) }
    }
    @Test fun walkingPeriodIsAccepted() { assertTrue(walkingLikeWindow(samples(1.5))) }
    @Test fun stationaryNoiseIsRejected() { assertFalse(walkingLikeWindow(samples(1.5, 0.02))) }
    @Test fun singleImpactIsRejected() {
        assertFalse(walkingLikeWindow(samples(0.0).mapIndexed { i,s -> if (i == 80) s.copy(magnitude = 18.0) else s }))
    }
    @Test fun VibrationIsNotWalking() { assertFalse(walkingLikeWindow(samples(7.0))) }
    @Test fun missingOrMalformedWindowIsNotEvidence() {
        assertFalse(walkingLikeWindow(samples(1.5).take(80)))
        assertFalse(walkingLikeWindow(samples(1.5).reversed()))
        assertFalse(walkingLikeWindow(samples(1.5).map { it.copy(magnitude = Double.NaN) }))
    }
    @Test fun movementUnitsKeepExistingBoundaryAndWeakSignalsNeverConfirm() {
        assertFalse(isPassiveConfirm(SignalType.MOTION_WINDOW, 19))
        assertTrue(isPassiveConfirm(SignalType.MOTION_WINDOW, 20))
        assertTrue(isPassiveConfirm(SignalType.STEP_DELTA, 20))
        listOf(SignalType.MOTION, SignalType.CHARGE_ON, SignalType.CHARGE_OFF).forEach { assertFalse(isPassiveConfirm(it, 100)) }
    }
    @Test fun optionalStepsDoNotGateFullMovementSensing() {
        assertEquals(SignalLevel.FULL, detectSignalLevel(false, false, false, true))
        assertEquals(SignalLevel.BASIC, detectSignalLevel(false, true, false, false))
        assertEquals(SignalLevel.MINIMAL, detectSignalLevel(false, false, false, false))
        assertEquals(RecoveryDecision.RESET_WITHOUT_EVIDENCE, decideRecovery(-1, SignalLevel.FULL))
    }
}
