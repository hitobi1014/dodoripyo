package com.dodoripyo.app.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.ItemCategory

private val ROW_HEIGHT = 64.dp

/** 손잡이를 끌어 순서를 바꾸는 카테고리 목록. 손을 떼면 [onReorder]로 새 순서를 알린다. */
@Composable
internal fun ReorderableCategories(
    categories: List<ItemCategory>,
    onClick: (String) -> Unit,
    onReorder: (List<String>) -> Unit
) {
    // 끄는 동안에는 화면의 순서를 먼저 바꾼다.
    val order = remember { mutableStateListOf<ItemCategory>() }
    LaunchedEffect(categories) {
        order.clear()
        order.addAll(categories)
    }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val step = with(LocalDensity.current) { (ROW_HEIGHT + DodoSpacing.small).toPx() }

    fun drag(id: String, amount: Float) {
        offset += amount
        val index = order.indexOfFirst { it.id == id }
        val target = when {
            offset > step / 2 && index < order.lastIndex -> index + 1
            offset < -step / 2 && index > 0 -> index - 1
            else -> return
        }
        order.add(target, order.removeAt(index))
        offset -= (target - index) * step
    }

    fun drop() {
        draggingId = null
        offset = 0f
        onReorder(order.map { it.id })
    }

    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        order.forEach { category ->
            key(category.id) {
                val isDragging = draggingId == category.id
                CategoryCard(
                    name = category.name,
                    onClick = if (category.isSong) null else ({ onClick(category.id) }),
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) offset else 0f },
                    leading = {
                        Icon(
                            painterResource(R.drawable.ic_drag),
                            contentDescription = stringResource(R.string.categories_reorder, category.name),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .pointerInput(category.id) {
                                    detectDragGestures(
                                        onDragStart = { draggingId = category.id },
                                        onDragEnd = { drop() },
                                        onDragCancel = { drop() },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            drag(category.id, amount.y)
                                        }
                                    )
                                }
                                .padding(DodoSpacing.medium)
                        )
                    }
                ) {
                    Text(
                        text = if (category.isSong) {
                            stringResource(R.string.categories_song_count, category.itemCount)
                        } else {
                            stringResource(R.string.categories_count, category.itemCount)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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
                .height(ROW_HEIGHT)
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
