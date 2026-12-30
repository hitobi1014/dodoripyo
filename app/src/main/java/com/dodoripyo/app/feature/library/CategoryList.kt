package com.dodoripyo.app.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.domain.model.ItemCategory

/** 손잡이를 끌어 순서를 바꾸는 카테고리 목록. 손을 떼면 [onReorder]로 새 순서를 알린다. */
@Composable
internal fun ReorderableCategories(
    categories: List<ItemCategory>,
    onClick: (String) -> Unit,
    onReorder: (List<String>) -> Unit
) {
    ReorderableColumn(
        items = categories,
        keyOf = { it.id },
        handleDescription = { stringResource(R.string.categories_reorder, it.name) },
        onReorder = onReorder
    ) { category, modifier, handle ->
        CategoryCard(
            name = category.name,
            onClick = if (category.isLinked) null else ({ onClick(category.id) }),
            modifier = modifier,
            leading = handle
        ) {
            Text(
                text = when {
                    category.isSong -> stringResource(R.string.categories_song_count, category.itemCount)
                    category.isBook -> stringResource(R.string.categories_book_count, category.itemCount)
                    else -> stringResource(R.string.categories_count, category.itemCount)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun CategoryCard(
    name: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit
) {
    DodoCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .clickable(enabled = onClick != null) { onClick?.invoke() }
                .height(REORDER_ROW_HEIGHT)
                .padding(start = if (leading == null) DodoSpacing.card else DodoSpacing.tiny, end = DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading?.invoke()
            Text(text = name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            trailing()
        }
    }
}
