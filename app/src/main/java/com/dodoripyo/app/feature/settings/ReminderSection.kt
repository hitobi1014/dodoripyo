package com.dodoripyo.app.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoSwitch
import com.dodoripyo.app.core.designsystem.DodoTimeSheet
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.rememberNotificationAccess
import com.dodoripyo.app.core.designsystem.timeText
import com.dodoripyo.app.domain.model.PracticeReminder
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** 연습 알림. 켜면 시각과 요일이 나오고, 휴대폰에서 알림이 막혀 있으면 설정으로 안내한다. */
@Composable
internal fun ReminderSection(
    reminder: PracticeReminder,
    onToggle: (Boolean) -> Unit,
    onTime: (LocalTime) -> Unit,
    onDay: (DayOfWeek) -> Unit
) {
    val access = rememberNotificationAccess()
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    if (isPickingTime) {
        DodoTimeSheet(stringResource(R.string.settings_reminder_time), reminder.timeOrDefault, onTime) {
            isPickingTime = false
        }
    }
    val onChange = { isOn: Boolean ->
        onToggle(isOn)
        if (isOn) access.request()
    }
    SettingsSection(R.string.settings_reminder) {
        DodoSettingRow(
            label = stringResource(R.string.settings_reminder_on),
            modifier = Modifier.clickable { onChange(!reminder.isOn) }
        ) {
            DodoSwitch(checked = reminder.isOn, onCheckedChange = onChange)
        }
        if (reminder.isOn) {
            if (!access.isEnabled) {
                RowDivider()
                DodoSettingRow(
                    label = stringResource(R.string.settings_reminder_blocked),
                    modifier = Modifier.clickable(onClick = access.openSettings)
                ) {
                    Text(
                        text = stringResource(R.string.settings_reminder_open_settings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            RowDivider()
            DodoSettingRow(
                label = stringResource(R.string.settings_reminder_time),
                modifier = Modifier.clickable { isPickingTime = true }
            ) {
                DodoValueText(timeText(reminder.timeOrDefault))
            }
            RowDivider()
            DayRow(reminder.days, onDay)
        }
    }
}

@Composable
private fun DayRow(days: Set<DayOfWeek>, onDay: (DayOfWeek) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
    ) {
        DayOfWeek.entries.forEach { day -> DayToggle(day, day in days, Modifier.weight(1f)) { onDay(day) } }
    }
}

@Composable
private fun DayToggle(day: DayOfWeek, isOn: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = day.getDisplayName(TextStyle.FULL, Locale.KOREA)
    Surface(
        checked = isOn,
        onCheckedChange = { onClick() },
        modifier = modifier.semantics { contentDescription = description },
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isOn) colors.primaryContainer else colors.surface,
        contentColor = if (isOn) colors.primary else colors.onSurfaceVariant,
        border = BorderStroke(1.dp, if (isOn) colors.primary else colors.outline)
    ) {
        Box(modifier = Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
            Text(
                text = day.getDisplayName(TextStyle.SHORT, Locale.KOREA),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}
