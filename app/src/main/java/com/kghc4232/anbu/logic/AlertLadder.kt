package com.kghc4232.anbu.logic

data class LadderPlan(val plannedSoundAt: Long, val plannedSmsAt: Long)
enum class LadderAction { EscalateToSound, SendSms }

fun planLadder(now: Long, waitMinutes: Int): LadderPlan {
    val waitMillis = waitMinutes * 60_000L
    return LadderPlan(
        plannedSoundAt = now + (waitMillis * Params.SOUND_AT_RATIO).toLong(),
        plannedSmsAt = now + waitMillis
    )
}

fun reconcile(stage: Int, plannedSoundAt: Long, plannedSmsAt: Long, now: Long): List<LadderAction> =
    when (stage) {
        0 -> when {
            now >= plannedSmsAt -> listOf(LadderAction.EscalateToSound, LadderAction.SendSms)
            now >= plannedSoundAt -> listOf(LadderAction.EscalateToSound)
            else -> emptyList()
        }
        1 -> if (now >= plannedSmsAt) listOf(LadderAction.SendSms) else emptyList()
        else -> emptyList()
    }

fun canStartAlert(alertsToday: Int, lastResolvedTs: Long?, now: Long): Boolean =
    alertsToday < Params.MAX_ALERTS_PER_DAY &&
        (lastResolvedTs == null || now - lastResolvedTs >= Params.COOLDOWN_MIN * 60_000L)
