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

/** 이전 항목과 주 버튼. 주 버튼은 안 끝낸 세트가 있으면 세트 완료, 모두 끝내면 다음 항목(마지막은 연습 끝내기)이다. */
@Composable
internal fun SessionBottomBar(
    session: ActiveSession,
    onCompleteSet: (setId: String) -> Unit,
    onSelectEntry: (Int) -> Unit,
    onFinish: () -> Unit
) {
    val index = session.clock.currentIndex
    val next = session.entries.getOrNull(index + 1)
    val setToComplete = session.setToComplete
    val height = Modifier.height(DodoSpacing.xLarge)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        if (index > 0) {
            DodoOutlinedButton(onClick = { onSelectEntry(index - 1) }, modifier = height) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.session_previous))
            }
        }
        val onClick = {
            when {
                setToComplete != null -> onCompleteSet(setToComplete.id)
                next == null -> onFinish()
                else -> onSelectEntry(index + 1)
            }
        }
        val label = when {
            setToComplete != null -> stringResource(R.string.session_complete_set)
            next == null -> stringResource(R.string.session_finish_practice)
            else -> stringResource(R.string.session_next, next.name)
        }
        DodoButton(onClick = onClick, modifier = height.weight(1f)) {
            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
