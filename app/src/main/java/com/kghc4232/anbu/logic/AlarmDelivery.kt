package com.kghc4232.anbu.logic

enum class AlarmDelivery { ALARM_CLOCK, EXACT_IDLE, INEXACT_IDLE }
/** D-03/D-04 provisional strategy, Android permission check stays in ExactAlarmPolicy. */
fun chooseAlarmDelivery(exactAllowed: Boolean, clockPreferred: Boolean): AlarmDelivery = when {
    !exactAllowed -> AlarmDelivery.INEXACT_IDLE
    clockPreferred -> AlarmDelivery.ALARM_CLOCK
    else -> AlarmDelivery.EXACT_IDLE
}
