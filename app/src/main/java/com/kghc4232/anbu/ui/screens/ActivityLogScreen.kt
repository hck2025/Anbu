package com.kghc4232.anbu.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.kghc4232.anbu.R
import com.kghc4232.anbu.data.db.ActivityEvent
import com.kghc4232.anbu.data.db.EventType
import com.kghc4232.anbu.logic.groupActivityByDate
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.AnbuButtonStyle
import com.kghc4232.anbu.ui.components.AnbuTopBar
import com.kghc4232.anbu.ui.theme.Spacing
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date

@Composable
fun ActivityLogScreen(events: List<ActivityEvent>, running: Boolean, heartbeat: Long,
    onRestart: () -> Unit, onClear: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val groups = remember(events, zone) { groupActivityByDate(events, zone) { it.ts } }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.screenMargin)) {
            AnbuTopBar(stringResource(R.string.activity_log_title), onBack)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                item(key = "status") {
                    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Icon(painterResource(if (running) R.drawable.ic_check_circle else R.drawable.ic_warning), null,
                                    Modifier.size(Spacing.statIcon), tint = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                Text(stringResource(if (running) R.string.activity_service_running else R.string.activity_service_stopped),
                                    style = MaterialTheme.typography.titleMedium)
                            }
                            Text(stringResource(R.string.activity_service_heartbeat,
                                if (heartbeat > 0) java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                                    java.text.DateFormat.SHORT).format(Date(heartbeat)) else context.getString(R.string.home_movement_none)),
                                style = MaterialTheme.typography.bodyLarge)
                            if (!running) AnbuButton(stringResource(R.string.activity_service_restart), onRestart)
                        }
                    }
                }
                item(key = "notice") { Text(stringResource(R.string.activity_log_retention), style = MaterialTheme.typography.bodyLarge) }
                item(key = "clear") {
                    AnbuButton(stringResource(R.string.activity_log_clear), { confirmClear = true }, style = AnbuButtonStyle.Outlined)
                }
                if (events.isEmpty()) item(key = "empty") {
                    Text(stringResource(R.string.activity_log_empty), style = MaterialTheme.typography.bodyLarge)
                }
                groups.forEach { (date, rows) ->
                    item(key = "day:$date") {
                        Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                            Modifier.padding(top = Spacing.md), style = MaterialTheme.typography.titleMedium)
                    }
                    items(rows, key = { it.id }) { event ->
                        val label = when (event.type) {
                            EventType.UNLOCK -> R.string.activity_log_unlock
                            EventType.SCREEN_USE -> R.string.activity_log_screen_use
                            EventType.CHARGE_ON -> R.string.activity_log_charge_on
                            EventType.CHARGE_OFF -> R.string.activity_log_charge_off
                            else -> R.string.activity_log_movement
                        }
                        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                            Row(Modifier.padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Text(android.text.format.DateFormat.getTimeFormat(context).format(Date(event.ts)),
                                    style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
        }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false },
        title = { Text(stringResource(R.string.activity_log_clear)) },
        text = { Text(stringResource(R.string.activity_log_clear_confirmation), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { TextButton({ confirmClear = false; onClear() }) { Text(stringResource(R.string.activity_log_clear_confirm)) } },
        dismissButton = { TextButton({ confirmClear = false }) { Text(stringResource(R.string.activity_log_clear_cancel)) } })
}
