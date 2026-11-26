package com.kghc4232.anbu.notify.autosms

import com.kghc4232.anbu.logic.Clock
import com.kghc4232.anbu.notify.SmsOutcome
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AutoSmsPolicyTest {
    private class FakeClock(var now: Long = Instant.parse("2026-11-26T14:59:59Z").toEpochMilli()) : Clock {
        override fun nowMillis() = now
    }
    @Test fun debugCannotSelectPlatformSendingForAnyPermissionOrFeatureCombination() {
        for (permission in listOf(false, true)) for (feature in listOf(false, true))
            assertEquals(DeliveryRoute.DRY_RUN, deliveryRoute(true, permission, feature))
        assertEquals(DeliveryRoute.COMPOSE, deliveryRoute(false, false, true))
        assertEquals(DeliveryRoute.COMPOSE, deliveryRoute(false, true, false))
        assertEquals(DeliveryRoute.AUTOMATIC, deliveryRoute(false, true, true))
    }
    @Test fun multipartWaitsForEveryPartAndIgnoresDuplicateOrInvalidCallbacks() {
        var parts = SentParts(listOf(0, 0, 0))
        parts = parts.record(2, false)
        assertEquals(SmsOutcome.REQUESTED, parts.outcome)
        assertEquals(parts, parts.record(2, true))
        assertEquals(parts, parts.record(-1, true))
        assertEquals(parts, parts.record(3, true))
        parts = parts.record(0, true).record(1, true)
        assertEquals(SmsOutcome.FAILED, parts.outcome)
        assertEquals(SmsOutcome.SUCCESS, SentParts(listOf(0, 0)).record(1, true).record(0, true).outcome)
    }
    @Test fun callbacksCannotUpdateAnotherRecipientOrOldAttempt() {
        val key = SentAttempt(7, 2, 1)
        assertTrue(key.matches(7, 2, 1))
        assertFalse(key.matches(8, 2, 1))
        assertFalse(key.matches(7, 1, 1))
        assertFalse(key.matches(7, 2, 2))
    }
    @Test fun onlyAnActiveFailedFirstAttemptGetsOneRetryFiveMinutesLater() {
        val now = FakeClock().nowMillis()
        assertEquals(now + 300_000, retryAt(SmsOutcome.FAILED, 1, now, true))
        assertNull(retryAt(SmsOutcome.FAILED, 2, now, true))
        assertNull(retryAt(SmsOutcome.FAILED, 1, now, false))
        for (outcome in SmsOutcome.entries.filter { it != SmsOutcome.FAILED })
            assertNull(retryAt(outcome, 1, now, true))
    }
    @Test fun recipientAggregationNeverTurnsPendingOrFallbackIntoSuccess() {
        assertEquals(SmsOutcome.REQUESTED, aggregateResults(listOf(SmsOutcome.SUCCESS, SmsOutcome.REQUESTED)))
        assertEquals(SmsOutcome.FAILED, aggregateResults(listOf(SmsOutcome.SUCCESS, SmsOutcome.FAILED)))
        assertEquals(SmsOutcome.FAILED, aggregateResults(listOf(SmsOutcome.PERMISSION_DENIED)))
        assertEquals(SmsOutcome.COMPOSE_NOTIFIED, aggregateResults(listOf(SmsOutcome.SUCCESS, SmsOutcome.COMPOSE_NOTIFIED)))
        assertEquals(SmsOutcome.SUCCESS, aggregateResults(listOf(SmsOutcome.SUCCESS, SmsOutcome.SUCCESS)))
        assertEquals(SmsOutcome.FAILED, aggregateResults(emptyList()))
    }
    @Test fun dailyLimitSurvivesRecreationAndResetsAtLocalMidnight() {
        val clock = FakeClock()
        val policy = TestSmsPolicy(clock) { ZoneId.of("Asia/Seoul") }
        var budget = TestBudget()
        repeat(3) { budget = requireNotNull(policy.reserve(budget)) }
        assertEquals(3, budget.count)
        assertNull(TestSmsPolicy(clock) { ZoneId.of("Asia/Seoul") }.reserve(budget))
        clock.now += 1_000
        assertEquals(TestBudget("2026-11-27", 1), policy.reserve(budget))
        clock.now -= 86_400_000
        assertNull(policy.reserve(budget))
    }
}
