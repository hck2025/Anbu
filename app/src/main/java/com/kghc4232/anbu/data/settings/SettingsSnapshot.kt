package com.kghc4232.anbu.data.settings

import com.kghc4232.anbu.logic.SignalLevel

enum class AlarmMode { ALARM_CLOCK, EXACT_IDLE }

/** Defaults and storage fields from v2.1 §2-2. */
data class SettingsSnapshot(
    val baseThresholdMin: Int = 360,
    val sleepStartMin: Int = 1380,
    val sleepEndMin: Int = 420,
    val waitMinutes: Int = 3,
    val guardianName: String = "",
    val guardianPhone: String = "",
    val guardianName2: String = "",
    val guardianPhone2: String = "",
    val guardianName3: String = "",
    val guardianPhone3: String = "",
    val pausedUntilTs: Long = 0L,
    val monitoringEnabled: Boolean = false,
    val lastActivityTs: Long = 0L,
    val lastMovementTs: Long = 0L,
    val lastStepRaw: Int = -1,
    val lastBootStamp: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val lastHeartbeatTs: Long = 0L,
    val signalLevel: SignalLevel = SignalLevel.FULL,
    val lockSecure: Boolean = true,
    val alarmMode: AlarmMode = AlarmMode.ALARM_CLOCK,
    val lastGapNoticeTs: Long = 0L,
    val lastScheduledDeadlineTs: Long = 0L,
    val lastSafetyNetRunTs: Long = 0L,
    val testSmsCountDate: String = "",
    val testSmsCountToday: Int = 0
) {
    val guardians: List<Guardian> get() = listOf(Guardian(guardianName, guardianPhone),
        Guardian(guardianName2, guardianPhone2), Guardian(guardianName3, guardianPhone3))
        .filter { it.name.isNotBlank() || it.phone.isNotBlank() }
}
