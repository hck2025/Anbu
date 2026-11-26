package com.kghc4232.anbu.notify

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import com.kghc4232.anbu.*
import com.kghc4232.anbu.collector.AlarmGateway
import com.kghc4232.anbu.data.db.*
import com.kghc4232.anbu.data.settings.*
import com.kghc4232.anbu.logic.RecoveryTrigger
import com.kghc4232.anbu.logic.AlarmDelivery
import com.kghc4232.anbu.logic.chooseAlarmDelivery
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

/** D-03 provisional; replace alarm strategy here only. */
object ExactAlarmPolicy {
    fun allowed(context: Context): Boolean = Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    fun delivery(context: Context, clockPreferred: Boolean) = chooseAlarmDelivery(allowed(context), clockPreferred)
    fun settingsIntent(context: Context) = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
        android.net.Uri.parse("package:${context.packageName}"))
}
/** D-18 development defaults, immutable after channel creation; release approval still required. */
object LadderChannelPolicy {
    const val QUIET = "anbu_checkin_quiet_dev_v1"
    const val SOUND = "anbu_checkin_sound_dev_v1"
    const val VIBRATION = false
    val soundUri get() = android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
    const val QUIET_IMPORTANCE = NotificationManager.IMPORTANCE_LOW
    const val SOUND_IMPORTANCE = NotificationManager.IMPORTANCE_DEFAULT
}

