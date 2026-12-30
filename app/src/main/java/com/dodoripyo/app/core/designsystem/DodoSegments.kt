package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 한 화면 안에서 모드를 바꾸는 가로 세그먼트. */
@Composable
fun <T> DodoSegments(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, color = colors.surfaceVariant, shape = RoundedCornerShape(DodoRadius.button)) {
        Row(modifier = Modifier.fillMaxWidth().padding(DodoSpacing.tiny)) {
            options.forEach { (option, label) ->
                val isSelected = option == selected
                Surface(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(DodoRadius.button),
                    color = if (isSelected) colors.surface else colors.surfaceVariant,
                    contentColor = if (isSelected) colors.primary else colors.onSurfaceVariant
                ) {
                    Box(modifier = Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                        Text(text = label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
