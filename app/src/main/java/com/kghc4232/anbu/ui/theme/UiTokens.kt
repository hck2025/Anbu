package com.kghc4232.anbu.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp

object AnbuUiShapes {
    val circle = CircleShape
    val hero = RoundedCornerShape(20.dp)
    val pill = RoundedCornerShape(20.dp)
}

object AnbuOpacity {
    const val activeOuter = 0.10f
    const val activeInner = 0.18f
    const val activePill = 0.24f
    const val inactiveOuter = 0.50f
    const val inactiveInner = 0.70f
    const val welcomeOuter = 0.40f
}
