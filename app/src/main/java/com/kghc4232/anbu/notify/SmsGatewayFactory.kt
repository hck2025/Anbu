package com.kghc4232.anbu.notify

import android.content.Context
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.ui.VariantUiStep
import com.kghc4232.anbu.notify.autosms.AutoSmsGateway
import com.kghc4232.anbu.notify.autosms.AutoTestMessageAction
import com.kghc4232.anbu.notify.autosms.SmsPermissionScreen

/** Variant branches replace this factory; the coordinator and common screens stay shared. */
object SmsGatewayFactory {
    fun create(context: Context, debugCompose: () -> Boolean): SmsGateway {
        // AGENTS.md: debug must never reach the platform sender, regardless of any UI switch.
        if (BuildConfig.DEBUG) {
            val dryRun = DryRunSmsGateway()
            val compose = SmsComposeGateway(context)
            return object : SmsGateway {
                override suspend fun send(recipient: com.kghc4232.anbu.data.settings.Guardian, message: String) =
                    if (debugCompose()) compose.send(recipient, message) else dryRun.send(recipient, message)
            }
        }
        return AutoSmsGateway(context.applicationContext)
    }
    fun testMessage(context: Context): TestMessageAction = AutoTestMessageAction(context)
    fun onboardingSteps() = listOf(VariantUiStep("sms-permission") { next, back ->
        SmsPermissionScreen(next, back)
    })
    fun settingsSteps() = listOf(VariantUiStep("sms-permission") { next, back ->
        SmsPermissionScreen(next, back, settings = true)
    })
}
