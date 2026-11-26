package com.kghc4232.anbu.notify

import android.app.PendingIntent
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.kghc4232.anbu.R
import com.kghc4232.anbu.data.settings.Guardian

fun SmsComposeRequest.intent(): Intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uri)).putExtra("sms_body", body)

enum class TestMessageResult { OPENED, UNAVAILABLE }
fun interface TestMessageAction { fun open(recipient: Guardian): TestMessageResult }

class ComposeTestMessageAction(private val context: Context) : TestMessageAction {
    override fun open(recipient: Guardian): TestMessageResult = openSmsComposer(context, recipient,
        context.getString(R.string.sms_test_body))
}

fun openSmsComposer(context: Context, recipient: Guardian, body: String): TestMessageResult {
    return try {
        context.startActivity(smsComposeRequest(recipient.phone, body).intent())
        TestMessageResult.OPENED
    } catch (_: ActivityNotFoundException) { TestMessageResult.UNAVAILABLE }
      catch (_: SecurityException) { TestMessageResult.UNAVAILABLE }
      catch (_: IllegalArgumentException) { TestMessageResult.UNAVAILABLE }
}

/** D-24: release/sendto에서 release/send-sms로의 전환은 기능·보안 보강 후 추가 심사로 진행한다. */
class SmsComposeGateway(private val context: Context) : SmsGateway {
    private val notificationIds = java.util.concurrent.atomic.AtomicInteger(50)
    override suspend fun send(recipient: Guardian, message: String): SmsOutcome = try {
        notifyRecipient(recipient, message)
    } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
      catch (_: Exception) { SmsOutcome.PERMISSION_DENIED } // Terminal: the compose path never requests automatic retry.

    private fun notifyRecipient(recipient: Guardian, message: String): SmsOutcome {
        val notifications = AndroidLadderNotifications(context)
        if (!notifications.allowed()) return SmsOutcome.PERMISSION_DENIED
        val request = smsComposeRequest(recipient.phone, message)
        val intent = request.intent()
        if (intent.resolveActivity(context.packageManager) == null) return SmsOutcome.PERMISSION_DENIED
        notifications.channels()
        if (context.getSystemService(NotificationManager::class.java)
                .getNotificationChannel(LadderChannelPolicy.SOUND)?.importance == NotificationManager.IMPORTANCE_NONE)
            return SmsOutcome.PERMISSION_DENIED
        // The data URI distinguishes recipients; no phone number appears in a notification tag or log.
        val open = PendingIntent.getActivity(context, 50, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, LadderChannelPolicy.SOUND)
            .setSmallIcon(R.drawable.ic_sms)
            .setContentTitle(context.getString(R.string.sms_compose_title, recipient.name))
            .setContentText(context.getString(R.string.sms_compose_notice))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.variant_delivery_explanation)))
            .setContentIntent(open).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(R.drawable.ic_sms, context.getString(R.string.sms_compose_action), open)
            .build()
        try {
            androidx.core.app.NotificationManagerCompat.from(context).notify(notificationIds.getAndIncrement(), notification)
        } catch (_: SecurityException) { return SmsOutcome.PERMISSION_DENIED }
        return SmsOutcome.COMPOSE_NOTIFIED
    }
}
