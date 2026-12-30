package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.SectionPlayback
import com.dodoripyo.app.domain.model.TempoSection

/**
 * 구간 재생 중에 BPM 조절 자리를 대신하는 묶음. 지금 구간의 몇 번째 마디인지와 구간마다의 마디 수를 보여 주고
 * 구간을 누르면 거기서부터 친다. [onLoopChange]가 없으면 반복 버튼을 그리지 않는다.
 */
@Composable
fun SectionPlayer(
    playback: SectionPlayback,
    beatUnit: Int,
    onSelect: (Int) -> Unit,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier,
    isCountIn: Boolean = false,
    onLoopChange: ((Boolean) -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val number = playback.currentIndex + 1
            Text(
                text = if (isCountIn) {
                    stringResource(R.string.section_counting_in, number)
                } else {
                    stringResource(
                        R.string.section_position,
                        number,
                        playback.barInSection,
                        playback.current?.bars ?: playback.barInSection
                    )
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            if (onLoopChange != null) LoopToggle(playback.isLoop, onLoopChange)
            TextButton(onClick = onTurnOff, contentPadding = PaddingValues(start = DodoSpacing.medium)) {
                Text(stringResource(R.string.section_turn_off))
            }
        }
        SectionStrip(playback, beatUnit, onSelect)
    }
}

@Composable
private fun LoopToggle(isLoop: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        checked = isLoop,
        onCheckedChange = onChange,
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isLoop) colors.primaryContainer else colors.surface,
        contentColor = if (isLoop) colors.primary else colors.onSurfaceVariant,
        border = BorderStroke(1.dp, if (isLoop) colors.primary else colors.outline)
    ) {
        Text(
            text = stringResource(if (isLoop) R.string.section_loop_on else R.string.section_loop_off),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = DodoSpacing.medium, vertical = DodoSpacing.small)
        )
    }
}

/** 구간을 순서대로 늘어놓은 줄. 지금 구간이 늘 보이게 따라간다. */
@Composable
private fun SectionStrip(playback: SectionPlayback, beatUnit: Int, onSelect: (Int) -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(playback.currentIndex) {
        // 바로 앞 구간도 함께 보이게 한 칸 왼쪽부터 보여 준다.
        state.animateScrollToItem((playback.currentIndex - 1).coerceAtLeast(0))
    }
    LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        itemsIndexed(playback.sections) { index, section ->
            SectionChip(index, section, beatUnit, isCurrent = index == playback.currentIndex) { onSelect(index) }
        }
    }
}

@Composable
private fun SectionChip(index: Int, section: TempoSection, beatUnit: Int, isCurrent: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.section_start_from, index + 1, section.bars, section.bpm)
    Surface(
        selected = isCurrent,
        onClick = onClick,
        modifier = Modifier.width(92.dp).semantics { contentDescription = description },
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isCurrent) colors.primaryContainer else colors.surface,
        contentColor = if (isCurrent) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (isCurrent) colors.primary else colors.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = DodoSpacing.small),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = DodoSpacing.small),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Caption(stringResource(R.string.section_name, index + 1))
                Text(
                    text = stringResource(R.string.section_bar_count, section.bars),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
            Text(numberText(section.bpm.toString()), style = MaterialTheme.typography.titleMedium)
            RhythmGlyph(section.rhythm, beatUnit, height = 22.dp)
        }
    }
}

/** 구간이 있는 곡에서 구간 재생을 껐을 때 다시 켜는 버튼. */
@Composable
fun SectionTurnOnButton(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    DodoOutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Text(stringResource(R.string.section_turn_on, count))
    }
}
