package com.kghc4232.anbu.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

private val ScreenTitle = TextStyle(
    fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
    fontSize = 30.sp, lineHeight = 40.sp
)
private val SectionTitle = TextStyle(
    fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp, lineHeight = 32.sp
)
private val BodyText = TextStyle(
    fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
    fontSize = 18.sp, lineHeight = 28.sp
)
private val SupportingText = TextStyle(
    fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
    fontSize = 14.sp, lineHeight = 22.sp
)

val Typography = Typography(
    displayLarge = ScreenTitle,
    displayMedium = ScreenTitle,
    displaySmall = ScreenTitle,
    headlineLarge = ScreenTitle,
    headlineMedium = ScreenTitle,
    headlineSmall = ScreenTitle,
    titleLarge = SectionTitle,
    titleMedium = SectionTitle,
    titleSmall = SectionTitle,
    bodyLarge = BodyText,
    bodyMedium = BodyText,
    bodySmall = SupportingText,
    labelLarge = SectionTitle,
    labelMedium = BodyText,
    labelSmall = SupportingText
)

object AnbuUiTypography {
    val brandOn = Typography.headlineLarge
    val brandOff = Typography.headlineLarge
    val hero = Typography.headlineLarge
    val pill = Typography.bodyLarge
    val pillOff = Typography.bodyLarge
    val statLabel = Typography.bodySmall
    val statValue = Typography.titleLarge
    val switchStatus = Typography.titleLarge
    val captionOn = Typography.bodySmall
    val captionOff = Typography.bodySmall
    val welcomeItemLabel = Typography.titleLarge
    val onboardingProgress = Typography.bodyLarge
    val onboardingLater = Typography.bodyLarge.copy(textDecoration = TextDecoration.Underline)
}
