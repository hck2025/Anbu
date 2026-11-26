package com.kghc4232.anbu.notify.autosms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.room.withTransaction
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.notify.AndroidLadderNotifications
import com.kghc4232.anbu.notify.SmsOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (BuildConfig.DEBUG || intent.action != ACTION) return
        val uri = intent.data ?: return
        if (uri.scheme != "anbu-sent" || uri.authority != "result" || uri.pathSegments.size != 2) return
        val token = uri.pathSegments[0]
        val part = uri.pathSegments[1].toIntOrNull() ?: return
        val success = resultCode == Activity.RESULT_OK
        val pending = goAsync()
        val app = (context.applicationContext as AnbuApplication).container
        app.recoveryScope.launch(Dispatchers.IO) {
            try {
                withTimeout(8_000) { app.monitoringMutex.withLock {
                    val ledger = SentLedger(context)
                    val entry = ledger.read(token) ?: return@withLock
                    if (part !in entry.parts.results.indices) return@withLock
                    val parts = entry.parts.record(part, success)
                    ledger.record(token, parts)
                    if (parts.outcome == SmsOutcome.REQUESTED) return@withLock
                    if (entry.key.alertId == 0L) {
                        val tests = context.getSharedPreferences("auto_sms_test", Context.MODE_PRIVATE)
                        if (tests.getString("lastToken", null) == token)
                            check(tests.edit().putInt("result", parts.outcome.ordinal).commit())
                        ledger.remove(token)
                        return@withLock
                    }
                    val dao = app.database.activityDao()
                    val settings = app.settings.settings.first()
                    val now = app.clock.nowMillis()
                    var changed = false
                    app.database.withTransaction {
                        val parent = dao.getAlert(entry.key.alertId) ?: return@withTransaction
                        val row = dao.recipients(parent.id).firstOrNull {
                            entry.key.matches(it.alertId, it.ordinal, it.attempts)
                        } ?: return@withTransaction
                        if (row.result != SmsOutcome.REQUESTED.ordinal) return@withTransaction
                        val active = settings.monitoringEnabled && settings.pausedUntilTs <= now && parent.lateAckAt == null
                        dao.updateRecipient(row.copy(result = parts.outcome.ordinal,
                            retryAt = retryAt(parts.outcome, row.attempts, now, active)))
                        val rows = dao.recipients(parent.id)
                        dao.updateAlert(parent.copy(smsResult = aggregateResults(rows.map {
                            SmsOutcome.entries.getOrNull(it.result ?: -1) ?: SmsOutcome.REQUESTED
                        }).ordinal, smsAttempts = rows.maxOf { it.attempts }))
                        changed = true
                    }
                    if (changed) {
                        app.alarms.configure(settings.alarmMode)
                        dao.nextRecipientRetry()?.let(app.alarms::retry) ?: app.alarms.cancelRetry()
                        val rows = dao.recipients(entry.key.alertId)
                        val failures = rows.count { it.result == SmsOutcome.PERMISSION_DENIED.ordinal ||
                            (it.result == SmsOutcome.FAILED.ordinal && it.retryAt == null) }
                        val notices = AndroidLadderNotifications(context)
                        if (failures > 0) notices.failure(failures < rows.size)
                        else if (rows.all { it.result == SmsOutcome.SUCCESS.ordinal }) notices.clearFailure()
                    }
                    ledger.remove(token)
                } }
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { /* Keep callback metadata; never resend an unknown result. */ }
            finally { pending.finish() }
        }
    }
    companion object { const val ACTION = "com.kghc4232.anbu.AUTO_SMS_SENT" }
}
