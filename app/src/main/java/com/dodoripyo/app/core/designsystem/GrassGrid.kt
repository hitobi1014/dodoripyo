package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import com.dodoripyo.app.R
import kotlin.math.PI
import kotlin.math.sin

private const val DAYS_PER_WEEK = 7
private val CellShape = RoundedCornerShape(DodoRadius.bar)

/** 잔디 한 칸. [level]은 0~4다. */
data class GrassCell(val level: Int, val description: String)

/** 마지막 칸이 [fromLevel]의 색에서 지금 색으로 진해지며 한 번 튀어 오른다. [progress]는 0에서 1로 간다. */
class GrassPop(val fromLevel: Int, val progress: () -> Float)

private const val POP_SCALE = 0.45f

/**
 * 한 열이 한 주인 잔디. [cells]는 오래된 날부터이며 첫 칸이 주의 첫날이다.
 * 처음에는 최근 [visibleColumns]주가 보이고 옆으로 넘기면 앞의 주가 나온다.
 * [lastCellPop]이 있으면 마지막 칸(오늘)이 그대로 움직인다.
 */
@Composable
fun GrassGrid(
    cells: List<GrassCell>,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visibleColumns: Int = 15,
    lastCellPop: GrassPop? = null
) {
    BoxWithConstraints(modifier = modifier) {
        // 반올림으로 폭을 넘으면 다음 열이 잘려 보이므로 픽셀에서 내림한다.
        val gapPx = with(LocalDensity.current) { DodoSpacing.tiny.roundToPx() }
        val cellPx = (constraints.maxWidth - gapPx * (visibleColumns - 1)) / visibleColumns
        val gap = with(LocalDensity.current) { gapPx.toDp() }
        val size = with(LocalDensity.current) { cellPx.toDp() }
        val width = with(LocalDensity.current) { (cellPx * visibleColumns + gapPx * (visibleColumns - 1)).toDp() }
        val weeks = cells.indices.chunked(DAYS_PER_WEEK).asReversed()
        val colors = grassColors(MaterialTheme.colorScheme.primary)
        LazyRow(
            modifier = Modifier.width(width).align(Alignment.Center),
            reverseLayout = true,
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            items(weeks, key = { it.first() }) { week ->
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    week.forEach { index ->
                        val cell = cells[index]
                        val pop = lastCellPop.takeIf { index == cells.lastIndex }
                        Box(
                            modifier = Modifier
                                .size(size)
                                .zIndex(if (pop == null) 0f else 1f)
                                .graphicsLayer {
                                    val scale = 1f + POP_SCALE * sin((pop?.progress() ?: 0f) * PI.toFloat())
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(CellShape)
                                .drawBehind {
                                    val color = colors[cell.level]
                                    drawRect(pop?.let { lerp(colors[it.fromLevel], color, it.progress()) } ?: color)
                                }
                                .clickable { onClick(index) }
                                .semantics { contentDescription = cell.description }
                        )
                    }
                }
            }
        }
    }
}

/** "적게 ■■■■■ 많이". */
@Composable
fun GrassLegend(modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = stringResource(R.string.grass_less), style = style, color = color)
        grassColors(MaterialTheme.colorScheme.primary).forEach {
            Box(modifier = Modifier.size(DodoSpacing.medium).clip(CellShape).background(it))
        }
        Text(text = stringResource(R.string.grass_more), style = style, color = color)
    }
}
