package com.kghc4232.anbu.logic

enum class ResponseSource { BUTTON, PASSIVE }
enum class ResponseChange { NONE, RESOLVE, LATE_ACK }
const val CONFIRM_ALERT_ACTION = "com.kghc4232.anbu.CONFIRM_ALERT"

fun responseChange(stage: Int, resolved: Boolean, lateAck: Boolean, source: ResponseSource): ResponseChange = when {
    stage >= 2 -> if (source == ResponseSource.BUTTON && !lateAck) ResponseChange.LATE_ACK else ResponseChange.NONE
    resolved -> ResponseChange.NONE
    else -> ResponseChange.RESOLVE
}

fun isConfirmationAction(action: String?, alertId: Long): Boolean = action == CONFIRM_ALERT_ACTION && alertId > 0

fun checkInDeepLinkId(scheme: String?, host: String?, segments: List<String>): Long? =
    if (scheme == "anbu" && host == "check-in" && segments.size == 1)
        segments.single().toLongOrNull()?.takeIf { it > 0 } else null

fun remainingSeconds(plannedSmsAt: Long, now: Long): Int =
    ((plannedSmsAt - now).coerceAtLeast(0) / 1000L + if (plannedSmsAt > now && (plannedSmsAt - now) % 1000L != 0L) 1 else 0)
        .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

enum class CheckInPhase { ABSENT, WAITING, CONFIRMED, TIMED_OUT }
fun checkInPhase(exists: Boolean, stage: Int, resolved: Boolean, lateAck: Boolean): CheckInPhase = when {
    !exists -> CheckInPhase.ABSENT
    lateAck -> CheckInPhase.CONFIRMED
    stage >= 2 -> CheckInPhase.TIMED_OUT
    resolved -> CheckInPhase.CONFIRMED
    else -> CheckInPhase.WAITING
}

enum class HomePhase { OFF, PAUSED, RUNNING, INTERRUPTED }
fun homePhase(enabled: Boolean, pausedUntil: Long, running: Boolean, now: Long): HomePhase = when {
    !enabled -> HomePhase.OFF
    now < pausedUntil -> HomePhase.PAUSED
    running -> HomePhase.RUNNING
    else -> HomePhase.INTERRUPTED
}

/** SMS permissions remain outside WP-11. */
enum class SetupPermission { STEPS, NOTIFICATIONS }
fun onboardingPermissions(sdk: Int): List<SetupPermission> = buildList {
    if (sdk >= 29) add(SetupPermission.STEPS)
    if (sdk >= 33) add(SetupPermission.NOTIFICATIONS)
}
