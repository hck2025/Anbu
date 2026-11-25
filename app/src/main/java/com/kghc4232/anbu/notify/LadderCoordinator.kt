package com.kghc4232.anbu.notify

import com.kghc4232.anbu.data.db.*
import com.kghc4232.anbu.data.settings.*
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

interface LadderStore {
    suspend fun thresholdInputs(dayType: Int, since: Long): Pair<List<Int>,Int> = emptyList<Int>() to 0
    suspend fun settings(): SettingsSnapshot
    suspend fun open(): AlertLog?
    suspend fun alert(id: Long): AlertLog?
    suspend fun insert(alert: AlertLog): Long
    suspend fun update(alert: AlertLog)
    suspend fun countSince(at: Long): Int
    suspend fun lastResolved(): Long?
    suspend fun recipients(id: Long): List<AlertRecipient>
    suspend fun snapshotRecipients(id: Long, guardians: List<Guardian>)
    suspend fun recipient(row: AlertRecipient)
    suspend fun dueRetries(now: Long): List<AlertRecipient>
    suspend fun nextRetry(): Long?
    suspend fun cancelRetries()
    suspend fun scheduled(at: Long)
}
interface LadderAlarms {
    fun cancelRetry() {}
    fun configure(mode: AlarmMode) {}
    fun deadline(at: Long)
    fun stages(alert: AlertLog)
    fun retry(at: Long)
    fun cancel()
}
interface NotificationGateway {
    fun dismiss() {}
    fun allowed(): Boolean
    fun quiet(alert: AlertLog)
    fun sound(alert: AlertLog)
    fun clearFailure() {}
    fun failure(partial: Boolean)
}

