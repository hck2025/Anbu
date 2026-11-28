package com.kghc4232.anbu

import com.kghc4232.anbu.notify.*
import java.time.ZoneId
import android.app.Application
import android.content.Context
import com.kghc4232.anbu.collector.*
import com.kghc4232.anbu.data.db.AppDatabase
import com.kghc4232.anbu.data.settings.SettingsRepository
import com.kghc4232.anbu.logic.Clock
import com.kghc4232.anbu.recovery.*
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect

class AnbuApplication : Application() {
    val container by lazy { AppContainer(this) }
    override fun onCreate() {
        super.onCreate()
        container.recoveryScope.launch {
            try {
                RecoveryWorkScheduler.ensureWeekly(this@AnbuApplication)
                container.activityLogs.weeklyMaintenance()
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { /* Retry on service start and scheduled maintenance. */ }
        }
    }
}

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val clock: Clock = object : Clock { override fun nowMillis() = System.currentTimeMillis() }
    val settings = SettingsRepository.from(context)
    val database = AppDatabase.getInstance(context)
    val activityLogs = com.kghc4232.anbu.data.ActivityLogRepository(database, clock)
    val collectorStore = RoomCollectorStore(database, settings, activityLogs) { alertAt, at -> responses.passiveWithinCollectorLock(alertAt, at) }
    val monitoringMutex = Mutex()
    val alive = ServiceAliveTracker()
    val recoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val recoveryStore = RoomRecoveryStore(database, settings)
    var collectorHeartbeat: (suspend (Boolean) -> Unit)? = null
    var collectorConfirmation: (suspend (Long) -> Unit)? = null
    var collectorSettingsChanged: (suspend () -> Unit)? = null
    val responses: AlertResponses by lazy { AlertResponses(RoomResponseStore(database, settings) { ZoneId.systemDefault() },
        alarms, AndroidLadderNotifications(context), clock, monitoringMutex,
        { at -> collectorConfirmation?.invoke(at) }, { recoveryScope.launch { ladder.check(forceReschedule = true) } }) }
    val recovery = RecoveryCoordinator(recoveryStore, AndroidRecoveryStepReader(context), QuietRecoveryNotice(context),
        clock, { clock.nowMillis() - SystemClock.elapsedRealtime() }, alive, monitoringMutex,
        { recovered -> collectorHeartbeat?.invoke(recovered) })
    val debugComposeEnabled = MutableStateFlow(false)
    val smsGateway: SmsGateway = SmsGatewayFactory.create(appContext) { debugComposeEnabled.value }
    val alarms: AndroidLadderAlarms by lazy { AndroidLadderAlarms(context) { at, activity ->
        recoveryScope.launch { if (at == alarms.previewAt) ladder.scheduleFromActivity(at, activity) }
    } }
    val ladder: LadderCoordinator by lazy { LadderCoordinator(RoomLadderStore(database, settings), alarms,
        AndroidLadderNotifications(context), smsGateway, clock, { ZoneId.systemDefault() }, monitoringMutex,
        { context.getString(R.string.sms_alert_body) }, BuildConfig.DEBUG) }
    init {
        // Event driven settings changes only; startup recovery remains the service/visible/worker responsibility.
        recoveryScope.launch {
            var previous: com.kghc4232.anbu.data.settings.SettingsSnapshot? = null
            settings.settings.collect { next ->
                val old = previous
                previous = next
                if (old != null && (old.baseThresholdMin != next.baseThresholdMin ||
                    old.sleepStartMin != next.sleepStartMin || old.sleepEndMin != next.sleepEndMin ||
                    old.pausedUntilTs != next.pausedUntilTs || old.alarmMode != next.alarmMode ||
                    (old.monitoringEnabled && !next.monitoringEnabled))) {
                    try {
                        monitoringMutex.withLock { collectorSettingsChanged?.invoke() }
                        ladder.check(forceReschedule = true)
                    }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { /* Persisted state is reconciled by the safety-net worker. */ }
                }
            }
        }
    }
    private val mutableCollectorState = MutableStateFlow(CollectorState())
    val collectorState = mutableCollectorState.asStateFlow()
    fun publish(state: CollectorState) { mutableCollectorState.value = state }
}
