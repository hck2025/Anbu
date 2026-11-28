package com.kghc4232.anbu.logic

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

fun applyFeedback(current: Int): Int = minOf(current + Params.FEEDBACK_STEP_MIN, Params.FEEDBACK_MAX_MIN)

fun decayFeedback(current: Int): Int = (current - Params.FEEDBACK_DECAY_PER_WEEK_MIN).coerceAtLeast(0)

fun isActivity(type: SignalType, value: Int): Boolean = when (type) {
    SignalType.UNLOCK, SignalType.SCREEN_USE, SignalType.MOTION, SignalType.CHARGE_ON, SignalType.CHARGE_OFF -> true
    SignalType.STEP_DELTA, SignalType.MOTION_WINDOW -> value > 0
    else -> false
}

fun isPassiveConfirm(type: SignalType, stepsSinceAlert: Int): Boolean =
    type in PASSIVE_CONFIRM_TYPES ||
        (type in setOf(SignalType.STEP_DELTA, SignalType.MOTION_WINDOW) && stepsSinceAlert >= Params.PASSIVE_STEP_THRESHOLD)

fun dayKey(ts: Long, zone: ZoneId): Int =
    Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().toEpochDay().toInt()

fun slotOf(ts: Long, zone: ZoneId): Int {
    val localTime = Instant.ofEpochMilli(ts).atZone(zone).toLocalTime()
    return localTime.hour * 2 + localTime.minute / 30
}

fun dayTypeOf(ts: Long, zone: ZoneId): DayType =
    when (Instant.ofEpochMilli(ts).atZone(zone).dayOfWeek) {
        DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> DayType.WEEKEND
        else -> DayType.WEEKDAY
    }
