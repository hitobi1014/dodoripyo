package com.dodoripyo.app.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DODORIPYOTheme
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.InstrumentPickerSheet
import com.dodoripyo.app.core.designsystem.SelectDot
import com.dodoripyo.app.core.designsystem.SelectValue
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.domain.model.NewInstrument

@Composable
fun ProfileScreen(
    onOpenSettings: () -> Unit,
    onOpenInstruments: () -> Unit,
    onOpenOrchestra: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileContent(
        uiState = uiState,
        onOpenSettings = onOpenSettings,
        onOpenInstruments = onOpenInstruments,
        onOpenOrchestra = onOpenOrchestra,
        onDefaultChange = viewModel::onDefaultInstrumentChange,
        onDefaultAdd = viewModel::onDefaultInstrumentAdd
    )
}

@Composable
internal fun ProfileContent(
    uiState: ProfileUiState,
    onOpenSettings: () -> Unit,
    onOpenInstruments: () -> Unit,
    onOpenOrchestra: () -> Unit,
    onDefaultChange: (String) -> Unit,
    onDefaultAdd: (NewInstrument) -> Unit
) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    if (isPicking) {
        InstrumentPickerSheet(
            title = stringResource(R.string.settings_default_instrument),
            mine = uiState.instruments.map { it.instrument },
            selectedId = uiState.defaultInstrumentId,
            onAdd = onDefaultAdd,
            onSelect = onDefaultChange,
            onDismiss = { isPicking = false }
        )
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.tab_profile), style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = onOpenSettings) {
                Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings_title))
            }
        }
        if (uiState.isLoading) return@Column
        LevelCard(uiState, onOpenOrchestra)
        InstrumentSection(uiState, onOpenInstruments) { isPicking = true }
        BadgeSection(uiState.badges)
    }
}

/** 악기별 누적 연습, 기본 악기, 악기 관리. */
@Composable
private fun InstrumentSection(uiState: ProfileUiState, onOpenInstruments: () -> Unit, onPickDefault: () -> Unit) {
    Text(text = stringResource(R.string.profile_instruments), style = MaterialTheme.typography.titleSmall)
    if (uiState.instruments.isEmpty()) {
        Text(text = stringResource(R.string.log_need_instrument), style = MaterialTheme.typography.bodyMedium)
        DodoButton(onClick = onPickDefault, modifier = Modifier.height(DodoSpacing.xLarge).fillMaxWidth()) {
            Text(stringResource(R.string.log_add_instrument))
        }
        return
    }
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        uiState.instruments.forEach { InstrumentRow(it, isDefault = it.instrument.id == uiState.defaultInstrumentId) }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        val default = uiState.instruments.firstOrNull { it.instrument.id == uiState.defaultInstrumentId }?.instrument
        DodoSettingRow(
            label = stringResource(R.string.settings_default_instrument),
            modifier = Modifier.clickable(role = Role.DropdownList, onClick = onPickDefault)
        ) {
            SelectValue(default?.name.orEmpty(), default?.let { SelectDot(instrumentColor(it.color)) })
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DodoSettingRow(
            label = stringResource(R.string.instruments_title),
            modifier = Modifier.clickable(onClick = onOpenInstruments)
        ) {
            DodoValueText(stringResource(R.string.instruments_count, uiState.instruments.size))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E1012, heightDp = 900)
@Composable
private fun ProfileEmptyPreview() {
    DODORIPYOTheme {
        ProfileContent(profileUiState(emptyList(), emptyList(), null, emptyList()), {}, {}, {}, {}, {})
    }
}
