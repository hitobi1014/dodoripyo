package com.dodoripyo.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.NeonBadge
import com.dodoripyo.app.core.designsystem.achievementName

private const val BADGES_PER_ROW = 3
private val BadgeSize = 72.dp

/** 업적 배지. 아직 못 얻은 것은 불이 꺼져 있다. */
@Composable
internal fun BadgeSection(badges: List<Badge>) {
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = stringResource(R.string.home_badges), style = MaterialTheme.typography.titleSmall)
            Caption(stringResource(R.string.badges_earned_count, badges.count { it.count > 0 }, badges.size))
        }
        badges.chunked(BADGES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
                row.forEach { BadgeCard(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BadgeCard(badge: Badge, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val name = achievementName(badge.type)
    val state = stringResource(if (badge.count > 0) R.string.badge_earned else R.string.badge_locked, name)
    DodoCard(modifier = modifier.semantics { contentDescription = state }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DodoSpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            NeonBadge(badge.type, badge.count > 0, Modifier.size(BadgeSize))
            Text(
                text = if (badge.count > 1) stringResource(R.string.badge_count, name, badge.count) else name,
                style = MaterialTheme.typography.bodySmall,
                color = if (badge.count > 0) colors.onSurface else colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                minLines = 2
            )
        }
    }
}
