package com.kghc4232.anbu.notify.autosms

import com.kghc4232.anbu.logic.Clock
import com.kghc4232.anbu.logic.Params
import com.kghc4232.anbu.notify.SmsOutcome
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class DeliveryRoute { DRY_RUN, COMPOSE, AUTOMATIC }
fun deliveryRoute(debug: Boolean, permission: Boolean, telephony: Boolean) = when {
    debug -> DeliveryRoute.DRY_RUN
    !permission || !telephony -> DeliveryRoute.COMPOSE
    else -> DeliveryRoute.AUTOMATIC
}

/** Stable recipient/attempt identity; never carries a phone number. */
data class SentAttempt(val alertId: Long, val ordinal: Int, val attempt: Int) {
    fun matches(alert: Long, recipient: Int, attempts: Int) =
        alertId == alert && ordinal == recipient && attempt == attempts
}

/** Wait for every part before retrying, including when failures arrive first. */
data class SentParts(val results: List<Int>) {
    init { require(results.isNotEmpty() && results.all { it in 0..2 }) }
    fun record(part: Int, success: Boolean): SentParts {
        if (part !in results.indices || results[part] != 0) return this
        return copy(results = results.mapIndexed { index, old ->
            if (index == part) { if (success) 1 else 2 } else old
        })
    }
    val outcome: SmsOutcome get() = when {
        results.any { it == 0 } -> SmsOutcome.REQUESTED
        results.any { it == 2 } -> SmsOutcome.FAILED
        else -> SmsOutcome.SUCCESS
    }
}

fun retryAt(outcome: SmsOutcome, attempts: Int, now: Long, active: Boolean): Long? =
    if (active && outcome == SmsOutcome.FAILED && attempts < Params.SMS_MAX_ATTEMPTS)
        now + Params.SMS_RETRY_DELAY_MIN * 60_000L else null

fun aggregateResults(results: List<SmsOutcome>): SmsOutcome = when {
    results.isEmpty() -> SmsOutcome.FAILED
    results.any { it == SmsOutcome.REQUESTED } -> SmsOutcome.REQUESTED
    results.any { it == SmsOutcome.FAILED || it == SmsOutcome.PERMISSION_DENIED } -> SmsOutcome.FAILED
    results.any { it == SmsOutcome.COMPOSE_NOTIFIED } -> SmsOutcome.COMPOSE_NOTIFIED
    results.any { it == SmsOutcome.DRY_RUN } -> SmsOutcome.DRY_RUN
    else -> SmsOutcome.SUCCESS
}

data class TestBudget(val date: String = "", val count: Int = 0)

/** A backwards calendar change cannot grant a new daily budget. */
class TestSmsPolicy(private val clock: Clock, private val zone: () -> ZoneId) {
    fun reserve(previous: TestBudget): TestBudget? {
        val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zone()).toLocalDate()
        val saved = previous.date.takeIf { it.isNotEmpty() }?.let(LocalDate::parse)
        val count = if (saved == null || today > saved) 0 else previous.count
        if (count >= Params.TEST_SMS_DAILY_LIMIT || count < 0) return null
        return TestBudget(if (saved != null && saved > today) saved.toString() else today.toString(), count + 1)
    }
}
