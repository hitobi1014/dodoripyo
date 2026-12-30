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

/** 메모, 이전 항목, 다음 항목. 안 끝낸 세트가 있으면 다음 버튼을 숨긴다(못 채워도 밀거나 목록에서 골라 넘어간다). */
@Composable
internal fun SessionBottomBar(
    session: ActiveSession,
    onMemo: () -> Unit,
    onSelectEntry: (Int) -> Unit,
    onFinish: () -> Unit
) {
    val index = session.clock.currentIndex
    val next = session.entries.getOrNull(index + 1)
    val hasPendingSet = session.entries.getOrNull(index)?.hasPendingSet == true
    val height = Modifier.height(DodoSpacing.xLarge)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        val memoModifier = if (hasPendingSet) height.weight(1f) else height
        DodoOutlinedButton(onClick = onMemo, modifier = memoModifier) { Text(stringResource(R.string.item_field_memo)) }
        if (index > 0) {
            DodoOutlinedButton(onClick = { onSelectEntry(index - 1) }, modifier = height) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.session_previous))
            }
        }
        if (hasPendingSet) return@Row
        val onNext = { if (next == null) onFinish() else onSelectEntry(index + 1) }
        val label = if (next == null) {
            stringResource(R.string.session_finish_practice)
        } else {
            stringResource(R.string.session_next, next.name)
        }
        DodoButton(onClick = onNext, modifier = height.weight(1f)) {
            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