class AndroidLadderAlarms(private val context: Context,
    private val onPreview: (Long, Long) -> Unit) : LadderAlarms, AlarmGateway {
    private val manager = context.getSystemService(AlarmManager::class.java)
    override var previewAt: Long = 0; private set
    private var activity = 0L
    override fun activityAt(at: Long) { activity = at }
    override fun previewDeadline(at: Long) { previewAt = at; onPreview(at, activity) }
    private fun pending(code: Int) = PendingIntent.getBroadcast(context, code,
        Intent(context, LadderReceiver::class.java).setAction("anbu.alarm.$code"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun schedule(at: Long, code: Int, clockAlarm: Boolean = false) {
        val intent = pending(code)
        if (ExactAlarmPolicy.delivery(context, clockAlarm) != AlarmDelivery.INEXACT_IDLE) try {
            if (clockAlarm) {
                val show = PendingIntent.getActivity(context, 30, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), intent)
            } else manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            return
        } catch (_: SecurityException) { /* Permission may have just been revoked. */ }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
    }
    override fun deadline(at: Long) = schedule(at, 31, mode == AlarmMode.ALARM_CLOCK)
    // Settings mode is supplied before scheduling. Default remains D-04 ALARM_CLOCK.
    private var mode = AlarmMode.ALARM_CLOCK
    override fun configure(mode: AlarmMode) { this.mode = mode }
    override fun stages(alert: AlertLog) {
        if (alert.stage == 0 && alert.resolvedAt == null) schedule(alert.plannedSoundAt, 32) else manager.cancel(pending(32))
        if (alert.stage < 2 && alert.resolvedAt == null) schedule(alert.plannedSmsAt, 33, mode == AlarmMode.ALARM_CLOCK) else manager.cancel(pending(33))
    }
    override fun retry(at: Long) = schedule(at, 34, mode == AlarmMode.ALARM_CLOCK)
    override fun cancelRetry() = manager.cancel(pending(34))
    override fun cancel() { (31..34).forEach { manager.cancel(pending(it)) } }
}

class AndroidLadderNotifications(private val context: Context) : NotificationGateway {
    private val manager = NotificationManagerCompat.from(context)
    override fun allowed() = manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    internal fun channels() {
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
            NotificationChannel(LadderChannelPolicy.QUIET, context.getString(R.string.ladder_quiet_channel), LadderChannelPolicy.QUIET_IMPORTANCE)
                .apply { setSound(null, null); enableVibration(LadderChannelPolicy.VIBRATION) },
            NotificationChannel(LadderChannelPolicy.SOUND, context.getString(R.string.ladder_sound_channel), LadderChannelPolicy.SOUND_IMPORTANCE)
                .apply { setSound(LadderChannelPolicy.soundUri, android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build()); enableVibration(LadderChannelPolicy.VIBRATION) }))
    }
    private fun post(id: Int, channel: String, title: Int, text: Int, alert: AlertLog? = null) {
        if (!allowed()) return
        channels()
        val destination = if (alert == null) Intent(context, MainActivity::class.java) else
            Intent(context, com.kghc4232.anbu.ui.CheckInActivity::class.java)
                .setData(android.net.Uri.parse("anbu://check-in/${alert.id}")).putExtra("alertId", alert.id)
        val open = PendingIntent.getActivity(context, 35, destination,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = NotificationCompat.Builder(context, channel).setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(context.getString(title)).setContentText(context.getString(text))
            .setContentIntent(open).setAutoCancel(true)
        if (alert != null) {
            val confirm = PendingIntent.getActivity(context, 36, Intent(destination)
                .setAction(com.kghc4232.anbu.logic.CONFIRM_ALERT_ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            builder.addAction(R.drawable.ic_check_circle, context.getString(R.string.checkin_confirm), confirm)
        }
        if (channel == LadderChannelPolicy.QUIET) builder.setSilent(true)
        try { manager.notify(id, builder.build()) } catch (_: SecurityException) { }
    }
    override fun quiet(alert: AlertLog) = post(40, LadderChannelPolicy.QUIET, R.string.ladder_title, R.string.ladder_dry_notice, alert)
    override fun sound(alert: AlertLog) {
        // Different notification ID allows the sound-channel notification to alert on escalation.
        manager.cancel(40)
        post(41, LadderChannelPolicy.SOUND, R.string.ladder_sound_title, R.string.ladder_dry_notice, alert)
    }
    override fun clearFailure() { manager.cancel(42) }
    override fun dismiss() { manager.cancel(40); manager.cancel(41); manager.cancel(42) }
    override fun failure(partial: Boolean) = post(42, LadderChannelPolicy.QUIET,
        if (partial) R.string.ladder_partial else R.string.ladder_all_failed, R.string.ladder_dry_notice)
}

class RoomLadderStore(private val database: AppDatabase, private val preferences: SettingsRepository) : LadderStore {
    private val dao get() = database.activityDao()
    override suspend fun thresholdInputs(dayType: Int, since: Long) = dao.gapMinutesSince(dayType, since) to
        (dao.threshold(dayType)?.feedbackAdjustMin ?: 0)
    override suspend fun settings() = preferences.settings.first()
    override suspend fun open() = dao.openAlert()
    override suspend fun alert(id: Long) = dao.getAlert(id)
    override suspend fun insert(alert: AlertLog) = dao.insertAlert(alert)
    override suspend fun update(alert: AlertLog) {
        // Preserve the new delivery record without changing the ladder's recipient loop or retry policy.
        val composeNotified = alert.smsResult in listOf(SmsOutcome.SUCCESS.ordinal, SmsOutcome.DRY_RUN.ordinal) &&
            dao.recipients(alert.id).any { it.result == SmsOutcome.COMPOSE_NOTIFIED.ordinal }
        dao.updateAlert(if (composeNotified) alert.copy(smsResult = SmsOutcome.COMPOSE_NOTIFIED.ordinal) else alert)
    }
    override suspend fun countSince(at: Long) = dao.countAlertsSince(at)
    override suspend fun lastResolved() = dao.lastResolvedAlertTs()
    override suspend fun recipients(id: Long) = dao.recipients(id)
    override suspend fun snapshotRecipients(id: Long, guardians: List<Guardian>) {
        database.withTransaction {
            if (dao.recipients(id).isEmpty()) guardians.forEachIndexed { index, guardian ->
                dao.insertRecipient(AlertRecipient(id, index + 1, guardian.name, guardian.phone))
            }
        }
    }
    override suspend fun recipient(row: AlertRecipient) { dao.updateRecipient(row) }
    override suspend fun dueRetries(now: Long) = dao.dueRecipients(now)
    override suspend fun nextRetry() = dao.nextRecipientRetry()
    override suspend fun cancelRetries() { dao.cancelRecipientRetries() }
    override suspend fun scheduled(at: Long) = preferences.setLastScheduledDeadlineTs(at)
}

class LadderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val container = (context.applicationContext as AnbuApplication).container
        container.recoveryScope.launch {
            try {
                withTimeout(8_000) {
                    container.recovery.recover(RecoveryTrigger.ALARM)
                    container.ladder.check(forceReschedule = true)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { /* Periodic safety-net will reconcile persisted stages. */ }
            finally { pending.finish() }
        }
    }
}
