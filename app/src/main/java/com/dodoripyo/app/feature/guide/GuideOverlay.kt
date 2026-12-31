package com.dodoripyo.app.feature.guide

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.CoachTargets
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.LevelBadge
import com.dodoripyo.app.core.designsystem.LevelMood
import com.dodoripyo.app.domain.model.Guide
import com.dodoripyo.app.domain.progress.ProgressRules

private const val SCRIM_ALPHA = 0.82f
private val HolePadding = 6.dp
private val ScreenMargin = 20.dp
private val CharacterWidth = 64.dp

/**
 * 화면을 어둡게 하고 설명하는 자리만 밝게 남긴다. 화면 어디를 눌러도 다음으로 넘어간다.
 * 앱 전체를 덮는 자리에 두어야 [CoachTargets]의 좌표와 맞는다.
 */
@Composable
fun GuideOverlay(guide: Guide, targets: CoachTargets, onFinish: () -> Unit) {
    val steps = remember(guide) { guide.steps.filter { it.target == null || it.target in targets } }
    var index by rememberSaveable(guide) { mutableIntStateOf(0) }
    val step = steps.getOrNull(index) ?: return
    val next: () -> Unit = { if (index == steps.lastIndex) onFinish() else index += 1 }
    BackHandler { if (index == 0) onFinish() else index -= 1 }
    LaunchedEffect(step) { step.target?.let { targets.show(it) } }
    // 설명하던 자리가 사라져도 안내가 멈추지 않게 가운데로 옮긴다.
    val bounds = step.target?.let { targets.boundsOf(it) }?.takeIf { it.height > 0f }
    val title = stringResource(step.title)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .semantics { paneTitle = title }
            .clickable(interactionSource = null, indication = null, onClick = next)
    ) {
        Spotlight(bounds)
        val density = LocalDensity.current
        val height = constraints.maxHeight
        // 자리가 화면 위쪽이면 아래에, 아래쪽이면 위에 말풍선을 둔다.
        val isBelow = bounds != null && bounds.center.y < height / 2f
        val gap = with(density) { (HolePadding + DodoSpacing.medium).toPx() }
        val modifier = Modifier.padding(horizontal = ScreenMargin).widthIn(max = 420.dp)
        val card = @Composable { place: Modifier ->
            GuideCard(step, index, steps.size, place.then(modifier), onSkip = onFinish, onNext = next)
        }
        when {
            bounds == null -> card(Modifier.align(Alignment.Center))

            isBelow -> card(
                Modifier.align(Alignment.TopCenter).padding(top = with(density) { (bounds.bottom + gap).toDp() })
            )

            else -> card(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = with(density) { (height - bounds.top + gap).coerceAtLeast(0f).toDp() })
            )
        }
    }
}

@Composable
private fun Spotlight(bounds: Rect?) {
    val accent = MaterialTheme.colorScheme.primary
    val scrim = MaterialTheme.colorScheme.background.copy(alpha = SCRIM_ALPHA)
    val shown by animateRectAsState(bounds ?: Rect.Zero, tween(250), label = "spotlight")
    // 구멍을 뚫으려면 어두운 층을 따로 그려야 한다.
    Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        drawRect(scrim)
        if (bounds == null) return@Canvas
        val hole = shown.inflate(HolePadding.toPx()).intersect(Rect(Offset.Zero, size).deflate(2.dp.toPx()))
        val corner = CornerRadius(DodoRadius.card.toPx())
        drawRoundRect(Color.Black, hole.topLeft, hole.size, corner, blendMode = BlendMode.Clear)
        // 네온관 테두리.
        listOf(8.dp to 0.12f, 4.dp to 0.3f, 1.5.dp to 1f).forEach { (width, alpha) ->
            drawRoundRect(accent, hole.topLeft, hole.size, corner, Stroke(width.toPx()), alpha)
        }
    }
}

@Composable
private fun GuideCard(
    step: GuideStep,
    index: Int,
    count: Int,
    modifier: Modifier,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isLast = index == count - 1
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.card),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LevelBadge(ProgressRules.MIN_LEVEL, Modifier.width(CharacterWidth), LevelMood.HAPPY)
                Column(
                    modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {
                        liveRegion =
                            LiveRegionMode.Polite
                    },
                    verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
                ) {
                    Text(text = stringResource(step.title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(step.body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StepDots(index, count)
                Spacer(Modifier.weight(1f))
                if (!isLast) TextButton(onClick = onSkip) { Text(stringResource(R.string.guide_skip)) }
                DodoButton(onClick = onNext) {
                    Text(stringResource(if (isLast) R.string.guide_done else R.string.guide_next))
                }
            }
        }
    }
}

/** 박자 표시처럼 지금 장만 길게 켜진다. */
@Composable
private fun StepDots(index: Int, count: Int) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.guide_progress, index + 1, count)
    Row(
        modifier = Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(count) {
            val isNow = it == index
            Box(
                Modifier
                    .size(width = if (isNow) 18.dp else 6.dp, height = 6.dp)
                    .background(if (isNow) colors.primary else colors.outline, CircleShape)
            )
        }
    }
}
