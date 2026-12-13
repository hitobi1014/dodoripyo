package com.dodoripyo.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.DodoValueText

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenInstruments: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        DodoTopBar(stringResource(R.string.settings_title), stringResource(R.string.back), onBack)
        DodoCard(modifier = Modifier.fillMaxWidth()) {
            val label = stringResource(R.string.settings_default_instrument)
            if (uiState.instruments.isEmpty()) {
                DodoSettingRow(label) { DodoValueText(stringResource(R.string.settings_no_instrument)) }
            } else {
                DodoMenuRow(
                    label = label,
                    selected = uiState.defaultInstrumentId.orEmpty(),
                    options = uiState.instruments.map { it.id to it.name },
                    onSelect = viewModel::onDefaultInstrumentChange
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            DodoSettingRow(
                label = stringResource(R.string.instruments_title),
                modifier = Modifier.clickable(onClick = onOpenInstruments)
            ) {
                DodoValueText(stringResource(R.string.instruments_count, uiState.instruments.size))
            }
        }
    }
}
