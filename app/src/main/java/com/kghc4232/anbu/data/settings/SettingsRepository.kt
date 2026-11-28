package com.kghc4232.anbu.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kghc4232.anbu.logic.SignalLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.anbuSettingsDataStore by preferencesDataStore(name = "anbu_settings")

private object Keys {
    val baseThresholdMin = intPreferencesKey("baseThresholdMin")
    val sleepStartMin = intPreferencesKey("sleepStartMin")
    val sleepEndMin = intPreferencesKey("sleepEndMin")
    val waitMinutes = intPreferencesKey("waitMinutes")
    val guardianName = stringPreferencesKey("guardianName")
    val guardianPhone = stringPreferencesKey("guardianPhone")
    val guardianName2 = stringPreferencesKey("guardianName2")
    val guardianPhone2 = stringPreferencesKey("guardianPhone2")
    val guardianName3 = stringPreferencesKey("guardianName3")
    val guardianPhone3 = stringPreferencesKey("guardianPhone3")
    val pausedUntilTs = longPreferencesKey("pausedUntilTs")
    val monitoringEnabled = booleanPreferencesKey("monitoringEnabled")
    val lastActivityTs = longPreferencesKey("lastActivityTs")
    val lastMovementTs = longPreferencesKey("lastMovementTs")
    val lastStepRaw = intPreferencesKey("lastStepRaw")
    val lastBootStamp = longPreferencesKey("lastBootStamp")
    val onboardingCompleted = booleanPreferencesKey("onboardingCompleted")
    val lastHeartbeatTs = longPreferencesKey("lastHeartbeatTs")
    val signalLevel = stringPreferencesKey("signalLevel")
    val lockSecure = booleanPreferencesKey("lockSecure")
    val alarmMode = stringPreferencesKey("alarmMode")
    val lastGapNoticeTs = longPreferencesKey("lastGapNoticeTs")
    val lastScheduledDeadlineTs = longPreferencesKey("lastScheduledDeadlineTs")
    val lastSafetyNetRunTs = longPreferencesKey("lastSafetyNetRunTs")
    val testSmsCountDate = stringPreferencesKey("testSmsCountDate")
    val testSmsCountToday = intPreferencesKey("testSmsCountToday")
}

