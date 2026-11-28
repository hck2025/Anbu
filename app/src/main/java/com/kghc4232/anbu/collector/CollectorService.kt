package com.kghc4232.anbu.collector

import android.app.KeyguardManager
import android.app.Service
import android.app.AlarmManager
import android.content.*
import android.os.IBinder
import android.os.SystemClock
import android.os.PowerManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.logic.SignalType
import com.kghc4232.anbu.logic.RecoveryTrigger
import com.kghc4232.anbu.logic.MovementSample
import com.kghc4232.anbu.logic.Params
import com.kghc4232.anbu.logic.walkingLikeWindow
import com.kghc4232.anbu.recovery.RecoveryWorkScheduler
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

class CollectorService : Service() {
    private val container get() = (application as AnbuApplication).container
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val signals = Channel<Signal>(Channel.UNLIMITED)
    private lateinit var movement: AndroidMovementReader
    private lateinit var steps: StepReader
    private var started = false
    private var explicitlyStopped = false
    private var receiverRegistered = false
    private var destroyed = false
    private var accelerationActive = false
    private val flushHandler = Handler(Looper.getMainLooper())
    private val flushAlarm = AlarmManager.OnAlarmListener {
        if (!destroyed) signals.trySend(Signal(SignalType.SCREEN_OFF, 0, 0, 0, ACTION_FLUSH))
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val type = when (intent.action) {
                Intent.ACTION_SCREEN_ON -> SignalType.SCREEN_ON
                Intent.ACTION_SCREEN_OFF -> SignalType.SCREEN_OFF
                Intent.ACTION_USER_PRESENT -> SignalType.USER_PRESENT
                Intent.ACTION_POWER_CONNECTED -> SignalType.CHARGE_ON
                Intent.ACTION_POWER_DISCONNECTED -> SignalType.CHARGE_OFF
                else -> return
            }
            enqueue(type)
        }
    }
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            explicitlyStopped = true
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_REFRESH_PERMISSIONS && !started) { stopSelf(); return START_NOT_STICKY }
        if (!started) {
            CollectorNotificationGateway().startForeground(this)
            started = true
            container.alive.beginStart()
            val reader = AndroidStepReader(this)
            steps = reader
            movement = AndroidMovementReader(this, container.clock)
            val engine = CollectorEngine(container.collectorStore, container.clock, ZoneId.systemDefault(),
                container.alarms, LOG_RAW_EVENTS, container::publish, { ZoneId.systemDefault() })
            scope.launch {
                var initialized = false
                try {
                    if (intent == null && !container.collectorStore.settings().monitoringEnabled) {
                        stopSelf()
                        return@launch
                    }
                    container.settings.setMonitoringEnabled(true)
                    container.activityLogs.weeklyMaintenance()
                    container.recovery.recover(RecoveryTrigger.SERVICE_START)
                    container.monitoringMutex.withLock {
                        val lockSecure = getSystemService(KeyguardManager::class.java).isDeviceSecure
                        val available = reader.capabilities()
                        engine.start(available.steps, available.motion, lockSecure, movement.available)
                        initialized = true
                        container.collectorHeartbeat = engine::heartbeat
                        container.collectorConfirmation = engine::confirmedActivity
                        container.collectorSettingsChanged = engine::refreshSettings
                        if (!destroyed) {
                            container.alive.started(container.clock.nowMillis())
                            val actual = steps.start(onStep = { raw -> enqueue(SignalType.STEP_DELTA, raw) },
                                onMotion = { enqueue(SignalType.MOTION) })
                            val acceleration = movement.start { walking -> if (walking) enqueue(SignalType.MOTION_WINDOW) }
                            accelerationActive = acceleration
                            engine.updateCapabilities(actual.steps, actual.motion, lockSecure, acceleration)
                            val filter = IntentFilter().apply {
                                addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF)
                                addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_POWER_CONNECTED)
                                addAction(Intent.ACTION_POWER_DISCONNECTED)
                            }
                            ContextCompat.registerReceiver(this@CollectorService, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                            receiverRegistered = true
                            if (getSystemService(PowerManager::class.java).isInteractive) enqueue(SignalType.SCREEN_ON)
                            scheduleFlush()
                        }
                    }
                    RecoveryWorkScheduler.ensure(this@CollectorService)
                    container.ladder.check(forceReschedule = true)
                    for (signal in signals) {
                        container.monitoringMutex.withLock {
                            when (signal.action) {
                                ACTION_FLUSH -> { engine.flush(); scheduleFlush() }
                                ACTION_REFRESH_PERMISSIONS -> {
                                    steps.stop()
                                    val actual = steps.start(onStep = { raw -> enqueue(SignalType.STEP_DELTA, raw) }, onMotion = { enqueue(SignalType.MOTION) })
                                    engine.updateCapabilities(actual.steps, actual.motion,
                                        getSystemService(KeyguardManager::class.java).isDeviceSecure, accelerationActive)
                                }
                                else -> engine.signal(signal.type, signal.value, signal.boot, signal.at)
                            }
                        }
                    }
                    container.monitoringMutex.withLock {
                        engine.stop()
                        if (explicitlyStopped) {
                            container.settings.setMonitoringEnabled(false)
                            RecoveryWorkScheduler.cancel(this@CollectorService)
                        }
                        container.alive.stopped()
                    }
                    container.ladder.check()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // No exception messages or raw sensor values are logged.
                    if (initialized) try { container.monitoringMutex.withLock { engine.flush() } }
                        catch (_: Exception) { /* Failure stays visible in debug state. */ }
                    container.publish(container.collectorState.value.copy(running = false, failed = true))
                    stopSelf()
                } finally { container.collectorHeartbeat = null; container.collectorConfirmation = null; container.collectorSettingsChanged = null; container.alive.stopped(); scope.cancel() }
            }
        }
        if (intent?.action == ACTION_REFRESH_PERMISSIONS) signals.trySend(Signal(SignalType.SCREEN_OFF, 0, 0, 0, ACTION_REFRESH_PERMISSIONS))
        if (intent?.action == ACTION_FLUSH) signals.trySend(Signal(SignalType.SCREEN_OFF, 0, 0, 0, ACTION_FLUSH))
        if (BuildConfig.DEBUG) when (intent?.action) {
            ACTION_TEST_WINDOW -> {
                val now = container.clock.nowMillis()
                val samples = List(200) { i -> MovementSample(now - 8_000 + i * 40,
                    9.81 + kotlin.math.sin(2 * Math.PI * 1.5 * i / 25)) }
                if (walkingLikeWindow(samples)) enqueue(SignalType.MOTION_WINDOW)
            }
            ACTION_TEST_ACTIVITY -> enqueue(SignalType.MOTION)
        }
        return START_STICKY
    }

    private fun enqueue(type: SignalType, value: Int = 0) {
        val now = container.clock.nowMillis()
        signals.trySend(Signal(type, value, now - SystemClock.elapsedRealtime(), now))
    }

    private fun scheduleFlush() {
        if (!destroyed) getSystemService(AlarmManager::class.java).set(AlarmManager.RTC,
            container.clock.nowMillis() + Params.STEP_FLUSH_INTERVAL_MIN * 60_000L,
            "anbu-activity-flush", flushAlarm, flushHandler)
    }

    override fun onDestroy() {
        destroyed = true
        getSystemService(AlarmManager::class.java).cancel(flushAlarm)
        if (started) container.alive.beginStop() else { container.alive.stopped(); scope.cancel() }
        if (receiverRegistered) unregisterReceiver(receiver)
        if (::steps.isInitialized) steps.stop()
        if (::movement.isInitialized) movement.stop()
        // Drain already received signals and flush without blocking the main thread.
        signals.close()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private data class Signal(val type: SignalType, val value: Int, val boot: Long, val at: Long, val action: String? = null)
    companion object {
        private val LOG_RAW_EVENTS = BuildConfig.DEBUG
        const val ACTION_REFRESH_PERMISSIONS = "com.kghc4232.anbu.collector.REFRESH_PERMISSIONS"
        const val ACTION_TEST_WINDOW = "com.kghc4232.anbu.collector.TEST_WINDOW"
        const val ACTION_STOP = "com.kghc4232.anbu.collector.STOP"
        const val ACTION_TEST_ACTIVITY = "com.kghc4232.anbu.collector.TEST_ACTIVITY"
        const val ACTION_FLUSH = "com.kghc4232.anbu.collector.FLUSH"
    }
}
