package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSheet
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.timeText
import com.dodoripyo.app.domain.model.ItemNote
import com.dodoripyo.app.domain.model.shownNote
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal class NoteActions(
    val onAdd: (String) -> Unit,
    val onEdit: (id: String, body: String) -> Unit,
    val onPin: (id: String, isPinned: Boolean) -> Unit,
    val onDelete: (id: String) -> Unit
)

/** 항목 메모 이력. 위에서 새로 쓰고, 아래에서 지난 메모를 고치고 고정한다. 고정한 것은 맨 위에 온다. */
@Composable
internal fun NotesSheet(itemName: String, notes: List<ItemNote>, actions: NoteActions, onDismiss: () -> Unit) {
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    DodoSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = DodoSpacing.screen, end = DodoSpacing.screen, bottom = DodoSpacing.large),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Column {
                Text(text = stringResource(R.string.session_memo_title), style = MaterialTheme.typography.titleLarge)
                Caption(itemName)
            }
            NoteComposer(actions.onAdd)
            if (notes.isEmpty()) {
                Caption(stringResource(R.string.note_empty))
            } else {
                Text(
                    text = stringResource(R.string.note_history, notes.size),
                    style = MaterialTheme.typography.titleSmall
                )
                Caption(stringResource(R.string.note_pin_hint))
            }
            val shown = notes.shownNote()
            (listOfNotNull(shown) + notes.filter { it.id != shown?.id }).forEach { note ->
                key(note.id) {
                    if (note.id == editingId) {
                        NoteEditor(
                            initial = note.body,
                            onSave = {
                                actions.onEdit(note.id, it)
                                editingId = null
                            },
                            onCancel = { editingId = null }
                        )
                    } else {
                        NoteRow(
                            note = note,
                            onEdit = { editingId = note.id },
                            onPin = { actions.onPin(note.id, !note.isPinned) },
                            onDelete = { deletingId = note.id }
                        )
                    }
                }
            }
        }
    }
    val deleting = notes.firstOrNull { it.id == deletingId } ?: return
    DeleteNoteDialog(
        onConfirm = {
            actions.onDelete(deleting.id)
            deletingId = null
        },
        onDismiss = { deletingId = null }
    )
}

@Composable
private fun NoteComposer(onAdd: (String) -> Unit) {
    var body by rememberSaveable { mutableStateOf("") }
    DodoTextField(
        value = body,
        onValueChange = { body = it },
        label = null,
        placeholder = stringResource(R.string.note_hint),
        singleLine = false,
        minLines = 2
    )
    DodoButton(
        onClick = { onAdd(body) },
        enabled = body.isNotBlank(),
        modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
    ) { Text(stringResource(R.string.note_save)) }
}

@Composable
private fun NoteEditor(initial: String, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var body by rememberSaveable { mutableStateOf(initial) }
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        DodoTextField(
            value = body,
            onValueChange = { body = it },
            label = stringResource(R.string.note_edit),
            singleLine = false,
            minLines = 2
        )
        Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
            DodoOutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.cancel))
            }
            DodoButton(onClick = { onSave(body) }, enabled = body.isNotBlank(), modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

@Composable
private fun NoteRow(note: ItemNote, onEdit: () -> Unit, onPin: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.card),
        color = if (note.isPinned) colors.primaryContainer else colors.surface,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, if (note.isPinned) colors.primary else colors.outlineVariant)
    ) {
        Column(modifier = Modifier.clickable(onClickLabel = stringResource(R.string.note_edit), onClick = onEdit)) {
            Row(
                modifier = Modifier.padding(start = DodoSpacing.card),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = writtenAtText(note.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (note.isPinned) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPin) {
                    Icon(
                        painterResource(if (note.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin),
                        stringResource(if (note.isPinned) R.string.note_unpin else R.string.note_pin),
                        tint = if (note.isPinned) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        stringResource(R.string.note_delete),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = note.body,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(
                    start = DodoSpacing.card,
                    end = DodoSpacing.card,
                    bottom = DodoSpacing.medium
                )
            )
        }
    }
}

@Composable
private fun DeleteNoteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.note_delete_title),
        confirm = DodoDialogAction(stringResource(R.string.session_delete_action), onConfirm, isDanger = true),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss),
        icon = R.drawable.ic_delete,
        message = stringResource(R.string.note_delete_message)
    )
}

/** "12월 31일 (목) 오후 4:20". 언제 쓴 메모인지 헷갈리지 않게 오늘, 어제로 줄이지 않는다. */
@Composable
private fun writtenAtText(createdAt: Long): String {
    val written = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault())
    val pattern =
        if (written.year == LocalDate.now().year) R.string.note_date_pattern else R.string.note_date_year_pattern
    val date = DateTimeFormatter.ofPattern(stringResource(pattern), Locale.KOREA).format(written)
    return "$date ${timeText(written.toLocalTime())}"
}
