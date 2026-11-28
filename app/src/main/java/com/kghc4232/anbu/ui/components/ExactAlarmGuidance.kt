package com.kghc4232.anbu.ui.components

import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kghc4232.anbu.R
import com.kghc4232.anbu.notify.ExactAlarmPolicy
import com.kghc4232.anbu.ui.theme.Spacing

@Composable
fun ExactAlarmGuidance() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(ExactAlarmPolicy.allowed(context)) }
    var unavailable by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        allowed = ExactAlarmPolicy.allowed(context)
    }
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = ExactAlarmPolicy.allowed(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(Spacing.border, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(Spacing.actionIcon),
                    tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.exact_alarm_title), style = MaterialTheme.typography.labelLarge)
            }
            Text(stringResource(R.string.exact_alarm_description), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(if (allowed) R.drawable.ic_check_circle else R.drawable.ic_warning), null,
                    Modifier.size(Spacing.actionIcon),
                    tint = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
                Text(stringResource(if (allowed) R.string.exact_alarm_allowed else R.string.exact_alarm_needed),
                    style = MaterialTheme.typography.bodyMedium)
            }
            if (Build.VERSION.SDK_INT >= 31) AnbuButton(stringResource(R.string.exact_alarm_open), {
                unavailable = false
                try { launcher.launch(ExactAlarmPolicy.settingsIntent(context)) }
                catch (_: ActivityNotFoundException) { unavailable = true }
            }, style = AnbuButtonStyle.Outlined)
            if (unavailable) Text(stringResource(R.string.settings_open_failed), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
