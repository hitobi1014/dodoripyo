package com.dodoripyo.app.core.designsystem

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ItemCategory
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem

/**
 * 카테고리 → 항목 2단으로 연습 항목 하나를 고르는 시트. 사후 입력과 연습 진행의 항목 바꾸기에서 쓴다.
 * [groups]는 보여 줄 순서대로 받는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemPickerSheet(groups: List<ItemGroup>, onPick: (PracticeItem) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        ItemPickerContent(groups, onPick)
    }
}

/** 시트 안의 내용. 시트 없이도 그릴 수 있어 프리뷰와 테스트에 쓴다. */
@Composable
fun ItemPickerContent(groups: List<ItemGroup>, onPick: (PracticeItem) -> Unit, modifier: Modifier = Modifier) {
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = groups.firstOrNull { it.category.id == categoryId }
    // 항목 단계에서 뒤로 가면 시트를 닫지 않고 카테고리로 돌아간다.
    BackHandler(enabled = selected != null) { categoryId = null }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = DodoSpacing.screen),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected != null) {
                IconButton(onClick = { categoryId = null }) {
                    Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                }
            }
            Text(
                text = selected?.category?.name ?: stringResource(R.string.picker_title),
                style = MaterialTheme.typography.titleLarge
            )
        }
        LazyColumn {
            if (selected == null) {
                items(groups, key = { it.category.id }) { group ->
                    PickerRow(group.category.name, stringResource(R.string.categories_count, group.items.size)) {
                        categoryId = group.category.id
                    }
                }
            } else {
                if (selected.items.isEmpty()) {
                    item { PickerRow(stringResource(R.string.picker_empty)) }
                }
                items(selected.items, key = { it.id }) { item ->
                    PickerRow(item.name, itemSummary(item)) { onPick(item) }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(title: String, detail: String? = null, onClick: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .heightIn(min = 56.dp)
            .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.medium)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF171A1E)
@Composable
private fun ItemPickerPreview() {
    val category = ItemCategory("basics", "Basics", isSong = false, itemCount = 1)
    val item = PracticeItem("scale", "basics", "Scale", ItemType.REPS, listOf(5, 3, 2))
    DODORIPYOTheme {
        ItemPickerContent(listOf(ItemGroup(category, listOf(item))), onPick = {})
    }
}
