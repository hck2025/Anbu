package com.kghc4232.anbu.collector

import android.app.*
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.kghc4232.anbu.MainActivity
import com.kghc4232.anbu.R

interface NotificationGateway { fun startForeground(service: Service) }

/** D-02: the manifest service declaration is the single source for the provisional FGS type. */
object CollectorServicePolicy {
    fun foregroundType(service: Service): Int = if (Build.VERSION.SDK_INT >= 29) {
        @Suppress("DEPRECATION")
        service.packageManager.getServiceInfo(ComponentName(service, CollectorService::class.java), 0).foregroundServiceType
    } else 0
}

class CollectorNotificationGateway : NotificationGateway {
    override fun startForeground(service: Service) {
        service.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, service.getString(R.string.collector_channel), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(service, 0, Intent(service, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(service, CHANNEL)
            .setSmallIcon(R.drawable.ic_health_and_safety)
            .setContentTitle(service.getString(R.string.collector_notification_title))
            .setContentText(service.getString(R.string.collector_notification_text))
            .setContentIntent(open).setOngoing(true).setSilent(true).build()
        if (Build.VERSION.SDK_INT >= 29) {
            service.startForeground(NOTIFICATION_ID, notification, CollectorServicePolicy.foregroundType(service))
        } else service.startForeground(NOTIFICATION_ID, notification)
    }
    private companion object {
        const val CHANNEL = "activity_collection"
        const val NOTIFICATION_ID = 8
    }
}
