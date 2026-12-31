package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.common.MAX_DURATION_MINUTES
import com.dodoripyo.app.core.common.parseDurationInput
import com.dodoripyo.app.core.common.toDurationText
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSheet
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.amountText
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.dodoFieldColors
import com.dodoripyo.app.core.designsystem.rememberSelectAllField
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.RecentRecord
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val MAX_REPS = 999
private const val MAX_SECONDS = MAX_DURATION_MINUTES * 60 + 59
private const val MINUTE = 60
private const val FIVE_MINUTES = 300
private const val REPS_DIGITS = 3

/** 세트를 누르면 아래에서 올라오는 시트. 값을 고치고, 최근 기록을 보고, 세트를 지운다. */
@Composable
internal fun SetSheet(
    number: Int,
    set: SessionSet,
    entry: SessionEntry,
    recentOf: String?,
    records: List<RecentRecord>,
    previous: PreviousRecord?,
    viewModel: SessionViewModel
) {
    DodoSheet(onDismiss = viewModel::onDismiss) {
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DodoSpacing.screen)
                .padding(bottom = DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            if (recentOf == null) {
                SetEditor(number, set, entry, previous, viewModel)
            } else {
                RecentRecords(entry, records) { viewModel.onHideRecent(set.id) }
            }
        }
    }
}

@Composable
private fun SetEditor(
    number: Int,
    set: SessionSet,
    entry: SessionEntry,
    previous: PreviousRecord?,
    viewModel: SessionViewModel
) {
    val isReps = entry.type == ItemType.REPS
    val initial = if (set.isDone) set.actual else set.target
    var text by rememberSaveable(set.id) {
        mutableStateOf(if (isReps) initial.toString() else initial.toDurationText())
    }
    var bpm by rememberSaveable(set.id) { mutableStateOf(set.bpm?.toString().orEmpty()) }
    var tooLarge by rememberSaveable(set.id) { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }

    val value = if (isReps) {
        text.toIntOrNull()?.takeIf { it in 1..MAX_REPS }
    } else {
        parseDurationInput(text, text).seconds.takeIf { it in 1..MAX_SECONDS }
    }
    val bpmValue = bpm.toIntOrNull()?.takeIf { it in MetronomeSettings.MIN_BPM..MetronomeSettings.MAX_BPM }
    val bpmValid = !set.isDone || bpm.isBlank() || bpmValue != null

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = listOfNotNull(
                set.chapter?.let { stringResource(R.string.book_chapter_number, it.number) },
                stringResource(R.string.session_set_edit_title, number)
            ).joinToString(" · "),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { viewModel.onRemoveSet(set.id) }) {
            Icon(painterResource(R.drawable.ic_delete), null, tint = MaterialTheme.colorScheme.error)
            Text(
                text = stringResource(R.string.session_delete_action),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = DodoSpacing.tiny)
            )
        }
    }

    if (isReps) {
        RepsInput(
            text = text,
            isFocused = focused,
            onTextChange = { text = it.filter(Char::isDigit).take(REPS_DIGITS).trimStart('0') },
            onStep = { delta -> text = ((text.toIntOrNull() ?: 0) + delta).coerceIn(1, MAX_REPS).toString() },
            onFocusChange = { focused = it }
        )
    } else {
        TimeInput(
            text = text,
            isFocused = focused,
            isTooLarge = tooLarge,
            onTextChange = {
                val result = parseDurationInput(text, it)
                text = result.text
                tooLarge = result.isTooLarge
            },
            onStep = { delta ->
                val seconds = (parseDurationInput(text, text).seconds + delta).coerceIn(0, MAX_SECONDS)
                text = seconds.toDurationText()
                tooLarge = false
            },
            onFocusChange = { focused = it }
        )
    }

    // BPM은 끝낸 세트에만 남는다.
    if (set.isDone) {
        val bpmField = rememberSelectAllField(bpm) { bpm = it.filter(Char::isDigit).take(REPS_DIGITS) }
        OutlinedTextField(
            shape = MaterialTheme.shapes.medium,
            value = bpmField.value,
            onValueChange = bpmField.onValueChange,
            interactionSource = bpmField.interactionSource,
            label = { Text(stringResource(R.string.session_bpm_label)) },
            isError = !bpmValid,
            singleLine = true,
            colors = dodoFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().onFocusChanged { bpmField.onFocusChange(it.isFocused) }
        )
    }
    if (!focused) {
        RecentLink(previous) { viewModel.onShowRecent(set.id, entry.itemId, set.chapterId) }
    }
    DodoButton(
        onClick = { value?.let { viewModel.onSetSaved(set.id, it, bpmValue, set.isDone) } },
        enabled = value != null && bpmValid,
        modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
    ) { Text(stringResource(R.string.confirm)) }
}

