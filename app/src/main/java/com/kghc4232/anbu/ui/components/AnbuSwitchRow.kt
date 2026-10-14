package com.kghc4232.anbu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.theme.AnbuUiTypography
import com.kghc4232.anbu.ui.theme.Spacing
import com.kghc4232.anbu.ui.theme.AnbuUiShapes

@Composable
fun AnbuSwitchRow(
    title: String,
    statusText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val stateIcon = painterResource(if (checked) R.drawable.ic_check else R.drawable.ic_close)
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = Spacing.switchRow)
            .semantics(mergeDescendants = true) { stateDescription = statusText }
            .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        color = colors.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = if (outlined) BorderStroke(Spacing.border, colors.primaryContainer) else null,
        shadowElevation = Spacing.cardElevation
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.switchInset, vertical = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.tiny)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.compact), verticalAlignment = Alignment.CenterVertically) {
                    Icon(stateIcon, null, Modifier.size(Spacing.captionIcon), tint = if (checked) colors.primary else colors.outline)
                    Text(statusText, style = AnbuUiTypography.switchStatus, color = if (checked) colors.primary else colors.onSurfaceVariant)
                }
            }
            Box(
                Modifier.size(Spacing.switchWidth, Spacing.switchHeight)
                    .background(if (checked) colors.primary else colors.surfaceContainerHighest, AnbuUiShapes.circle)
                    .then(if (checked) Modifier else Modifier.border(Spacing.border, colors.outline, AnbuUiShapes.circle))
                    .padding(Spacing.compact),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(Modifier.size(Spacing.switchThumb).background(colors.surfaceContainerLowest, AnbuUiShapes.circle), contentAlignment = Alignment.Center) {
                    Icon(stateIcon, null, Modifier.size(Spacing.thumbIcon), tint = if (checked) colors.primary else colors.outline)
                }
            }
        }
    }
}
