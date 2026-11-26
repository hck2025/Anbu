package com.kghc4232.anbu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.kghc4232.anbu.R
import com.kghc4232.anbu.data.settings.Guardian
import com.kghc4232.anbu.notify.SmsOutcome
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.AnbuButtonStyle
import com.kghc4232.anbu.ui.theme.AnbuColors
import com.kghc4232.anbu.ui.theme.Spacing
import com.kghc4232.anbu.ui.theme.AnbuUiShapes

sealed interface CheckInUiState {
    data object Absent : CheckInUiState
    data class Waiting(val remainingSeconds: Int, val totalSeconds: Int) : CheckInUiState
    data object Confirmed : CheckInUiState
    data object TimedOut : CheckInUiState
}

@Composable
fun CheckInScreen(
    state: CheckInUiState,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    guardians: List<Guardian> = emptyList(),
    recipientResults: List<Int?> = emptyList(),
    onMessage: (Guardian) -> Unit = {},
    messageUnavailable: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(when (state) {
        CheckInUiState.Absent -> R.string.checkin_absent
        is CheckInUiState.Waiting -> R.string.checkin_waiting_title
        CheckInUiState.Confirmed -> R.string.checkin_confirmed_title
        CheckInUiState.TimedOut -> R.string.checkin_timed_out_title
    })
    val subtitle = stringResource(when (state) {
        CheckInUiState.Absent -> R.string.checkin_absent_hint
        is CheckInUiState.Waiting -> R.string.checkin_waiting_subtitle
        CheckInUiState.Confirmed -> R.string.checkin_confirmed_subtitle
        CheckInUiState.TimedOut -> R.string.checkin_timed_out_subtitle
    })
    val icon = when (state) {
        CheckInUiState.Absent -> R.drawable.ic_info
        is CheckInUiState.Waiting -> R.drawable.ic_warning
        CheckInUiState.Confirmed -> R.drawable.ic_check_circle
        CheckInUiState.TimedOut -> R.drawable.ic_sms
    }
    Surface(modifier.fillMaxSize(), color = colors.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.screenMargin)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = Spacing.lg).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Box(Modifier.size(Spacing.heroRing).background(when (state) {
                    is CheckInUiState.Waiting -> AnbuColors.warningTint
                    CheckInUiState.Confirmed, CheckInUiState.Absent -> AnbuColors.softGreen
                    CheckInUiState.TimedOut -> colors.errorContainer
                }, AnbuUiShapes.circle), contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), null,
                        Modifier.size(if (state == CheckInUiState.TimedOut) Spacing.sentIcon else Spacing.checkInIcon),
                        tint = when (state) {
                            is CheckInUiState.Waiting -> colors.secondary
                            CheckInUiState.Confirmed, CheckInUiState.Absent -> colors.primary
                            CheckInUiState.TimedOut -> colors.tertiary
                        })
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                    Text(subtitle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                        color = colors.onSurfaceVariant)
                }
                if (state is CheckInUiState.Waiting) WaitingDetails(state)
                if (state is CheckInUiState.Waiting || state == CheckInUiState.TimedOut) {
                    guardians.forEachIndexed { index, guardian ->
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            AnbuButton(stringResource(R.string.sms_compose_guardian, guardian.name), { onMessage(guardian) },
                                style = AnbuButtonStyle.Outlined, leadingIcon = painterResource(R.drawable.ic_sms))
                            val result = recipientResults.getOrNull(index)
                            if (result != null) Text(stringResource(when (result) {
                                SmsOutcome.COMPOSE_NOTIFIED.ordinal -> R.string.sms_compose_record
                                SmsOutcome.DRY_RUN.ordinal -> R.string.sms_dry_record
                                else -> R.string.sms_compose_not_notified
                            }), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (messageUnavailable) Text(stringResource(R.string.sms_app_unavailable),
                        style = MaterialTheme.typography.bodyMedium, color = colors.error)
                }
            }
            Column(Modifier.padding(top = Spacing.md, bottom = Spacing.screenMargin),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                when (state) {
                    is CheckInUiState.Waiting -> AnbuButton(stringResource(R.string.checkin_confirm), onConfirm,
                        leadingIcon = painterResource(R.drawable.ic_check_circle), minHeight = Spacing.prominentButton,
                        iconSize = Spacing.confirmationIcon, textStyle = MaterialTheme.typography.headlineMedium)
                    CheckInUiState.Confirmed, CheckInUiState.Absent -> AnbuButton(stringResource(R.string.checkin_close), onClose,
                        style = AnbuButtonStyle.Outlined)
                    CheckInUiState.TimedOut -> {
                        AnbuButton(stringResource(R.string.checkin_late_confirm), onConfirm,
                            leadingIcon = painterResource(R.drawable.ic_check_circle))
                        Text(stringResource(R.string.checkin_contact_guardian), Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                            color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun WaitingDetails(state: CheckInUiState.Waiting) {
    val seconds = state.remainingSeconds.coerceAtLeast(0)
    val progress = (seconds.toFloat() / state.totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = Spacing.cardElevation) {
        Column(Modifier.padding(Spacing.md), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            LinearProgressIndicator(progress = { progress },
                modifier = Modifier.fillMaxWidth().height(Spacing.progressHeight).clip(AnbuUiShapes.circle),
                color = MaterialTheme.colorScheme.secondary, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
            Text(stringResource(R.string.checkin_time, seconds / 60, seconds % 60),
                style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
            Text(stringResource(R.string.checkin_wait_condition), style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center)
            Text(stringResource(R.string.checkin_wait_message), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
