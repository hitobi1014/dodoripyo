package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Material3 버튼의 기본 모양은 테마로 바뀌지 않아 여기서 정한다.
private val ButtonShape = RoundedCornerShape(DodoRadius.button)

/** accent를 채운 주 버튼. */
@Composable
fun DodoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    // 번짐이 버튼 크기와 맞게 최소 높이를 터치 영역과 같이 둔다.
    val source = remember { MutableInteractionSource() }
    val sized = modifier.pressScale(source).heightIn(min = DodoSpacing.xLarge)
    val isPrimary = enabled && colors.containerColor == accent
    Button(
        onClick = onClick,
        modifier = if (isPrimary) sized.neonGlow(accent) else sized,
        enabled = enabled,
        shape = ButtonShape,
        colors = colors,
        interactionSource = source,
        content = content
    )
}

/** 바탕 없이 accent 테두리와 글자를 쓰는 보조 버튼. 삭제처럼 기록이 사라지는 일은 [color]로 붉게 한다. */
@Composable
fun DodoOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.pressScale(source).heightIn(min = DodoSpacing.xLarge),
        enabled = enabled,
        shape = ButtonShape,
        border = BorderStroke(1.dp, if (enabled) color else colors.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = contentPadding,
        interactionSource = source,
        content = content
    )
}
