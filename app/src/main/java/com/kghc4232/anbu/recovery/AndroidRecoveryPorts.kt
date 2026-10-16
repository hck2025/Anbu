package com.kghc4232.anbu.recovery

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.*
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kghc4232.anbu.MainActivity
import com.kghc4232.anbu.R
import com.kghc4232.anbu.data.db.AppDatabase
import com.kghc4232.anbu.data.db.MonitoringGap
import com.kghc4232.anbu.data.settings.SettingsRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlin.coroutines.resume

class RoomRecoveryStore(private val database: AppDatabase, private val settings: SettingsRepository) : RecoveryStore {
    override suspend fun snapshot() = settings.settings.first()
    override suspend fun heartbeat(at: Long) = settings.setLastHeartbeatTs(at)
    override suspend fun safetyNetRun(at: Long) = settings.setLastSafetyNetRunTs(at)
    override suspend fun saveRecovery(activity: Long, raw: Int, boot: Long, heartbeat: Long) = settings.saveCollectorState(activity, raw, boot, heartbeat)
    override suspend fun recordGap(gap: MonitoringGap) { database.activityDao().insertMonitoringGap(gap) }
    override suspend fun noticeShown(at: Long) = settings.setLastGapNoticeTs(at)
}

/** Bounded single sensor request, not a polling loop or a foreground-service start. */
class AndroidRecoveryStepReader(private val context: Context) : RecoveryStepReader {
    override suspend fun readOnce(): RecoveryStepSample? = withContext(Dispatchers.Main.immediate) {
        if (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) return@withContext null
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return@withContext null
        withTimeoutOrNull(SENSOR_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        manager.unregisterListener(this)
                        if (continuation.isActive) continuation.resume(RecoveryStepSample(event.values[0].toInt().coerceAtLeast(0),
                            System.currentTimeMillis() - SystemClock.elapsedRealtime()))
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                continuation.invokeOnCancellation { manager.unregisterListener(listener) }
                val registered = try { manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL) }
                    catch (_: SecurityException) { false }
                if (!registered && continuation.isActive) continuation.resume(null)
            }
        }
    }
    private companion object { const val SENSOR_TIMEOUT_MS = 3_000L }
}

class QuietRecoveryNotice(private val context: Context) : RecoveryNotice {
    override suspend fun show(serviceStopped: Boolean): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.recovery_channel), NotificationManager.IMPORTANCE_LOW)
                .apply { setSound(null, null); enableVibration(false) })
        val open = PendingIntent.getActivity(context, 9, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return try {
            manager.notify(9, NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_warning)
                .setContentTitle(context.getString(if (serviceStopped) R.string.recovery_stopped else R.string.recovery_gap))
                .setContentText(context.getString(R.string.recovery_resume)).setContentIntent(open)
                .setAutoCancel(true).setSilent(true).build())
            true
        } catch (_: SecurityException) { false }
    }
    private companion object { const val CHANNEL = "monitoring_recovery" }
}
