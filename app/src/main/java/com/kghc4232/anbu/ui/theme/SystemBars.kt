package com.kghc4232.anbu.ui.theme

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import com.kghc4232.anbu.R

fun ComponentActivity.enableAnbuEdgeToEdge() {
    // The app uses the same light color scheme regardless of the device theme.
    val background = ContextCompat.getColor(this, R.color.anbu_background)
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.light(background, background),
        navigationBarStyle = SystemBarStyle.light(background, background)
    )
}
