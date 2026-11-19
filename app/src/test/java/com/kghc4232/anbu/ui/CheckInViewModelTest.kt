package com.kghc4232.anbu.ui

import com.kghc4232.anbu.data.db.AlertLog
import com.kghc4232.anbu.logic.Clock
import com.kghc4232.anbu.ui.screens.CheckInUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CheckInViewModelTest {
    @Test fun fakeClockAndPersistedTransitionsDriveCountdownAndResponse() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var now=1000L
            val rows=MutableStateFlow<AlertLog?>(null); val responses=mutableListOf<Long>()
            val model=CheckInViewModel(rows,object:Clock { override fun nowMillis()=now }) { responses+=it; true }
            runCurrent(); assertEquals(CheckInUiState.Absent,model.state.value)
            rows.value=AlertLog(id=7,triggeredAt=1000,gapMin=180,thresholdMin=180,thresholdSource=0,signalLevel=0,
                plannedSoundAt=91_000,plannedSmsAt=181_000,stage=0)
            runCurrent(); assertEquals(CheckInUiState.Waiting(180,180),model.state.value)
            now=181_001; model.refreshTime()
            assertEquals(CheckInUiState.Waiting(0,180),model.state.value)
            model.respond(); runCurrent(); assertEquals(listOf(7L),responses)
            rows.value=rows.value!!.copy(resolvedAt=now,resolution=0); runCurrent()
            assertEquals(CheckInUiState.Confirmed,model.state.value)
            rows.value=rows.value!!.copy(stage=2,resolution=2); runCurrent()
            assertEquals(CheckInUiState.TimedOut,model.state.value)
            rows.value=rows.value!!.copy(lateAckAt=now); runCurrent()
            assertEquals(CheckInUiState.Confirmed,model.state.value)
        } finally { Dispatchers.resetMain() }
    }
}
