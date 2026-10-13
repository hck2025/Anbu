package com.kghc4232.anbu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun AnbuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AnbuColorScheme,
        typography = Typography,
        shapes = AnbuShapes,
        content = content
    )
}
