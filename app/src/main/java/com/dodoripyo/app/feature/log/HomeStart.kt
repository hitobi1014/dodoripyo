package com.dodoripyo.app.feature.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.CoachTarget
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSelectSheet
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.coachTarget
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.core.designsystem.instrumentIcon
import com.dodoripyo.app.core.designsystem.toOption
import com.dodoripyo.app.domain.model.Routine

/** 오늘 연습할 악기. 누르면 악기를 고르는 창이 열린다. 진행 중인 연습이 있으면 바꿀 수 없어 비워 둔다. */
@Composable
internal fun InstrumentCard(uiState: HomeUiState, actions: HomeActions) {
    if (uiState.hasActiveSession) return
    val instrument = uiState.instruments.firstOrNull { it.id == uiState.selectedId }
    if (instrument == null) {
        AddInstrumentCard(actions.onOpenInstruments)
        return
    }
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.log_instrument)
    val color = instrumentColor(instrument.color)
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = { isOpen = true },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.card),
        color = color.copy(alpha = CARD_ALPHA).compositeOver(colors.surface),
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, color.copy(alpha = BORDER_ALPHA))
    ) {
        Row(
            modifier = Modifier.padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(IconTile).background(color, RoundedCornerShape(DodoRadius.card)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(instrumentIcon(instrument.name)),
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Caption(title)
                Text(
                    text = instrument.name,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.log_instrument_change),
                    style = MaterialTheme.typography.labelLarge,
                    color = color
                )
                Icon(
                    painterResource(R.drawable.ic_expand),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
    if (isOpen) {
        DodoSelectSheet(
            title = title,
            selected = uiState.selectedId,
            options = uiState.instruments.map { it.toOption() },
            onSelect = { id -> id?.let(actions.onPickInstrument) },
            onDismiss = { isOpen = false }
        )
    }
}

private const val CARD_ALPHA = 0.10f
private const val BORDER_ALPHA = 0.5f
private const val SCRIM_END = 0.6f
private val IconTile = 56.dp

@Composable
private fun AddInstrumentCard(onClick: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth().coachTarget(CoachTarget.LOG_START)) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(text = stringResource(R.string.log_need_instrument), style = MaterialTheme.typography.bodyMedium)
            DodoButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)) {
                ButtonLabel(R.drawable.ic_add, R.string.log_add_instrument)
            }
        }
    }
}

/** 하단 메뉴 위에 떠 있는 시작 버튼 두 개. */
@Composable
internal fun StartBar(onChooseRoutine: () -> Unit, onStartFree: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val height = Modifier.height(DodoSpacing.xLarge)
    Surface(
        modifier = modifier
            // 버튼 아래 틈으로 지나가는 내용이 비치지 않게 바탕색으로 덮는다.
            .background(Brush.verticalGradient(0f to Color.Transparent, SCRIM_END to colors.background))
            .padding(
                start = DodoSpacing.medium,
                top = DodoSpacing.large,
                end = DodoSpacing.medium,
                bottom = DodoSpacing.small
            )
            .fillMaxWidth()
            .coachTarget(CoachTarget.LOG_START),
        shape = RoundedCornerShape(DodoRadius.card),
        color = colors.surfaceContainerHigh,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Row(
            modifier = Modifier.padding(DodoSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            DodoButton(onClick = onChooseRoutine, modifier = height.weight(1f)) {
                ButtonLabel(R.drawable.ic_setlist, R.string.log_start_routine)
            }
            DodoOutlinedButton(onClick = onStartFree, modifier = height.weight(1f)) {
                ButtonLabel(R.drawable.ic_add, R.string.log_start_free)
            }
        }
    }
}

@Composable
private fun ButtonLabel(icon: Int, label: Int) {
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
    Text(text = stringResource(label), maxLines = 1, modifier = Modifier.padding(start = DodoSpacing.small))
}

@Composable
internal fun RoutineChoices(uiState: HomeUiState, onPick: (Routine) -> Unit) {
    LazyColumn {
        if (uiState.routines.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.routines_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(DodoSpacing.screen)
                )
            }
        }
        items(uiState.routines, key = { it.id }) { routine ->
            val instrument = uiState.instruments.firstOrNull { it.id == uiState.instrumentFor(routine) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(routine) }
                    .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.medium)
            ) {
                Text(text = routine.name, style = MaterialTheme.typography.titleSmall)
                Caption(
                    listOfNotNull(
                        instrument?.name,
                        stringResource(R.string.categories_count, routine.entries.count { !it.isArchivedItem })
                    ).joinToString(" · ")
                )
            }
        }
    }
}
