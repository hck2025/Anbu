package com.kghc4232.anbu.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kghc4232.anbu.logic.SignalLevel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {
    @Test fun detectionSaveIsAtomicAndInvalidInputPreservesTheStoredSettings() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(temporaryFolder.root,"detection.preferences_pb") })
        val repository = SettingsRepository(store)
        assertTrue(repository.saveDetection(540,1320,480,5) is ValidationResult.Success)
        val saved = repository.settings.first()
        assertEquals(540,saved.baseThresholdMin); assertEquals(1320,saved.sleepStartMin)
        assertEquals(480,saved.sleepEndMin); assertEquals(5,saved.waitMinutes)
        assertTrue(repository.saveDetection(360,1200,420,4) is ValidationResult.Failure)
        assertEquals(saved,repository.settings.first())
    }
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test fun collectorFlushPreservesUserSettingsAndPersistsCompleteSnapshot() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(temporaryFolder.root, "collector.preferences_pb") })
        val repository = SettingsRepository(store)
        repository.setWaitMinutes(5)
        repository.setMonitoringEnabled(true)
        val before = repository.settings.first()
        repository.saveCollectorState(activity = 1_000L, raw = 12, boot = 500L, heartbeat = 2_000L)
        assertEquals(before.copy(lastActivityTs = 1_000L, lastStepRaw = 12,
            lastBootStamp = 500L, lastHeartbeatTs = 2_000L), repository.settings.first())
    }

    @Test fun defaultsMatchAllTwentyOneDocumentedKeys() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(temporaryFolder.root, "defaults.preferences_pb") })
        val defaults = SettingsRepository(store).settings.first()
        assertEquals(360, defaults.baseThresholdMin)
        assertEquals(1380, defaults.sleepStartMin)
        assertEquals(420, defaults.sleepEndMin)
        assertEquals(3, defaults.waitMinutes)
        assertEquals("", defaults.guardianName)
        assertEquals("", defaults.guardianPhone)
        assertEquals(0L, defaults.pausedUntilTs)
        assertEquals(false, defaults.monitoringEnabled)
        assertEquals(0L, defaults.lastActivityTs)
        assertEquals(-1, defaults.lastStepRaw)
        assertEquals(0L, defaults.lastBootStamp)
        assertEquals(false, defaults.onboardingCompleted)
        assertEquals(0L, defaults.lastHeartbeatTs)
        assertEquals(SignalLevel.FULL, defaults.signalLevel)
        assertEquals(true, defaults.lockSecure)
        assertEquals(AlarmMode.ALARM_CLOCK, defaults.alarmMode)
        assertEquals(0L, defaults.lastGapNoticeTs)
        assertEquals(0L, defaults.lastScheduledDeadlineTs)
        assertEquals(0L, defaults.lastSafetyNetRunTs)
        assertEquals("", defaults.testSmsCountDate)
        assertEquals(0, defaults.testSmsCountToday)
    }

    @Test fun allKeysPersistAcrossStoreRecreationAndEnumsAreStrings() = runTest {
        val file = File(temporaryFolder.root, "persist.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val store = PreferenceDataStoreFactory.create(scope = firstScope, produceFile = { file })
        try {
            val repo = SettingsRepository(store)
            repo.setBaseThresholdMin(540)
            repo.setSleepStartMin(1320)
            repo.setSleepEndMin(480)
            repo.setWaitMinutes(5)
            repo.setGuardianName("TestGuardian")
            repo.setGuardianPhone("010-1234-5678")
            repo.setPausedUntilTs(1000)
            repo.setMonitoringEnabled(true)
            repo.setLastActivityTs(2000)
            repo.setLastMovementTs(2500)
            repo.setLastStepRaw(42)
            repo.setLastBootStamp(3000)
            repo.setOnboardingCompleted(true)
            repo.setLastHeartbeatTs(4000)
            repo.setSignalLevel(SignalLevel.BASIC)
            repo.setLockSecure(false)
            repo.setAlarmMode(AlarmMode.EXACT_IDLE)
            repo.setLastGapNoticeTs(5000)
            repo.setLastScheduledDeadlineTs(6000)
            repo.setLastSafetyNetRunTs(7000)
            repo.setTestSmsCountDate("2026-10-14")
            repo.setTestSmsCountToday(2)
            val raw = store.data.first()
            assertEquals("BASIC", raw[stringPreferencesKey("signalLevel")])
            assertEquals("EXACT_IDLE", raw[stringPreferencesKey("alarmMode")])
            assertTrue(file.isFile)
        } finally {
            firstScope.coroutineContext[Job]!!.cancelAndJoin()
        }
        val reopened = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        val snapshot = SettingsRepository(reopened).settings.first()
        assertEquals(540, snapshot.baseThresholdMin)
        assertEquals(1320, snapshot.sleepStartMin)
        assertEquals(480, snapshot.sleepEndMin)
        assertEquals(5, snapshot.waitMinutes)
        assertEquals("TestGuardian", snapshot.guardianName)
        assertEquals("01012345678", snapshot.guardianPhone)
        assertEquals(1000L, snapshot.pausedUntilTs)
        assertEquals(true, snapshot.monitoringEnabled)
        assertEquals(2000L, snapshot.lastActivityTs)
        assertEquals(2500L, snapshot.lastMovementTs)
        assertEquals(42, snapshot.lastStepRaw)
        assertEquals(3000L, snapshot.lastBootStamp)
        assertEquals(true, snapshot.onboardingCompleted)
        assertEquals(4000L, snapshot.lastHeartbeatTs)
        assertEquals(SignalLevel.BASIC, snapshot.signalLevel)
        assertEquals(false, snapshot.lockSecure)
        assertEquals(AlarmMode.EXACT_IDLE, snapshot.alarmMode)
        assertEquals(5000L, snapshot.lastGapNoticeTs)
        assertEquals(6000L, snapshot.lastScheduledDeadlineTs)
        assertEquals(7000L, snapshot.lastSafetyNetRunTs)
        assertEquals("2026-10-14", snapshot.testSmsCountDate)
        assertEquals(2, snapshot.testSmsCountToday)
    }

    @Test fun ut14_invalidWritesReturnFailuresAndPreserveValues() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(temporaryFolder.root, "validation.preferences_pb") })
        val repo = SettingsRepository(store)
        assertEquals(ValidationResult.Success(10), repo.setWaitMinutes(10))
        assertEquals(ValidationResult.Success(540), repo.setBaseThresholdMin(540))
        assertEquals(ValidationResult.Success("01012345678"), repo.setGuardianPhone("010-1234-5678"))
        assertEquals(ValidationResult.Success(0), repo.setSleepStartMin(0))
        assertEquals(ValidationResult.Success(1439), repo.setSleepEndMin(1439))
        assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_WAIT_MINUTES), repo.setWaitMinutes(1))
        assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_BASE_THRESHOLD), repo.setBaseThresholdMin(240))
        assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_PHONE_LENGTH), repo.setGuardianPhone(""))
        assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_SLEEP_MINUTE), repo.setSleepStartMin(-1))
        assertEquals(ValidationResult.Failure(SettingsValidationError.INVALID_SLEEP_MINUTE), repo.setSleepEndMin(1440))
        assertEquals(10, repo.waitMinutes.first())
        assertEquals(540, repo.baseThresholdMin.first())
        assertEquals("01012345678", repo.guardianPhone.first())
        assertEquals(0, repo.sleepStartMin.first())
        assertEquals(1439, repo.sleepEndMin.first())
    }

    @Test fun unrecognizedStoredEnumsUseDocumentedDefaults() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(temporaryFolder.root, "enums.preferences_pb") })
        store.edit {
            it[stringPreferencesKey("signalLevel")] = "UNKNOWN"
            it[stringPreferencesKey("alarmMode")] = "UNKNOWN"
        }
        val repo = SettingsRepository(store)
        assertEquals(SignalLevel.FULL, repo.signalLevel.first())
        assertEquals(AlarmMode.ALARM_CLOCK, repo.alarmMode.first())
    }
}
