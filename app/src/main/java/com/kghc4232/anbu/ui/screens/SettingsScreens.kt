package com.kghc4232.anbu.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.VariantUiStep
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.AnbuButtonStyle
import com.kghc4232.anbu.ui.components.AnbuTopBar
import com.kghc4232.anbu.ui.theme.AnbuColors
import com.kghc4232.anbu.ui.theme.AnbuTheme
import com.kghc4232.anbu.ui.theme.AnbuUiShapes
import com.kghc4232.anbu.ui.theme.Spacing

data class SettingsUiState(
    val guardianSummary: String = "",
    val thresholdMinutes: Int = 360,
    val sleepStartMinutes: Int = 1380,
    val sleepEndMinutes: Int = 420,
    val waitMinutes: Int = 3,
    val signalLevel: SettingsSignalLevel = SettingsSignalLevel.FULL,
    val stepsAllowed: Boolean = false,
    val notificationsAllowed: Boolean = false,
    val smsAllowed: Boolean = false,
    val needsBatteryExemption: Boolean = false,
    val versionName: String = "1.0"
)

enum class SettingsSignalLevel { FULL, BASIC, MINIMAL }

@Composable
fun SettingsMainScreen(
    state: SettingsUiState, onBack: () -> Unit, onGuardian: () -> Unit, onDetection: () -> Unit,
    onPermission: () -> Unit, onBattery: () -> Unit, onAppInfo: () -> Unit, onStepPermission: () -> Unit = onPermission,
    variantSteps: List<VariantUiStep> = emptyList(), onVariantStep: (String) -> Unit = {}, onActivityLog: () -> Unit = {}
) {
    val context = LocalContext.current
    var appSettingsUnavailable by remember { mutableStateOf(false) }
    var privacyBrowserUnavailable by remember { mutableStateOf(false) }
    SettingsPage(stringResource(R.string.settings_title), onBack) {
        SectionTitle(stringResource(R.string.settings_recipient))
        SettingsRow(R.drawable.ic_supervisor_account, stringResource(R.string.guardian_settings_title),
            state.guardianSummary.ifBlank { stringResource(R.string.settings_no_guardian) }, onGuardian)
        SectionTitle(stringResource(R.string.settings_detection_method))
        SettingsRow(R.drawable.ic_schedule, stringResource(R.string.detection_settings_title),
            stringResource(R.string.settings_detection_summary, state.thresholdMinutes / 60,
                settingTime(state.sleepStartMinutes), settingTime(state.sleepEndMinutes), state.waitMinutes), onDetection)
        val signal = when (state.signalLevel) {
            SettingsSignalLevel.FULL -> R.string.settings_signal_high
            SettingsSignalLevel.BASIC -> R.string.settings_signal_medium
            SettingsSignalLevel.MINIMAL -> R.string.settings_signal_low
        }
        SettingsRow(R.drawable.ic_sensors, stringResource(R.string.settings_accuracy), stringResource(signal), null)
        SettingsRow(R.drawable.ic_schedule, stringResource(R.string.activity_log_title), stringResource(R.string.activity_log_summary), onActivityLog)
        com.kghc4232.anbu.ui.components.ExactAlarmGuidance()
        SectionTitle(stringResource(R.string.settings_permissions))
        SettingsCard {
            PermissionRow(stringResource(R.string.welcome_steps_label), state.stepsAllowed, onStepPermission)
            Text(stringResource(R.string.onboarding_steps_information), style = MaterialTheme.typography.bodyMedium)
            PermissionRow(stringResource(R.string.welcome_notification_label), state.notificationsAllowed, onPermission)
            Text(stringResource(R.string.sms_preparing_label), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(R.string.variant_delivery_explanation), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.settings_app_permissions_hint), style = MaterialTheme.typography.bodyMedium)
            AnbuButton(stringResource(R.string.settings_app_permissions_open), {
                appSettingsUnavailable = false
                try { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}"))) }
                catch (_: ActivityNotFoundException) { appSettingsUnavailable = true }
            }, style = AnbuButtonStyle.Outlined, leadingIcon = painterResource(R.drawable.ic_settings))
            if (appSettingsUnavailable) Text(stringResource(R.string.settings_open_failed), style = MaterialTheme.typography.bodyMedium)
        }
        variantSteps.forEach { step ->
            AnbuButton(stringResource(R.string.variant_settings_action), { onVariantStep(step.id) })
        }
        SettingsCard {
            SettingsNote(R.drawable.ic_battery_alert, stringResource(R.string.settings_battery_title))
            Text(stringResource(R.string.settings_battery_hint), style = MaterialTheme.typography.bodyMedium)
            AnbuButton(stringResource(R.string.settings_battery_action), onBattery, style = AnbuButtonStyle.Outlined)
        }
        SectionTitle(stringResource(R.string.settings_information))
        if (BuildConfig.PRIVACY_POLICY_URL.isNotEmpty()) {
            SettingsRow(R.drawable.ic_policy, stringResource(R.string.settings_privacy),
                stringResource(R.string.settings_privacy_browser_hint), {
                    privacyBrowserUnavailable = false
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL))) }
                    catch (_: ActivityNotFoundException) { privacyBrowserUnavailable = true }
                })
            if (privacyBrowserUnavailable) Text(stringResource(R.string.settings_privacy_browser_unavailable),
                style = MaterialTheme.typography.bodyMedium)
        }
        SettingsRow(R.drawable.ic_info, stringResource(R.string.settings_app_info),
            stringResource(R.string.settings_version, state.versionName), onAppInfo)
    }
}

