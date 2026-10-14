package com.kghc4232.anbu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.kghc4232.anbu.ui.theme.AnbuColors
import com.kghc4232.anbu.ui.theme.Spacing

enum class AnbuButtonStyle { Primary, Tonal, Outlined }

@Composable
fun AnbuButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AnbuButtonStyle = AnbuButtonStyle.Primary,
    leadingIcon: Painter? = null,
    minHeight: Dp = Spacing.button,
    iconSize: Dp = Spacing.actionIcon,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge
) {
    val colors = MaterialTheme.colorScheme
    val background = when (style) {
        AnbuButtonStyle.Primary -> colors.primaryContainer
        AnbuButtonStyle.Tonal -> AnbuColors.softGreen
        AnbuButtonStyle.Outlined -> colors.surfaceContainerLowest
    }
    val foreground = if (style == AnbuButtonStyle.Primary) colors.onPrimary else colors.primary
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = minHeight).semantics { role = Role.Button },
        color = background,
        contentColor = foreground,
        shape = MaterialTheme.shapes.large,
        border = if (style == AnbuButtonStyle.Outlined) BorderStroke(Spacing.border, colors.primary) else null
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) Icon(leadingIcon, null, Modifier.size(iconSize))
            Text(text, Modifier.weight(1f, fill = false), style = textStyle,
                textAlign = TextAlign.Center)
        }
    }
}
