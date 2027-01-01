package com.dodoripyo.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.Instrument

private val DotSize = 12.dp
private val OptionMinHeight = 52.dp
private val SmallIcon = 18.dp

/**
 * 고를 수 있는 값 하나. [dot]이 있으면 이름 앞에 색 점을, 비어 있는 색이면 빈 동그라미를 그린다.
 * [description]은 선택 창에서 이름 아래에 적는 설명이다.
 */
data class SelectOption<T>(val value: T, val label: String, val dot: SelectDot? = null, val description: String? = null)

/** 이름 앞의 점. [color]가 null이면 테두리만 그린다. */
data class SelectDot(val color: Color?)

/** 이름만 있는 [options]에서 고르는 설정 줄. */
@Composable
fun <T> DodoMenuRow(label: String, selected: T, options: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    DodoSelectRow(label, selected, options.map { (value, name) -> SelectOption(value, name) }, onSelect)
}

/** 악기 하나를 고르는 설정 줄. [noneLabel]을 고르면 null을 넘긴다. */
@Composable
fun InstrumentSelectRow(
    label: String,
    instruments: List<Instrument>,
    selectedId: String?,
    noneLabel: String,
    onSelect: (String?) -> Unit
) {
    val none = SelectOption<String?>(null, noneLabel, SelectDot(null))
    DodoSelectRow(label, selectedId, listOf(none) + instruments.map { it.toOption() }, onSelect)
}

fun Instrument.toOption(): SelectOption<String?> = SelectOption(id, name, SelectDot(instrumentColor(color)))

/** 카드 안의 선택 줄. 누르면 아래에서 [DodoSelectSheet]가 올라온다. 목록에 없는 값이면 첫 항목의 이름을 보여 준다. */
@Composable
fun <T> DodoSelectRow(label: String, selected: T, options: List<SelectOption<T>>, onSelect: (T) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val current = options.firstOrNull { it.value == selected } ?: options.firstOrNull()
    DodoSettingRow(label, Modifier.clickable(role = Role.DropdownList) { isOpen = true }) {
        SelectValue(current?.label.orEmpty(), current?.dot)
    }
    if (isOpen) DodoSelectSheet(label, selected, options, onSelect) { isOpen = false }
}

/** 선택 줄 오른쪽의 지금 값과 아래 화살표. */
@Composable
fun SelectValue(label: String, dot: SelectDot? = null) {
    Row(
        modifier = Modifier.padding(start = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dot?.let { OptionDot(it) }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        ExpandIcon()
    }
}

/**
 * 목록 위나 제목 옆에 두는 작은 선택 버튼. 기본값이 아닌 것을 고르면 [isActive]로 켜진 것을 알린다.
 * [title]은 열리는 창의 제목이고 [hint]는 그 아래 설명이다.
 */
@Composable
fun <T> DodoSelectButton(
    title: String,
    selected: T,
    options: List<SelectOption<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    @DrawableRes icon: Int? = null,
    hint: String? = null
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val current = options.firstOrNull { it.value == selected } ?: options.firstOrNull()
    Surface(
        onClick = { isOpen = true },
        modifier = modifier,
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isActive) colors.primaryContainer else colors.surface,
        contentColor = if (isActive) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (isActive) colors.primary else colors.outline)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 40.dp).padding(horizontal = DodoSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon?.let { Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(SmallIcon)) }
            current?.dot?.takeIf { it.color != null }?.let { OptionDot(it) }
            Text(
                text = current?.label.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            ExpandIcon()
        }
    }
    if (isOpen) DodoSelectSheet(title, selected, options, onSelect, hint) { isOpen = false }
}

/** 아래에서 올라오는 선택 창. 고르면 바로 닫힌다. */
@Composable
fun <T> DodoSelectSheet(
    title: String,
    selected: T,
    options: List<SelectOption<T>>,
    onSelect: (T) -> Unit,
    hint: String? = null,
    onDismiss: () -> Unit
) {
    PickerSheet(title, onDismiss) {
        hint?.let { Caption(it) }
        options.forEach { option ->
            SelectOptionRow(
                label = option.label,
                isSelected = option.value == selected,
                dot = option.dot,
                description = option.description
            ) {
                onSelect(option.value)
                onDismiss()
            }
        }
    }
}

/** 선택 창의 한 줄. 고른 줄은 옅은 강조 바탕과 테두리, 체크로 표시한다. */
@Composable
fun SelectOptionRow(
    label: String,
    isSelected: Boolean,
    dot: SelectDot? = null,
    description: String? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isSelected) colors.primaryContainer else Color.Transparent,
        contentColor = if (isSelected) colors.primary else colors.onSurface,
        border = if (isSelected) BorderStroke(1.dp, colors.primary) else null
    ) {
        Row(
            modifier = Modifier.heightIn(min = OptionMinHeight).padding(horizontal = DodoSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dot?.let { OptionDot(it) }
            Column(modifier = Modifier.weight(1f).padding(vertical = DodoSpacing.small)) {
                Text(
                    text = label,
                    style = if (isSelected) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
                )
                description?.let { Caption(it) }
            }
            if (isSelected) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(20.dp))
            }
        }
    }
}

/** 더보기 창의 할 일 하나. 기록이 사라지는 일은 [isDanger]로 붉게 보인다. */
data class SheetAction(
    val label: String,
    @param:DrawableRes val icon: Int,
    val isDanger: Boolean = false,
    val onClick: () -> Unit
)

/** 더보기 버튼을 누르면 올라오는 창. 하나를 누르면 닫고 실행한다. */
@Composable
fun DodoActionSheet(title: String, actions: List<SheetAction>, onDismiss: () -> Unit) {
    PickerSheet(title, onDismiss) {
        actions.forEach { action ->
            val color = if (action.isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) {
                        onDismiss()
                        action.onClick()
                    }
                    .heightIn(min = OptionMinHeight)
                    .padding(horizontal = DodoSpacing.medium),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(action.icon), contentDescription = null, tint = color)
                Text(text = action.label, style = MaterialTheme.typography.bodyMedium, color = color)
            }
        }
    }
}

@Composable
private fun OptionDot(dot: SelectDot) {
    val shape = if (dot.color == null) {
        Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
    } else {
        Modifier.background(dot.color, CircleShape)
    }
    Box(Modifier.size(DotSize).then(shape))
}

@Composable
private fun ExpandIcon() {
    Icon(
        painter = painterResource(R.drawable.ic_expand),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(SmallIcon)
    )
}
