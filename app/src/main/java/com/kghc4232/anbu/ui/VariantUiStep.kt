package com.kghc4232.anbu.ui

import androidx.compose.runtime.Composable

/** A variant can supply a permission/explanation screen and control when navigation continues. */
data class VariantUiStep(val id: String, val content: @Composable (onNext: () -> Unit, onBack: () -> Unit) -> Unit)
