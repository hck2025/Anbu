package com.kghc4232.anbu.data.settings

import com.kghc4232.anbu.logic.Params

sealed interface ValidationResult<out T> {
    data class Success<T>(val value: T) : ValidationResult<T>
    data class Failure(val reason: SettingsValidationError) : ValidationResult<Nothing>
}

enum class SettingsValidationError {
    INVALID_GUARDIANS, DUPLICATE_GUARDIAN, INVALID_WAIT_MINUTES, INVALID_BASE_THRESHOLD, INVALID_PHONE_LENGTH, INVALID_SLEEP_MINUTE
}

fun validateWaitMinutes(value: Int): ValidationResult<Int> =
    if (value in Params.WAIT_OPTIONS_MIN) ValidationResult.Success(value)
    else ValidationResult.Failure(SettingsValidationError.INVALID_WAIT_MINUTES)

fun validateBaseThresholdMinutes(value: Int): ValidationResult<Int> =
    if (value in setOf(180, 360, 540, 720)) ValidationResult.Success(value)
    else ValidationResult.Failure(SettingsValidationError.INVALID_BASE_THRESHOLD)

fun normalizePhoneNumber(value: String): String = value.filter { it in '0'..'9' }

fun validateGuardianPhone(value: String): ValidationResult<String> {
    val normalized = normalizePhoneNumber(value)
    return if (normalized.length in 10..11) ValidationResult.Success(normalized)
    else ValidationResult.Failure(SettingsValidationError.INVALID_PHONE_LENGTH)
}

fun validateSleepMinute(value: Int): ValidationResult<Int> =
    if (value in 0..1439) ValidationResult.Success(value)
    else ValidationResult.Failure(SettingsValidationError.INVALID_SLEEP_MINUTE)
