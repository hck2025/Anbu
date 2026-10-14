package com.kghc4232.anbu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import com.kghc4232.anbu.ui.theme.AnbuUiTypography
import com.kghc4232.anbu.ui.theme.Spacing

@Composable
fun StatCard(icon: Painter, label: String, value: String, modifier: Modifier = Modifier, inlineHeader: Boolean = true) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = Spacing.cardElevation) {
        Column(Modifier.padding(horizontal = Spacing.md, vertical = Spacing.section),
            verticalArrangement = Arrangement.spacedBy(if (inlineHeader) Spacing.compact else Spacing.short)) {
            if (inlineHeader) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.short), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, Modifier.size(Spacing.statIcon), tint = MaterialTheme.colorScheme.primary)
                    Text(label, style = AnbuUiTypography.statLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Icon(icon, null, Modifier.size(Spacing.statIcon), tint = MaterialTheme.colorScheme.primary)
                Text(label, style = AnbuUiTypography.statLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, modifier = if (inlineHeader) Modifier.padding(top = Spacing.tiny) else Modifier,
                style = AnbuUiTypography.statValue, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
