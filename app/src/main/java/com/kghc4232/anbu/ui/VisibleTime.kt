package com.kghc4232.anbu.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kghc4232.anbu.logic.Clock

/** System minute ticks, registered only while visible; no background polling or timer. */
@Composable
fun rememberVisibleTime(clock: Clock): Long {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var now by remember(clock) { mutableLongStateOf(clock.nowMillis()) }
    DisposableEffect(context, owner, clock) {
        var registered = false
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { now = clock.nowMillis() }
        }
        fun refreshRegistration() {
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                now = clock.nowMillis()
                if (!registered) {
                    ContextCompat.registerReceiver(context, receiver, IntentFilter().apply {
                        addAction(Intent.ACTION_TIME_TICK)
                        addAction(Intent.ACTION_TIME_CHANGED)
                        addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    }, ContextCompat.RECEIVER_NOT_EXPORTED)
                    registered = true
                }
            } else if (registered) {
                context.unregisterReceiver(receiver)
                registered = false
            }
        }
        val observer = LifecycleEventObserver { _, _ -> refreshRegistration() }
        owner.lifecycle.addObserver(observer)
        refreshRegistration()
        onDispose {
            owner.lifecycle.removeObserver(observer)
            if (registered) context.unregisterReceiver(receiver)
        }
    }
    return now
}
