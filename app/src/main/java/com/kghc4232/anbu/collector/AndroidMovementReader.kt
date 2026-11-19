package com.kghc4232.anbu.collector

import android.app.AlarmManager
import android.content.Context
import android.hardware.*
import android.os.Handler
import android.os.Looper
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.*
import kotlin.math.sqrt

interface MovementReader { fun start(onWindow: (Boolean) -> Unit): Boolean; fun stop() }

/** Non-wakeup absolute inexact alarms; sampling exists only in this live service/process. */
class AndroidMovementReader(context: Context, private val clock: Clock) : MovementReader {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private var window: Job? = null
    private var callback: (Boolean) -> Unit = {}
    private val alarm = AlarmManager.OnAlarmListener { sample() }
    private var listener: SensorEventListener? = null
    val available get() = sensor != null
    override fun start(onWindow: (Boolean) -> Unit): Boolean {
        stop(); if (sensor == null) return false
        callback = onWindow; scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        sample(); return true
    }
    private fun sample() {
        if (scope == null || window?.isActive == true) return
        val start = clock.nowMillis()
        window = scope?.launch {
            val samples = mutableListOf<MovementSample>()
            val reader = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val now = clock.nowMillis()
                    if (now - start in 0 until MovementPolicy.WINDOW_MS && samples.size < MovementPolicy.MAX_SAMPLES) {
                        val v = event.values
                        samples += MovementSample(now, sqrt((v[0]*v[0]+v[1]*v[1]+v[2]*v[2]).toDouble()))
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            listener = reader
            try {
                if (sensors.registerListener(reader, sensor, 1_000_000 / MovementPolicy.SAMPLE_HZ))
                    withTimeoutOrNull(MovementPolicy.WINDOW_MS) { awaitCancellation() }
                if (isActive) callback(walkingLikeWindow(samples))
            } finally { sensors.unregisterListener(reader); if (listener === reader) listener = null }
            if (scope != null) alarms.set(AlarmManager.RTC, clock.nowMillis() +
                (MovementPolicy.INTERVAL_MS - MovementPolicy.WINDOW_MS), "anbu-motion-window", alarm, handler)
        }
    }
    override fun stop() {
        alarms.cancel(alarm); scope?.cancel(); scope = null; window = null
        listener?.let { sensors.unregisterListener(it) }; listener = null; callback = {}
    }
}
