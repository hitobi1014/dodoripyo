package com.dodoripyo.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dodoripyo.app.R

private val DialogShape = RoundedCornerShape(DodoRadius.card)
private val DialogMaxWidth = 400.dp
private val DialogMaxHeight = 560.dp
private val BadgeSize = 48.dp
private val StaffGap = 7.dp
private val RepeatMarkSize = 18.dp
private const val STAFF_LINES = 5
private const val BADGE_ALPHA = 0.16f

/** 모달 아래쪽 버튼 하나. 삭제처럼 기록이 사라지는 동작은 [isDanger]로 붉게 그린다. */
class DodoDialogAction(
    val text: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val isDanger: Boolean = false
)

/**
 * 앱의 공통 모달.
 *
 * 묻거나 알리는 창은 [icon]과 [message]를 주면 오선 위에 아이콘을 올려 가운데로 맞춘다.
 * 입력하는 창은 [icon] 없이 [content]에 입력칸을 넣으면 제목을 왼쪽에 둔다.
 * 본문이 길면 버튼은 그대로 두고 본문만 스크롤한다.
 */
@Composable
fun DodoDialog(
    onDismiss: () -> Unit,
    title: String?,
    confirm: DodoDialogAction?,
    cancel: DodoDialogAction? = null,
    @DrawableRes icon: Int? = null,
    message: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        DodoDialogPanel(title, confirm, cancel, icon, message, content)
    }
}

@Composable
private fun DodoDialogPanel(
    title: String?,
    confirm: DodoDialogAction?,
    cancel: DodoDialogAction?,
    icon: Int?,
    message: String?,
    content: (@Composable ColumnScope.() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    val tint = if (confirm?.isDanger == true) colors.error else colors.primary
    Surface(
        modifier = Modifier
            .widthIn(max = DialogMaxWidth)
            .heightIn(max = DialogMaxHeight)
            .fillMaxWidth()
            .semantics { title?.let { paneTitle = it } },
        shape = DialogShape,
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier.padding(DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
        ) {
            if (icon != null) StaffBadge(icon, tint)
            if (title != null) DialogTitle(title, isCentered = icon != null)
            if (message != null || content != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
                ) {
                    if (message != null) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading),
                            color = colors.onSurfaceVariant,
                            textAlign = if (icon != null) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    content?.invoke(this)
                }
            }
            if (confirm != null) DialogActions(confirm, cancel)
        }
    }
}

@Composable
private fun DialogTitle(title: String, isCentered: Boolean) {
    if (isCentered) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { heading() }
        )
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val accent = MaterialTheme.colorScheme.primary
        Canvas(modifier = Modifier.size(width = RepeatMarkSize / 2, height = RepeatMarkSize)) {
            repeatMark(accent, left = 0f, isOpening = true)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** 양 끝이 도돌이표로 닫힌 오선 한가운데에 [icon]을 올린다. */
@Composable
private fun StaffBadge(@DrawableRes icon: Int, tint: Color) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxWidth().height(StaffGap * (STAFF_LINES - 1))) {
            repeat(STAFF_LINES) { line ->
                val y = StaffGap.toPx() * line
                drawLine(colors.outline, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            repeatMark(tint, left = 0f, isOpening = true)
            repeatMark(tint, left = size.width - size.height / 2, isOpening = false)
        }
        Box(
            modifier = Modifier
                .size(BadgeSize)
                .background(tint.copy(alpha = BADGE_ALPHA).compositeOver(colors.surfaceContainerHigh), CircleShape)
                .border(1.dp, tint, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = tint)
        }
    }
}

/** 높이를 가득 채우는 도돌이표. 너비는 높이의 절반이다. [isOpening]이면 점이 오른쪽에 온다. */
private fun DrawScope.repeatMark(color: Color, left: Float, isOpening: Boolean) {
    val height = size.height
    val width = height / 2

    fun bar(from: Float, thickness: Float) {
        val x = if (isOpening) from else width - from - thickness
        drawRect(color, Offset(left + x, 0f), Size(thickness, height))
    }
    bar(from = 0f, thickness = width * 0.24f)
    bar(from = width * 0.42f, thickness = width * 0.1f)
    val dotX = if (isOpening) width * 0.82f else width * 0.18f
    listOf(0.375f, 0.625f).forEach { y ->
        drawCircle(color, radius = width * 0.13f, center = Offset(left + dotX, height * y))
    }
}

@Composable
private fun DialogActions(confirm: DodoDialogAction, cancel: DodoDialogAction?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    ActionLayout(modifier) {
        if (cancel != null) {
            OutlinedButton(
                onClick = cancel.onClick,
                modifier = Modifier.heightIn(min = DodoSpacing.xLarge),
                enabled = cancel.enabled,
                shape = RoundedCornerShape(DodoRadius.button),
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (cancel.isDanger) colors.error else colors.onSurface
                ),
                contentPadding = PaddingValues(horizontal = DodoSpacing.medium)
            ) { Text(cancel.text, textAlign = TextAlign.Center) }
        }
        DodoButton(
            onClick = confirm.onClick,
            enabled = confirm.enabled,
            colors = if (confirm.isDanger) {
                ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
            } else {
                ButtonDefaults.buttonColors()
            }
        ) { Text(confirm.text, textAlign = TextAlign.Center) }
    }
}

/** 버튼을 같은 너비로 나란히 둔다. 글자가 길거나 커서 한 줄에 안 들어가면 주 버튼을 위로 해 세로로 쌓는다. */
@Composable
private fun ActionLayout(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = DodoSpacing.small.roundToPx()
        val width = constraints.maxWidth
        val count = measurables.size
        val sideBySide = (width - gap * (count - 1)) / count
        val fits = measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= sideBySide }
        val childWidth = if (fits) sideBySide else width
        // 글자를 키우면 글꼴에 따라 높이가 달라져, 높은 쪽에 맞춘다.
        val height = measurables.maxOf { it.maxIntrinsicHeight(childWidth) }
        val placeables = measurables.map {
            it.measure(Constraints(minWidth = childWidth, maxWidth = childWidth, minHeight = height))
        }
        if (fits) {
            layout(width, placeables.maxOf { it.height }) {
                placeables.forEachIndexed { index, placeable -> placeable.placeRelative(index * (childWidth + gap), 0) }
            }
        } else {
            layout(width, placeables.sumOf { it.height } + gap * (count - 1)) {
                var y = 0
                placeables.asReversed().forEach { placeable ->
                    placeable.placeRelative(0, y)
                    y += placeable.height + gap
                }
            }
        }
    }
}

/** 달력을 담는 모달. 달력은 최소 너비가 정해져 있어 Material 창에 앱의 테두리와 버튼을 입힌다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DodoDatePickerDialog(
    onDismiss: () -> Unit,
    confirm: DodoDialogAction,
    cancel: DodoDialogAction,
    content: @Composable ColumnScope.() -> Unit
) {
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            DialogActions(
                confirm,
                cancel,
                // Material이 오른쪽 6dp, 아래 8dp를 이미 띄운다.
                Modifier.padding(start = DodoSpacing.screen, end = 14.dp, bottom = DodoSpacing.medium)
            )
        },
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, DialogShape),
        shape = DialogShape,
        content = content
    )
}

@Preview
@Composable
private fun DodoDialogPreview() {
    DODORIPYOTheme {
        DodoDialogPanel(
            title = "Title",
            confirm = DodoDialogAction("Confirm", {}),
            cancel = DodoDialogAction("Cancel", {}),
            icon = R.drawable.ic_check,
            message = "Message",
            content = null
        )
    }
}