@Composable
private fun RepsInput(
    text: String,
    isFocused: Boolean,
    onTextChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    onFocusChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepButton(R.drawable.ic_remove, stringResource(R.string.session_reps_minus_cd)) { onStep(-1) }
            ValueField(
                text,
                isFocused,
                false,
                onTextChange,
                onFocusChange,
                Modifier.width(140.dp),
                suffix = stringResource(R.string.session_reps_unit)
            )
            StepButton(R.drawable.ic_add, stringResource(R.string.session_reps_plus_cd)) { onStep(1) }
        }
        Text(
            text = stringResource(R.string.session_value_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimeInput(
    text: String,
    isFocused: Boolean,
    isTooLarge: Boolean,
    onTextChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    onFocusChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ValueField(text, isFocused, isTooLarge, onTextChange, onFocusChange, Modifier.fillMaxWidth(), placeholder = "0:00")
    Text(
        text = when {
            isTooLarge -> stringResource(R.string.session_time_too_large)
            isFocused -> stringResource(R.string.session_time_hint_focus)
            else -> stringResource(R.string.session_time_hint)
        },
        style = MaterialTheme.typography.bodySmall,
        color = when {
            isTooLarge -> colors.error
            isFocused -> colors.primary
            else -> colors.onSurfaceVariant
        },
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
    // 입력하는 동안에는 키보드 자리를 비운다.
    if (!isFocused) {
        listOf(MINUTE to 1, FIVE_MINUTES to 5).forEach { (seconds, minutes) ->
            val label = stringResource(R.string.session_step_minutes, minutes)
            StepBar(
                label = label,
                minusDescription = stringResource(R.string.session_step_minus_cd, label),
                plusDescription = stringResource(R.string.session_step_plus_cd, label),
                onMinus = { onStep(-seconds) },
                onPlus = { onStep(seconds) }
            )
        }
    }
}

@Composable
private fun ValueField(
    text: String,
    isFocused: Boolean,
    isError: Boolean,
    onTextChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    placeholder: String = ""
) {
    val colors = MaterialTheme.colorScheme
    val borderColor = when {
        isError -> colors.error
        isFocused -> colors.primary
        else -> colors.outline
    }
    val description = stringResource(R.string.session_value_field_cd)
    val field = rememberSelectAllField(text, onTextChange)
    BasicTextField(
        value = field.value,
        onValueChange = field.onValueChange,
        interactionSource = field.interactionSource,
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineMedium.copy(
            color = if (isError) colors.error else colors.onSurface,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
            .height(64.dp)
            .onFocusChanged {
                field.onFocusChange(it.isFocused)
                onFocusChange(it.isFocused)
            }
            .border(
                BorderStroke(
                    if (isFocused ||
                        isError
                    ) {
                        2.dp
                    } else {
                        1.dp
                    },
                    borderColor
                ),
                RoundedCornerShape(DodoRadius.card)
            )
            .semantics { contentDescription = description },
        decorationBox = { inner ->
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = DodoSpacing.card),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (text.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.headlineMedium, color = colors.outline)
                    }
                    inner()
                }
                if (suffix != null) {
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = DodoSpacing.tiny)
                    )
                }
            }
        }
    )
}

@Composable
private fun StepButton(icon: Int, description: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.size(56.dp),
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Box(modifier = Modifier.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = description)
        }
    }
}

/** "− 1분 +" 모양의 점선 막대. 세트 추가·삭제 막대와 같은 모양이다. */
@Composable
private fun StepBar(
    label: String,
    minusDescription: String,
    plusDescription: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .border(BorderStroke(1.dp, colors.outline), RoundedCornerShape(DodoRadius.card)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMinus) { Icon(painterResource(R.drawable.ic_remove), minusDescription) }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onPlus) { Icon(painterResource(R.drawable.ic_add), plusDescription) }
    }
}

@Composable
private fun RecentLink(previous: PreviousRecord?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(DodoRadius.card),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = DodoSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.session_recent_records),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (previous != null && previous.values.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.session_recent_last, previous.values.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primary
                )
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = colors.primary)
        }
    }
}

/** 같은 시트 안에서 보여 주는 최근 기록. 날짜, 세트별 값, 세트 수와 합계. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentRecords(entry: SessionEntry, records: List<RecentRecord>, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        Text(
            text = stringResource(R.string.session_recent_title, entry.name),
            style = MaterialTheme.typography.titleLarge
        )
    }
    Text(
        text = stringResource(
            if (entry.type ==
                ItemType.REPS
            ) {
                R.string.session_recent_subtitle_reps
            } else {
                R.string.session_recent_subtitle_time
            },
            records.size.coerceAtLeast(1)
        ),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    if (records.isEmpty()) {
        Text(stringResource(R.string.session_recent_empty), style = MaterialTheme.typography.bodyMedium)
    }
    records.forEach { record ->
        val date = Instant.ofEpochMilli(record.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DodoRadius.card),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Row(
                modifier = Modifier.heightIn(
                    min = 60.dp
                ).padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dayText(date, today),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(72.dp)
                )
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
                ) {
                    record.values.forEach { RecordChip(amountText(entry.type, it)) }
                }
                Text(
                    text = stringResource(
                        R.string.session_recent_total,
                        record.values.size,
                        amountText(entry.type, record.values.sum())
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecordChip(text: String) {
    Surface(
        shape = RoundedCornerShape(DodoRadius.chip),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = DodoSpacing.small, vertical = DodoSpacing.tiny)
        )
    }
}
