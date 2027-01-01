package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.common.MAX_DURATION_MINUTES
import com.dodoripyo.app.core.common.parseDurationInput
import com.dodoripyo.app.core.common.toDurationText
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoNumberField
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSheet
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.NumberInputStyle
import com.dodoripyo.app.core.designsystem.amountText
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.RecentRecord
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

private const val MAX_REPS = 999
private const val MAX_SECONDS = MAX_DURATION_MINUTES * 60 + 59
private const val MINUTE = 60
private const val REPS_DIGITS = 3
private val TimeSteps = listOf(-5, -1, 1, 5)
private val ValueHeight = 72.dp
private val BpmFieldWidth = 104.dp

/** 아이콘 버튼 안쪽의 빈 자리. 보이는 테두리를 창의 여백에 맞출 때 쓴다. */
private val MiniButtonInset = 4.dp
private val IconButtonInset = 12.dp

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

    val save = { value?.takeIf { bpmValid }?.let { viewModel.onSetSaved(set.id, it, bpmValue, set.isDone) } }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = listOfNotNull(
                set.chapter?.let { stringResource(R.string.book_chapter_number, it.number) },
                stringResource(R.string.session_set_edit_title, number)
            ).joinToString(" · "),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        MiniButton(
            icon = R.drawable.ic_delete,
            label = R.string.session_delete_set,
            onClick = { viewModel.onRemoveSet(set.id) },
            modifier = Modifier.offset(x = MiniButtonInset),
            tint = MaterialTheme.colorScheme.error
        )
    }

    // BPM 칸이 있으면 키보드의 다음 버튼이 그리로 가고, 없으면 바로 저장한다.
    val onDone: (() -> Unit)? = if (set.isDone) null else ({ save() })
    val valueModifier = Modifier.onFocusChanged { focused = it.hasFocus }
    if (isReps) {
        RepsInput(
            text = text,
            onTextChange = { text = it.filter(Char::isDigit).take(REPS_DIGITS).trimStart('0') },
            onStep = { delta -> text = ((text.toIntOrNull() ?: 0) + delta).coerceIn(1, MAX_REPS).toString() },
            onDone = onDone,
            modifier = valueModifier
        )
    } else {
        TimeInput(
            text = text,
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
            onDone = onDone,
            modifier = valueModifier
        )
    }

    // 값을 치는 동안에는 키보드 자리를 비운다. BPM은 끝낸 세트에만 남는다.
    if (set.isDone || !focused) {
        DodoCard(modifier = Modifier.fillMaxWidth()) {
            if (set.isDone) {
                BpmRow(bpm, isError = !bpmValid, onDone = { save() }) {
                    bpm = it.filter(Char::isDigit).take(REPS_DIGITS)
                }
            }
            if (set.isDone && !focused) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (!focused) RecentRow(previous) { viewModel.onShowRecent(set.id, entry.itemId, set.chapterId) }
        }
    }
    DodoButton(
        onClick = { save() },
        enabled = value != null && bpmValid,
        modifier = Modifier.fillMaxWidth().padding(top = DodoSpacing.tiny).height(56.dp)
    ) { Text(text = stringResource(R.string.confirm), style = MaterialTheme.typography.titleSmall) }
}

/** 숫자 칸 양옆에 같은 높이의 −, + 버튼. */
@Composable
private fun RepsInput(
    text: String,
    onTextChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    onDone: (() -> Unit)?,
    modifier: Modifier
) {
    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        StepButton(stringResource(R.string.session_reps_minus_cd), { onStep(-1) }, Modifier.size(ValueHeight)) {
            Icon(painterResource(R.drawable.ic_remove), contentDescription = null)
        }
        DodoNumberField(
            value = text,
            onValueChange = onTextChange,
            label = stringResource(R.string.session_value_field_cd),
            unit = stringResource(R.string.session_reps_unit),
            style = NumberInputStyle,
            minHeight = ValueHeight,
            onDone = onDone,
            modifier = modifier.weight(1f)
        )
        StepButton(stringResource(R.string.session_reps_plus_cd), { onStep(1) }, Modifier.size(ValueHeight)) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
        }
    }
}

@Composable
private fun TimeInput(
    text: String,
    isTooLarge: Boolean,
    onTextChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    onDone: (() -> Unit)?,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        DodoNumberField(
            value = text,
            onValueChange = onTextChange,
            label = stringResource(R.string.session_value_field_cd),
            style = NumberInputStyle,
            minHeight = ValueHeight,
            isError = isTooLarge,
            onDone = onDone,
            modifier = modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
            TimeSteps.forEach { minutes ->
                val isMinus = minutes < 0
                val amount = stringResource(R.string.session_step_minutes, abs(minutes))
                StepButton(
                    description = stringResource(
                        if (isMinus) R.string.session_step_minus_cd else R.string.session_step_plus_cd,
                        amount
                    ),
                    onClick = { onStep(minutes * MINUTE) },
                    modifier = Modifier.weight(1f).height(DodoSpacing.xLarge)
                ) {
                    Text(
                        text = stringResource(
                            if (isMinus) R.string.session_step_minus else R.string.session_step_plus,
                            abs(minutes)
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        Text(
            text = stringResource(if (isTooLarge) R.string.session_time_too_large else R.string.session_time_hint),
            style = MaterialTheme.typography.bodySmall,
            color = if (isTooLarge) colors.error else colors.onSurfaceVariant
        )
    }
}

@Composable
private fun StepButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = description },
        shape = RoundedCornerShape(DodoRadius.button),
        color = colors.surface,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun BpmRow(bpm: String, isError: Boolean, onDone: () -> Unit, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val name = stringResource(R.string.session_bpm_unit)
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            start = DodoSpacing.card,
            end = DodoSpacing.small,
            top = DodoSpacing.small,
            bottom = DodoSpacing.small
        ),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (isError) {
                    stringResource(R.string.session_bpm_error, MetronomeSettings.MIN_BPM, MetronomeSettings.MAX_BPM)
                } else {
                    stringResource(R.string.session_bpm_hint)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) colors.error else colors.onSurfaceVariant
            )
        }
        DodoNumberField(
            value = bpm,
            onValueChange = onChange,
            label = name,
            isError = isError,
            onDone = onDone,
            modifier = Modifier.width(BpmFieldWidth)
        )
    }
}

@Composable
private fun RecentRow(previous: PreviousRecord?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    DodoSettingRow(stringResource(R.string.session_recent_records), Modifier.clickable(onClick = onClick)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (previous != null && previous.values.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.session_recent_last, previous.values.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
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
        IconButton(onClick = onBack, modifier = Modifier.offset(x = -IconButtonInset)) {
            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
        }
        Column(modifier = Modifier.offset(x = -DodoSpacing.small)) {
            Text(
                text = stringResource(R.string.session_recent_records),
                style = MaterialTheme.typography.titleLarge
            )
            Caption(entry.name)
        }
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
