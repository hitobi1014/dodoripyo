package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val PLACEHOLDER = "–"

/**
 * 숫자를 가운데에 크게 보이는 입력칸. 누를 때마다 값이 모두 선택되어 지우지 않고 바로 새로 친다.
 * [onValueChange]가 글자를 고치면(730 → 7:30) 고친 글자를 따른다. [label]은 화면 읽기용 이름이다.
 */
@Composable
fun DodoNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    minHeight: Dp = DodoSpacing.xLarge,
    isError: Boolean = false,
    onDone: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val field = rememberSelectAllField(value, onValueChange)
    var isFocused by remember { mutableStateOf(false) }
    val border = when {
        isError -> colors.error
        isFocused -> colors.primary
        else -> colors.outline
    }
    val shape = RoundedCornerShape(DodoRadius.button)
    val numberStyle = style.copy(fontFamily = SpaceGroteskFontFamily, color = colors.onSurface)
    BasicTextField(
        value = field.value,
        onValueChange = field.onValueChange,
        interactionSource = field.interactionSource,
        singleLine = true,
        textStyle = numberStyle,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done
        ),
        keyboardActions = if (onDone == null) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }),
        modifier = modifier
            .onFocusChanged {
                isFocused = it.isFocused
                field.onFocusChange(it.isFocused)
            }
            .semantics { contentDescription = label },
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .background(colors.surfaceContainerLowest, shape)
                    .border(BorderStroke(if (isFocused || isError) 1.5.dp else 1.dp, border), shape)
                    .padding(horizontal = DodoSpacing.small),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 숫자와 단위는 밑선을 맞추고, 묶음은 칸 가운데에 둔다.
                Row {
                    Box(modifier = Modifier.width(IntrinsicSize.Min).widthIn(min = 2.dp).alignByBaseline()) {
                        if (value.isEmpty()) Text(PLACEHOLDER, style = numberStyle, color = colors.outline)
                        inner()
                    }
                    unit?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline().padding(start = DodoSpacing.tiny)
                        )
                    }
                }
            }
        }
    )
}
