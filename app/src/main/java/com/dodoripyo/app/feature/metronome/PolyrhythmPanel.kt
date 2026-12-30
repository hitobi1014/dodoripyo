package com.dodoripyo.app.feature.metronome

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.BpmInputDialog
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.SOUND_LABELS
import com.dodoripyo.app.core.designsystem.neonGlow
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PolyrhythmLine

/** 끈 줄은 소리만 나지 않고 박은 흐르므로 흐리게 남겨 둔다. */
private const val OFF_ALPHA = 0.4f

/** 두 줄을 같은 너비로 겹쳐 그려 어디서 만나고 엇갈리는지 보여 준다. */
@Composable
internal fun PolyrhythmBoxes(polyrhythm: Polyrhythm, currentUpper: Int?, currentLower: Int?) {
    val description = stringResource(
        R.string.poly_boxes_description,
        polyrhythm.upper.count,
        polyrhythm.lower.count
    )
    Column(
        // 박마다 바뀌는 칸을 하나씩 읽지 않고 비율만 알려 준다.
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        LineBoxes(polyrhythm.upper, currentUpper, isUpper = true)
        LineBoxes(polyrhythm.lower, currentLower, isUpper = false)
    }
}

@Composable
private fun LineBoxes(line: PolyrhythmLine, current: Int?, isUpper: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth().alpha(if (line.isOn) 1f else OFF_ALPHA)) {
        repeat(line.count) { slot ->
            val isCurrent = slot == current
            // 간격을 칸 안쪽에 두어야 두 줄의 시작 위치가 실제 박 비율과 맞는다.
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DodoSpacing.tiny / 2)
                    .height(DodoSpacing.xLarge)
                    .then(if (isCurrent) Modifier.neonGlow(colors.primary) else Modifier),
                shape = RoundedCornerShape(DodoRadius.button),
                color = if (isUpper) colors.primary else colors.surface,
                contentColor = if (isUpper) colors.onPrimary else colors.onSurface,
                border = when {
                    isCurrent -> BorderStroke(3.dp, colors.onSurface)
                    isUpper -> null
                    else -> BorderStroke(1.dp, colors.outline)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = (slot + 1).toString(), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** 자주 쓰는 비율. 다른 비율은 아래 카드에서 줄마다 맞춘다. */
@Composable
internal fun RatioChips(polyrhythm: Polyrhythm, onSelect: (Int, Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        Polyrhythm.COMMON_RATIOS.forEach { (upper, lower) ->
            val isSelected = polyrhythm.upper.count == upper && polyrhythm.lower.count == lower
            val description = stringResource(R.string.poly_ratio_description, upper, lower)
            Surface(
                selected = isSelected,
                onClick = { onSelect(upper, lower) },
                modifier = Modifier.weight(1f).semantics { contentDescription = description },
                shape = RoundedCornerShape(DodoRadius.button),
                color = if (isSelected) colors.primaryContainer else colors.surface,
                contentColor = if (isSelected) colors.primary else colors.onSurface,
                border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline)
            ) {
                Box(modifier = Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.poly_ratio, upper, lower),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

/** 아랫줄의 BPM. 윗줄이 얼마나 빠른지도 함께 알려 준다. */
@Composable
internal fun PolyrhythmBpm(polyrhythm: Polyrhythm, isCountIn: Boolean, onBpmChange: (Int) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    if (isEditing) {
        BpmInputDialog(
            bpm = polyrhythm.bpm,
            onConfirm = {
                onBpmChange(it)
                isEditing = false
            },
            onDismiss = { isEditing = false }
        )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = polyrhythm.bpm.toString(),
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.clickable(onClickLabel = stringResource(R.string.metronome_bpm_input_title)) {
                isEditing = true
            }
        )
        Text(
            text = if (isCountIn) {
                stringResource(R.string.metronome_counting_in)
            } else {
                stringResource(R.string.poly_bpm_caption, polyrhythm.upperBpm)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 줄마다 횟수, 켜고 끄기, 소리, 음량. */
@Composable
internal fun PolyrhythmLinesCard(
    polyrhythm: Polyrhythm,
    onUpperChange: (PolyrhythmLine) -> Unit,
    onLowerChange: (PolyrhythmLine) -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        LineSettings(R.string.poly_upper, polyrhythm.upper, onUpperChange)
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        LineSettings(R.string.poly_lower, polyrhythm.lower, onLowerChange)
    }
}

@Composable
private fun LineSettings(@StringRes nameRes: Int, line: PolyrhythmLine, onChange: (PolyrhythmLine) -> Unit) {
    val name = stringResource(nameRes)
    Column(modifier = Modifier.padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            CountButton(
                iconRes = R.drawable.ic_remove,
                description = stringResource(R.string.poly_count_minus, name),
                enabled = line.count > PolyrhythmLine.COUNT_RANGE.first
            ) { onChange(line.copy(count = line.count - 1)) }
            val countDescription = stringResource(R.string.poly_count_description, name, line.count)
            Text(
                text = numberText(line.count.toString()),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(DodoSpacing.xLarge).semantics { contentDescription = countDescription }
            )
            CountButton(
                iconRes = R.drawable.ic_add,
                description = stringResource(R.string.poly_count_plus, name),
                enabled = line.count < PolyrhythmLine.COUNT_RANGE.last
            ) { onChange(line.copy(count = line.count + 1)) }
            val switchDescription = stringResource(R.string.poly_sound_on, name)
            Switch(
                checked = line.isOn,
                onCheckedChange = { onChange(line.copy(isOn = it)) },
                modifier = Modifier
                    .padding(start = DodoSpacing.card)
                    .semantics { contentDescription = switchDescription }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoundMenu(name, line) { onChange(it) }
            val volumeDescription = stringResource(R.string.poly_volume, name)
            Slider(
                value = line.volume,
                onValueChange = { onChange(line.copy(volume = it)) },
                enabled = line.isOn,
                colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = DodoSpacing.card)
                    .semantics { contentDescription = volumeDescription }
            )
        }
    }
}

@Composable
private fun SoundMenu(name: String, line: PolyrhythmLine, onChange: (PolyrhythmLine) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val label = stringResource((SOUND_LABELS.firstOrNull { it.first == line.sound } ?: SOUND_LABELS.first()).second)
    val description = stringResource(R.string.poly_sound_description, name, label)
    Box(modifier = Modifier.width(112.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DodoRadius.button))
                .clickable(role = Role.Button) { isOpen = true }
                .heightIn(min = DodoSpacing.xLarge)
                .semantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Icon(painterResource(R.drawable.ic_expand), contentDescription = null, Modifier.size(18.dp))
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            SOUND_LABELS.forEach { (sound, labelRes) ->
                DropdownMenuItem(
                    text = { Text(stringResource(labelRes)) },
                    onClick = {
                        onChange(line.copy(sound = sound))
                        isOpen = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CountButton(iconRes: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(DodoRadius.button),
        modifier = Modifier.size(44.dp)
    ) {
        Icon(painterResource(iconRes), contentDescription = description)
    }
}