@Composable
fun GuardianSettingsScreen(
    name: String, phone: String, smsAllowed: Boolean, onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit, onSave: () -> Unit, onTestSms: () -> Unit, onBack: () -> Unit,
    nameError: Boolean = false, phoneError: Boolean = false
) {
    var confirmTest by rememberSaveable { mutableStateOf(false) }
    SettingsPage(stringResource(R.string.guardian_settings_title), onBack,
        footer = { AnbuButton(stringResource(R.string.settings_save), onSave, leadingIcon = painterResource(R.drawable.ic_check)) }) {
        SettingsCard { Text(stringResource(R.string.guardian_guidance), style = MaterialTheme.typography.bodyMedium) }
        GuardianField(name, onNameChange, R.string.guardian_name, R.string.guardian_name_example,
            R.drawable.ic_person, nameError, KeyboardType.Text)
        GuardianField(phone, onPhoneChange, R.string.guardian_phone, R.string.guardian_phone_example,
            R.drawable.ic_call, phoneError, KeyboardType.Phone)
        SettingsNote(R.drawable.ic_info, stringResource(R.string.guardian_send_hint))
        SettingsCard {
            SettingsNote(if (smsAllowed) R.drawable.ic_check_circle else R.drawable.ic_warning,
                stringResource(if (smsAllowed) R.string.guardian_sms_allowed else R.string.guardian_sms_required))
            if (smsAllowed) Text(stringResource(R.string.guardian_sms_purpose), style = MaterialTheme.typography.bodyMedium)
        }
        AnbuButton(stringResource(R.string.guardian_test), { confirmTest = true },
            style = AnbuButtonStyle.Outlined, leadingIcon = painterResource(R.drawable.ic_send))
    }
    if (confirmTest) AlertDialog(onDismissRequest = { confirmTest = false },
        title = { Text(stringResource(R.string.guardian_test_title)) },
        text = { Text(stringResource(R.string.guardian_test_message), style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { TextButton(onClick = { confirmTest = false; onTestSms() }) {
            Text(stringResource(R.string.guardian_test_send), style = MaterialTheme.typography.bodyMedium)
        } }, dismissButton = { TextButton(onClick = { confirmTest = false }) {
            Text(stringResource(R.string.settings_cancel), style = MaterialTheme.typography.bodyMedium)
        } })
}

@Composable
internal fun GuardianField(
    value: String, onChange: (String) -> Unit, label: Int, placeholder: Int,
    @DrawableRes icon: Int, error: Boolean, keyboard: KeyboardType
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
        BasicTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            decorationBox = { field ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(Spacing.border, if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.button).padding(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
                        Box(Modifier.weight(1f)) {
                            if (value.isEmpty()) Text(stringResource(placeholder), style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            field()
                        }
                    }
                }
            })
        if (error) Text(stringResource(R.string.settings_field_required), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetectionSettingsScreen(
    thresholdMinutes: Int, sleepStartMinutes: Int, sleepEndMinutes: Int, waitMinutes: Int,
    onThresholdChange: (Int) -> Unit, onSleepStartChange: (Int) -> Unit,
    onSleepEndChange: (Int) -> Unit, onWaitChange: (Int) -> Unit, onSave: () -> Unit, onBack: () -> Unit
) {
    var editingStart by rememberSaveable { mutableStateOf<Boolean?>(null) }
    SettingsPage(stringResource(R.string.detection_settings_title), onBack,
        footer = { AnbuButton(stringResource(R.string.settings_save), onSave, leadingIcon = painterResource(R.drawable.ic_check)) }) {
        SectionTitle(stringResource(R.string.detection_threshold))
        listOf(180, 360, 540, 720).chunked(2).forEach { values ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) { values.forEach { minutes ->
                ChoiceButton(stringResource(R.string.detection_hours, minutes / 60), minutes == thresholdMinutes,
                    { onThresholdChange(minutes) }, Modifier.weight(1f))
            } }
        }
        Text(stringResource(R.string.detection_threshold_hint, thresholdMinutes / 60), style = MaterialTheme.typography.bodyMedium)
        SectionTitle(stringResource(R.string.detection_sleep))
        SettingsRow(R.drawable.ic_bedtime, stringResource(R.string.detection_bedtime), settingTime(sleepStartMinutes), { editingStart = true })
        SettingsRow(R.drawable.ic_wb_sunny, stringResource(R.string.detection_wake), settingTime(sleepEndMinutes), { editingStart = false })
        Text(stringResource(R.string.detection_sleep_hint), style = MaterialTheme.typography.bodyMedium)
        SectionTitle(stringResource(R.string.detection_wait))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) { listOf(3, 5, 10).forEach { minutes ->
            ChoiceButton(stringResource(R.string.detection_minutes, minutes), minutes == waitMinutes,
                { onWaitChange(minutes) }, Modifier.weight(1f))
        } }
    }
    editingStart?.let { isStart ->
        val minutes = if (isStart) sleepStartMinutes else sleepEndMinutes
        key(isStart) {
            val time = rememberTimePickerState(minutes / 60, minutes % 60, is24Hour = false)
            AlertDialog(onDismissRequest = { editingStart = null },
                title = { Text(stringResource(if (isStart) R.string.detection_bedtime else R.string.detection_wake)) },
                text = { TimePicker(time) },
                confirmButton = { TextButton(onClick = {
                    if (isStart) onSleepStartChange(time.hour * 60 + time.minute) else onSleepEndChange(time.hour * 60 + time.minute)
                    editingStart = null
                }) { Text(stringResource(R.string.settings_confirm), style = MaterialTheme.typography.bodyMedium) } },
                dismissButton = { TextButton(onClick = { editingStart = null }) {
                    Text(stringResource(R.string.settings_cancel), style = MaterialTheme.typography.bodyMedium)
                } })
        }
    }
}

@Composable
private fun ChoiceButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(onClick, modifier.heightIn(min = Spacing.settingsChoice), shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(Spacing.border, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)) {
        Row(Modifier.padding(Spacing.sm), horizontalArrangement = Arrangement.spacedBy(Spacing.compact, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            if (selected) Icon(painterResource(R.drawable.ic_check_circle), null, Modifier.size(Spacing.captionIcon))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SettingsPage(title: String, onBack: () -> Unit, footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = Spacing.screenMargin)) {
            AnbuTopBar(title, onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md), content = content)
            if (footer != null) Box(Modifier.padding(vertical = Spacing.md)) { footer() }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm), content = content)
    }
}

