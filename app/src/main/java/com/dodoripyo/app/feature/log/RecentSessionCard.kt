package com.dodoripyo.app.feature.log

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.RecentSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SHOWN_NAMES = 2

/** 예: "어제 · 피아노 48분", "체르니 · 하농 외 2개". */
@Composable
internal fun RecentSessionCard(session: RecentSession, instrumentName: String) {
    val day = when {
        DateUtils.isToday(session.startedAt) -> stringResource(R.string.log_today)

        DateUtils.isToday(session.startedAt + DateUtils.DAY_IN_MILLIS) -> stringResource(R.string.log_yesterday)

        else -> SimpleDateFormat(
            stringResource(R.string.log_date_pattern),
            Locale.KOREA
        ).format(Date(session.startedAt))
    }
    var names = session.itemNames.take(SHOWN_NAMES).joinToString(" · ")
    if (session.itemNames.size > SHOWN_NAMES) {
        names = stringResource(R.string.log_more_items, names, session.itemNames.size - SHOWN_NAMES)
    }
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(DodoSpacing.card)) {
            Text(
                text = stringResource(R.string.log_recent_line, day, instrumentName, session.activeSeconds / 60),
                style = MaterialTheme.typography.titleSmall
            )
            if (names.isNotEmpty()) {
                Text(
                    text = names,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
