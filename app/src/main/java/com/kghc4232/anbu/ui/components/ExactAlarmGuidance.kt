package com.kghc4232.anbu.ui.components

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kghc4232.anbu.R
import com.kghc4232.anbu.notify.ExactAlarmPolicy

@Composable
fun ExactAlarmGuidance() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(ExactAlarmPolicy.allowed(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { allowed = ExactAlarmPolicy.allowed(context) }
    Text(stringResource(if (allowed) R.string.ladder_exact else R.string.ladder_inexact), style = MaterialTheme.typography.bodyMedium)
    if (!allowed && Build.VERSION.SDK_INT >= 31) {
        Text(stringResource(R.string.ladder_alarm_hint), style = MaterialTheme.typography.bodyMedium)
        AnbuButton(stringResource(R.string.ladder_alarm_settings), { launcher.launch(ExactAlarmPolicy.settingsIntent(context)) })
    }
}
