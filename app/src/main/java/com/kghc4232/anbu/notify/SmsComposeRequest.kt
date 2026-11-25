package com.kghc4232.anbu.notify

import com.kghc4232.anbu.data.settings.ValidationResult
import com.kghc4232.anbu.data.settings.validateGuardianPhone

/** Platform independent input for both notification and visible-screen actions. */
data class SmsComposeRequest(val uri: String, val body: String)

fun smsComposeRequest(phone: String, body: String): SmsComposeRequest {
    val number = validateGuardianPhone(phone)
    require(number is ValidationResult.Success) { "Invalid recipient" }
    return SmsComposeRequest("smsto:${number.value}", body)
}
