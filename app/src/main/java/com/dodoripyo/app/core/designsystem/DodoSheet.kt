package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val SheetCorner = 16.dp

/** 아래에서 올라오는 모든 창의 틀. 반만 열리면 아래쪽 버튼이 가려지므로 처음부터 끝까지 편다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DodoSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = { SheetHandle() },
        content = content
    )
}

/** 마디선을 눕힌 손잡이. 가는 줄과 굵은 줄. */
@Composable
private fun SheetHandle() {
    val color = MaterialTheme.colorScheme.outline
    Column(
        modifier = Modifier.padding(top = DodoSpacing.medium, bottom = DodoSpacing.card),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.size(40.dp, 1.5.dp).background(color))
        Box(Modifier.size(40.dp, 4.dp).background(color, RoundedCornerShape(DodoRadius.bar)))
    }
}
