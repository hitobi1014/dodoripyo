package com.dodoripyo.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.achievementName

private const val BADGES_PER_ROW = 3
private const val LOCKED_ALPHA = 0.35f

/** 업적 배지. 아직 못 얻은 것은 흐리게 보인다. */
@Composable
internal fun BadgeSection(badges: List<Badge>) {
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
        Text(text = stringResource(R.string.home_badges), style = MaterialTheme.typography.titleSmall)
        badges.chunked(BADGES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
                row.forEach { BadgeCard(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BadgeCard(badge: Badge, modifier: Modifier) {
    val name = achievementName(badge.type)
    val state = stringResource(if (badge.count > 0) R.string.badge_earned else R.string.badge_locked, name)
    DodoCard(modifier = modifier.semantics { contentDescription = state }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (badge.count > 0) 1f else LOCKED_ALPHA)
                .padding(DodoSpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Icon(
                painterResource(if (badge.count > 0) R.drawable.ic_star else R.drawable.ic_star_outline),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (badge.count > 1) stringResource(R.string.badge_count, name, badge.count) else name,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                minLines = 2
            )
        }
    }
}
