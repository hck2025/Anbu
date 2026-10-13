package com.kghc4232.anbu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.kghc4232.anbu.ui.theme.AnbuTheme
import com.kghc4232.anbu.ui.theme.Spacing

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnbuPlaceholder()
        }
    }
}

@Composable
private fun AnbuPlaceholder() {
    AnbuTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier.safeDrawingPadding().padding(Spacing.screenMargin),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Preview(showBackground = true, fontScale = 1.0f)
@Composable
private fun AnbuPreview() {
    AnbuPlaceholder()
}

@Preview(showBackground = true, fontScale = 1.5f)
@Composable
private fun AnbuLargeFontPreview() {
    AnbuPlaceholder()
}
