package com.kghc4232.anbu.logic

import org.junit.Assert.*
import org.junit.Test

class AlertResponseTest {
    @Test fun deepLinksOnlyOpenAValidatedPositiveAlertId() {
        assertEquals(7L,checkInDeepLinkId("anbu","check-in",listOf("7")))
        assertNull(checkInDeepLinkId("https","check-in",listOf("7")))
        assertNull(checkInDeepLinkId("anbu","other",listOf("7")))
        listOf("0","-1","bad","999999999999999999999").forEach { assertNull(checkInDeepLinkId("anbu","check-in",listOf(it))) }
        assertNull(checkInDeepLinkId("anbu","check-in",emptyList()))
        assertNull(checkInDeepLinkId("anbu","check-in",listOf("1","2")))
    }
    private class FakeClock(var now: Long) : Clock { override fun nowMillis() = now }
    @Test fun countdownUsesAbsoluteSmsDeadlineAndRoundsUp() {
        val clock = FakeClock(1000)
        assertEquals(3, remainingSeconds(4000,clock.nowMillis()))
        clock.now++; assertEquals(3,remainingSeconds(4000,clock.nowMillis()))
        clock.now=3999; assertEquals(1,remainingSeconds(4000,clock.nowMillis()))
        clock.now=4000; assertEquals(0,remainingSeconds(4000,clock.nowMillis()))
        clock.now=6000; assertEquals(0,remainingSeconds(4000,clock.nowMillis()))
    }
    @Test fun buttonAndPassiveResolveOnlyUnresolvedEarlyStages() {
        for (source in ResponseSource.entries) for (stage in 0..1) {
            assertEquals(ResponseChange.RESOLVE,responseChange(stage,false,false,source))
            assertEquals(ResponseChange.NONE,responseChange(stage,true,false,source))
        }
    }
    @Test fun lateAckNeverResolvesOrLearnsAgainAndPassiveCannotLateAck() {
        assertEquals(ResponseChange.LATE_ACK,responseChange(2,true,false,ResponseSource.BUTTON))
        assertEquals(ResponseChange.NONE,responseChange(2,true,true,ResponseSource.BUTTON))
        assertEquals(ResponseChange.NONE,responseChange(2,true,false,ResponseSource.PASSIVE))
    }
    @Test fun confirmationActionRequiresKnownActionAndPositiveTarget() {
        assertTrue(isConfirmationAction(CONFIRM_ALERT_ACTION,1))
        assertFalse(isConfirmationAction(CONFIRM_ALERT_ACTION,0))
        assertFalse(isConfirmationAction(CONFIRM_ALERT_ACTION,-1))
        assertFalse(isConfirmationAction("open",1)); assertFalse(isConfirmationAction(null,1))
    }
    @Test fun screenStatesDoNotClaimAnUnsentSmsWasSent() {
        assertEquals(CheckInPhase.ABSENT,checkInPhase(false,0,false,false))
        assertEquals(CheckInPhase.WAITING,checkInPhase(true,0,false,false))
        assertEquals(CheckInPhase.CONFIRMED,checkInPhase(true,1,true,false))
        assertEquals(CheckInPhase.TIMED_OUT,checkInPhase(true,2,true,false))
        assertEquals(CheckInPhase.CONFIRMED,checkInPhase(true,2,true,true))
    }
    @Test fun homeAndOnboardingUseRealMonitoringAndSdkBoundaries() {
        val clock=FakeClock(100)
        assertEquals(HomePhase.OFF,homePhase(false,0,true,clock.nowMillis()))
        assertEquals(HomePhase.PAUSED,homePhase(true,101,true,clock.nowMillis()))
        assertEquals(HomePhase.INTERRUPTED,homePhase(true,0,false,clock.nowMillis()))
        assertEquals(HomePhase.RUNNING,homePhase(true,100,true,clock.nowMillis()))
        assertTrue(onboardingPermissions(28).isEmpty())
        assertEquals(listOf(SetupPermission.STEPS),onboardingPermissions(29))
        assertEquals(listOf(SetupPermission.STEPS),onboardingPermissions(32))
        assertEquals(listOf(SetupPermission.STEPS,SetupPermission.NOTIFICATIONS),onboardingPermissions(33))
    }
}
