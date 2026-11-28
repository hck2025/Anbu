package com.kghc4232.anbu.collector

import com.kghc4232.anbu.data.db.ActivityEvent
import com.kghc4232.anbu.data.db.EventType
import com.kghc4232.anbu.data.db.GapLog
import com.kghc4232.anbu.data.db.SlotSummary
import com.kghc4232.anbu.data.settings.SettingsSnapshot
import com.kghc4232.anbu.logic.*
import java.time.ZoneId

interface CollectorStore {
    suspend fun settings(): SettingsSnapshot
    suspend fun saveState(activity: Long, raw: Int, boot: Long, heartbeat: Long)
    suspend fun saveMovement(at: Long)
    suspend fun saveLevel(level: SignalLevel, lockSecure: Boolean)
    suspend fun insertEvent(event: ActivityEvent)
    suspend fun insertGap(gap: GapLog)
    suspend fun hasMonitoringGap(start: Long, end: Long): Boolean
    suspend fun openAlertTime(): Long?
    suspend fun addSlot(slot: SlotSummary)
    suspend fun confirmPassive(expectedAlertAt: Long, at: Long) {}
    suspend fun rawEventCount(): Int
    suspend fun movementUnits(day: Int): Int
}

/** Collector emits activity/deadline previews; the WP-10 adapter schedules OS alarms. */
interface AlarmGateway {
    fun activityAt(at: Long) {}
    fun previewDeadline(at: Long)
    val previewAt: Long
}

class PreviewAlarmGateway : AlarmGateway {
    override var previewAt: Long = 0
        private set
    override fun previewDeadline(at: Long) { previewAt = at }
}

data class CollectorState(
    val running: Boolean = false,
    val level: SignalLevel = SignalLevel.MINIMAL,
    val lastSignal: SignalType? = null,
    val lastActivity: Long = 0,
    val lastMovement: Long = 0,
    val thresholdMinutes: Int = 360,
    val deadline: Long = 0,
    val bufferedEvents: Int = 0,
    val storedEvents: Int = 0,
    val motionWindows: Int = 0,
    val significantMotions: Int = 0,
    val stepIncreases: Int = 0,
    val movementDay: Int = 0,
    val movementUnits: Int = 0,
    val failed: Boolean = false
)

