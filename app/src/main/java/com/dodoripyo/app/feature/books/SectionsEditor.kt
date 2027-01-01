package com.dodoripyo.app.feature.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoChip
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoSwitch
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.core.designsystem.rememberToggleHaptic
import java.util.UUID

/** 섹션으로 나눌지 고르는 줄. */
@Composable
internal fun SplitCard(isSplit: Boolean, onChange: (Boolean) -> Unit) {
    val onTap = rememberToggleHaptic(isSplit)
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = isSplit, role = Role.Switch) {
                    onTap()
                    onChange(it)
                }
                .padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
                Text(text = stringResource(R.string.book_split), style = MaterialTheme.typography.titleSmall)
                Caption(stringResource(R.string.book_split_hint))
            }
            // 줄 전체가 눌리므로 스위치는 표시만 한다.
            DodoSwitch(checked = isSplit, onCheckedChange = null)
        }
    }
}

/** 섹션 목록. 줄을 누르면 이름과 번호 개수를 고치고, 끌어서 순서를 바꾼다. */
@Composable
internal fun SectionsEditor(uiState: BookEditUiState, onChange: (List<SectionForm>) -> Unit) {
    val sections = uiState.form.sections
    // 새 섹션이면 빈 키, 고치는 중이면 그 섹션의 키.
    var editingKey by rememberSaveable { mutableStateOf<String?>(null) }
    editingKey?.let { key ->
        val editing = sections.firstOrNull { it.key == key }
        SectionDialog(
            section = editing,
            usedNames = sections.map { it.name },
            onSave = { name, count ->
                onChange(
                    if (editing == null) {
                        sections + SectionForm(UUID.randomUUID().toString(), null, name, count)
                    } else {
                        sections.map { if (it.key == key) it.copy(name = name, count = count) else it }
                    }
                )
                editingKey = null
            },
            onRemove = {
                onChange(sections.filterNot { it.key == key })
                editingKey = null
            },
            onDismiss = { editingKey = null }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        if (uiState.isFirstSplit) Caption(stringResource(R.string.book_split_first))
        ReorderableColumn(
            items = sections,
            keyOf = { it.key },
            handleDescription = { stringResource(R.string.book_section_reorder, it.name) },
            onReorder = { keys -> onChange(keys.mapNotNull { key -> sections.firstOrNull { it.key == key } }) }
        ) { section, modifier, handle ->
            SectionRow(section, modifier, handle) { editingKey = section.key }
        }
        if (uiState.showErrors && !uiState.form.areSectionsValid) {
            Text(
                text = stringResource(R.string.book_section_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        DodoOutlinedButton(onClick = { editingKey = "" }, modifier = Modifier.fillMaxWidth()) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.book_section_add), Modifier.padding(start = DodoSpacing.small))
        }
    }
}

@Composable
private fun SectionRow(section: SectionForm, modifier: Modifier, handle: @Composable () -> Unit, onClick: () -> Unit) {
    DodoCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.height(REORDER_ROW_HEIGHT).padding(end = DodoSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            handle()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Caption(rangeText(section.count))
            }
            Icon(
                painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.book_section_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 예: "1~30번". */
@Composable
private fun rangeText(count: Int): String = when (count) {
    0 -> stringResource(R.string.book_section_empty)
    1 -> stringResource(R.string.book_chapter_number, 1)
    else -> stringResource(R.string.book_section_range, count)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionDialog(
    section: SectionForm?,
    usedNames: List<String>,
    onSave: (name: String, count: Int) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(section?.name.orEmpty()) }
    var countText by rememberSaveable { mutableStateOf(section?.count?.toString() ?: DEFAULT_SECTION_COUNT) }
    val count = countText.toIntOrNull()?.takeIf { it in 0..MAX_CHAPTERS }
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(if (section == null) R.string.book_section_add else R.string.book_section_edit),
        confirm = DodoDialogAction(
            text = stringResource(R.string.save),
            onClick = { count?.let { onSave(name.trim(), it) } },
            enabled = name.isNotBlank() && count != null
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        DodoTextField(name, { name = it }, stringResource(R.string.book_section_name))
        if (section == null) {
            val suggestions = stringArrayResource(R.array.book_section_suggestions).filter { it !in usedNames }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                suggestions.forEach { DodoChip(it, isSelected = it == name, onClick = { name = it }) }
            }
        }
        DodoTextField(
            value = countText,
            onValueChange = { countText = it },
            label = stringResource(R.string.book_section_count),
            error = stringResource(R.string.book_error_chapters, MAX_CHAPTERS).takeIf { count == null },
            keyboardType = KeyboardType.Number
        )
        if (section != null) {
            TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.book_section_remove), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private const val DEFAULT_SECTION_COUNT = "10"
