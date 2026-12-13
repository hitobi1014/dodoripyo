package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.dodoripyo.app.domain.model.Instrument

/** 연습할 악기 하나를 고르는 칩 줄. */
@Composable
fun InstrumentChips(instruments: List<Instrument>, selectedId: String?, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        instruments.forEach { instrument ->
            FilterChip(
                selected = instrument.id == selectedId,
                onClick = { onSelect(instrument.id) },
                label = { Text(instrument.name) }
            )
        }
    }
}
