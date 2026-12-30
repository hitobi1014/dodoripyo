package com.dodoripyo.app.feature.library

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.domain.model.ItemCategory

/** 카테고리 추가([category]가 null)·이름 변경 창. */
@Composable
internal fun CategoryDialog(
    category: ItemCategory?,
    onSave: (String) -> Unit,
    onArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable(category?.id) { mutableStateOf(category?.name.orEmpty()) }
    val title = if (category == null) R.string.categories_add else R.string.categories_edit

    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(title),
        confirm = DodoDialogAction(
            text = stringResource(R.string.save),
            onClick = { onSave(name) },
            enabled = name.isNotBlank()
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        DodoTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.categories_name)
        )
        if (category != null) {
            TextButton(onClick = onArchive) { Text(stringResource(R.string.categories_archive)) }
        }
    }
}

@Composable
internal fun ArchiveConfirmDialog(category: ItemCategory, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.categories_archive_title, category.name),
        confirm = DodoDialogAction(stringResource(R.string.categories_archive), onConfirm),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss),
        icon = R.drawable.ic_archive,
        message = stringResource(R.string.categories_archive_message, category.itemCount)
    )
}
