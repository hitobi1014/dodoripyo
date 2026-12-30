package com.dodoripyo.app.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.itemSummary
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.PracticeItem
import kotlinx.coroutines.Dispatchers

/** 곡 탭의 "연습 항목" 세그먼트. 검색창을 여닫는 버튼은 곡 탭 제목 줄에 있다. */
@Composable
fun ItemsContent(
    isSearchOpen: Boolean,
    onOpenSong: (String) -> Unit,
    onOpenBook: (String) -> Unit,
    onManageCategories: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (String) -> Unit,
    viewModel: ItemsViewModel = hiltViewModel()
) {
    // 입력값이 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    LaunchedEffect(isSearchOpen) {
        if (!isSearchOpen) viewModel.onQueryChange("")
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            if (isSearchOpen) {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.medium,
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = { Text(stringResource(R.string.items_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(DodoSpacing.small),
                contentPadding = PaddingValues(bottom = DodoSpacing.fabClearance)
            ) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(onClick = onManageCategories) {
                            Text(stringResource(R.string.songs_manage_categories))
                        }
                    }
                }
                if (!uiState.isLoading && uiState.groups.isEmpty()) {
                    item { Muted(stringResource(R.string.items_empty_filtered)) }
                }
                uiState.groups.forEach { group ->
                    val isCollapsed = group.category.id in uiState.collapsedIds
                    item(key = "c-${group.category.id}") {
                        CategoryHeader(group, isCollapsed) { viewModel.onToggleCategory(group.category.id) }
                    }
                    if (isCollapsed) return@forEach
                    if (group.items.isEmpty()) {
                        item(key = "e-${group.category.id}") { Muted(stringResource(R.string.picker_empty)) }
                    }
                    group.items.forEach { item ->
                        item(key = item.id) {
                            // 곡과 교재 항목은 여기서 고치지 않고 곡이나 교재를 연다.
                            val songId = item.songId
                            val bookId = item.bookId
                            ItemCard(item) {
                                when {
                                    songId != null -> onOpenSong(songId)
                                    bookId != null -> onOpenBook(bookId)
                                    else -> onEditItem(item.id)
                                }
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAddItem,
            icon = { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.items_add)) },
            text = { Text(stringResource(R.string.items_add)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = DodoSpacing.screen)
        )
    }
}

@Composable
private fun CategoryHeader(group: ItemGroup, isCollapsed: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (isCollapsed) R.string.items_collapsed else R.string.items_expanded)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .semantics { stateDescription = state }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = group.category.name, style = MaterialTheme.typography.titleSmall)
        Text(
            text = group.items.size.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Icon(
            painterResource(R.drawable.ic_expand),
            contentDescription = null,
            modifier = Modifier.size(24.dp).rotate(if (isCollapsed) 0f else 180f)
        )
    }
}

@Composable
private fun ItemCard(item: PracticeItem, onClick: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Text(text = item.name, style = MaterialTheme.typography.titleSmall)
            Muted(itemSummary(item))
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
