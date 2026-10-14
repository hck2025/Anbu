package com.kghc4232.anbu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import com.kghc4232.anbu.ui.theme.AnbuUiTypography
import com.kghc4232.anbu.ui.theme.Spacing

@Composable
fun InfoCaption(icon: Painter, text: String, modifier: Modifier = Modifier, normalStyle: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (normalStyle) Spacing.xs else Spacing.short)) {
        Icon(icon, null, Modifier.padding(top = if (normalStyle) Spacing.tiny else Spacing.hairlineOffset).size(Spacing.captionIcon),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = if (normalStyle) AnbuUiTypography.captionOn else AnbuUiTypography.captionOff,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