class SettingsRepository(private val dataStore: DataStore<Preferences>) {
    suspend fun saveDetection(base: Int, sleepStart: Int, sleepEnd: Int, wait: Int): ValidationResult<Unit> {
        val invalid = listOf(validateBaseThresholdMinutes(base), validateSleepMinute(sleepStart),
            validateSleepMinute(sleepEnd), validateWaitMinutes(wait)).filterIsInstance<ValidationResult.Failure>().firstOrNull()
        if (invalid != null) return invalid
        dataStore.edit {
            it[Keys.baseThresholdMin] = base; it[Keys.sleepStartMin] = sleepStart
            it[Keys.sleepEndMin] = sleepEnd; it[Keys.waitMinutes] = wait
        }
        return ValidationResult.Success(Unit)
    }
    suspend fun setGuardians(input: List<Guardian>): ValidationResult<List<Guardian>> {
        val result = validateGuardians(input)
        if (result is ValidationResult.Success) dataStore.edit { prefs ->
            val values = result.value + List(GUARDIAN_MAX - result.value.size) { Guardian() }
            prefs[Keys.guardianName] = values[0].name; prefs[Keys.guardianPhone] = values[0].phone
            prefs[Keys.guardianName2] = values[1].name; prefs[Keys.guardianPhone2] = values[1].phone
            prefs[Keys.guardianName3] = values[2].name; prefs[Keys.guardianPhone3] = values[2].phone
        }
        return result
    }
    suspend fun saveCollectorState(activity: Long, raw: Int, boot: Long, heartbeat: Long) {
        dataStore.edit {
            it[Keys.lastActivityTs] = activity
            it[Keys.lastStepRaw] = raw
            it[Keys.lastBootStamp] = boot
            it[Keys.lastHeartbeatTs] = heartbeat
        }
    }
    val settings: Flow<SettingsSnapshot> = dataStore.data.map { preferences ->
        SettingsSnapshot(
            baseThresholdMin = preferences[Keys.baseThresholdMin] ?: 360,
            sleepStartMin = preferences[Keys.sleepStartMin] ?: 1380,
            sleepEndMin = preferences[Keys.sleepEndMin] ?: 420,
            waitMinutes = preferences[Keys.waitMinutes] ?: 3,
            guardianName = preferences[Keys.guardianName] ?: "",
            guardianPhone = preferences[Keys.guardianPhone] ?: "",
            guardianName2 = preferences[Keys.guardianName2] ?: "",
            guardianPhone2 = preferences[Keys.guardianPhone2] ?: "",
            guardianName3 = preferences[Keys.guardianName3] ?: "",
            guardianPhone3 = preferences[Keys.guardianPhone3] ?: "",
            pausedUntilTs = preferences[Keys.pausedUntilTs] ?: 0L,
            monitoringEnabled = preferences[Keys.monitoringEnabled] ?: false,
            lastActivityTs = preferences[Keys.lastActivityTs] ?: 0L,
            lastMovementTs = preferences[Keys.lastMovementTs] ?: 0L,
            lastStepRaw = preferences[Keys.lastStepRaw] ?: -1,
            lastBootStamp = preferences[Keys.lastBootStamp] ?: 0L,
            onboardingCompleted = preferences[Keys.onboardingCompleted] ?: false,
            lastHeartbeatTs = preferences[Keys.lastHeartbeatTs] ?: 0L,
            signalLevel = SignalLevel.entries.firstOrNull { it.name == preferences[Keys.signalLevel] } ?: SignalLevel.FULL,
            lockSecure = preferences[Keys.lockSecure] ?: true,
            alarmMode = AlarmMode.entries.firstOrNull { it.name == preferences[Keys.alarmMode] } ?: AlarmMode.ALARM_CLOCK,
            lastGapNoticeTs = preferences[Keys.lastGapNoticeTs] ?: 0L,
            lastScheduledDeadlineTs = preferences[Keys.lastScheduledDeadlineTs] ?: 0L,
            lastSafetyNetRunTs = preferences[Keys.lastSafetyNetRunTs] ?: 0L,
            testSmsCountDate = preferences[Keys.testSmsCountDate] ?: "",
            testSmsCountToday = preferences[Keys.testSmsCountToday] ?: 0
        )
    }.distinctUntilChanged()

    val baseThresholdMin: Flow<Int> = settings.map { it.baseThresholdMin }.distinctUntilChanged()
    val sleepStartMin: Flow<Int> = settings.map { it.sleepStartMin }.distinctUntilChanged()
    val sleepEndMin: Flow<Int> = settings.map { it.sleepEndMin }.distinctUntilChanged()
    val waitMinutes: Flow<Int> = settings.map { it.waitMinutes }.distinctUntilChanged()
    val guardianName: Flow<String> = settings.map { it.guardianName }.distinctUntilChanged()
    val guardianPhone: Flow<String> = settings.map { it.guardianPhone }.distinctUntilChanged()
    val pausedUntilTs: Flow<Long> = settings.map { it.pausedUntilTs }.distinctUntilChanged()
    val monitoringEnabled: Flow<Boolean> = settings.map { it.monitoringEnabled }.distinctUntilChanged()
    val lastActivityTs: Flow<Long> = settings.map { it.lastActivityTs }.distinctUntilChanged()
    suspend fun setLastMovementTs(at: Long) { dataStore.edit { it[Keys.lastMovementTs] = at } }
    val lastStepRaw: Flow<Int> = settings.map { it.lastStepRaw }.distinctUntilChanged()
    val lastBootStamp: Flow<Long> = settings.map { it.lastBootStamp }.distinctUntilChanged()
    val onboardingCompleted: Flow<Boolean> = settings.map { it.onboardingCompleted }.distinctUntilChanged()
    val lastHeartbeatTs: Flow<Long> = settings.map { it.lastHeartbeatTs }.distinctUntilChanged()
    val signalLevel: Flow<SignalLevel> = settings.map { it.signalLevel }.distinctUntilChanged()
    val lockSecure: Flow<Boolean> = settings.map { it.lockSecure }.distinctUntilChanged()
    val alarmMode: Flow<AlarmMode> = settings.map { it.alarmMode }.distinctUntilChanged()
    val lastGapNoticeTs: Flow<Long> = settings.map { it.lastGapNoticeTs }.distinctUntilChanged()
    val lastScheduledDeadlineTs: Flow<Long> = settings.map { it.lastScheduledDeadlineTs }.distinctUntilChanged()
    val lastSafetyNetRunTs: Flow<Long> = settings.map { it.lastSafetyNetRunTs }.distinctUntilChanged()
    val testSmsCountDate: Flow<String> = settings.map { it.testSmsCountDate }.distinctUntilChanged()
    val testSmsCountToday: Flow<Int> = settings.map { it.testSmsCountToday }.distinctUntilChanged()

