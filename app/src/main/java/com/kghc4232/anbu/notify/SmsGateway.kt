package com.kghc4232.anbu.notify

import com.kghc4232.anbu.data.settings.Guardian
import com.kghc4232.anbu.data.settings.maskedPhone

/** PERMISSION_DENIED also covers terminal platform capability blocks; it never schedules a retry. */
enum class SmsOutcome { SUCCESS, FAILED, PERMISSION_DENIED, REQUESTED, DRY_RUN, COMPOSE_NOTIFIED }
interface SmsGateway { suspend fun send(recipient: Guardian, message: String): SmsOutcome }
/** Records only; no platform messaging, logging, or network path. Debug default in every variant. */
class DryRunSmsGateway : SmsGateway {
    override suspend fun send(recipient: Guardian, message: String) = SmsOutcome.DRY_RUN
    fun recipients(guardians: List<Guardian>): List<String> = guardians.mapIndexed { i, g -> "${i + 1}: ${maskedPhone(g.phone)}" }
}
