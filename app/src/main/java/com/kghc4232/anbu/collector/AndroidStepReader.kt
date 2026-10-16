package com.kghc4232.anbu.collector

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.*
import android.os.Build
import androidx.core.content.ContextCompat

data class SensorCapabilities(val steps: Boolean, val motion: Boolean)

interface StepReader {
    fun start(onStep: (Int) -> Unit, onMotion: () -> Unit): SensorCapabilities
    fun stop()
}

class AndroidStepReader(private val context: Context) : StepReader {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val step = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val motion = manager.getDefaultSensor(Sensor.TYPE_SIGNIFICANT_MOTION)
    private var active = false
    private var stepCallback: (Int) -> Unit = {}
    private var motionCallback: () -> Unit = {}
    private val counter = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (active) stepCallback(event.values[0].toInt().coerceAtLeast(0))
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }
    private val trigger = object : TriggerEventListener() {
        override fun onTrigger(event: TriggerEvent) {
            if (!active) return
            motionCallback()
            // Significant motion is one-shot. Re-register only while this service is active.
            if (active) armMotion()
        }
    }
    fun capabilities(): SensorCapabilities {
        val permitted = Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(context,
            Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        return SensorCapabilities(permitted && step != null, motion != null)
    }
    override fun start(onStep: (Int) -> Unit, onMotion: () -> Unit): SensorCapabilities {
        stepCallback = onStep
        motionCallback = onMotion
        active = true
        val permitted = Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(context,
            Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        val steps = if (permitted && step != null) try {
            manager.registerListener(counter, step, SensorManager.SENSOR_DELAY_NORMAL, BATCH_LATENCY_US)
        } catch (_: SecurityException) { false } else false
        val movements = armMotion()
        return SensorCapabilities(steps, movements)
    }
    private fun armMotion(): Boolean = if (motion == null) false else try {
        manager.requestTriggerSensor(trigger, motion)
    } catch (_: SecurityException) { false }
    override fun stop() {
        active = false
        manager.unregisterListener(counter)
        if (motion != null) manager.cancelTriggerSensor(trigger, motion)
        stepCallback = {}
        motionCallback = {}
    }
    private companion object { const val BATCH_LATENCY_US = 30_000_000 }
}
