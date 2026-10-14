package com.kghc4232.anbu.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kghc4232.anbu.ui.theme.AnbuTheme

@Preview(name = "Waiting 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "Waiting 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Preview(name = "Waiting 2.0", fontScale = 2.0f, widthDp = 360, heightDp = 800)
@Composable
private fun CheckInWaitingPreview() {
    AnbuTheme { CheckInScreen(CheckInUiState.Waiting(180, 180), {}, {}) }
}

@Preview(name = "Confirmed", widthDp = 360, heightDp = 800)
@Composable
private fun CheckInConfirmedPreview() {
    AnbuTheme { CheckInScreen(CheckInUiState.Confirmed, {}, {}) }
}

@Preview(name = "TimedOut", widthDp = 360, heightDp = 800)
@Composable
private fun CheckInTimedOutPreview() {
    AnbuTheme { CheckInScreen(CheckInUiState.TimedOut, {}, {}) }
}
