package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.PracticeItem

/**
 * 여러 항목을 체크해 고른 순서대로 한 번에 더하는 시트. 카테고리 칩으로 거르고, 체크한 항목에는 순서가 붙는다.
 * [startsPractice]가 true면 첫 항목을 더하는 시작 화면이라 버튼 문구가 "연습 시작"이다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemMultiPickerSheet(
    groups: List<ItemGroup>,
    startsPractice: Boolean,
    onConfirm: (List<PracticeItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val all = groups.flatMap { it.items }
    val shown = groups.filter { categoryId == null || it.category.id == categoryId }.flatMap { it.items }

    // 반만 펼쳐진 채로 열리면 아래쪽 버튼이 화면 밖에 있어, 처음부터 끝까지 펼친다.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(text = stringResource(R.string.picker_multi_title), style = MaterialTheme.typography.titleLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                item {
                    FilterChip(
                        selected = categoryId == null,
                        onClick = { categoryId = null },
                        label = { Text(stringResource(R.string.picker_filter_all)) }
                    )
                }
                items(groups, key = { it.category.id }) { group ->
                    FilterChip(
                        selected = categoryId == group.category.id,
                        onClick = { categoryId = group.category.id },
                        label = { Text(group.category.name) }
                    )
                }
            }
            Text(
                text = stringResource(R.string.picker_multi_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (shown.isEmpty()) {
                Text(stringResource(R.string.picker_empty), style = MaterialTheme.typography.bodyMedium)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
            ) {
                items(shown, key = { it.id }) { item ->
                    val order = selectedIds.indexOf(item.id) + 1
                    MultiPickerRow(item, order) {
                        selectedIds = if (order > 0) selectedIds - item.id else selectedIds + item.id
                    }
                }
            }
            val count = selectedIds.size
            DodoButton(
                onClick = { onConfirm(selectedIds.mapNotNull { id -> all.firstOrNull { it.id == id } }) },
                enabled = count > 0,
                modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
            ) {
                Text(
                    stringResource(
                        if (startsPractice) R.string.picker_multi_start else R.string.picker_multi_add,
                        count
                    )
                )
            }
            Box(modifier = Modifier.height(DodoSpacing.small))
        }
    }
}

/** [order]가 0이면 체크 안 한 행, 1부터는 체크한 순서다. */
@Composable
private fun MultiPickerRow(item: PracticeItem, order: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isSelected = order > 0
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { selected = isSelected },
        shape = RoundedCornerShape(DodoRadius.card),
        color = if (isSelected) colors.primaryContainer.copy(alpha = 0.4f) else colors.surface,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) colors.primary else colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .heightIn(min = 60.dp)
                .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(28.dp),
                shape = CircleShape,
                color = if (isSelected) colors.primary else colors.surface,
                border = if (isSelected) null else BorderStroke(2.dp, colors.outline)
            ) {
                if (isSelected) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = order.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onPrimary
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = itemSummary(item),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}
