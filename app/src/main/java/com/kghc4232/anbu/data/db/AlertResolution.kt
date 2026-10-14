package com.kghc4232.anbu.data.db

/** Storage codes from v2.1 §3-1; not a notification or SMS implementation. */
object AlertResolution {
    const val BUTTON = 0
    const val AUTO_PASSIVE = 1
    const val SMS_TIMEOUT = 2
    const val PAUSED_OR_DISABLED = 3
    const val NOTIFICATION_BLOCKED = 4
}
