package com.kghc4232.anbu.data.settings

const val GUARDIAN_MAX = 3
data class Guardian(val name: String = "", val phone: String = "")

fun validateGuardians(input: List<Guardian>): ValidationResult<List<Guardian>> {
    if (input.isEmpty() || input.size > GUARDIAN_MAX || input[0].name.isBlank() || input[0].phone.isBlank())
        return ValidationResult.Failure(SettingsValidationError.INVALID_GUARDIANS)
    val filled = input.filter { it.name.isNotBlank() || it.phone.isNotBlank() }
    val normalized = filled.map {
        val number = validateGuardianPhone(it.phone)
        if (it.name.isBlank() || number !is ValidationResult.Success)
            return ValidationResult.Failure(SettingsValidationError.INVALID_GUARDIANS)
        Guardian(it.name.trim(), number.value)
    }
    if (normalized.map { it.phone }.distinct().size != normalized.size)
        return ValidationResult.Failure(SettingsValidationError.DUPLICATE_GUARDIAN)
    return ValidationResult.Success(normalized)
}
fun removeGuardian(input: List<Guardian>, index: Int): List<Guardian> =
    input.filterIndexed { i, _ -> i != index }.ifEmpty { listOf(Guardian()) }
fun maskedPhone(phone: String): String = if (phone.length < 4) "****" else "***-****-" + phone.takeLast(4)
