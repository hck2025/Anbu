package com.kghc4232.anbu.notify.autosms

import android.content.Context
import java.util.UUID

/** Local callback metadata only; phone numbers and message bodies stay out of this ledger. */
internal class SentLedger(context: Context) {
    private val prefs = context.getSharedPreferences("auto_sms_callbacks", Context.MODE_PRIVATE)
    data class Entry(val key: SentAttempt, val parts: SentParts)

    fun register(key: SentAttempt, partCount: Int): String {
        val token = UUID.randomUUID().toString()
        check(prefs.edit().putString("key.$token", "${key.alertId},${key.ordinal},${key.attempt}")
            .putString("parts.$token", "0".repeat(partCount)).commit())
        return token
    }
    fun read(token: String): Entry? {
        val values = prefs.getString("key.$token", null)?.split(',') ?: return null
        val parts = prefs.getString("parts.$token", null) ?: return null
        return runCatching { Entry(SentAttempt(values[0].toLong(), values[1].toInt(), values[2].toInt()),
            SentParts(parts.map { it.digitToInt() })) }.getOrNull()
    }
    fun record(token: String, parts: SentParts) {
        check(prefs.edit().putString("parts.$token", parts.results.joinToString("")).commit())
    }
    fun remove(token: String) {
        check(prefs.edit().remove("key.$token").remove("parts.$token").commit())
    }
}
