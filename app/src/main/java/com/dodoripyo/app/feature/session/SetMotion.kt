package com.dodoripyo.app.feature.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing

/** 한꺼번에 끝낸 세트가 위에서부터 이어서 완료되는 간격. */
private const val STAGGER_MS = 40

/** 이 줄부터는 함께 완료된다. */
private const val STAGGER_ROWS = 6

/** 한 번에 둘 이상 끝났을 때 세트마다 얼마나 늦게 움직일지 정한다. 하나만 끝나면 기다리지 않는다. */
internal class CompletionStagger {
    private var doneIds: Set<String>? = null
    private var delays: Map<String, Int> = emptyMap()

    /** [done]은 끝낸 세트를 화면 순서대로 적은 것. */
    fun update(done: List<String>) {
        val before = doneIds
        val now = done.toSet()
        if (now == before) return
        doneIds = now
        // 처음 그릴 때는 모두 이미 끝난 세트다.
        val fresh = if (before == null) emptyList() else done.filter { it !in before }
        delays = if (fresh.size < 2) {
            emptyMap()
        } else {
            fresh.withIndex().associate { (index, id) -> id to index.coerceAtMost(STAGGER_ROWS - 1) * STAGGER_MS }
        }
    }

    fun delayOf(id: String): Int = delays[id] ?: 0
}

/** 지워진 항목을 접히는 동안 원래 자리에 남겨 둔 목록. [shown]은 지금 보이는 순서, [current]는 새 순서. */
internal fun mergeRemoved(shown: List<String>, current: List<String>): List<String> {
    val kept = current.toSet()
    val result = current.toMutableList()
    shown.forEachIndexed { index, id ->
        if (id in kept) return@forEachIndexed
        // 바로 앞에 보이던 줄 뒤에 끼운다.
        val before = shown.subList(0, index).lastOrNull { it in result }
        result.add(if (before == null) 0 else result.indexOf(before) + 1, id)
    }
    return result
}

/** 새로 생긴 줄은 펼쳐지고 지운 줄은 접히는 목록. 처음 그릴 때는 움직이지 않는다. 줄마다 위에 작은 간격을 둔다. */
@Composable
internal fun <T> ExpandingRows(items: List<T>, keyOf: (T) -> String, row: @Composable (index: Int, item: T) -> Unit) {
    val rows = remember { ExpandingRowsState<T>() }
    rows.sync(items, keyOf)
    Column {
        rows.order.forEach { id ->
            val state = rows.byId[id] ?: return@forEach
            val visible = state.visible
            if (visible.isIdle && !visible.currentState) return@forEach
            val index = state.index
            val item = state.item
            key(id) {
                AnimatedVisibility(
                    visibleState = visible,
                    enter = expandVertically(DodoMotion.base(), expandFrom = Alignment.Top) + fadeIn(DodoMotion.base()),
                    exit = shrinkVertically(DodoMotion.base(), shrinkTowards = Alignment.Top) +
                        fadeOut(DodoMotion.base())
                ) {
                    Box(Modifier.padding(top = DodoSpacing.small)) { row(index, item) }
                }
            }
        }
    }
}

private class ExpandingRow<T>(var item: T, var index: Int, val visible: MutableTransitionState<Boolean>)

private class ExpandingRowsState<T> {
    val byId = mutableMapOf<String, ExpandingRow<T>>()
    var order: List<String> = emptyList()
        private set
    private var isFirst = true

    fun sync(items: List<T>, keyOf: (T) -> String) {
        val keys = items.map(keyOf)
        items.forEachIndexed { index, item ->
            val row = byId.getOrPut(keys[index]) { ExpandingRow(item, index, MutableTransitionState(isFirst)) }
            row.item = item
            row.index = index
            if (!row.visible.targetState) row.visible.targetState = true
        }
        val gone = byId.keys - keys.toSet()
        gone.forEach { id ->
            val visible = byId.getValue(id).visible
            if (visible.targetState) visible.targetState = false
            if (visible.isIdle && !visible.currentState) byId.remove(id)
        }
        order = mergeRemoved(order.filter { it in byId }, keys)
        isFirst = false
    }
}

/**
 * 할 차례인 세트를 알리는 테두리. 차례가 바뀌면 앞 세트에서 다음 세트로 미끄러져 간다.
 * 멈춰 있는 동안에는 줄이 스스로 테두리를 그린다([isSettled]). 줄을 옆으로 밀 때 테두리도 함께 가야 해서다.
 */
internal class CurrentSetFrame(initial: String?) {
    private var column: LayoutCoordinates? = null
    private val rows = mutableMapOf<String, LayoutCoordinates>()
    private val travel = Animatable(1f)
    private var from: String? = null
    private var current by mutableStateOf(initial)

    fun isSettled(id: String): Boolean = current == id && !travel.isRunning

    suspend fun moveTo(id: String?) {
        val previous = current
        if (previous == id) return
        from = previous
        current = id
        if (previous == null || boundsOf(previous) == null) return
        travel.snapTo(0f)
        travel.animateTo(1f, DodoMotion.base())
    }

    fun column(): Modifier = Modifier.onGloballyPositioned { column = it }

    fun row(id: String): Modifier = Modifier.onGloballyPositioned { rows[id] = it }

    fun bounds(): Rect? {
        if (!travel.isRunning) return null
        val end = current?.let(::boundsOf) ?: return null
        val start = from?.let(::boundsOf) ?: return end
        return lerp(start, end, travel.value)
    }

    private fun boundsOf(id: String): Rect? {
        val parent = column?.takeIf { it.isAttached } ?: return null
        val row = rows[id]?.takeIf { it.isAttached } ?: return null
        return parent.localBoundingBoxOf(row, clipBounds = false)
    }
}

@Composable
internal fun rememberCurrentSetFrame(currentId: String?): CurrentSetFrame {
    val frame = remember { CurrentSetFrame(currentId) }
    LaunchedEffect(currentId) { frame.moveTo(currentId) }
    return frame
}

internal fun Modifier.drawCurrentSetFrame(frame: CurrentSetFrame, color: Color): Modifier =
    then(frame.column()).drawWithContent {
        drawContent()
        val bounds = frame.bounds() ?: return@drawWithContent
        drawRoundRect(
            color = color,
            topLeft = bounds.topLeft,
            size = bounds.size,
            cornerRadius = CornerRadius(DodoRadius.card.toPx()),
            style = Stroke(1.5.dp.toPx())
        )
    }
