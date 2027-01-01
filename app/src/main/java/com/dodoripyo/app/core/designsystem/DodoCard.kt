package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** surface 바탕, 1dp 테두리, 그림자 없는 카드. */
@Composable
fun DodoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(DodoRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

/** 카드 전체가 눌리는 카드. 누르는 동안 살짝 줄어든다. [onClick]이 없으면 눌리지 않는다. */
@Composable
fun DodoCard(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    role: Role? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    DodoCard(modifier = modifier.pressScale(source)) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = onClick != null,
                role = role,
                onClick = { onClick?.invoke() }
            ),
            content = content
        )
    }
}
