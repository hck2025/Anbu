package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityDisplayTest {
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