/** No Android dependency. All transitions share the collector's mutex. */
class LadderCoordinator(private val store: LadderStore, private val alarms: LadderAlarms,
    private val notices: NotificationGateway, private val sms: SmsGateway,
    private val clock: Clock, private val zoneProvider: () -> ZoneId, private val mutex: Mutex,
    private val message: () -> String, private val debug: Boolean = false,
    private val blockedPolicy: NotificationBlockedPolicy = NOTIFICATION_BLOCKED_POLICY) {

    suspend fun scheduleFromActivity(at: Long, activityAt: Long? = null) = mutex.withLock {
        val s = store.settings(); val now = clock.nowMillis(); alarms.configure(s.alarmMode)
        if (!s.monitoringEnabled || now < s.pausedUntilTs) { alarms.cancel(); return@withLock }
        val actualAt = if (activityAt == null) at else computeDeadline(activityAt, threshold(s, now).minutes,
            s.sleepStartMin, s.sleepEndMin, zoneProvider())
        if (kotlin.math.abs(actualAt - s.lastScheduledDeadlineTs) >= Params.DEADLINE_RESCHEDULE_MIN * 60_000L || s.lastScheduledDeadlineTs == 0L) {
            alarms.deadline(actualAt); store.scheduled(actualAt)
        }
    }

    suspend fun check(forceReschedule: Boolean = false, scenario: Boolean = false) = mutex.withLock {
        val now = clock.nowMillis(); val s = store.settings(); val zone = zoneProvider(); alarms.configure(s.alarmMode)
        if (!s.monitoringEnabled || now < s.pausedUntilTs) {
            alarms.cancel(); store.cancelRetries()
            store.open()?.let { store.update(it.copy(resolvedAt = now, resolution = 3)) }
            if (s.monitoringEnabled && now < s.pausedUntilTs) {
                alarms.deadline(s.pausedUntilTs); store.scheduled(s.pausedUntilTs)
            }
            return@withLock
        }
        // Retry only failed recipients; acknowledgement remains per alert.
        for (row in store.dueRetries(now)) {
            val alert = store.alert(row.alertId) ?: continue
            if (alert.lateAckAt != null) { store.recipient(row.copy(retryAt = null)); continue }
            if (row.result == SmsOutcome.FAILED.ordinal && row.attempts < Params.SMS_MAX_ATTEMPTS) send(row, now)
        }
        store.nextRetry()?.let { alarms.retry(it) } ?: alarms.cancelRetry()
        var current = store.open()
        if (current == null) {
            val threshold = threshold(s, now)
            val due = computeDeadline(s.lastActivityTs.takeIf { it > 0 } ?: now, threshold.minutes, s.sleepStartMin, s.sleepEndMin, zone)
            val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            val count = store.countSince(date.atStartOfDay(zone).toInstant().toEpochMilli())
            val lastResolved = store.lastResolved()
            val asleep = isInSleepWindow(now, s.sleepStartMin, s.sleepEndMin, zone)
            val gap = effectiveGap(s, now)
            if (((now >= due && gap >= threshold.minutes) || (debug && scenario)) && !asleep && canStartAlert(count, lastResolved, now)) {
                val plan = planLadder(now, s.waitMinutes)
                val skipped = !notices.allowed() && blockedPolicy == NotificationBlockedPolicy.SKIP_AND_WARN
                val alert = AlertLog(triggeredAt = now, gapMin = gap,
                    thresholdMin = threshold.minutes, thresholdSource = threshold.source.ordinal, signalLevel = s.signalLevel.ordinal,
                    plannedSoundAt = plan.plannedSoundAt, plannedSmsAt = plan.plannedSmsAt, stage = 0,
                    resolvedAt = if (skipped) now else null, resolution = if (skipped) 4 else null)
                val id = store.insert(alert); current = alert.copy(id = id)
                if (skipped) return@withLock
                notices.quiet(current)
            } else {
                // Derive guard expiry from existing values; never spin on an already passed deadline.
                var next = due
                // computeDeadline has a bounded iteration count; re-check the specified gap at delivery.
                if (next <= now && gap < threshold.minutes) next = computeDeadline(now,
                    threshold.minutes - gap, s.sleepStartMin, s.sleepEndMin, zone)
                if (asleep) {
                    var end = date.atTime(s.sleepEndMin / 60, s.sleepEndMin % 60).atZone(zone)
                    if (end.toInstant().toEpochMilli() <= now) end = end.plusDays(1)
                    next = maxOf(next, end.toInstant().toEpochMilli())
                }
                if (count >= Params.MAX_ALERTS_PER_DAY) next = maxOf(next, date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
                if (lastResolved != null) next = maxOf(next, lastResolved + Params.COOLDOWN_MIN * 60_000L)
                if (next > now && (forceReschedule || next != s.lastScheduledDeadlineTs)) { alarms.deadline(next); store.scheduled(next) }
                return@withLock
            }
        }
        var alert = current ?: return@withLock
        if (alert.resolvedAt != null) { alarms.stages(alert); return@withLock }
        for (action in reconcile(alert.stage, alert.plannedSoundAt, alert.plannedSmsAt, now)) {
            when (action) {
                LadderAction.EscalateToSound -> {
                    alert = alert.copy(stage = 1, soundAt = now); store.update(alert); notices.sound(alert)
                }
                LadderAction.SendSms -> {
                    store.snapshotRecipients(alert.id, s.guardians)
                    val rows = store.recipients(alert.id)
                    if (rows.isEmpty()) notices.failure(false)
                    for (row in rows.filter { it.attempts == 0 }) send(row, now)
                    val results = store.recipients(alert.id)
                    val failed = results.count { it.result == SmsOutcome.FAILED.ordinal || it.result == SmsOutcome.PERMISSION_DENIED.ordinal }
                    if (failed > 0) notices.failure(failed < results.size)
                    alert = alert.copy(stage = 2, smsSentAt = now,
                        smsResult = when {
                            failed > 0 || results.isEmpty() -> SmsOutcome.FAILED.ordinal
                            results.any { it.result == SmsOutcome.REQUESTED.ordinal } -> SmsOutcome.REQUESTED.ordinal
                            results.any { it.result == SmsOutcome.DRY_RUN.ordinal } -> SmsOutcome.DRY_RUN.ordinal
                            else -> SmsOutcome.SUCCESS.ordinal
                        },
                        smsAttempts = results.maxOfOrNull { it.attempts } ?: 0, resolvedAt = now, resolution = 2)
                    store.update(alert)
                }
            }
        }
        alarms.stages(alert)
        store.nextRetry()?.let { alarms.retry(it) } ?: alarms.cancelRetry()
        if (alert.resolvedAt != null) {
            val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            val next = if (store.countSince(date.atStartOfDay(zone).toInstant().toEpochMilli()) >= Params.MAX_ALERTS_PER_DAY)
                date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                else now + Params.COOLDOWN_MIN * 60_000L
            alarms.deadline(next); store.scheduled(next)
        }
    }
    private fun effectiveGap(s: SettingsSnapshot, now: Long): Int {
        if (s.lastActivityTs <= 0) return 0
        return (((now - s.lastActivityTs).coerceAtLeast(0) / 60_000).toInt() -
            sleepOverlapMinutes(s.lastActivityTs, now, s.sleepStartMin, s.sleepEndMin, zoneProvider())).coerceAtLeast(0)
    }
    private suspend fun threshold(s: SettingsSnapshot, now: Long): Threshold {
        val inputs = store.thresholdInputs(dayTypeOf(now, zoneProvider()).ordinal,
            now - Params.LEARN_WINDOW_DAYS * 24 * 60 * 60_000L)
        return computeThreshold(s.baseThresholdMin, inputs.first, inputs.second, s.signalLevel)
    }
    private suspend fun send(row: AlertRecipient, now: Long) {
        val reserved = row.copy(attempts = row.attempts + 1, result = SmsOutcome.REQUESTED.ordinal, sentAt = now, retryAt = null)
        store.recipient(reserved)
        val result = try { sms.send(Guardian(row.name, row.phone), message()) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { SmsOutcome.FAILED }
        val retry = if (result == SmsOutcome.FAILED && reserved.attempts < Params.SMS_MAX_ATTEMPTS)
            now + Params.SMS_RETRY_DELAY_MIN * 60_000L else null
        store.recipient(reserved.copy(result = result.ordinal, retryAt = retry))
        if (retry != null) alarms.retry(retry)
        if (row.attempts > 0) {
            val results = store.recipients(row.alertId)
            val failed = results.count { it.result in listOf(SmsOutcome.FAILED.ordinal, SmsOutcome.PERMISSION_DENIED.ordinal) }
            val parent = store.alert(row.alertId)
            if (parent != null) store.update(parent.copy(smsResult = when {
                failed > 0 -> SmsOutcome.FAILED.ordinal
                results.any { it.result == SmsOutcome.REQUESTED.ordinal } -> SmsOutcome.REQUESTED.ordinal
                results.any { it.result == SmsOutcome.DRY_RUN.ordinal } -> SmsOutcome.DRY_RUN.ordinal
                else -> SmsOutcome.SUCCESS.ordinal
            }, smsAttempts = results.maxOf { it.attempts }))
            if (failed > 0) notices.failure(failed < results.size) else notices.clearFailure()
        }
    }
}
