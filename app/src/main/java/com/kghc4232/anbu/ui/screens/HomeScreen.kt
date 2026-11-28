package com.kghc4232.anbu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.AnbuButtonStyle
import com.kghc4232.anbu.ui.components.AnbuSwitchRow
import com.kghc4232.anbu.ui.components.InfoCaption
import com.kghc4232.anbu.ui.components.StatCard
import com.kghc4232.anbu.ui.theme.AnbuColors
import com.kghc4232.anbu.ui.theme.AnbuOpacity
import com.kghc4232.anbu.ui.theme.AnbuUiShapes
import com.kghc4232.anbu.ui.theme.AnbuUiTypography
import com.kghc4232.anbu.ui.theme.Spacing

sealed interface HomeUiState {
    data class Normal(val lastActivityText: String, val stepsText: String) : HomeUiState
    data object Off : HomeUiState
    data class Paused(val resumeAtText: String) : HomeUiState
    data object Interrupted : HomeUiState
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuardian: () -> Unit,
    modifier: Modifier = Modifier
) {
    val normal = state is HomeUiState.Normal
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.screenMargin)) {
            HomeHeader(normal, onOpenSettings, Modifier.padding(top = Spacing.md, bottom = Spacing.section))
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.section)
            ) {
                HomeHero(state)
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatCard(painterResource(R.drawable.ic_schedule), stringResource(R.string.home_last_activity),
                        if (state is HomeUiState.Normal) state.lastActivityText else stringResource(R.string.home_unavailable),
                        Modifier.weight(1f).fillMaxHeight(), inlineHeader = !normal)
                    StatCard(painterResource(R.drawable.ic_directions_walk), stringResource(R.string.home_steps),
                        if (state is HomeUiState.Normal) state.stepsText else stringResource(R.string.home_unavailable),
                        Modifier.weight(1f).fillMaxHeight(), inlineHeader = !normal)
                }
                AnbuSwitchRow(stringResource(R.string.home_monitoring),
                    stringResource(if (normal) R.string.home_enabled else R.string.home_disabled),
                    normal, onToggle, outlined = !normal)
                Column(
                    Modifier.padding(horizontal = if (normal) Spacing.compact else Spacing.tiny,
                        vertical = if (normal) Spacing.tiny else Spacing.none),
                    verticalArrangement = Arrangement.spacedBy(if (normal) Spacing.xs else Spacing.short)
                ) {
                    InfoCaption(painterResource(R.drawable.ic_info),
                        stringResource(if (normal) R.string.home_caption_normal else R.string.home_caption_off), normalStyle = normal)
                    InfoCaption(painterResource(R.drawable.ic_lock), stringResource(R.string.home_caption_privacy), normalStyle = normal)
                }
            }
            AnbuButton(stringResource(R.string.guardian_settings_title), onOpenGuardian,
                Modifier.padding(top = Spacing.xs, bottom = Spacing.screenMargin),
                AnbuButtonStyle.Tonal, painterResource(R.drawable.ic_supervisor_account))
        }
    }
}

@Composable
private fun HomeHeader(normal: Boolean, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_health_and_safety), null, Modifier.size(Spacing.appIcon), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.app_name), Modifier.weight(1f),
                style = if (normal) AnbuUiTypography.brandOn else AnbuUiTypography.brandOff)
        }
        IconButton(onSettings, Modifier.size(Spacing.touchTarget).background(MaterialTheme.colorScheme.surfaceContainer, AnbuUiShapes.circle)) {
            Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings_title), Modifier.size(Spacing.actionIcon))
        }
    }
}

@Composable
private fun HomeHero(state: HomeUiState) {
    val colors = MaterialTheme.colorScheme
    val normal = state is HomeUiState.Normal
    val off = state == HomeUiState.Off
    val title = when (state) {
        is HomeUiState.Normal -> stringResource(R.string.home_normal_title)
        HomeUiState.Off -> stringResource(R.string.home_off_title)
        is HomeUiState.Paused -> stringResource(R.string.home_paused_title)
        HomeUiState.Interrupted -> stringResource(R.string.home_interrupted_title)
    }
    val pill = when (state) {
        is HomeUiState.Normal -> stringResource(R.string.home_normal_pill)
        HomeUiState.Off -> stringResource(R.string.home_off_pill)
        is HomeUiState.Paused -> stringResource(R.string.home_paused_pill, state.resumeAtText)
        HomeUiState.Interrupted -> stringResource(R.string.home_interrupted_pill)
    }
    val icon = when (state) {
        is HomeUiState.Normal -> R.drawable.ic_check_circle
        HomeUiState.Interrupted -> R.drawable.ic_warning
        else -> R.drawable.ic_pause_circle
    }
    val foreground = if (normal) colors.onPrimary else if (off) colors.onSurfaceVariant else colors.secondary
    Surface(
        Modifier.fillMaxWidth(), shape = AnbuUiShapes.hero,
        color = if (normal) colors.primaryContainer else if (off) colors.surfaceContainerHighest else AnbuColors.warningTint,
        border = if (off) BorderStroke(Spacing.border, colors.outlineVariant) else null,
        shadowElevation = if (normal) Spacing.heroElevation else Spacing.cardElevation
    ) {
        Column(Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.heroPadding),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(Spacing.heroRing).background(colors.onPrimary.copy(
                alpha = if (normal) AnbuOpacity.activeOuter else AnbuOpacity.inactiveOuter), AnbuUiShapes.circle), contentAlignment = Alignment.Center) {
                Box(Modifier.size(Spacing.heroInner).background(colors.onPrimary.copy(
                    alpha = if (normal) AnbuOpacity.activeInner else AnbuOpacity.inactiveInner), AnbuUiShapes.circle), contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), null, Modifier.size(Spacing.heroIcon), tint = foreground)
                }
            }
            Text(title, style = AnbuUiTypography.hero, color = if (normal) colors.onPrimary else colors.onSurface, textAlign = TextAlign.Center)
            Row(Modifier.background(colors.onPrimary.copy(alpha = if (normal) AnbuOpacity.activePill else AnbuOpacity.inactiveInner), AnbuUiShapes.pill)
                .padding(horizontal = Spacing.md, vertical = Spacing.short),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(Spacing.xs).background(if (normal) AnbuColors.softGreen else if (off) colors.outline else colors.secondary, AnbuUiShapes.circle))
                Text(pill, style = if (normal) AnbuUiTypography.pill else AnbuUiTypography.pillOff,
                    color = foreground, textAlign = TextAlign.Center)
            }
        }
    }
}
