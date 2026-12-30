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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.common.matchesSearch

/** 여러 개 고르기 시트의 한 줄. 검색은 [searchTexts] 중 하나라도 맞으면 보여 준다. [isAdded]면 이미 담은 것이라고 표시하지만 다시 고를 수 있다. */
data class MultiPickerOption(
    val id: String,
    val title: String,
    val detail: @Composable () -> String,
    val searchTexts: List<String> = listOf(title),
    val isAdded: Boolean = false
)

/**
 * 여러 개를 체크해 고른 순서대로 한 번에 더하는 시트. 체크하면 순서가 붙는다.
 * [options]는 [filters]로 거른 줄이다. 걸러지거나 검색에 안 맞아 안 보이는 동안에도 체크와 순서는 남는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiPickerSheet(
    title: String,
    hint: String,
    searchHint: String,
    options: List<MultiPickerOption>,
    emptyText: String,
    confirmText: @Composable (count: Int) -> String,
    onConfirm: (ids: List<String>) -> Unit,
    onDismiss: () -> Unit,
    filters: @Composable () -> Unit = {}
) {
    // 반만 펼쳐진 채로 열리면 아래쪽 버튼이 화면 밖에 있어, 처음부터 끝까지 펼친다.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        MultiPickerContent(title, hint, searchHint, options, emptyText, confirmText, onConfirm, filters)
    }
}

/** 시트 안의 내용. 시트 없이도 그릴 수 있어 테스트에 쓴다. */
@Composable
fun MultiPickerContent(
    title: String,
    hint: String,
    searchHint: String,
    options: List<MultiPickerOption>,
    emptyText: String,
    confirmText: @Composable (count: Int) -> String,
    onConfirm: (ids: List<String>) -> Unit,
    filters: @Composable () -> Unit = {}
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = options.filter { option -> option.searchTexts.any { it.matchesSearch(query) } }
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    Column(
        modifier = Modifier.fillMaxHeight().padding(horizontal = DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            shape = MaterialTheme.shapes.medium,
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(searchHint) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        filters()
        Caption(hint)
        if (shown.isEmpty()) {
            Text(
                if (query.isBlank()) emptyText else stringResource(R.string.picker_empty_search),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            items(shown, key = { it.id }) { option ->
                val order = selectedIds.indexOf(option.id) + 1
                MultiPickerRow(option, order) {
                    selectedIds = if (order > 0) selectedIds - option.id else selectedIds + option.id
                }
            }
        }
        DodoButton(
            onClick = { onConfirm(selectedIds) },
            enabled = selectedIds.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        ) {
            Text(confirmText(selectedIds.size))
        }
        Box(modifier = Modifier.height(DodoSpacing.small))
    }
}

/** [order]가 0이면 체크 안 한 행, 1부터는 체크한 순서다. */
@Composable
private fun MultiPickerRow(option: MultiPickerOption, order: Int, onClick: () -> Unit) {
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
                Text(text = option.title, style = MaterialTheme.typography.titleSmall)
                Caption(option.detail())
            }
            if (option.isAdded) {
                Text(
                    text = stringResource(R.string.picker_added),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
            }
        }
    }
}
