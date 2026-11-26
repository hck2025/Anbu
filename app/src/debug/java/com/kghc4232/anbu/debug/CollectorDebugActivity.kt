package com.kghc4232.anbu.debug

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import com.kghc4232.anbu.ui.theme.enableAnbuEdgeToEdge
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
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.collector.CollectorService
import com.kghc4232.anbu.recovery.resumeDesiredMonitoring
import com.kghc4232.anbu.recovery.RecoveryWorkScheduler
import com.kghc4232.anbu.logic.Params
import com.kghc4232.anbu.data.settings.SettingsSnapshot
import com.kghc4232.anbu.ui.theme.AnbuTheme
import com.kghc4232.anbu.ui.theme.Spacing
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Debug source set only: no component or scenario UI is packaged in release. */
class CollectorDebugActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        resumeDesiredMonitoring()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableAnbuEdgeToEdge()
        val container = (application as AnbuApplication).container
        setContent {
            AnbuTheme {
                val state by container.collectorState.collectAsState()
                val scope = rememberCoroutineScope()
                var ladderStatus by remember { mutableStateOf("") }
                var count by remember { mutableIntStateOf(-1) }
                var persistedAt by remember { mutableLongStateOf(0) }
                var requestFailed by remember { mutableStateOf(false) }
                var saved by remember { mutableStateOf(SettingsSnapshot()) }
                var gapCount by remember { mutableIntStateOf(0) }
                var latestReason by remember { mutableIntStateOf(-1) }
                var export by remember { mutableStateOf("") }
                val exportName = stringResource(R.string.recovery_export_filename)
                val exportDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                    if (uri != null) scope.launch {
                        try { withContext(Dispatchers.IO) {
                            requireNotNull(contentResolver.openOutputStream(uri)).use { it.write(export.toByteArray(Charsets.UTF_8)) }
                        } } catch (_: Exception) { requestFailed = true }
                    }
                }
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
                        val composeEnabled by container.debugComposeEnabled.collectAsState()
                        Text(stringResource(R.string.variant_debug_metadata, BuildConfig.VARIANT, BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE), style = MaterialTheme.typography.bodyMedium)
                        com.kghc4232.anbu.ui.components.AnbuSwitchRow(
                            title = stringResource(R.string.variant_debug_compose), checked = composeEnabled,
                            statusText = stringResource(if (composeEnabled) R.string.home_enabled else R.string.home_disabled),
                            onCheckedChange = { container.debugComposeEnabled.value = it })
                        val guardianSettings by container.settings.settings.collectAsState(initial = SettingsSnapshot())
                        Text(stringResource(R.string.guardian_debug_recipients,
                            com.kghc4232.anbu.notify.DryRunSmsGateway().recipients(guardianSettings.guardians).joinToString()),
                            style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.movement_debug, state.motionWindows, state.significantMotions, state.stepIncreases,
                            com.kghc4232.anbu.logic.MovementPolicy.SAMPLE_HZ,
                            com.kghc4232.anbu.logic.MovementPolicy.WINDOW_MS / 1000,
                            com.kghc4232.anbu.logic.MovementPolicy.INTERVAL_MS / 1000), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.ladder_debug_status, ladderStatus), style = MaterialTheme.typography.bodyMedium)
                        com.kghc4232.anbu.ui.components.ExactAlarmGuidance()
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
                        Text(stringResource(R.string.recovery_heartbeat, timeLabel(saved.lastHeartbeatTs)), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.recovery_worker_run, timeLabel(saved.lastSafetyNetRunTs)), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.recovery_alive_since, timeLabel(container.alive.aliveSince)), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.recovery_gap_count, gapCount, latestReason), style = MaterialTheme.typography.bodyMedium)
                        if (state.failed || requestFailed) Text(stringResource(R.string.collector_failed),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        DebugAction(R.string.collector_start, !state.running) {
                            requestFailed = false
                            val requested = buildList {
                                // D-22: do not request optional step permission on service start.
                                if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (requested.isEmpty()) command() else permissions.launch(requested.toTypedArray())
                        }
                        DebugAction(R.string.collector_stop, state.running) { command(CollectorService.ACTION_STOP) }
                        DebugAction(R.string.movement_debug_inject, state.running) { command(CollectorService.ACTION_TEST_WINDOW) }
                        DebugAction(R.string.collector_simulate, state.running) { command(CollectorService.ACTION_TEST_ACTIVITY) }
                        DebugAction(R.string.collector_flush, state.running) { command(CollectorService.ACTION_FLUSH) }
                        DebugAction(R.string.collector_refresh, true) {
                            scope.launch {
                                try {
                                    count = container.collectorStore.rawEventCount()
                                    persistedAt = container.settings.settings.first().lastActivityTs
                                    saved = container.settings.settings.first()
                                    val report = JSONObject(container.recoveryReport())
                                    ladderStatus = report.getJSONArray("alerts").toString() + report.getJSONArray("recipients").toString()
                                    val gaps = report.getJSONArray("monitoringGaps")
                                    gapCount = gaps.length()
                                    latestReason = if (gapCount > 0) gaps.getJSONObject(gapCount - 1).getInt("reason") else -1
                                } catch (_: Exception) { requestFailed = true }
                            }
                        }
                        DebugAction(R.string.ladder_debug_fixture, true) { scope.launch {
                            if (container.recoveryStore.snapshot().guardians.isEmpty()) container.settings.setGuardians(
                                (1..3).map { com.kghc4232.anbu.data.settings.Guardian(getString(R.string.ladder_debug_guardian, it), "0100000000$it") })
                        } }
                        DebugAction(R.string.ladder_debug_start, state.running) { scope.launch { container.ladder.check(scenario = true) } }
                        DebugAction(R.string.recovery_check_now, true) { RecoveryWorkScheduler.checkNow(this@CollectorDebugActivity) }
                        DebugAction(R.string.recovery_simulate_gap, !state.running) {
                            scope.launch {
                                container.monitoringMutex.withLock {
                                    val before = container.clock.nowMillis() - (Params.HEARTBEAT_TOLERANCE_MIN + 1) * 60_000L
                                    container.settings.setLastHeartbeatTs(before)
                                    container.settings.setMonitoringEnabled(true)
                                    RecoveryWorkScheduler.checkNow(this@CollectorDebugActivity)
                                }
                            }
                        }
                        DebugAction(R.string.recovery_export, true) {
                            scope.launch {
                                try { export = container.recoveryReport(); exportDocument.launch(exportName) }
                                catch (_: Exception) { requestFailed = true }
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