    suspend fun setBaseThresholdMin(value: Int): ValidationResult<Int> {
        val result = validateBaseThresholdMinutes(value)
        if (result is ValidationResult.Success) dataStore.edit { it[Keys.baseThresholdMin] = result.value }
        return result
    }

    suspend fun setSleepStartMin(value: Int): ValidationResult<Int> {
        val result = validateSleepMinute(value)
        if (result is ValidationResult.Success) dataStore.edit { it[Keys.sleepStartMin] = result.value }
        return result
    }

    suspend fun setSleepEndMin(value: Int): ValidationResult<Int> {
        val result = validateSleepMinute(value)
        if (result is ValidationResult.Success) dataStore.edit { it[Keys.sleepEndMin] = result.value }
        return result
    }

    suspend fun setWaitMinutes(value: Int): ValidationResult<Int> {
        val result = validateWaitMinutes(value)
        if (result is ValidationResult.Success) dataStore.edit { it[Keys.waitMinutes] = result.value }
        return result
    }

    suspend fun setGuardianName(value: String) {
        dataStore.edit { it[Keys.guardianName] = value }
    }

    suspend fun setGuardianPhone(value: String): ValidationResult<String> {
        val result = validateGuardianPhone(value)
        if (result is ValidationResult.Success) dataStore.edit { it[Keys.guardianPhone] = result.value }
        return result
    }

    suspend fun setPausedUntilTs(value: Long) {
        dataStore.edit { it[Keys.pausedUntilTs] = value }
    }

    suspend fun setMonitoringEnabled(value: Boolean) {
        dataStore.edit { it[Keys.monitoringEnabled] = value }
    }

    suspend fun setLastActivityTs(value: Long) {
        dataStore.edit { it[Keys.lastActivityTs] = value }
    }

    suspend fun setLastStepRaw(value: Int) {
        dataStore.edit { it[Keys.lastStepRaw] = value }
    }

    suspend fun setLastBootStamp(value: Long) {
        dataStore.edit { it[Keys.lastBootStamp] = value }
    }

    suspend fun setOnboardingCompleted(value: Boolean) {
        dataStore.edit { it[Keys.onboardingCompleted] = value }
    }

    suspend fun setLastHeartbeatTs(value: Long) {
        dataStore.edit { it[Keys.lastHeartbeatTs] = value }
    }

    suspend fun setSignalLevel(value: SignalLevel) {
        dataStore.edit { it[Keys.signalLevel] = value.name }
    }

    suspend fun setLockSecure(value: Boolean) {
        dataStore.edit { it[Keys.lockSecure] = value }
    }

    suspend fun setAlarmMode(value: AlarmMode) {
        dataStore.edit { it[Keys.alarmMode] = value.name }
    }

    suspend fun setLastGapNoticeTs(value: Long) {
        dataStore.edit { it[Keys.lastGapNoticeTs] = value }
    }

    suspend fun setLastScheduledDeadlineTs(value: Long) {
        dataStore.edit { it[Keys.lastScheduledDeadlineTs] = value }
    }

    suspend fun setLastSafetyNetRunTs(value: Long) {
        dataStore.edit { it[Keys.lastSafetyNetRunTs] = value }
    }

    suspend fun setTestSmsCountDate(value: String) {
        dataStore.edit { it[Keys.testSmsCountDate] = value }
    }

    suspend fun setTestSmsCountToday(value: Int) {
        dataStore.edit { it[Keys.testSmsCountToday] = value }
    }

    companion object {
        fun from(context: Context): SettingsRepository = SettingsRepository(context.applicationContext.anbuSettingsDataStore)
    }
}
