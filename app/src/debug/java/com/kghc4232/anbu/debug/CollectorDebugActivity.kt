package com.kghc4232.anbu.debug

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.R
import com.kghc4232.anbu.collector.CollectorService
import com.kghc4232.anbu.ui.theme.AnbuTheme
import com.kghc4232.anbu.ui.theme.Spacing
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Debug source set only: no component or scenario UI is packaged in release. */
class CollectorDebugActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AnbuApplication).container
        setContent {
            AnbuTheme {
                val state by container.collectorState.collectAsState()
                val scope = rememberCoroutineScope()
                var count by remember { mutableIntStateOf(-1) }
                var persistedAt by remember { mutableLongStateOf(0) }
                var requestFailed by remember { mutableStateOf(false) }
                fun command(action: String? = null) {
                    try {
                        val intent = Intent(this, CollectorService::class.java).setAction(action)
                        if (action == null) ContextCompat.startForegroundService(this, intent) else startService(intent)
                    } catch (_: IllegalStateException) { requestFailed = true }
                      catch (_: SecurityException) { requestFailed = true }
                }
                val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                    command()
                }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.safeDrawingPadding().padding(Spacing.screenMargin).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(stringResource(R.string.collector_debug_title), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.collector_debug_safety), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(if (state.running) R.string.collector_running else R.string.collector_stopped),
                            style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.collector_level, state.level.name), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.collector_last_signal, state.lastSignal?.name ?: stringResource(R.string.collector_none)),
                            style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.collector_last_activity, timeLabel(state.lastActivity)), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.collector_threshold, state.thresholdMinutes), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.collector_deadline_preview, timeLabel(state.deadline)), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.collector_buffered, state.bufferedEvents), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.collector_database_count, count), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.collector_saved_activity, timeLabel(persistedAt)), style = MaterialTheme.typography.bodyMedium)
                        if (state.failed || requestFailed) Text(stringResource(R.string.collector_failed),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        DebugAction(R.string.collector_start, !state.running) {
                            requestFailed = false
                            val requested = buildList {
                                if (Build.VERSION.SDK_INT >= 29) add(Manifest.permission.ACTIVITY_RECOGNITION)
                                if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (requested.isEmpty()) command() else permissions.launch(requested.toTypedArray())
                        }
                        DebugAction(R.string.collector_stop, state.running) { command(CollectorService.ACTION_STOP) }
                        DebugAction(R.string.collector_simulate, state.running) { command(CollectorService.ACTION_TEST_ACTIVITY) }
                        DebugAction(R.string.collector_flush, state.running) { command(CollectorService.ACTION_FLUSH) }
                        DebugAction(R.string.collector_refresh, true) {
                            scope.launch {
                                try {
                                    count = container.collectorStore.rawEventCount()
                                    persistedAt = container.settings.settings.first().lastActivityTs
                                } catch (_: Exception) { requestFailed = true }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun timeLabel(at: Long): String = if (at <= 0) stringResource(R.string.collector_none)
    else DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(at))

@Composable
private fun DebugAction(label: Int, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = Spacing.button), enabled = enabled) {
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
    }
}
