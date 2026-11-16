package com.kghc4232.anbu.logic

interface Clock {
    fun nowMillis(): Long
}

enum class SignalLevel { FULL, BASIC, MINIMAL }
enum class DayType { WEEKDAY, WEEKEND }
enum class SignalType {
    MOTION_WINDOW, SCREEN_ON, SCREEN_OFF, USER_PRESENT, UNLOCK, MOTION, CHARGE_ON, CHARGE_OFF, STEP_DELTA
}

enum class NotificationBlockedPolicy { SEND_SMS_AFTER_WAIT, SKIP_AND_WARN }

val NOTIFICATION_BLOCKED_POLICY = NotificationBlockedPolicy.SEND_SMS_AFTER_WAIT
val PASSIVE_CONFIRM_TYPES = setOf(SignalType.UNLOCK)

object Params {
    val MIN_THRESHOLD_BY_LEVEL = mapOf(
        SignalLevel.FULL to 180, SignalLevel.BASIC to 240, SignalLevel.MINIMAL to 360
    )
    const val HARD_CAP_MIN = 720
    const val MIN_GAP_LOG_MIN = 60
    const val LEARN_WINDOW_DAYS = 28
    const val FULL_TRUST_SAMPLES = 20
    const val MIN_SAMPLES_TO_START = 8
    const val PERCENTILE = 0.95
    const val MARGIN = 1.3
    const val FEEDBACK_STEP_MIN = 15
    const val FEEDBACK_MAX_MIN = 90
    const val FEEDBACK_DECAY_PER_WEEK_MIN = 15
    const val PASSIVE_STEP_THRESHOLD = 20
    const val IGNORE_AFTER_ALERT_SEC = 10
    const val HEARTBEAT_INTERVAL_MIN = 15
    const val HEARTBEAT_TOLERANCE_MIN = 40
    const val RECOVERY_STEP_MIN = 30
    const val GAP_NOTICE_AFTER_MIN = 180
    val WAIT_OPTIONS_MIN = listOf(3, 5, 10)
    const val SOUND_AT_RATIO = 0.5
    const val MAX_ALERTS_PER_DAY = 3
    const val COOLDOWN_MIN = 60
    const val DEADLINE_RESCHEDULE_MIN = 10
    const val SMS_MAX_ATTEMPTS = 2
    const val SMS_RETRY_DELAY_MIN = 5
    const val TEST_SMS_DAILY_LIMIT = 3
    const val STEP_FLUSH_INTERVAL_MIN = 5
    const val INSECURE_LOCK_MIN_SCREEN_ON_SEC = 60
    const val STEP_REBOOT_TOLERANCE_MS = 120_000
}
