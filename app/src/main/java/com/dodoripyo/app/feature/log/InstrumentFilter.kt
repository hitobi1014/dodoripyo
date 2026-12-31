package com.dodoripyo.app.feature.log

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoChip
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.Instrument

/** "전체"와 악기 칩. [selectedId]가 null이면 전체다. */
@Composable
internal fun InstrumentFilter(instruments: List<Instrument>, selectedId: String?, onSelect: (String?) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        DodoChip(
            label = stringResource(R.string.home_grass_all),
            isSelected = selectedId == null,
            onClick = { onSelect(null) }
        )
        instruments.forEach { instrument ->
            DodoChip(
                label = instrument.name,
                isSelected = selectedId == instrument.id,
                onClick = { onSelect(instrument.id) }
            )
        }
    }
}