@Composable
private fun SectionTitle(text: String) { Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }

@Composable
private fun SettingsRow(@DrawableRes icon: Int, title: String, summary: String, onClick: (() -> Unit)?) {
    val row: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.settingsRow).padding(Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(Spacing.welcomeItemCircle).background(AnbuColors.softGreen, AnbuUiShapes.circle), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge)
                if (summary.isNotEmpty()) Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onClick != null) Icon(painterResource(R.drawable.ic_chevron_right), null)
        }
    }
    if (onClick == null) Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.medium, content = row)
    else Surface(onClick, color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.medium, content = row)
}

@Composable
private fun PermissionRow(label: String, allowed: Boolean, onClick: () -> Unit) {
    Surface(onClick = { if (!allowed) onClick() }, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Icon(painterResource(if (allowed) R.drawable.ic_check_circle else R.drawable.ic_warning), null,
                tint = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
            Text(stringResource(if (allowed) R.string.settings_allowed else R.string.settings_denied),
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SettingsNote(@DrawableRes icon: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Icon(painterResource(icon), null, Modifier.size(Spacing.statIcon), tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun settingTime(minutes: Int): String = stringResource(R.string.settings_time,
    stringResource(if (minutes < 720) R.string.settings_am else R.string.settings_pm),
    (minutes / 60 % 12).let { if (it == 0) 12 else it }, minutes % 60)

@Preview(showBackground = true)
@Preview(showBackground = true, fontScale = 1.5f)
@Composable
private fun SettingsPreview() = AnbuTheme { SettingsMainScreen(SettingsUiState(), {}, {}, {}, {}, {}, {}) }

@Preview(showBackground = true)
@Preview(showBackground = true, fontScale = 1.5f)
@Composable
private fun GuardianPreview() = AnbuTheme { GuardianSettingsScreen("", "", false, {}, {}, {}, {}, {}) }

@Preview(showBackground = true)
@Preview(showBackground = true, fontScale = 1.5f)
@Composable
private fun DetectionPreview() = AnbuTheme { DetectionSettingsScreen(360, 1380, 420, 3, {}, {}, {}, {}, {}, {}) }
