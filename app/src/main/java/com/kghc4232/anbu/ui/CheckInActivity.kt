package com.kghc4232.anbu.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.AppContainer
import com.kghc4232.anbu.logic.isConfirmationAction
import com.kghc4232.anbu.ui.screens.CheckInScreen
import com.kghc4232.anbu.ui.theme.AnbuTheme
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Non-exported. The system launches the creator's immutable notification PendingIntent directly. */
class CheckInActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AnbuApplication).container
        val id = intent.getLongExtra("alertId", 0)
        if (isConfirmationAction(intent.action, id)) lifecycleScope.launch { container.responses.button(id) }
        setContent { AnbuTheme { CheckInRoute(container, id) { finish() } } }
    }
}

@Composable
fun CheckInRoute(container: AppContainer, id: Long, onClose: () -> Unit) {
    val model: CheckInViewModel = viewModel(key = "checkin-$id", factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CheckInViewModel(
            container.database.activityDao().observeAlert(id), container.clock, container.responses::button) as T
    })
    val state by model.state.collectAsState()
    val owner = LocalLifecycleOwner.current
    val counting = (state as? com.kghc4232.anbu.ui.screens.CheckInUiState.Waiting)?.remainingSeconds?.let { it > 0 } == true
    LaunchedEffect(model, owner, counting) {
        if (!counting) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Visible countdown rendering only. AlarmManager owns all transitions; no polling timer or delay.
            while (isActive) withFrameNanos { model.refreshTime() }
        }
    }
    CheckInScreen(state, model::respond, onClose)
}
