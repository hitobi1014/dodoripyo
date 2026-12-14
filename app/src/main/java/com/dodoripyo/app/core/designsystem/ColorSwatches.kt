package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** 색 점 하나를 고르는 줄. [descriptions]는 [colors]와 같은 순서의 접근성 이름이다. */
@Composable
fun ColorSwatches(
    colors: List<Color>,
    descriptions: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        colors.forEachIndexed { index, color ->
            val isSelected = index == selectedIndex
            val description = descriptions[index]
            // 색 여섯 개가 대화상자 너비에 들어가도록 터치 칸은 40dp로 둔다.
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(index) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center
            ) {
                val ring = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
                Box(
                    modifier = Modifier.size(34.dp).border(2.dp, ring, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(24.dp).background(color, CircleShape))
                }
            }
        }
    }
}
