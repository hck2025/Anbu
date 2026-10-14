package com.kghc4232.anbu.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kghc4232.anbu.ui.theme.AnbuTheme

@Preview(name = "Welcome 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "Welcome 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Composable
private fun WelcomePreview() {
    AnbuTheme { WelcomeScreen(defaultWelcomeItems(), {}) }
}

@Preview(name = "Welcome one item 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "Welcome one item 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Composable
private fun WelcomeOneItemPreview() {
    AnbuTheme { WelcomeScreen(defaultWelcomeItems().takeLast(1), {}) }
}

@Preview(name = "Steps 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "Steps 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Composable
private fun OnboardingStepsPreview() {
    AnbuTheme { OnboardingStepScreen(OnboardingStep.STEPS, 1, 3, {}, {}, {}) }
}

@Preview(name = "Notification 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "Notification 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Composable
private fun OnboardingNotificationPreview() {
    AnbuTheme { OnboardingStepScreen(OnboardingStep.NOTIFICATION, 2, 3, {}, {}, {}) }
}

@Preview(name = "SMS 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "SMS 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Composable
private fun OnboardingSmsPreview() {
    AnbuTheme { OnboardingStepScreen(OnboardingStep.SMS, 3, 3, {}, {}, {}) }
}

@Preview(name = "Single step 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Composable
private fun OnboardingSingleStepPreview() {
    AnbuTheme { OnboardingStepScreen(OnboardingStep.SMS, 1, 1, {}, {}, {}) }
}
