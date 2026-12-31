package com.dodoripyo.app.feature.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.instrumentColor
import java.time.LocalDate

private const val SHOWN_NAMES = 2

/** 예: "어제 · 피아노 48분", "체르니 · 하농 외 2개". 날짜별로 묶은 곳에서는 [showsDate]를 끈다. */
@Composable
internal fun RecentRecordCard(record: RecordSummary, today: LocalDate, showsDate: Boolean = true, onClick: () -> Unit) {
    var names = record.itemNames.take(SHOWN_NAMES).joinToString(" · ")
    if (record.itemNames.size > SHOWN_NAMES) {
        names = stringResource(R.string.log_more_items, names, record.itemNames.size - SHOWN_NAMES)
    }
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).background(instrumentColor(record.instrumentColor), CircleShape))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showsDate) {
                        stringResource(
                            R.string.log_recent_line,
                            dayText(record.date, today),
                            record.instrumentName,
                            record.minutes
                        )
                    } else {
                        stringResource(R.string.calendar_instrument, record.instrumentName, record.minutes)
                    },
                    style = MaterialTheme.typography.titleSmall
                )
                if (record.isManual) {
                    Text(
                        text = stringResource(R.string.record_manual),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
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
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
