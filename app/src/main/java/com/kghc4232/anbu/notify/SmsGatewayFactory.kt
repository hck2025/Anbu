package com.kghc4232.anbu.notify

import android.content.Context
import com.kghc4232.anbu.BuildConfig
import com.kghc4232.anbu.ui.VariantUiStep

/** Variant branches replace this factory; the coordinator and common screens stay shared. */
object SmsGatewayFactory {
    fun create(context: Context, debugCompose: () -> Boolean): SmsGateway {
        val compose = SmsComposeGateway(context)
        val dryRun = DryRunSmsGateway()
        return object : SmsGateway {
            override suspend fun send(recipient: com.kghc4232.anbu.data.settings.Guardian, message: String) =
                if (BuildConfig.DEBUG && !debugCompose()) dryRun.send(recipient, message)
                else compose.send(recipient, message)
        }
    }
    fun testMessage(context: Context): TestMessageAction = ComposeTestMessageAction(context)
    fun onboardingSteps(): List<VariantUiStep> = emptyList()
    fun settingsSteps(): List<VariantUiStep> = emptyList()
}
