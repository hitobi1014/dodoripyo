package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.SectionPlayback
import com.dodoripyo.app.domain.model.TempoSection

/**
 * 구간 재생 중에 BPM 조절 자리를 대신하는 묶음. 지금 구간과 마디, 다음 BPM을 보여 주고
 * 구간을 누르면 거기서부터 친다. [onLoopChange]가 없으면 반복 스위치를 그리지 않는다.
 */
@Composable
fun SectionPlayer(
    playback: SectionPlayback,
    beatUnit: Int,
    onSelect: (Int) -> Unit,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier,
    onLoopChange: ((Boolean) -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.section_position,
                    playback.currentIndex + 1,
                    playback.sections.size,
                    playback.currentBar
                ),
                style = MaterialTheme.typography.titleSmall
            )
            val next = playback.next
            Caption(
                if (next == null) {
                    stringResource(R.string.section_last)
                } else {
                    stringResource(R.string.section_next, next.bpm)
                }
            )
        }
        SectionStrip(playback, beatUnit, onSelect)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (onLoopChange == null) Arrangement.End else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onLoopChange != null) {
                Row(
                    modifier = Modifier
                        .toggleable(playback.isLoop, role = Role.Switch, onValueChange = onLoopChange)
                        .heightIn(min = DodoSpacing.xLarge),
                    horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(checked = playback.isLoop, onCheckedChange = null)
                    Text(stringResource(R.string.section_loop), style = MaterialTheme.typography.bodyMedium)
                }
            }
            TextButton(onClick = onTurnOff) { Text(stringResource(R.string.section_turn_off)) }
        }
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
    val description = stringResource(R.string.section_start_from, index + 1, section.bpm)
    Surface(
        selected = isCurrent,
        onClick = onClick,
        modifier = Modifier.width(76.dp).semantics { contentDescription = description },
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isCurrent) colors.primaryContainer else colors.surface,
        contentColor = if (isCurrent) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (isCurrent) colors.primary else colors.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = DodoSpacing.small),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Caption(stringResource(R.string.section_name, index + 1))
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
