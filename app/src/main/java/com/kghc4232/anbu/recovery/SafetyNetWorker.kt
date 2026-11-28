package com.kghc4232.anbu.recovery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.*
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.logic.Params
import com.kghc4232.anbu.logic.RecoveryTrigger
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

object RecoveryWorkScheduler {
    private const val WEEKLY = "anbu_weekly_maintenance"
    fun ensureWeekly(context: Context) = WorkManager.getInstance(context).enqueueUniquePeriodicWork(WEEKLY,
        ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<WeeklyMaintenanceWorker>(7, TimeUnit.DAYS).build())
    private const val PERIODIC = "anbu_safety_net"
    private const val BOOT = "anbu_boot_recovery"
    const val TRIGGER = "recovery_trigger"
    fun ensure(context: Context) = WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC,
        ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<SafetyNetWorker>(
            Params.HEARTBEAT_INTERVAL_MIN.toLong(), TimeUnit.MINUTES).build())
    fun cancel(context: Context) { WorkManager.getInstance(context).cancelUniqueWork(PERIODIC) }
    fun onBoot(context: Context): Operation = WorkManager.getInstance(context).enqueueUniqueWork(BOOT,
        ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<SafetyNetWorker>()
            .setInputData(workDataOf(TRIGGER to RecoveryTrigger.BOOT.name)).build())
    fun checkNow(context: Context) = WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<SafetyNetWorker>().build())
}

class WeeklyMaintenanceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as AnbuApplication).container.activityLogs.weeklyMaintenance()
        Result.success()
    } catch (cancelled: CancellationException) { throw cancelled }
      catch (_: Exception) { Result.retry() }
}

class SafetyNetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as AnbuApplication).container
        val trigger = if (inputData.getString(RecoveryWorkScheduler.TRIGGER) == RecoveryTrigger.BOOT.name)
            RecoveryTrigger.BOOT else RecoveryTrigger.WORKER
        return try {
            val outcome = container.recovery.recover(trigger)
            container.ladder.check(forceReschedule = true)
            if (container.recoveryStore.snapshot().monitoringEnabled) RecoveryWorkScheduler.ensure(applicationContext)
            Result.success(workDataOf("trigger" to trigger.name, "outcome" to outcome.name,
                "finishedAt" to container.clock.nowMillis()))
        } catch (cancelled: CancellationException) { throw cancelled }
          catch (_: Exception) { Result.retry() }
    }
}

class BootRecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        val app = context.applicationContext as AnbuApplication
        app.container.recoveryScope.launch {
            try {
                // Only persist WorkManager work; receiver never reads sensors/DB or starts FGS.
                withTimeout(8_000) {
                    runInterruptible(Dispatchers.IO) { RecoveryWorkScheduler.onBoot(context).result.get() }
                }
            } catch (_: Exception) {
                // Existing periodic work remains the fallback if enqueueing times out.
            } finally { pending.finish() }
        }
    }
}
