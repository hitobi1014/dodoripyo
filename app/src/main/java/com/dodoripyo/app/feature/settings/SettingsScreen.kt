package com.dodoripyo.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.ColorSwatches
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.domain.model.AccentColor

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
        DodoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(DodoSpacing.card),
                verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
            ) {
                Text(stringResource(R.string.settings_accent), style = MaterialTheme.typography.bodyMedium)
                ColorSwatches(
                    colors = AccentColor.entries.map { it.color },
                    descriptions = AccentColor.entries.map { stringResource(it.labelRes) },
                    selectedIndex = uiState.accent.ordinal,
                    onSelect = { viewModel.onAccentChange(AccentColor.entries[it]) }
                )
            }
        }
    }
}

private val AccentColor.labelRes: Int
    get() = when (this) {
        AccentColor.MINT -> R.string.accent_mint
        AccentColor.VIOLET -> R.string.accent_violet
        AccentColor.CYAN -> R.string.accent_cyan
        AccentColor.LIME -> R.string.accent_lime
        AccentColor.CORAL -> R.string.accent_coral
        AccentColor.AMBER -> R.string.accent_amber
    }
