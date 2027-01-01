package com.dodoripyo.app.feature.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoFloatingButton
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.HeadingButton
import com.dodoripyo.app.core.designsystem.ListHeading
import com.dodoripyo.app.core.designsystem.ScrollToTopOnSearch
import com.dodoripyo.app.core.designsystem.foldMotion
import com.dodoripyo.app.core.designsystem.itemSummary
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.PracticeItem

/** 곡 탭의 "연습 항목" 세그먼트. 검색창은 라이브러리 화면에 있고 [query]로 검색어만 받는다. */
@Composable
fun ItemsContent(
    query: String,
    onOpenSong: (String) -> Unit,
    onOpenBook: (String) -> Unit,
    onManageCategories: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (String) -> Unit,
    viewModel: ItemsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(query) { viewModel.onQueryChange(query) }
    val listState = rememberLazyListState()
    ScrollToTopOnSearch(listState, uiState.query)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = DodoSpacing.fabClearance)
        ) {
            item(key = "heading") {
                ListHeading(stringResource(R.string.items_categories), uiState.groups.size) {
                    if (uiState.query.isBlank() && uiState.groups.isNotEmpty()) {
                        val label =
                            if (uiState.isAllCollapsed) R.string.items_expand_all else R.string.items_collapse_all
                        HeadingButton(stringResource(label), viewModel::onToggleAll)
                    }
                    HeadingButton(stringResource(R.string.items_manage), onManageCategories, R.drawable.ic_tune)
                }
            }
            if (!uiState.isLoading && uiState.groups.isEmpty()) {
                item { Muted(stringResource(R.string.items_empty_filtered)) }
            }
            // 찾는 동안에는 결과가 바로 보이게 한다.
            val isMoving = uiState.query.isBlank()
            uiState.groups.forEach { group ->
                val isCollapsed = group.category.id in uiState.collapsedIds
                item(key = "c-${group.category.id}") {
                    // 접는 동안 사라지는 줄 위로 아래 카드가 올라온다.
                    Box(foldMotion(isMoving).zIndex(1f)) {
                        CategoryHeader(group, isCollapsed) { viewModel.onToggleCategory(group.category.id) }
                    }
                }
                if (isCollapsed) return@forEach
                if (group.items.isEmpty()) {
                    item(key = "e-${group.category.id}") {
                        GroupRow(isLast = true, modifier = foldMotion(isMoving)) {
                            Box(Modifier.padding(DodoSpacing.card)) { Muted(stringResource(R.string.picker_empty)) }
                        }
                    }
                }
                itemsIndexed(group.items, key = { _, item -> item.id }) { index, item ->
                    // 곡과 교재 항목은 여기서 고치지 않고 곡이나 교재를 연다.
                    val songId = item.songId
                    val bookId = item.bookId
                    GroupRow(isLast = index == group.items.lastIndex, modifier = foldMotion(isMoving)) {
                        ItemRow(item) {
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
        DodoFloatingButton(
            text = stringResource(R.string.items_add),
            onClick = onAddItem,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = DodoSpacing.screen)
        )
    }
}

/** 카테고리 카드의 머리. 접으면 카드가 한 줄로 닫히고, 안에 무엇이 있는지 이름만 미리 보여 준다. */
@Composable
private fun CategoryHeader(group: ItemGroup, isCollapsed: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (isCollapsed) R.string.items_collapsed else R.string.items_expanded)
    val colors = MaterialTheme.colorScheme
    val turn by animateFloatAsState(if (isCollapsed) 0f else 180f, DodoMotion.expand(), label = "category")
    Row(
        modifier = Modifier
            .padding(top = DodoSpacing.medium)
            .fillMaxWidth()
            .clip(cardSegment(isFirst = true, isLast = isCollapsed))
            .background(colors.surfaceContainerHigh)
            .clickable(onClick = onToggle)
            .semantics { stateDescription = state }
            .heightIn(min = 56.dp)
            .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = group.category.name, style = MaterialTheme.typography.titleSmall)
            if (isCollapsed && group.items.isNotEmpty()) {
                Text(
                    text = group.items.take(PREVIEW_ITEMS).joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = numberText(group.items.size.toString()),
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary
        )
        Icon(
            painterResource(R.drawable.ic_expand),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(24.dp).rotate(turn)
        )
    }
}

/** 카테고리 카드의 한 칸. 이어 붙여 카드 하나로 보인다. */
@Composable
private fun GroupRow(isLast: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardSegment(isFirst = false, isLast = isLast))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        content()
        if (!isLast) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = DodoSpacing.card),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

private fun cardSegment(isFirst: Boolean, isLast: Boolean): Shape {
    val top = if (isFirst) DodoRadius.card else 0.dp
    val bottom = if (isLast) DodoRadius.card else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun ItemRow(item: PracticeItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Muted(itemSummary(item))
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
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

private const val PREVIEW_ITEMS = 5
