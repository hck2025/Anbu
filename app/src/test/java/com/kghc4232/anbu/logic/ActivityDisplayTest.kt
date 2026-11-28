package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityDisplayTest {
    @Test fun relativeMinutesTickAndClockRollbackDoesNotShowNegativeAge() {
        val clock = FakeClock("2026-11-29T12:00:00")
        val at = clock.nowMillis()
        assertEquals(0L, minutesAgo(at, clock.nowMillis()))
        clock.advanceMinutes(3)
        assertEquals(3L, minutesAgo(at, clock.nowMillis()))
        assertEquals(0L, minutesAgo(clock.nowMillis(), at))
    }

    @Test fun onlyMovementSignalsUpdateMovementTimestamp() {
        for (type in SignalType.entries) {
            assertEquals(type.name, type in setOf(SignalType.MOTION, SignalType.STEP_DELTA, SignalType.MOTION_WINDOW), isMovement(type, 1))
        }
        assertEquals(false, isMovement(SignalType.STEP_DELTA, 0))
        assertEquals(false, isMovement(SignalType.STEP_DELTA, -1))
        assertEquals(false, isMovement(SignalType.MOTION_WINDOW, 0))
    }
    @Test fun bufferedMovementIsVisibleAndFlushDoesNotDoubleCount() {
        assertEquals(40, displayedMovementUnits(30, 20261128, 20261128, 40, true))
        assertEquals(40, displayedMovementUnits(40, 20261128, 20261128, 40, true))
        assertEquals(50, displayedMovementUnits(50, 20261128, 20261128, 40, true))
    }

    @Test fun previousDayAndStoppedCollectorUsePersistedToday() {
        assertEquals(0, displayedMovementUnits(0, 20261129, 20261128, 40, true))
        assertEquals(30, displayedMovementUnits(30, 20261128, 20261128, 40, false))
    }
}
