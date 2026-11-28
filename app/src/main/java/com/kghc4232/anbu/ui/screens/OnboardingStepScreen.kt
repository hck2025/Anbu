package com.kghc4232.anbu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.ExactAlarmGuidance
import com.kghc4232.anbu.ui.theme.AnbuColors
import com.kghc4232.anbu.ui.theme.AnbuUiShapes
import com.kghc4232.anbu.ui.theme.AnbuUiTypography
import com.kghc4232.anbu.ui.theme.Spacing

enum class OnboardingStep { STEPS, NOTIFICATION, SMS }

@Composable
fun ExactAlarmOnboardingScreen(index: Int, total: Int, onNext: () -> Unit, onBack: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.screenMargin)) {
            OnboardingBackRow(onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(top = Spacing.sm, bottom = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                OnboardingProgress(index, total)
                Box(Modifier.size(Spacing.heroRing).background(AnbuColors.softGreen, AnbuUiShapes.circle),
                    contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(Spacing.heroIcon),
                        tint = MaterialTheme.colorScheme.primary)
                }
                ExactAlarmGuidance()
            }
            Column(Modifier.padding(top = Spacing.md, bottom = Spacing.screenMargin),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                AnbuButton(stringResource(R.string.onboarding_continue), onNext)
                TextButton(onNext, Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget)) {
                    Text(stringResource(R.string.onboarding_later), style = AnbuUiTypography.onboardingLater)
                }
                Text(stringResource(R.string.onboarding_exact_later_notice), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

/** index is one-based; total is the caller's visible step count. */
@Composable
fun OnboardingStepScreen(
    step: OnboardingStep,
    index: Int,
    total: Int,
    onAllow: () -> Unit,
    onLater: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    require(total > 0 && index in 1..total)
    val colors = MaterialTheme.colorScheme
    val title = when (step) {
        OnboardingStep.STEPS -> R.string.onboarding_steps_title
        OnboardingStep.NOTIFICATION -> R.string.onboarding_notification_title
        OnboardingStep.SMS -> R.string.onboarding_sms_title
    }
    val icon = when (step) {
        OnboardingStep.STEPS -> R.drawable.ic_directions_walk
        OnboardingStep.NOTIFICATION -> R.drawable.ic_notifications_active
        OnboardingStep.SMS -> R.drawable.ic_sms
    }
    val iconSize = when (step) {
        OnboardingStep.STEPS -> Spacing.heroIcon
        OnboardingStep.NOTIFICATION -> Spacing.onboardingNotificationIcon
        OnboardingStep.SMS -> Spacing.onboardingSmsIcon
    }
    val laterNotice = when (step) {
        OnboardingStep.STEPS -> R.string.onboarding_steps_later_notice
        OnboardingStep.NOTIFICATION -> R.string.onboarding_notification_later_notice
        OnboardingStep.SMS -> R.string.onboarding_sms_later_notice
    }
    Surface(modifier.fillMaxSize(), color = colors.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.screenMargin)) {
            OnboardingBackRow(onBack)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = Spacing.sm, bottom = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                OnboardingProgress(index, total)
                Box(Modifier.size(Spacing.heroRing).background(AnbuColors.softGreen, AnbuUiShapes.circle), contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), null, Modifier.size(iconSize), tint = colors.primary)
                }
                Text(stringResource(title), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                ExplanationCard(step)
                if (step == OnboardingStep.NOTIFICATION) NotificationExample()
            }
            Column(Modifier.padding(top = Spacing.md, bottom = Spacing.screenMargin).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(R.string.onboarding_allow_hint), style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                AnbuButton(stringResource(if (step == OnboardingStep.SMS) R.string.onboarding_allow_and_start else R.string.onboarding_allow),
                    onAllow, leadingIcon = painterResource(R.drawable.ic_check))
                TextButton(onLater, Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget)) {
                    Text(stringResource(R.string.onboarding_later), style = AnbuUiTypography.onboardingLater,
                        color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                Text(stringResource(laterNotice), style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun OnboardingBackRow(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget)) {
        IconButton(onBack, Modifier.size(Spacing.touchTarget)) {
            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.navigate_back), Modifier.size(Spacing.appIcon))
        }
    }
}

@Composable
private fun OnboardingProgress(index: Int, total: Int) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
        progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat(), 0f..total.toFloat(), total - 1)
    }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            repeat(total) { segment ->
                Box(Modifier.weight(1f).height(Spacing.xs).background(
                    if (segment < index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    AnbuUiShapes.circle))
            }
        }
        Text(stringResource(R.string.onboarding_progress, index, total), style = AnbuUiTypography.onboardingProgress)
    }
}

private fun explanations(step: OnboardingStep): List<Pair<Int, Int>> = when (step) {
    OnboardingStep.STEPS -> listOf(
        R.drawable.ic_info to R.string.onboarding_steps_information,
        R.drawable.ic_smartphone to R.string.onboarding_steps_privacy)
    OnboardingStep.NOTIFICATION -> listOf(
        R.drawable.ic_info to R.string.onboarding_notification_information,
        R.drawable.ic_touch_app to R.string.onboarding_notification_action)
    OnboardingStep.SMS -> listOf(
        R.drawable.ic_info to R.string.onboarding_sms_information,
        R.drawable.ic_lock to R.string.onboarding_sms_privacy,
        R.drawable.ic_payments to R.string.onboarding_sms_cost)
}

@Composable
private fun ExplanationCard(step: OnboardingStep) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = Spacing.cardElevation) {
        Column(Modifier.padding(Spacing.screenMargin), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            explanations(step).forEach { (icon, text) ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Icon(painterResource(icon), null, Modifier.padding(top = Spacing.tiny).size(Spacing.actionIcon),
                        tint = MaterialTheme.colorScheme.primaryContainer)
                    Text(stringResource(text), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun NotificationExample() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(R.string.onboarding_notification_example), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(Spacing.statIcon).background(MaterialTheme.colorScheme.primaryContainer, AnbuUiShapes.circle),
                        contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_health_and_safety), null, Modifier.size(Spacing.thumbIcon),
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Text(stringResource(R.string.app_name), style = AnbuUiTypography.welcomeItemLabel)
                }
                Text(stringResource(R.string.checkin_waiting_title), style = MaterialTheme.typography.titleLarge)
                // An illustration, deliberately without an action or button semantics.
                Row(Modifier.align(Alignment.End).background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                    .heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.md, vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.compact), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(Spacing.captionIcon), tint = MaterialTheme.colorScheme.onPrimary)
                    Text(stringResource(R.string.checkin_confirm), style = AnbuUiTypography.welcomeItemLabel,
                        color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}
