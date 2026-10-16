package com.kghc4232.anbu.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object AnbuUiShapes {
    val circle = CircleShape
    val hero = RoundedCornerShape(20.dp)
    val pill = RoundedCornerShape(20.dp)
}

object AnbuUiTypography {
    val brandOn = Typography.headlineMedium.copy(letterSpacing = (-0.5).sp)
    val brandOff = Typography.headlineMedium.copy(letterSpacing = (-0.3).sp)
    val hero = Typography.headlineLarge.copy(lineHeight = 40.sp, letterSpacing = (-0.5).sp)
    val pill = Typography.bodyMedium.copy(fontWeight = FontWeight.Medium, lineHeight = 25.sp)
    val pillOff = pill.copy(letterSpacing = (-0.2).sp)
    val statLabel = Typography.labelMedium.copy(fontWeight = FontWeight.Medium)
    val statValue = Typography.headlineMedium.copy(letterSpacing = (-0.3).sp)
    val switchStatus = Typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
    val captionOn = TextStyle(fontSize = 15.sp, lineHeight = 21.sp)
    val captionOff = captionOn.copy(lineHeight = 20.25.sp, letterSpacing = (-0.2).sp)
    val welcomeItemLabel = Typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
    val onboardingProgress = Typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
    val onboardingLater = Typography.bodyMedium.copy(textDecoration = TextDecoration.Underline)
}

object AnbuOpacity {
    const val activeOuter = 0.10f
    const val activeInner = 0.18f
    const val activePill = 0.24f
    const val inactiveOuter = 0.50f
    const val inactiveInner = 0.70f
    const val welcomeOuter = 0.40f
}
