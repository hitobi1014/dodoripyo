package com.dodoripyo.app.feature.session

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoHaptic
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.rememberDodoHaptics
import com.dodoripyo.app.domain.model.ActiveSession

/** 화면 아래의 주 버튼. 안 끝낸 세트가 있으면 세트 완료, 모두 끝내면 다음 항목(마지막은 연습 끝내기)이다. 이전 항목은 화면을 밀어 돌아간다. */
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
    val haptics = rememberDodoHaptics()
    val onClick = {
        when {
            setToComplete != null -> {
                haptics.perform(DodoHaptic.COMPLETE)
                onCompleteSet(setToComplete.id)
            }

            next == null -> onFinish()

            else -> onSelectEntry(index + 1)
        }
    }
    val label = when {
        setToComplete != null -> stringResource(R.string.session_complete_set)
        next == null -> stringResource(R.string.session_finish_practice)
        else -> stringResource(R.string.session_next, next.name)
    }
    DodoButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = DodoSpacing.medium).height(DodoSpacing.xLarge)
    ) {
        // 세트를 다 끝내면 앞 글자가 위로 밀려 올라가며 다음에 할 일이 나온다.
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (slideInVertically(DodoMotion.base()) { it } + fadeIn(DodoMotion.base())) togetherWith
                    (slideOutVertically(DodoMotion.base()) { -it } + fadeOut(DodoMotion.base())) using
                    SizeTransform(clip = false)
            },
            contentAlignment = Alignment.Center,
            label = "sessionAction"
        ) {
            Text(text = it, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
