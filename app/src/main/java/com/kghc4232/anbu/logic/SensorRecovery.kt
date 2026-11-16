package com.kghc4232.anbu.logic

import kotlin.math.abs

fun detectSignalLevel(hasStep: Boolean, hasMotion: Boolean, lockSecure: Boolean, hasAccelerometer: Boolean = false): SignalLevel = when {
    hasAccelerometer || hasStep -> SignalLevel.FULL
    hasMotion || lockSecure -> SignalLevel.BASIC
    else -> SignalLevel.MINIMAL
}

fun shouldCountScreenOffAsUnlock(lockSecure: Boolean, screenOnDurationMs: Long): Boolean =
    !lockSecure && screenOnDurationMs >= Params.INSECURE_LOCK_MIN_SCREEN_ON_SEC * 1_000L

fun isRebooted(bootStampNow: Long, lastBootStamp: Long, toleranceMs: Long): Boolean =
    lastBootStamp != 0L && abs(bootStampNow - lastBootStamp) > toleranceMs

fun stepDelta(raw: Int, lastRaw: Int, rebooted: Boolean): Int = when {
    lastRaw < 0 -> 0
    rebooted || raw < lastRaw -> raw
    else -> raw - lastRaw
}

enum class RecoveryTrigger { SERVICE_START, BOOT, WORKER, ALARM }
enum class GapReason { REBOOT, SUSPECTED_PROCESS_TERMINATION }

sealed interface RecoveryAssessment {
    data object FirstRun : RecoveryAssessment
    data object Normal : RecoveryAssessment
    data object ClockChanged : RecoveryAssessment
    data object ServiceAliveNoGap : RecoveryAssessment
    data class Gap(val reason: GapReason) : RecoveryAssessment
}

object RecoveryPlanner {
    fun assess(
        now: Long,
        lastHeartbeatTs: Long,
        trigger: RecoveryTrigger,
        aliveSince: Long
    ): RecoveryAssessment = when {
        lastHeartbeatTs == 0L -> RecoveryAssessment.FirstRun
        now < lastHeartbeatTs -> RecoveryAssessment.ClockChanged
        now - lastHeartbeatTs <= Params.HEARTBEAT_TOLERANCE_MIN * 60_000L -> RecoveryAssessment.Normal
        (trigger == RecoveryTrigger.WORKER || trigger == RecoveryTrigger.ALARM) && aliveSince != 0L ->
            RecoveryAssessment.ServiceAliveNoGap
        else -> RecoveryAssessment.Gap(
            if (trigger == RecoveryTrigger.BOOT) GapReason.REBOOT else GapReason.SUSPECTED_PROCESS_TERMINATION
        )
    }
}

enum class RecoveryDecision { RESET_WITH_ACTIVITY_EVIDENCE, KEEP_WITH_NO_ACTIVITY_EVIDENCE, RESET_WITHOUT_EVIDENCE }

fun decideRecovery(steps: Int, signalLevel: SignalLevel): RecoveryDecision = when {
    signalLevel != SignalLevel.FULL || steps == -1 -> RecoveryDecision.RESET_WITHOUT_EVIDENCE
    steps >= Params.RECOVERY_STEP_MIN -> RecoveryDecision.RESET_WITH_ACTIVITY_EVIDENCE
    else -> RecoveryDecision.KEEP_WITH_NO_ACTIVITY_EVIDENCE
}
