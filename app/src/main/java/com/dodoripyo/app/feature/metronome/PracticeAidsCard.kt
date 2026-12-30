package com.dodoripyo.app.feature.metronome

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.PickerSheet
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.TempoTrainer

/** 예비 박과 템포 올리기. */
@Composable
internal fun PracticeAidsCard(
    aids: PracticeAids,
    /** 구간 재생 중에는 템포 올리기를 쓰지 않는다. */
    isTrainerPaused: Boolean,
    onCountInChange: (Int) -> Unit,
    onTrainerChange: (TempoTrainer) -> Unit
) {
    var isTrainerOpen by rememberSaveable { mutableStateOf(false) }
    val trainer = aids.trainer
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        CountInRow(aids.countInBars, onCountInChange)
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        DodoSettingRow(stringResource(R.string.metronome_trainer), Modifier.clickable { isTrainerOpen = true }) {
            DodoValueText(
                when {
                    !trainer.isOn -> stringResource(R.string.metronome_off)
                    isTrainerPaused -> stringResource(R.string.metronome_trainer_paused)
                    else -> stringResource(R.string.metronome_trainer_range, trainer.startBpm, trainer.targetBpm)
                }
            )
        }
    }
    if (isTrainerOpen) {
        TrainerSheet(trainer, onTrainerChange) { isTrainerOpen = false }
    }
}

@Composable
internal fun CountInRow(bars: Int, onChange: (Int) -> Unit) {
    DodoMenuRow(
        label = stringResource(R.string.metronome_count_in),
        selected = bars,
        options = (0..PracticeAids.MAX_COUNT_IN_BARS).map { option ->
            option to if (option == 0) {
                stringResource(R.string.metronome_off)
            } else {
                stringResource(R.string.metronome_bars, option)
            }
        },
        onSelect = onChange
    )
}

@Composable
private fun TrainerSheet(trainer: TempoTrainer, onChange: (TempoTrainer) -> Unit, onDismiss: () -> Unit) {
    PickerSheet(stringResource(R.string.metronome_trainer), onDismiss) {
        DodoSettingRow(
            label = stringResource(R.string.metronome_trainer_use),
            modifier = Modifier.clickable { onChange(trainer.copy(isOn = !trainer.isOn)) }
        ) {
            Switch(checked = trainer.isOn, onCheckedChange = { onChange(trainer.copy(isOn = it)) })
        }
        Stepper(R.string.metronome_trainer_start, trainer.startBpm, listOf(5, 1)) {
            onChange(trainer.copy(startBpm = it).coerced())
        }
        Stepper(R.string.metronome_trainer_target, trainer.targetBpm, listOf(5, 1)) {
            onChange(trainer.copy(targetBpm = it).coerced())
        }
        Stepper(R.string.metronome_trainer_step, trainer.step, listOf(1)) {
            onChange(trainer.copy(step = it).coerced())
        }
        Stepper(R.string.metronome_trainer_every, trainer.everyBars, listOf(1)) {
            onChange(trainer.copy(everyBars = it).coerced())
        }
        Caption(stringResource(R.string.metronome_trainer_hint))
    }
}

/** 이름과 값, 양옆의 올리고 내리는 버튼. [steps]는 바깥쪽부터의 폭. */
@Composable
private fun Stepper(label: Int, value: Int, steps: List<Int>, onChange: (Int) -> Unit) {
    val name = stringResource(label)
    DodoSettingRow(name) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEach { StepButton(name, -it) { onChange(value - it) } }
            Text(
                text = numberText(value.toString()),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(56.dp)
            )
            steps.reversed().forEach { StepButton(name, it) { onChange(value + it) } }
        }
    }
}

@Composable
private fun StepButton(name: String, delta: Int, onClick: () -> Unit) {
    val text = if (delta > 0) "+$delta" else "−${-delta}"
    OutlinedIconButton(
        onClick = onClick,
        shape = RoundedCornerShape(DodoRadius.button),
        modifier = Modifier.size(44.dp).semantics { contentDescription = "$name $text" }
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
