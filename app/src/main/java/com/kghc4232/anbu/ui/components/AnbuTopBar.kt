package com.kghc4232.anbu.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.kghc4232.anbu.R
import com.kghc4232.anbu.ui.theme.Spacing

@Composable
fun AnbuTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = Spacing.topBar), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack, Modifier.size(Spacing.touchTarget)) {
            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.navigate_back), Modifier.size(Spacing.statIcon))
        }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
    }
}
