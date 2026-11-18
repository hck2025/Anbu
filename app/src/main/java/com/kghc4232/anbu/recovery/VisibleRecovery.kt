package com.kghc4232.anbu.recovery

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.collector.CollectorService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Called only from an Activity's onResume, never from boot/worker/notification receivers. */
fun ComponentActivity.resumeDesiredMonitoring() {
    val container = (application as AnbuApplication).container
    lifecycleScope.launch {
        val wasAlive = container.alive.aliveSince != 0L
        if (container.settings.settings.first().monitoringEnabled && container.alive.aliveSince == 0L &&
            !container.alive.inTransition && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            try { ContextCompat.startForegroundService(this@resumeDesiredMonitoring,
                Intent(this@resumeDesiredMonitoring, CollectorService::class.java)) }
            catch (_: IllegalStateException) { container.publish(container.collectorState.value.copy(failed = true)) }
            catch (_: SecurityException) { container.publish(container.collectorState.value.copy(failed = true)) }
        }
        if (wasAlive) container.ladder.check(forceReschedule = true)
    }
}
