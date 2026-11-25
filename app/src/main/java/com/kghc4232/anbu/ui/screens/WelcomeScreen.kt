package com.kghc4232.anbu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.theme.AnbuColors
import com.kghc4232.anbu.ui.theme.AnbuOpacity
import com.kghc4232.anbu.ui.theme.AnbuUiShapes
import com.kghc4232.anbu.ui.theme.AnbuUiTypography
import com.kghc4232.anbu.ui.theme.Spacing

data class WelcomeItem(val icon: Painter, val label: String, val description: String)

@Composable
fun WelcomeScreen(items: List<WelcomeItem>, onStart: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.screenMargin)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(vertical = Spacing.screenMargin).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Box(Modifier.size(Spacing.welcomeOuterRing)
                    .background(AnbuColors.softGreen.copy(alpha = AnbuOpacity.welcomeOuter), AnbuUiShapes.circle),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.size(Spacing.welcomeRing).background(AnbuColors.softGreen, AnbuUiShapes.circle),
                        contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_waving_hand), null, Modifier.size(Spacing.welcomeIcon),
                            tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.short)) {
                    Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.welcome_subtitle), style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.welcome_description), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = Spacing.cardElevation) {
                    Column(Modifier.padding(Spacing.screenMargin), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(stringResource(R.string.welcome_items_count, items.size), style = MaterialTheme.typography.labelLarge)
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.section)) {
                            items.forEach { item -> WelcomeItemRow(item) }
                        }
                    }
                }
            }
            Column(Modifier.padding(top = Spacing.md, bottom = Spacing.screenMargin),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                AnbuButton(stringResource(R.string.welcome_start), onStart,
                    leadingIcon = painterResource(R.drawable.ic_arrow_forward))
                Text(stringResource(R.string.welcome_footer), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun WelcomeItemRow(item: WelcomeItem) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(Spacing.welcomeItemCircle).background(AnbuColors.softGreen, AnbuUiShapes.circle), contentAlignment = Alignment.Center) {
            Icon(item.icon, null, Modifier.size(Spacing.welcomeItemIcon), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.tiny)) {
            Text(item.label, style = AnbuUiTypography.welcomeItemLabel)
            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun defaultWelcomeItems(): List<WelcomeItem> = listOf(
    WelcomeItem(painterResource(R.drawable.ic_directions_walk), stringResource(R.string.welcome_steps_label), stringResource(R.string.welcome_steps_description)),
    WelcomeItem(painterResource(R.drawable.ic_notifications_active), stringResource(R.string.welcome_notification_label), stringResource(R.string.welcome_notification_description)),
    WelcomeItem(painterResource(R.drawable.ic_supervisor_account), stringResource(R.string.guardian_settings_title), stringResource(R.string.guardian_guidance))
)
