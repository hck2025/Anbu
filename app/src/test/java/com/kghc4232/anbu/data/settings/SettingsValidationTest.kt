package com.kghc4232.anbu.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsValidationTest {
    @Test fun ut14_waitAcceptsOnlyApprovedOptions() {
        for (minutes in listOf(3, 5, 10)) assertEquals(ValidationResult.Success(minutes), validateWaitMinutes(minutes))
        for (minutes in listOf(-1, 0, 1, 2, 4, 6, 9, 11)) {
            assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_WAIT_MINUTES), validateWaitMinutes(minutes))
        }
    }

    @Test fun ut14_thresholdAcceptsOnlyThreeSixNineTwelveHours() {
        for (minutes in listOf(180, 360, 540, 720)) assertEquals(ValidationResult.Success(minutes), validateBaseThresholdMinutes(minutes))
        for (minutes in listOf(0, 179, 181, 240, 359, 361, 539, 541, 719, 721)) {
            assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_BASE_THRESHOLD), validateBaseThresholdMinutes(minutes))
        }
    }

    @Test fun ut14_phoneNormalizationRetainsAsciiDigitsOnly() {
        assertEquals("01012345678", normalizePhoneNumber(" 010-1234-5678 "))
        assertEquals("0212345678", normalizePhoneNumber("(02) 1234 5678"))
        assertEquals("", normalizePhoneNumber("letters-１２３"))
    }

    @Test fun ut14_phoneLengthTenAndElevenAreValid() {
        assertEquals(ValidationResult.Success("0212345678"), validateGuardianPhone("02-1234-5678"))
        assertEquals(ValidationResult.Success("01012345678"), validateGuardianPhone("010-1234-5678"))
    }

    @Test fun ut14_phoneRejectsEmptyShortAndLongWithResult() {
        for (value in listOf("", "letters", "123456789", "123456789012")) {
            assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_PHONE_LENGTH), validateGuardianPhone(value))
        }
    }

    @Test fun ut14_sleepMinuteBoundsIncludeMidnightAndLastMinute() {
        assertEquals(ValidationResult.Success(0), validateSleepMinute(0))
        assertEquals(ValidationResult.Success(1439), validateSleepMinute(1439))
        assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_SLEEP_MINUTE), validateSleepMinute(-1))
        assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_SLEEP_MINUTE), validateSleepMinute(1440))
    }
}
