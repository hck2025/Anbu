package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimeTest {
    @Test fun ut01_overnightAndMultipleDays() {
        val clock = FakeClock("2026-10-14T22:00:00")
        val start = clock.nowMillis()
        clock.advanceMinutes(10 * 60)
        assertEquals(480, sleepOverlapMinutes(start, clock.nowMillis(), 1380, 420, TEST_ZONE))
        clock.advanceMinutes(24 * 60)
        assertEquals(960, sleepOverlapMinutes(start, clock.nowMillis(), 1380, 420, TEST_ZONE))
    }

    @Test fun ut01_startAlreadyInsidePreviousNight() {
        val clock = FakeClock("2026-10-14T02:00:00")
        val start = clock.nowMillis()
        clock.advanceMinutes(6 * 60)
        assertEquals(300, sleepOverlapMinutes(start, clock.nowMillis(), 1380, 420, TEST_ZONE))
    }

    @Test fun ut01_noOverlapOrNoSleep() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val start = clock.nowMillis()
        clock.advanceMinutes(14 * 60)
        assertEquals(0, sleepOverlapMinutes(start, clock.nowMillis(), 1380, 420, TEST_ZONE))
        assertEquals(0, sleepOverlapMinutes(start, clock.nowMillis(), 420, 420, TEST_ZONE))
        assertEquals(0, sleepOverlapMinutes(start, start, 1380, 420, TEST_ZONE))
    }

    @Test fun ut01_daytimeWindowAndPartialOverlap() {
        val clock = FakeClock("2026-10-14T11:30:00")
        val start = clock.nowMillis()
        clock.advanceMinutes(90)
        assertEquals(60, sleepOverlapMinutes(start, clock.nowMillis(), 720, 840, TEST_ZONE))
    }

    @Test fun ut02_deadlineConvergesAfterWakeUp() {
        val clock = FakeClock("2026-10-14T22:00:00")
        val start = clock.nowMillis()
        clock.advanceMinutes(14 * 60)
        val deadline = computeDeadline(start, 360, 1380, 420, TEST_ZONE)
        assertEquals(clock.nowMillis(), deadline)
        assertEquals(360, ((deadline - start) / MINUTE_MS).toInt() -
            sleepOverlapMinutes(start, deadline, 1380, 420, TEST_ZONE))
        assertFalse(isInSleepWindow(deadline, 1380, 420, TEST_ZONE))
    }

    @Test fun ut02_noSleepIsSimpleAddition() {
        val clock = FakeClock("2026-10-14T22:00:00")
        val start = clock.nowMillis()
        clock.advanceMinutes(360)
        assertEquals(clock.nowMillis(), computeDeadline(start, 360, 420, 420, TEST_ZONE))
    }

    @Test fun ut02_stopsAfterFourIterations() {
        val clock = FakeClock("2026-10-14T00:00:00")
        val start = clock.nowMillis()
        clock.advanceMinutes(54 * 60)
        assertEquals(clock.nowMillis(), computeDeadline(start, 720, 60, 0, TEST_ZONE))
    }

    @Test fun sleepWindowBoundariesAndEqualMinutes() {
        val clock = FakeClock("2026-10-14T23:00:00")
        assertTrue(isInSleepWindow(clock.nowMillis(), 1380, 420, TEST_ZONE))
        clock.advanceMinutes(8 * 60)
        assertFalse(isInSleepWindow(clock.nowMillis(), 1380, 420, TEST_ZONE))
        assertFalse(isInSleepWindow(clock.nowMillis(), 420, 420, TEST_ZONE))
        clock.advanceMinutes(5 * 60)
        assertTrue(isInSleepWindow(clock.nowMillis(), 720, 840, TEST_ZONE))
        clock.advanceMinutes(2 * 60)
        assertFalse(isInSleepWindow(clock.nowMillis(), 720, 840, TEST_ZONE))
    }
}
