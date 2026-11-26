package com.kghc4232.anbu.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.kghc4232.anbu.R
import com.kghc4232.anbu.data.settings.*
import com.kghc4232.anbu.ui.components.AnbuButton
import com.kghc4232.anbu.ui.components.AnbuTopBar
import com.kghc4232.anbu.ui.theme.*

@Composable
fun MultiGuardianScreen(values: List<Guardian>, onChange: (List<Guardian>) -> Unit, attempted: Boolean,
    onboarding: Boolean, onSave: () -> Unit, onTest: (Guardian) -> Unit, onBack: () -> Unit,
    onboardingTotal: Int? = null, onboardingIndex: Int? = onboardingTotal) {
    var expanded by rememberSaveable { mutableStateOf(!onboarding || values.size > 1) }
    Scaffold(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface {
                Box(Modifier.padding(horizontal = Spacing.screenMargin)) {
                    AnbuTopBar(stringResource(R.string.guardian_settings_title), onBack)
                }
            }
        },
        bottomBar = {
            Surface {
                AnbuButton(stringResource(R.string.settings_save), onSave,
                    Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.md))
            }
        }
    ) { barPadding ->
        LazyColumn(
            modifier = Modifier.padding(barPadding).consumeWindowInsets(barPadding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Spacing.screenMargin, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item {
                if (onboarding && onboardingTotal != null && onboardingIndex != null) Text(stringResource(R.string.onboarding_progress, onboardingIndex, onboardingTotal),
                    style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.variant_delivery_explanation), style = MaterialTheme.typography.bodyMedium)
            }
            itemsIndexed(values) { index, guardian ->
                if (index == 0 || expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(stringResource(R.string.guardian_slot, index + 1,
                            stringResource(if (index == 0) R.string.guardian_required else R.string.guardian_optional)),
                            style = MaterialTheme.typography.titleLarge)
                        fun update(value: Guardian) { onChange(values.toMutableList().also { it[index] = value }) }
                        GuardianField(guardian.name, { update(guardian.copy(name = it)) }, R.string.guardian_name,
                            R.string.guardian_name_example, R.drawable.ic_person, false, KeyboardType.Text)
                        GuardianField(guardian.phone, { update(guardian.copy(phone = it)) }, R.string.guardian_phone,
                            R.string.guardian_phone_example, R.drawable.ic_call, false, KeyboardType.Phone)
                        if (!onboarding) AnbuButton(stringResource(R.string.guardian_test), { onTest(guardian) })
                        if (values.size > 1) AnbuButton(stringResource(R.string.guardian_remove), { onChange(removeGuardian(values, index)) })
                    }
                }
            }
            item {
                if (values.size < GUARDIAN_MAX) AnbuButton(stringResource(R.string.guardian_add), {
                    expanded = true; onChange(values + Guardian())
                })
                if (attempted && validateGuardians(values) is ValidationResult.Failure)
                    Text(stringResource(R.string.guardian_list_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
@Preview(showBackground = true, fontScale = 1.5f)
@Composable private fun OneGuardian() = AnbuTheme { MultiGuardianScreen(listOf(Guardian()), {}, false, true, {}, {}, {}) }
@Preview(showBackground = true)
@Composable private fun TwoGuardians() = AnbuTheme { MultiGuardianScreen(List(2) { Guardian() }, {}, false, false, {}, {}, {}) }
@Preview(showBackground = true, fontScale = 1.5f)
@Composable private fun ThreeGuardians() = AnbuTheme { MultiGuardianScreen(List(3) { Guardian() }, {}, false, false, {}, {}, {}) }
