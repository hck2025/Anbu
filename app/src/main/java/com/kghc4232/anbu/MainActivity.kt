package com.kghc4232.anbu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kghc4232.anbu.ui.navigation.AnbuNavHost
import com.kghc4232.anbu.ui.theme.AnbuTheme
import com.kghc4232.anbu.recovery.resumeDesiredMonitoring

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        resumeDesiredMonitoring()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnbuTheme {
                AnbuNavHost()
            }
        }
    }
}
