package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType

/** 앱의 모든 입력칸 색. 화면 바탕보다 밝은 칸에 얇은 테두리를 두르고, 쓰는 동안 강조 색이 켜진다. */
@Composable
fun dodoFieldColors(): TextFieldColors {
    val colors = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        disabledContainerColor = colors.surface,
        errorContainerColor = colors.surface,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outline,
        unfocusedPlaceholderColor = colors.onSurfaceVariant,
        focusedPlaceholderColor = colors.onSurfaceVariant
    )
}

/** 입력 화면의 테두리 입력칸. [error]가 있으면 빨갛게, [warning]은 안내만 한다. */
@Composable
fun DodoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String?,
    modifier: Modifier = Modifier.fillMaxWidth(),
    error: String? = null,
    warning: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val message = error ?: warning
    OutlinedTextField(
        shape = MaterialTheme.shapes.medium,
        value = value,
        onValueChange = onValueChange,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        isError = error != null,
        supportingText = message?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = dodoFieldColors(),
        modifier = modifier
    )
}
