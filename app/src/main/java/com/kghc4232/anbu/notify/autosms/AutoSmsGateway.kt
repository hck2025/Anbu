package com.kghc4232.anbu.notify.autosms

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.sqlite.db.SimpleSQLiteQuery
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.R
import com.kghc4232.anbu.data.settings.Guardian
import com.kghc4232.anbu.data.settings.ValidationResult
import com.kghc4232.anbu.data.settings.validateGuardianPhone
import com.kghc4232.anbu.notify.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.ZoneId

internal fun hasSmsPermission(context: Context) = ContextCompat.checkSelfPermission(context,
    Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

internal fun hasTelephony(context: Context) = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

/** Used only by this release variant. Every platform call independently enforces the debug ban. */
class AutoSmsGateway(private val context: Context) : SmsGateway {
    override suspend fun send(recipient: Guardian, message: String): SmsOutcome = withContext(Dispatchers.IO) {
        when (deliveryRoute(BuildConfig.DEBUG, hasSmsPermission(context), hasTelephony(context))) {
            DeliveryRoute.DRY_RUN -> SmsOutcome.DRY_RUN
            DeliveryRoute.COMPOSE -> SmsComposeGateway(context).send(recipient, message)
            DeliveryRoute.AUTOMATIC -> {
                val app = (context.applicationContext as AnbuApplication).container
                // The shared coordinator has already reserved this row under monitoringMutex.
                // Read its identity without changing the frozen DAO or database schema.
                val key = app.database.query(SimpleSQLiteQuery(
                    "SELECT alertId, ordinal, attempts FROM alert_recipient WHERE phone = ? AND result = ? " +
                        "ORDER BY sentAt DESC, alertId DESC LIMIT 1", arrayOf<Any?>(recipient.phone, SmsOutcome.REQUESTED.ordinal)
                )).use { cursor ->
                    if (cursor.moveToFirst()) SentAttempt(cursor.getLong(0), cursor.getInt(1), cursor.getInt(2)) else null
                }
                if (key == null) SmsOutcome.PERMISSION_DENIED else {
                    val outcome = sendPlatform(context, recipient, message, key)
                    if (outcome == SmsOutcome.PERMISSION_DENIED) SmsComposeGateway(context).send(recipient, message)
                    else outcome
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun platformManager(context: Context): SmsManager? =
    if (Build.VERSION.SDK_INT >= 31) context.getSystemService(SmsManager::class.java) else SmsManager.getDefault()

internal fun sendPlatform(context: Context, recipient: Guardian, message: String, key: SentAttempt): SmsOutcome {
    if (BuildConfig.DEBUG) return SmsOutcome.DRY_RUN
    if (!hasSmsPermission(context) || !hasTelephony(context)) return SmsOutcome.PERMISSION_DENIED
    val number = validateGuardianPhone(recipient.phone)
    if (number !is ValidationResult.Success) return SmsOutcome.PERMISSION_DENIED
    val ledger = SentLedger(context)
    var token: String? = null
    return try {
        val manager = platformManager(context) ?: return SmsOutcome.PERMISSION_DENIED
        val parts = manager.divideMessage(message)
        if (parts.isEmpty()) return SmsOutcome.FAILED
        val registered = ledger.register(key, parts.size)
        token = registered
        if (key.alertId == 0L) check(context.getSharedPreferences("auto_sms_test", Context.MODE_PRIVATE)
            .edit().putString("lastToken", registered).commit())
        val callbacks = ArrayList(parts.indices.map { part ->
            PendingIntent.getBroadcast(context, 0,
                Intent(context, SmsSentReceiver::class.java).setAction(SmsSentReceiver.ACTION)
                    .setData(Uri.Builder().scheme("anbu-sent").authority("result")
                        .appendPath(registered).appendPath(part.toString()).build()),
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE)
        })
        if (parts.size == 1) manager.sendTextMessage(number.value, null, parts[0], callbacks[0], null)
        else manager.sendMultipartTextMessage(number.value, null, parts, callbacks, null)
        SmsOutcome.REQUESTED
    } catch (_: SecurityException) {
        token?.let(ledger::remove)
        SmsOutcome.PERMISSION_DENIED
    } catch (_: Exception) {
        token?.let(ledger::remove)
        SmsOutcome.FAILED
    }
}

/** The shared UI invokes this synchronous hook; work and results run in the application scope. */
class AutoTestMessageAction(private val context: Context) : TestMessageAction {
    override fun open(recipient: Guardian): TestMessageResult {
        if (!BuildConfig.DEBUG && (!hasSmsPermission(context) || !hasTelephony(context)))
            return ComposeTestMessageAction(context).open(recipient)
        val app = (context.applicationContext as AnbuApplication).container
        app.recoveryScope.launch {
            val outcome = withContext(Dispatchers.IO) { app.monitoringMutex.withLock {
                if (BuildConfig.DEBUG) return@withLock SmsOutcome.DRY_RUN
                val prefs = context.getSharedPreferences("auto_sms_test", Context.MODE_PRIVATE)
                val reserved = TestSmsPolicy(app.clock) { ZoneId.systemDefault() }.reserve(
                    TestBudget(prefs.getString("date", "") ?: "", prefs.getInt("count", 0)))
                if (reserved == null) return@withLock null
                // Commit the budget before the request; process death never refunds a send attempt.
                if (!prefs.edit().putString("date", reserved.date).putInt("count", reserved.count)
                        .putInt("result", SmsOutcome.REQUESTED.ordinal).remove("lastToken").commit())
                    return@withLock SmsOutcome.FAILED
                val result = sendPlatform(context.applicationContext, recipient, context.getString(R.string.sms_test_body),
                    SentAttempt(0, 0, 1))
                if (result != SmsOutcome.REQUESTED) prefs.edit().putInt("result", result.ordinal).commit()
                result
            } }
            val label = when (outcome) {
                null -> R.string.auto_test_limit
                SmsOutcome.DRY_RUN -> R.string.auto_debug_blocked
                SmsOutcome.REQUESTED -> R.string.auto_test_requested
                else -> R.string.auto_test_failed
            }
            withContext(Dispatchers.Main) { Toast.makeText(context, label, Toast.LENGTH_LONG).show() }
        }
        return TestMessageResult.OPENED
    }
}
