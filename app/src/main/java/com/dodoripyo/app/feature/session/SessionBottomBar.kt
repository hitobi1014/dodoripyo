package com.dodoripyo.app.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.ActiveSession

/** 메모, 이전 항목, 다음 항목. 세트를 다 채우면 다음 버튼을 채워서 강조한다(못 채워도 넘어갈 수 있다). */
@Composable
internal fun SessionBottomBar(
    session: ActiveSession,
    onMemo: () -> Unit,
    onSelectEntry: (Int) -> Unit,
    onFinish: () -> Unit
) {
    val index = session.clock.currentIndex
    val next = session.entries.getOrNull(index + 1)
    val isDone = session.entries.getOrNull(index)?.isAllDone == true
    val height = Modifier.height(DodoSpacing.xLarge)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        DodoOutlinedButton(onClick = onMemo, modifier = height) { Text(stringResource(R.string.item_field_memo)) }
        if (index > 0) {
            DodoOutlinedButton(onClick = { onSelectEntry(index - 1) }, modifier = height) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.session_previous))
            }
        }
        val onNext = { if (next == null) onFinish() else onSelectEntry(index + 1) }
        val label = if (next == null) {
            stringResource(R.string.session_finish_practice)
        } else {
            stringResource(R.string.session_next, next.name)
        }
        val content: @Composable () -> Unit = {
            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isDone) {
            DodoButton(onClick = onNext, modifier = height.weight(1f)) { content() }
        } else {
            DodoOutlinedButton(onClick = onNext, modifier = height.weight(1f)) { content() }
        }
    }
}
