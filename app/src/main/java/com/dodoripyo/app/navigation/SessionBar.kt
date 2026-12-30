package com.dodoripyo.app.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DODORIPYOTheme
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.SessionPhase
import com.dodoripyo.app.feature.session.formatClock
import com.dodoripyo.app.feature.session.formatTime

/** 하단 메뉴에 붙는 전체 너비 바. 메뉴와 한 덩어리로 보이게 모서리를 둥글리지 않는다. 어디를 눌러도 연습으로 돌아간다. */
@Composable
internal fun SessionBar(uiState: SessionBarUiState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val continueLabel = stringResource(R.string.session_continue)
    Surface(color = colors.surfaceContainerHigh) {
        Column {
            HorizontalDivider(color = colors.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = continueLabel, role = Role.Button, onClick = onClick)
                    .heightIn(min = 60.dp)
                    .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_timer), contentDescription = null, tint = colors.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.itemName ?: stringResource(R.string.session_in_progress),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (uiState.itemName != null) {
                        Text(
                            text = numberText(statusText(uiState)),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = continueLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
            }
        }
    }
}

@Composable
private fun statusText(uiState: SessionBarUiState): String {
    val label = when (uiState.phase) {
        SessionPhase.PRACTICING -> R.string.session_title
        SessionPhase.RESTING -> R.string.session_rest
        SessionPhase.PAUSED -> R.string.session_paused
    }
    // 휴식은 남은 시간이라 진행 화면의 휴식 배너와 같은 모양으로 쓴다.
    val time = if (uiState.phase == SessionPhase.RESTING) formatTime(uiState.seconds) else formatClock(uiState.seconds)
    return stringResource(R.string.session_bar_status, stringResource(label), time)
}

@Preview(widthDp = 360)
@Composable
private fun SessionBarPreview() {
    DODORIPYOTheme {
        SessionBar(SessionBarUiState("체르니 30번 연습곡", SessionPhase.PRACTICING, 1453)) {}
    }
}