/** A single service coroutine owns this engine; no Android dependency or timer. */
class CollectorEngine(
    private val store: CollectorStore,
    private val clock: Clock,
    private val zone: ZoneId,
    private val alarms: AlarmGateway,
    private val recordRawEvents: Boolean,
    private val publish: (CollectorState) -> Unit,
    private val liveZone: () -> ZoneId = { zone }
) {
    private lateinit var settings: SettingsSnapshot
    private var state = CollectorState()
    private var accelerometer = false
    private var lastRaw = -1
    private var lastBoot = 0L
    private var lastFlush = 0L
    private var passiveAlertAt: Long? = null
    private var passiveUnits = 0
    private var lastStepAt = 0L
    private var screenOnAt: Long? = null
    private var pendingMovementAt: Long? = null
    private val slots = linkedMapOf<Pair<Int, Int>, SlotSummary>()

    suspend fun start(hasStep: Boolean, hasMotion: Boolean, lockSecure: Boolean, hasAccelerometer: Boolean = false) {
        settings = store.settings()
        lastRaw = settings.lastStepRaw
        lastBoot = settings.lastBootStamp
        lastFlush = clock.nowMillis()
        accelerometer = hasAccelerometer
        val level = detectSignalLevel(hasStep, hasMotion, lockSecure, hasAccelerometer)
        val today = dayKey(lastFlush, liveZone())
        settings = settings.copy(lockSecure = lockSecure)
        store.saveLevel(level, lockSecure)
        state = state.copy(running = true, level = level,
            lastMovement = settings.lastMovementTs,
            lastActivity = settings.lastActivityTs.takeIf { it > 0 } ?: lastFlush,
            thresholdMinutes = computeThreshold(settings.baseThresholdMin, emptyList(), 0, level).minutes,
            storedEvents = store.rawEventCount(),
            movementDay = today, movementUnits = store.movementUnits(today))
        updateDeadline()
        flush()
    }

    suspend fun signal(type: SignalType, value: Int = 0, bootStamp: Long = lastBoot, at: Long = clock.nowMillis()) {
        state = state.copy(lastSignal = type)
        when (type) {
            SignalType.SCREEN_ON -> screenOnAt = at
            SignalType.SCREEN_OFF -> {
                val start = screenOnAt
                val lastAlert = store.openAlertTime()
                if (start != null && shouldCountScreenUse(at - start) &&
                    (lastAlert == null || start - lastAlert >= Params.IGNORE_AFTER_ALERT_SEC * 1000L)) {
                    activity(SignalType.SCREEN_USE, 0, at)
                }
                screenOnAt = null
                flush(at)
            }
            SignalType.STEP_DELTA -> {
                val evidenceStart = lastStepAt
                lastStepAt = at
                val delta = stepDelta(value, lastRaw, isRebooted(bootStamp, lastBoot, Params.STEP_REBOOT_TOLERANCE_MS.toLong()))
                lastRaw = value
                lastBoot = bootStamp
                if (delta > 0) {
                    state = state.copy(stepIncreases = state.stepIncreases + delta)
                    activity(type, delta * MovementPolicy.UNITS_PER_STEP, at, evidenceStart)
                }
                // Baselines must also survive an event-driven flush without any positive steps.
                if (at - lastFlush >= Params.STEP_FLUSH_INTERVAL_MIN * 60_000L) flush(at)
            }
            SignalType.MOTION_WINDOW -> {
                state = state.copy(motionWindows = state.motionWindows + 1)
                activity(type, MovementPolicy.UNITS_PER_WINDOW, at, at - MovementPolicy.WINDOW_MS)
            }
            SignalType.MOTION -> {
                state = state.copy(significantMotions = state.significantMotions + 1)
                activity(type, value, at)
            }
            SignalType.USER_PRESENT -> activity(SignalType.UNLOCK, 0, at)
            else -> activity(type, value, at)
        }
        publish(state)
    }

    suspend fun updateCapabilities(hasStep: Boolean, hasMotion: Boolean, lockSecure: Boolean, hasAccelerometer: Boolean = false) {
        accelerometer = hasAccelerometer
        val level = detectSignalLevel(hasStep, hasMotion, lockSecure, hasAccelerometer)
        settings = settings.copy(lockSecure = lockSecure)
        store.saveLevel(level, lockSecure)
        state = state.copy(level = level,
            thresholdMinutes = computeThreshold(settings.baseThresholdMin, emptyList(), 0, level).minutes)
        updateDeadline()
        publish(state)
    }

    private suspend fun activity(type: SignalType, value: Int, at: Long, evidenceStart: Long = at) {
        if (!isActivity(type, value)) return
        val from = state.lastActivity
        // Publish before database work; persist movement independently of the learning buffer.
        val movementDetected = isMovement(type, value)
        state = state.copy(lastActivity = at, lastMovement = if (movementDetected) at else state.lastMovement)
        publish(state)
        if (movementDetected) store.saveMovement(at)
        val alertAt = store.openAlertTime()
        if (alertAt != passiveAlertAt) { passiveAlertAt = alertAt; passiveUnits = 0 }
        if (alertAt != null && evidenceStart >= alertAt) {
            // Retain D-22's single source of movement units for learning/automatic responses.
            if (type == SignalType.MOTION_WINDOW || (type == SignalType.STEP_DELTA && !accelerometer)) passiveUnits += value
            if ((type != SignalType.STEP_DELTA || !accelerometer) && isPassiveConfirm(type, passiveUnits)) store.confirmPassive(alertAt, at)
        }
        val gap = ((at - from) / 60_000L).toInt() -
            sleepOverlapMinutes(from, at, settings.sleepStartMin, settings.sleepEndMin, liveZone())
        if (at > from && gap >= Params.MIN_GAP_LOG_MIN) {
            store.insertGap(GapLog(startTs = from, endTs = at, gapMin = gap,
                dayType = dayTypeOf(at, liveZone()).ordinal, triggeredAlert = alertAt != null,
                reliable = !store.hasMonitoringGap(from, at)))
        }
        if (movementDetected) {
            pendingMovementAt = at
            if (recordRawEvents) recordEvent(
                if (type == SignalType.STEP_DELTA) -EventType.STEP_DELTA else -EventType.MOTION, value, at)
        } else {
            val eventType = when (type) {
                SignalType.UNLOCK -> EventType.UNLOCK
                SignalType.SCREEN_USE -> EventType.SCREEN_USE
                SignalType.CHARGE_ON -> EventType.CHARGE_ON
                SignalType.CHARGE_OFF -> EventType.CHARGE_OFF
                else -> return
            }
            recordEvent(eventType, 0, at)
        }
        val key = dayKey(at, liveZone()) to slotOf(at, liveZone())
        if (state.movementDay != key.first) {
            state = state.copy(movementDay = key.first, movementUnits = store.movementUnits(key.first) +
                slots.values.filter { it.dayKey == key.first }.sumOf { it.stepSum })
        }
        val movement = if (type == SignalType.MOTION_WINDOW || (type == SignalType.STEP_DELTA && !accelerometer)) value else 0
        val previous = slots[key] ?: SlotSummary(key.first, key.second, dayTypeOf(at, liveZone()).ordinal, 0, 0)
        slots[key] = previous.copy(eventCount = previous.eventCount + 1,
            stepSum = previous.stepSum + movement)
        state = state.copy(lastActivity = at, bufferedEvents = state.bufferedEvents + 1,
            movementUnits = state.movementUnits + movement)
        publish(state)
        updateDeadline()
        if (type in setOf(SignalType.UNLOCK, SignalType.SCREEN_USE, SignalType.CHARGE_ON, SignalType.CHARGE_OFF) ||
            at - lastFlush >= Params.STEP_FLUSH_INTERVAL_MIN * 60_000L) flush(at)
    }

    private fun updateDeadline() {
        alarms.activityAt(state.lastActivity)
        alarms.previewDeadline(computeDeadline(state.lastActivity, state.thresholdMinutes,
            settings.sleepStartMin, settings.sleepEndMin, liveZone()))
        state = state.copy(deadline = alarms.previewAt)
    }

    suspend fun flush(at: Long = clock.nowMillis()) {
        pendingMovementAt?.let { movementAt ->
            recordEvent(EventType.MOTION, 0, movementAt)
            pendingMovementAt = null
        }
        val pending = slots.entries.iterator()
        while (pending.hasNext()) {
            store.addSlot(pending.next().value)
            pending.remove()
        }
        store.saveState(state.lastActivity, lastRaw, lastBoot, clock.nowMillis())
        lastFlush = at
        state = state.copy(bufferedEvents = 0)
        publish(state)
    }

    private suspend fun recordEvent(type: Int, value: Int, at: Long) {
        store.insertEvent(ActivityEvent(ts = at, type = type, value = value))
        state = state.copy(storedEvents = (state.storedEvents + 1).coerceAtMost(ActivityLogPolicy.MAX_ROWS))
    }

    suspend fun heartbeat(recovered: Boolean) {
        if (recovered) {
            settings = store.settings()
            state = state.copy(lastActivity = settings.lastActivityTs)
            lastRaw = settings.lastStepRaw
            lastBoot = settings.lastBootStamp
            screenOnAt = null
            updateDeadline()
        }
        flush()
    }

    suspend fun stop() {
        flush()
        state = state.copy(running = false)
        publish(state)
    }

    suspend fun confirmedActivity(at: Long) {
        state = state.copy(lastActivity = maxOf(state.lastActivity, at))
        updateDeadline()
        flush(at)
    }

    suspend fun refreshSettings() {
        settings = store.settings()
        state = state.copy(thresholdMinutes = computeThreshold(settings.baseThresholdMin, emptyList(), 0, state.level).minutes)
        updateDeadline()
        publish(state)
    }
}
