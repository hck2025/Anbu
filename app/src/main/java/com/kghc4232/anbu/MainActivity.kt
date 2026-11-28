package com.kghc4232.anbu

import android.os.Bundle
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.kghc4232.anbu.ui.theme.enableAnbuEdgeToEdge
import com.kghc4232.anbu.ui.navigation.AnbuNavHost
import com.kghc4232.anbu.ui.theme.AnbuTheme
import com.kghc4232.anbu.recovery.resumeDesiredMonitoring

class MainActivity : ComponentActivity() {
    private var requestedAlertId by mutableStateOf<Long?>(null)
    private fun readDeepLink(intent: Intent) {
        requestedAlertId = intent.data?.let { com.kghc4232.anbu.logic.checkInDeepLinkId(it.scheme, it.host, it.pathSegments) }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); readDeepLink(intent) }
    override fun onResume() {
        super.onResume()
        resumeDesiredMonitoring()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Anbu)
        super.onCreate(savedInstanceState)
        readDeepLink(intent)
        enableAnbuEdgeToEdge()
        setContent {
            AnbuTheme {
                AnbuNavHost(onExit = { finish() }, requestedAlertId = requestedAlertId)
            }
        }
    }
}
