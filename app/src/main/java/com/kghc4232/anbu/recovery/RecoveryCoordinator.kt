package com.kghc4232.anbu.recovery

import com.kghc4232.anbu.data.db.MonitoringGap
import com.kghc4232.anbu.data.settings.SettingsSnapshot
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Process memory only. A new process always starts with no evidence of a live service. */
class ServiceAliveTracker {
    @Volatile var aliveSince: Long = 0; private set
    @Volatile var inTransition: Boolean = false; private set
    fun beginStart() { inTransition = true }
    fun started(at: Long) { aliveSince = at; inTransition = false }
    fun beginStop() { inTransition = true; aliveSince = 0 }
    fun stopped() { aliveSince = 0; inTransition = false }
}

data class RecoveryStepSample(val raw: Int, val bootStamp: Long)
fun interface RecoveryStepReader { suspend fun readOnce(): RecoveryStepSample? }
fun interface RecoveryNotice { suspend fun show(serviceStopped: Boolean): Boolean }

interface RecoveryStore {
    suspend fun snapshot(): SettingsSnapshot
    suspend fun heartbeat(at: Long)
    suspend fun safetyNetRun(at: Long)
    suspend fun saveRecovery(activity: Long, raw: Int, boot: Long, heartbeat: Long)
    suspend fun recordGap(gap: MonitoringGap)
    suspend fun noticeShown(at: Long)
}

enum class RecoveryOutcome { DISABLED, TRANSITION, WAITING, HEARTBEAT, GAP_RECORDED }

class RecoveryCoordinator(
    private val store: RecoveryStore,
    private val steps: RecoveryStepReader,
    private val notices: RecoveryNotice,
    private val clock: Clock,
    private val bootStamp: () -> Long,
    private val alive: ServiceAliveTracker,
    private val mutex: Mutex,
    private val liveHeartbeat: suspend (recovered: Boolean) -> Unit = {}
) {
    suspend fun recover(trigger: RecoveryTrigger): RecoveryOutcome = mutex.withLock {
        val now = clock.nowMillis()
        val saved = store.snapshot()
        if (trigger == RecoveryTrigger.WORKER) store.safetyNetRun(now)
        if (!saved.monitoringEnabled) return@withLock RecoveryOutcome.DISABLED
        if (trigger != RecoveryTrigger.SERVICE_START && alive.inTransition) return@withLock RecoveryOutcome.TRANSITION
        val isLive = alive.aliveSince != 0L
        val bootNow = bootStamp()
        val rebooted = isRebooted(bootNow, saved.lastBootStamp, Params.STEP_REBOOT_TOLERANCE_MS.toLong())
        // A periodic worker may run before the boot work. Preserve the actual reboot reason.
        val effectiveTrigger = if (rebooted && !isLive) RecoveryTrigger.BOOT else trigger
        val assessment = RecoveryPlanner.assess(now, saved.lastHeartbeatTs, effectiveTrigger, alive.aliveSince)
        var outcome = RecoveryOutcome.HEARTBEAT
        when (assessment) {
            RecoveryAssessment.FirstRun -> store.saveRecovery(saved.lastActivityTs, -1, bootNow, now)
            RecoveryAssessment.Normal -> {
                if (!isLive && trigger != RecoveryTrigger.SERVICE_START) {
                    // Only an observed live service produces a heartbeat. A dead worker must not
                    // keep moving the observation time forward and hide a >40 minute gap.
                    outcome = RecoveryOutcome.WAITING
                } else if (trigger == RecoveryTrigger.SERVICE_START) {
                    store.saveRecovery(saved.lastActivityTs, if (rebooted) -1 else saved.lastStepRaw, bootNow, now)
                } else store.heartbeat(now)
            }
            RecoveryAssessment.ServiceAliveNoGap -> store.heartbeat(now)
            else -> {
                val sample = if (assessment is RecoveryAssessment.Gap && saved.signalLevel == SignalLevel.FULL) steps.readOnce() else null
                val evidence = if (sample == null) -1 else stepDelta(sample.raw, saved.lastStepRaw,
                    isRebooted(sample.bootStamp, saved.lastBootStamp, Params.STEP_REBOOT_TOLERANCE_MS.toLong()))
                val decision = if (assessment == RecoveryAssessment.ClockChanged) RecoveryDecision.RESET_WITHOUT_EVIDENCE
                    else decideRecovery(evidence, saved.signalLevel)
                val code = when (decision) {
                    RecoveryDecision.KEEP_WITH_NO_ACTIVITY_EVIDENCE -> 0
                    RecoveryDecision.RESET_WITH_ACTIVITY_EVIDENCE -> 1
                    RecoveryDecision.RESET_WITHOUT_EVIDENCE -> 2
                }
                val reason = when {
                    assessment == RecoveryAssessment.ClockChanged -> 3
                    assessment is RecoveryAssessment.Gap && assessment.reason == GapReason.REBOOT -> 1
                    else -> 0
                }
                store.recordGap(MonitoringGap(startTs = saved.lastHeartbeatTs, endTs = now,
                    reason = reason, stepEvidence = evidence, recoveredAs = code))
                store.saveRecovery(if (code == 0) saved.lastActivityTs else now,
                    sample?.raw ?: if (rebooted) -1 else saved.lastStepRaw, sample?.bootStamp ?: bootNow, now)
                outcome = RecoveryOutcome.GAP_RECORDED
            }
        }
        if (isLive) liveHeartbeat(outcome == RecoveryOutcome.GAP_RECORDED)
        val serviceStopped = !isLive && trigger != RecoveryTrigger.SERVICE_START
        val longGap = outcome == RecoveryOutcome.GAP_RECORDED && now - saved.lastHeartbeatTs >= Params.GAP_NOTICE_AFTER_MIN * 60_000L
        if ((serviceStopped || longGap) && (saved.lastGapNoticeTs == 0L || now - saved.lastGapNoticeTs > DAY_MS)) {
            if (notices.show(serviceStopped)) store.noticeShown(now)
        }
        outcome
    }
    private companion object { const val DAY_MS = 24 * 60 * 60 * 1000L }
}
