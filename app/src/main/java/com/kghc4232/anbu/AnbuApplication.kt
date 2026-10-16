package com.kghc4232.anbu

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AnbuApplication : Application() {
    val container by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val clock: Clock = object : Clock { override fun nowMillis() = System.currentTimeMillis() }
    val settings = SettingsRepository.from(context)
    val database = AppDatabase.getInstance(context)
    val collectorStore = RoomCollectorStore(database, settings)
    val monitoringMutex = Mutex()
    val alive = ServiceAliveTracker()
    val recoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val recoveryStore = RoomRecoveryStore(database, settings)
    var collectorHeartbeat: (suspend (Boolean) -> Unit)? = null
    val recovery = RecoveryCoordinator(recoveryStore, AndroidRecoveryStepReader(context), QuietRecoveryNotice(context),
        clock, { clock.nowMillis() - SystemClock.elapsedRealtime() }, alive, monitoringMutex,
        { recovered -> collectorHeartbeat?.invoke(recovered) })
    private val mutableCollectorState = MutableStateFlow(CollectorState())
    val collectorState = mutableCollectorState.asStateFlow()
    fun publish(state: CollectorState) { mutableCollectorState.value = state }
}
