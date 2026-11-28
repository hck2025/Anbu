package com.kghc4232.anbu.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kghc4232.anbu.AppContainer
import com.kghc4232.anbu.data.db.AlertLog
import com.kghc4232.anbu.data.settings.SettingsSnapshot
import com.kghc4232.anbu.collector.CollectorState
import com.kghc4232.anbu.logic.*
import com.kghc4232.anbu.ui.screens.CheckInUiState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.ZoneId

class CheckInViewModel(alerts: Flow<AlertLog?>, private val clock: Clock,
    private val confirm: suspend (Long) -> Boolean) : ViewModel() {
    private var current: AlertLog? = null
    private val mutable = MutableStateFlow<CheckInUiState>(CheckInUiState.Absent)
    val state = mutable.asStateFlow()
    init { viewModelScope.launch { alerts.collect { current = it; refreshTime() } } }
    fun refreshTime() {
        val a = current
        mutable.value = when (checkInPhase(a != null, a?.stage ?: 0, a?.resolvedAt != null, a?.lateAckAt != null)) {
            CheckInPhase.ABSENT -> CheckInUiState.Absent
            CheckInPhase.CONFIRMED -> CheckInUiState.Confirmed
            CheckInPhase.TIMED_OUT -> CheckInUiState.TimedOut
            CheckInPhase.WAITING -> CheckInUiState.Waiting(remainingSeconds(a!!.plannedSmsAt, clock.nowMillis()),
                ((a.plannedSmsAt - a.triggeredAt) / 1000L).coerceIn(1, Int.MAX_VALUE.toLong()).toInt())
        }
    }
    fun respond() { current?.let { a -> viewModelScope.launch { confirm(a.id) } } }
}

data class HomeSnapshot(val settings: SettingsSnapshot = SettingsSnapshot(), val live: CollectorState = CollectorState(),
    val movementUnits: Int = 0, val openAlert: AlertLog? = null)

class HomeViewModel(container: AppContainer) : ViewModel() {
    private val clock = container.clock
    private val currentDay = MutableStateFlow(dayKey(clock.nowMillis(), ZoneId.systemDefault()))
    fun refreshTime() { currentDay.value = dayKey(clock.nowMillis(), ZoneId.systemDefault()) }
    val state = combine(container.settings.settings, container.collectorState,
        container.database.activityDao().observeSlots(), container.database.activityDao().observeOpenAlert(), currentDay) { saved, live, slots, open, _ ->
        val today = dayKey(container.clock.nowMillis(), ZoneId.systemDefault())
        HomeSnapshot(saved, live, displayedMovementUnits(slots.filter { it.dayKey == today }.sumOf { it.stepSum },
            today, live.movementDay, live.movementUnits, live.running), open)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeSnapshot())
}
