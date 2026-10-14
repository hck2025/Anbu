package com.kghc4232.anbu.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.theme.AnbuTheme

@Preview(name = "Normal 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "Normal 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Preview(name = "Normal 2.0", fontScale = 2.0f, widthDp = 360, heightDp = 800)
@Composable
private fun HomeNormalPreview() {
    AnbuTheme {
        HomeScreen(HomeUiState.Normal(stringResource(R.string.sample_last_activity), stringResource(R.string.sample_steps)), {}, {}, {})
    }
}

@Preview(name = "Off 1.0", fontScale = 1.0f, widthDp = 360, heightDp = 800)
@Preview(name = "Off 1.5", fontScale = 1.5f, widthDp = 360, heightDp = 800)
@Preview(name = "Off 2.0", fontScale = 2.0f, widthDp = 360, heightDp = 800)
@Composable
private fun HomeOffPreview() {
    AnbuTheme { HomeScreen(HomeUiState.Off, {}, {}, {}) }
}

@Preview(name = "Paused", widthDp = 360, heightDp = 800)
@Composable
private fun HomePausedPreview() {
    AnbuTheme { HomeScreen(HomeUiState.Paused(stringResource(R.string.sample_resume_at)), {}, {}, {}) }
}

@Preview(name = "Interrupted", widthDp = 360, heightDp = 800)
@Composable
private fun HomeInterruptedPreview() {
    AnbuTheme { HomeScreen(HomeUiState.Interrupted, {}, {}, {}) }
}
