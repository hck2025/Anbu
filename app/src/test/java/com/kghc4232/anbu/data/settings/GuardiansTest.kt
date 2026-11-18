package com.kghc4232.anbu.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GuardiansTest {
    @get:Rule val folder = TemporaryFolder()
    private fun guardian(i: Int) = Guardian("시험$i", "0100000000$i")
    @Test fun requiredFirstAndMaximumThree() {
        assertTrue(validateGuardians(emptyList()) is ValidationResult.Failure)
        assertTrue(validateGuardians(listOf(Guardian(), guardian(1))) is ValidationResult.Failure)
        assertTrue(validateGuardians(List(4) { guardian(it) }) is ValidationResult.Failure)
        assertTrue(validateGuardians(List(3) { guardian(it) }) is ValidationResult.Success)
    }
    @Test fun normalizeDuplicatesAndInvalidNumbers() {
        assertTrue(validateGuardians(listOf(guardian(1), Guardian("다른", "010-0000-0001"))) is ValidationResult.Failure)
        assertTrue(validateGuardians(listOf(Guardian("시험", "123"))) is ValidationResult.Failure)
        assertEquals("01000000001", (validateGuardians(listOf(Guardian("시험", "010-0000-0001"))) as ValidationResult.Success).value.single().phone)
    }
    @Test fun deletionCompactsAndOptionalBlanksDisappear() {
        assertEquals(listOf(guardian(0), guardian(2)), removeGuardian(List(3) { guardian(it) }, 1))
        assertEquals(listOf(guardian(1)), removeGuardian(listOf(guardian(0), guardian(1)), 0))
        assertEquals(listOf(guardian(1)), (validateGuardians(listOf(guardian(1), Guardian())) as ValidationResult.Success).value)
        assertEquals(listOf(Guardian()), removeGuardian(listOf(guardian(1)), 0))
    }
    @Test fun legacyFirstValuesArePreservedAndAtomicWritesClearDeletedSlots() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { File(folder.root, "guardians.preferences_pb") })
        store.edit { it[stringPreferencesKey("guardianName")] = guardian(0).name; it[stringPreferencesKey("guardianPhone")] = guardian(0).phone }
        val repo = SettingsRepository(store)
        assertEquals(listOf(guardian(0)), repo.settings.first().guardians)
        repo.setGuardians(List(3) { guardian(it) })
        assertEquals(List(3) { guardian(it) }, repo.settings.first().guardians)
        repo.setGuardians(removeGuardian(repo.settings.first().guardians, 1))
        assertEquals(listOf(guardian(0), guardian(2)), repo.settings.first().guardians)
        assertEquals("", repo.settings.first().guardianPhone3)
        assertTrue(repo.setGuardians(listOf(Guardian())) is ValidationResult.Failure)
        assertEquals(2, repo.settings.first().guardians.size)
    }
}
