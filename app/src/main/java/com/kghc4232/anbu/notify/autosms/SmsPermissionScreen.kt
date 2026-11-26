package com.kghc4232.anbu.notify.autosms

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room.InvalidationTracker
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.R
import com.kghc4232.anbu.data.db.AlertRecipient
import com.kghc4232.anbu.data.settings.maskedPhone
import com.kghc4232.anbu.notify.SmsOutcome
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.AnbuButtonStyle
import com.kghc4232.anbu.ui.components.AnbuTopBar
import com.kghc4232.anbu.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Both entry hooks use the same explanation-before-request path. */
@Composable
fun SmsPermissionScreen(onNext: () -> Unit, onBack: () -> Unit, settings: Boolean = false) {
    val context = LocalContext.current
    val app = (context.applicationContext as AnbuApplication).container
    var allowed by remember { mutableStateOf(hasSmsPermission(context)) }
    var explanation by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = hasSmsPermission(context)
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = hasSmsPermission(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val debugCompose by app.debugComposeEnabled.collectAsState()
    val route = if (BuildConfig.DEBUG && debugCompose) DeliveryRoute.COMPOSE
        else deliveryRoute(BuildConfig.DEBUG, allowed, hasTelephony(context))
    val records = remember(app, settings) {
        callbackFlow {
            val observer = object : InvalidationTracker.Observer("alert_log", "alert_recipient") {
                override fun onInvalidated(tables: Set<String>) { trySend(Unit) }
            }
            app.database.invalidationTracker.addObserver(observer)
            trySend(Unit)
            awaitClose { app.database.invalidationTracker.removeObserver(observer) }
        }.conflate().map {
            val id = app.database.query("SELECT id FROM alert_log ORDER BY triggeredAt DESC, id DESC LIMIT 1", emptyArray<Any?>()).use {
                if (it.moveToFirst()) it.getLong(0) else null
            }
            if (id == null) emptyList() else app.database.activityDao().recipients(id)
        }.flowOn(Dispatchers.IO)
    }.collectAsState(initial = emptyList<AlertRecipient>())
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(Spacing.screenMargin)
            .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            AnbuTopBar(stringResource(R.string.auto_permission_title), onBack)
            Text(stringResource(when (route) {
                DeliveryRoute.DRY_RUN -> R.string.auto_mode_dry
                DeliveryRoute.COMPOSE -> R.string.auto_mode_compose
                DeliveryRoute.AUTOMATIC -> R.string.auto_mode_automatic
            }), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.auto_permission_explanation), style = MaterialTheme.typography.bodyMedium)
            if (!allowed) AnbuButton(stringResource(R.string.auto_permission_request), { explanation = true })
            if (!hasTelephony(context)) Text(stringResource(R.string.auto_no_telephony), style = MaterialTheme.typography.bodyMedium)
            if (BuildConfig.DEBUG) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(stringResource(R.string.auto_debug_switch), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = false, onCheckedChange = null, enabled = false,
                        modifier = Modifier.sizeIn(minWidth = Spacing.touchTarget, minHeight = Spacing.touchTarget))
                }
                Text(stringResource(R.string.auto_debug_blocked), style = MaterialTheme.typography.bodyMedium)
            }
            if (settings) {
                Text(stringResource(R.string.auto_results_title), style = MaterialTheme.typography.titleLarge)
                if (records.value.isEmpty()) Text(stringResource(R.string.auto_results_empty), style = MaterialTheme.typography.bodyMedium)
                records.value.forEach { row ->
                    val label = when (row.result) {
                        SmsOutcome.SUCCESS.ordinal -> R.string.auto_result_success
                        SmsOutcome.FAILED.ordinal -> if (row.retryAt != null) R.string.auto_result_retry else R.string.auto_result_failed
                        SmsOutcome.PERMISSION_DENIED.ordinal -> R.string.auto_result_denied
                        SmsOutcome.COMPOSE_NOTIFIED.ordinal -> R.string.auto_result_compose
                        SmsOutcome.DRY_RUN.ordinal -> R.string.auto_mode_dry
                        else -> R.string.auto_result_requested
                    }
                    Text(stringResource(R.string.auto_recipient_result, row.ordinal, maskedPhone(row.phone),
                        stringResource(label), row.attempts), style = MaterialTheme.typography.bodyMedium)
                }
                val testResult = context.getSharedPreferences("auto_sms_test", android.content.Context.MODE_PRIVATE).getInt("result", -1)
                if (testResult >= 0) Text(stringResource(when (testResult) {
                    SmsOutcome.SUCCESS.ordinal -> R.string.auto_test_success
                    SmsOutcome.REQUESTED.ordinal -> R.string.auto_test_requested
                    else -> R.string.auto_test_failed
                }), style = MaterialTheme.typography.bodyMedium)
            }
            AnbuButton(stringResource(if (settings) R.string.auto_close else R.string.auto_continue), onNext,
                style = AnbuButtonStyle.Outlined)
        }
    }
    if (explanation) AlertDialog(onDismissRequest = { explanation = false },
        title = { Text(stringResource(R.string.auto_permission_title)) },
        text = { Text(stringResource(R.string.auto_permission_explanation),
            modifier = Modifier.verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { TextButton(onClick = {
            explanation = false
            permission.launch(Manifest.permission.SEND_SMS)
        }, modifier = Modifier.heightIn(min = Spacing.touchTarget)) { Text(stringResource(R.string.auto_permission_confirm)) } },
        dismissButton = { TextButton(onClick = { explanation = false }, modifier = Modifier.heightIn(min = Spacing.touchTarget)) {
            Text(stringResource(R.string.auto_permission_later))
        } })
}
