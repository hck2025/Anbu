package com.kghc4232.anbu.notify

import com.kghc4232.anbu.data.settings.Guardian
import com.kghc4232.anbu.data.settings.maskedPhone

enum class SmsOutcome { SUCCESS, FAILED, PERMISSION_DENIED, REQUESTED, DRY_RUN }
interface SmsGateway { suspend fun send(recipient: Guardian, message: String): SmsOutcome }
/** No platform SMS API, logging, or network path. Available in every build until WP-12/D-06. */
class DryRunSmsGateway : SmsGateway {
    override suspend fun send(recipient: Guardian, message: String) = SmsOutcome.DRY_RUN
    fun recipients(guardians: List<Guardian>): List<String> = guardians.mapIndexed { i, g -> "${i + 1}: ${maskedPhone(g.phone)}" }
}
