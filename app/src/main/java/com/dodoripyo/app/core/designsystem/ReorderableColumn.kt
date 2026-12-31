package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.dodoripyo.app.R

val REORDER_ROW_HEIGHT = 64.dp

/**
 * 손잡이를 끌어 순서를 바꾸는 목록. 행의 높이는 [REORDER_ROW_HEIGHT]여야 한다.
 * 손을 떼면 [onReorder]로 새 순서의 키를 알린다. 끄는 동안 바뀌는 순서는 [onOrderPreview]로 알린다.
 * 손잡이를 행의 앞과 뒤 어디에 그릴지는 [row]가 정한다.
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    keyOf: (T) -> String,
    handleDescription: @Composable (T) -> String,
    onReorder: (List<String>) -> Unit,
    onOrderPreview: (List<String>) -> Unit = {},
    row: @Composable (item: T, modifier: Modifier, handle: @Composable () -> Unit) -> Unit
) {
    // 끄는 동안에는 화면의 순서를 먼저 바꾼다.
    val order = remember { mutableStateListOf<T>() }
    LaunchedEffect(items) {
        order.clear()
        order.addAll(items)
    }
    val currentOnReorder by rememberUpdatedState(onReorder)
    val currentOnOrderPreview by rememberUpdatedState(onOrderPreview)
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val step = with(LocalDensity.current) { (REORDER_ROW_HEIGHT + DodoSpacing.small).toPx() }

    fun drag(id: String, amount: Float) {
        offset += amount
        val index = order.indexOfFirst { keyOf(it) == id }
        val target = when {
            offset > step / 2 && index < order.lastIndex -> index + 1
            offset < -step / 2 && index > 0 -> index - 1
            else -> return
        }
        order.add(target, order.removeAt(index))
        currentOnOrderPreview(order.map(keyOf))
        offset -= (target - index) * step
    }

    fun drop() {
        draggingKey = null
        offset = 0f
        currentOnReorder(order.map(keyOf))
    }

    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        order.forEach { item ->
            val id = keyOf(item)
            key(id) {
                val isDragging = draggingKey == id
                val description = handleDescription(item)
                row(
                    item,
                    Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) offset else 0f }
                ) {
                    Icon(
                        painterResource(R.drawable.ic_drag),
                        contentDescription = description,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .pointerInput(id) {
                                detectDragGestures(
                                    onDragStart = { draggingKey = id },
                                    onDragEnd = { drop() },
                                    onDragCancel = { drop() },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        drag(id, amount.y)
                                    }
                                )
                            }
                            .padding(DodoSpacing.medium)
                    )
                }
            }
        }
    }
}
