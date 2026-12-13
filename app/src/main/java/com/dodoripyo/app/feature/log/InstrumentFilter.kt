package com.dodoripyo.app.feature.log

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.Instrument

/** "전체"와 악기 칩. [selectedId]가 null이면 전체다. */
@Composable
internal fun InstrumentFilter(instruments: List<Instrument>, selectedId: String?, onSelect: (String?) -> Unit) {
    val colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        FilterChip(
            selected = selectedId == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.home_grass_all)) },
            colors = colors
        )
        instruments.forEach { instrument ->
            FilterChip(
                selected = selectedId == instrument.id,
                onClick = { onSelect(instrument.id) },
                label = { Text(instrument.name) },
                colors = colors
            )
        }
    }
}
