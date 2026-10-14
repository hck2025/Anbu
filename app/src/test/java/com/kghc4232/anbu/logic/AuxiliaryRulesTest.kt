package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuxiliaryRulesTest {
    @Test fun ut11_feedbackIncrementsAndCapsAtNinety() {
        assertEquals(15, applyFeedback(0))
        assertEquals(30, applyFeedback(15))
        assertEquals(90, applyFeedback(75))
        assertEquals(90, applyFeedback(80))
        assertEquals(90, applyFeedback(90))
    }

    @Test fun ut11_weeklyDecayStopsAtZero() {
        assertEquals(75, decayFeedback(90))
        assertEquals(0, decayFeedback(15))
        assertEquals(0, decayFeedback(5))
        assertEquals(0, decayFeedback(0))
    }

    @Test fun activitySignalRulesExcludeScreenEventsAndNonPositiveSteps() {
        for (type in listOf(SignalType.UNLOCK, SignalType.MOTION, SignalType.CHARGE_ON, SignalType.CHARGE_OFF)) {
            assertTrue(type.name, isActivity(type, 0))
        }
        for (type in listOf(SignalType.SCREEN_ON, SignalType.SCREEN_OFF, SignalType.USER_PRESENT)) {
            assertFalse(type.name, isActivity(type, 100))
        }
        assertFalse(isActivity(SignalType.STEP_DELTA, -1))
        assertFalse(isActivity(SignalType.STEP_DELTA, 0))
        assertTrue(isActivity(SignalType.STEP_DELTA, 1))
    }

    @Test fun passiveConfirmUsesCumulativeStepsAndOnlyUnlockOtherwise() {
        assertEquals(setOf(SignalType.UNLOCK), PASSIVE_CONFIRM_TYPES)
        assertTrue(isPassiveConfirm(SignalType.UNLOCK, 0))
        assertFalse(isPassiveConfirm(SignalType.STEP_DELTA, 19))
        assertTrue(isPassiveConfirm(SignalType.STEP_DELTA, 20))
        assertTrue(isPassiveConfirm(SignalType.STEP_DELTA, 21))
        for (type in listOf(SignalType.CHARGE_ON, SignalType.CHARGE_OFF, SignalType.MOTION,
            SignalType.SCREEN_ON, SignalType.SCREEN_OFF, SignalType.USER_PRESENT)) {
            assertFalse(type.name, isPassiveConfirm(type, 100))
        }
    }

    @Test fun dayKeyUsesLocalEpochDayAndMidnightChangesSlot() {
        val clock = FakeClock("1970-01-01T23:59:00")
        assertEquals(0, dayKey(clock.nowMillis(), TEST_ZONE))
        assertEquals(47, slotOf(clock.nowMillis(), TEST_ZONE))
        clock.advanceMinutes(1)
        assertEquals(1, dayKey(clock.nowMillis(), TEST_ZONE))
        assertEquals(0, slotOf(clock.nowMillis(), TEST_ZONE))
    }

    @Test fun slotsChangeAtThirtyMinuteBoundaries() {
        val clock = FakeClock("2026-10-14T00:29:59")
        assertEquals(0, slotOf(clock.nowMillis(), TEST_ZONE))
        clock.time += 1_000
        assertEquals(1, slotOf(clock.nowMillis(), TEST_ZONE))
        clock.advanceMinutes(30)
        assertEquals(2, slotOf(clock.nowMillis(), TEST_ZONE))
    }

    @Test fun onlySaturdayAndSundayAreWeekend() {
        val clock = FakeClock("2026-10-16T12:00:00")
        assertEquals(DayType.WEEKDAY, dayTypeOf(clock.nowMillis(), TEST_ZONE))
        clock.advanceMinutes(24 * 60)
        assertEquals(DayType.WEEKEND, dayTypeOf(clock.nowMillis(), TEST_ZONE))
        clock.advanceMinutes(24 * 60)
        assertEquals(DayType.WEEKEND, dayTypeOf(clock.nowMillis(), TEST_ZONE))
        clock.advanceMinutes(24 * 60)
        assertEquals(DayType.WEEKDAY, dayTypeOf(clock.nowMillis(), TEST_ZONE))
    }

    @Test fun blockedNotificationPolicyHasSingleDefault() {
        assertEquals(NotificationBlockedPolicy.SEND_SMS_AFTER_WAIT, NOTIFICATION_BLOCKED_POLICY)
    }
}
