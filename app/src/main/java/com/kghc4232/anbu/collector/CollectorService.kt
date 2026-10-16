package com.kghc4232.anbu.collector

import android.app.KeyguardManager
import android.app.Service
import android.content.*
import android.os.IBinder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.logic.SignalType
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.time.ZoneId

class CollectorService : Service() {
    private val container get() = (application as AnbuApplication).container
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val signals = Channel<Signal>(Channel.UNLIMITED)
    private lateinit var steps: StepReader
    private var started = false
    private var explicitlyStopped = false
    private var receiverRegistered = false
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
        if (!started) {
            // Only a visible, user-initiated action starts this service in WP-08.
            // Worker/boot recovery and periodic heartbeat belong to WP-09.
            CollectorNotificationGateway().startForeground(this)
            started = true
            steps = AndroidStepReader(this)
            val capabilities = steps.start(onStep = { raw -> enqueue(SignalType.STEP_DELTA, raw) },
                onMotion = { enqueue(SignalType.MOTION) })
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
            val engine = CollectorEngine(container.collectorStore, container.clock, ZoneId.systemDefault(),
                PreviewAlarmGateway(), BuildConfig.DEBUG, container::publish)
            scope.launch {
                var initialized = false
                try {
                    container.settings.setMonitoringEnabled(true)
                    engine.start(capabilities.steps, capabilities.motion, getSystemService(KeyguardManager::class.java).isDeviceSecure)
                    initialized = true
                    for (signal in signals) {
                        when (signal.action) {
                            ACTION_FLUSH -> engine.flush()
                            else -> engine.signal(signal.type, signal.value, signal.boot, signal.at)
                        }
                    }
                    engine.stop()
                    if (explicitlyStopped) container.settings.setMonitoringEnabled(false)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // No exception messages or raw sensor values are logged.
                    if (initialized) try { engine.flush() } catch (_: Exception) { /* Failure stays visible in debug state. */ }
                    container.publish(container.collectorState.value.copy(running = false, failed = true))
                    stopSelf()
                } finally { scope.cancel() }
            }
        }
        if (BuildConfig.DEBUG) when (intent?.action) {
            ACTION_TEST_ACTIVITY -> enqueue(SignalType.MOTION)
            ACTION_FLUSH -> signals.trySend(Signal(SignalType.SCREEN_OFF, 0, 0, 0, ACTION_FLUSH))
        }
        return START_NOT_STICKY
    }

    private fun enqueue(type: SignalType, value: Int = 0) {
        val now = container.clock.nowMillis()
        signals.trySend(Signal(type, value, now - SystemClock.elapsedRealtime(), now))
    }

    override fun onDestroy() {
        if (receiverRegistered) unregisterReceiver(receiver)
        if (::steps.isInitialized) steps.stop()
        // Drain already received signals and flush without blocking the main thread.
        signals.close()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private data class Signal(val type: SignalType, val value: Int, val boot: Long, val at: Long, val action: String? = null)
    companion object {
        const val ACTION_STOP = "com.kghc4232.anbu.collector.STOP"
        const val ACTION_TEST_ACTIVITY = "com.kghc4232.anbu.collector.TEST_ACTIVITY"
        const val ACTION_FLUSH = "com.kghc4232.anbu.collector.FLUSH"
    }
}
