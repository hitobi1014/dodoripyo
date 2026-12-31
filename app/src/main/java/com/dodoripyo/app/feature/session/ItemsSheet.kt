package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSheet
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.SessionEntry

/** 항목 목록. 눌러서 옮겨 가고, 오른쪽 손잡이로 순서를 바꾼다. 항목 추가는 목록이 길어도 아래에 고정된다. */
@Composable
internal fun ItemsSheet(session: ActiveSession, viewModel: SessionViewModel) {
    DodoSheet(onDismiss = viewModel::onDismiss) {
        Text(
            text = stringResource(R.string.session_items_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = DodoSpacing.screen)
        )
        // 끄는 동안에도 순번이 지금 보이는 순서를 따른다.
        var order by remember(session.entries) { mutableStateOf(session.entries.map { it.id }) }
        val currentId = session.entries.getOrNull(session.clock.currentIndex)?.id
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.medium)
        ) {
            if (session.entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.session_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ReorderableColumn(
                items = session.entries,
                keyOf = { it.id },
                handleDescription = { stringResource(R.string.categories_reorder, it.name) },
                onReorder = viewModel::onReorder,
                onOrderPreview = { order = it }
            ) { entry, modifier, handle ->
                ItemRow(
                    entry = entry,
                    number = order.indexOf(entry.id) + 1,
                    isCurrent = entry.id == currentId,
                    onClick = { viewModel.onSelectEntry(session.entries.indexOfFirst { it.id == entry.id }) },
                    onRemove = { viewModel.onOpen(SessionDialog.RemoveItem(entry.id)) },
                    modifier = modifier,
                    handle = handle
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DodoButton(
            onClick = { viewModel.onOpen(SessionDialog.Picker()) },
            modifier = Modifier
                .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.medium)
                .fillMaxWidth()
                .height(DodoSpacing.xLarge)
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Text(text = stringResource(R.string.items_add), modifier = Modifier.padding(start = DodoSpacing.small))
        }
    }
}

@Composable
private fun ItemRow(
    entry: SessionEntry,
    number: Int,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier,
    handle: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.card),
        color = colors.surface,
        border = BorderStroke(1.dp, if (isCurrent) colors.primary else colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .height(REORDER_ROW_HEIGHT)
                .padding(start = DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberBadge(number, isCurrent, isDone = entry.isAllDone)
            Column(modifier = Modifier.weight(1f).padding(start = DodoSpacing.medium)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) colors.primary else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.session_sets_done,
                        entry.sets.count { it.isDone },
                        entry.sets.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    stringResource(R.string.session_remove_item),
                    tint = colors.onSurfaceVariant
                )
            }
            handle()
        }
    }
}

/** 몇 번째 항목인지. 지금 항목은 강조 색으로 채우고, 다 끝낸 항목은 옅게 켠다. */
@Composable
private fun NumberBadge(number: Int, isCurrent: Boolean, isDone: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(DodoRadius.button)
    val fill = when {
        isCurrent -> colors.primary
        isDone -> colors.primaryContainer
        else -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(fill, shape)
            .border(1.dp, if (isCurrent || isDone) Color.Transparent else colors.outline, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = numberText(number.toString()),
            style = MaterialTheme.typography.labelLarge,
            color = when {
                isCurrent -> colors.onPrimary
                isDone -> colors.primary
                else -> colors.onSurfaceVariant
            }
        )
    }
}
