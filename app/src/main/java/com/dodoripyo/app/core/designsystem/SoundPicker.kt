package com.dodoripyo.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ClickSound

/** 비슷한 소리끼리 모은 순서: 짧은 소리, 나무, 쇠, 리듬 악기, 음이 있는 소리. */
private val SOUND_ORDER = listOf(
    ClickSound.CLICK,
    ClickSound.ELECTRONIC,
    ClickSound.WOOD,
    ClickSound.CLAVES,
    ClickSound.COWBELL,
    ClickSound.TRIANGLE,
    ClickSound.HIHAT,
    ClickSound.RIMSHOT,
    ClickSound.SHAKER,
    ClickSound.MARIMBA
)

/** 메트로놈 소리를 고르는 설정 줄. 누르면 [SoundSheet]가 뜬다. */
@Composable
fun SoundPickerRow(label: String, selected: ClickSound, onSelect: (ClickSound) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    DodoSettingRow(label, Modifier.clickable(role = Role.Button) { isOpen = true }) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(selected.iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            DodoValueText(stringResource(selected.labelRes))
            Icon(
                painter = painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
    if (isOpen) SoundSheet(label, selected, onSelect) { isOpen = false }
}

/** 소리를 두 칸씩 늘어놓는다. 여러 개를 이어서 들어 보도록 골라도 닫지 않는다. */
@Composable
fun SoundSheet(title: String, selected: ClickSound, onSelect: (ClickSound) -> Unit, onDismiss: () -> Unit) {
    PickerSheet(title, onDismiss) {
        Caption(stringResource(R.string.metronome_sound_sheet_hint))
        OptionGrid(SOUND_ORDER, columns = 2) { sound, modifier ->
            SoundCard(sound, isSelected = sound == selected, onClick = { onSelect(sound) }, modifier = modifier)
        }
    }
}

@Composable
private fun SoundCard(sound: ClickSound, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(DodoRadius.card),
        color = if (isSelected) colors.primaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(DodoSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(DodoRadius.button),
                color = if (isSelected) colors.primary else colors.surfaceVariant,
                contentColor = if (isSelected) colors.onPrimary else colors.onSurface
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(sound.iconRes), contentDescription = null, Modifier.size(24.dp))
                }
            }
            Column {
                Text(
                    text = stringResource(sound.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) colors.primary else colors.onSurface
                )
                Caption(stringResource(sound.hintRes))
            }
        }
    }
}

@get:StringRes
val ClickSound.labelRes: Int
    get() = when (this) {
        ClickSound.CLICK -> R.string.metronome_sound_click
        ClickSound.WOOD -> R.string.metronome_sound_wood
        ClickSound.ELECTRONIC -> R.string.metronome_sound_beep
        ClickSound.COWBELL -> R.string.metronome_sound_cowbell
        ClickSound.CLAVES -> R.string.metronome_sound_claves
        ClickSound.RIMSHOT -> R.string.metronome_sound_rimshot
        ClickSound.HIHAT -> R.string.metronome_sound_hihat
        ClickSound.SHAKER -> R.string.metronome_sound_shaker
        ClickSound.TRIANGLE -> R.string.metronome_sound_triangle
        ClickSound.MARIMBA -> R.string.metronome_sound_marimba
    }

@get:StringRes
private val ClickSound.hintRes: Int
    get() = when (this) {
        ClickSound.CLICK -> R.string.metronome_sound_click_hint
        ClickSound.WOOD -> R.string.metronome_sound_wood_hint
        ClickSound.ELECTRONIC -> R.string.metronome_sound_beep_hint
        ClickSound.COWBELL -> R.string.metronome_sound_cowbell_hint
        ClickSound.CLAVES -> R.string.metronome_sound_claves_hint
        ClickSound.RIMSHOT -> R.string.metronome_sound_rimshot_hint
        ClickSound.HIHAT -> R.string.metronome_sound_hihat_hint
        ClickSound.SHAKER -> R.string.metronome_sound_shaker_hint
        ClickSound.TRIANGLE -> R.string.metronome_sound_triangle_hint
        ClickSound.MARIMBA -> R.string.metronome_sound_marimba_hint
    }

@get:DrawableRes
val ClickSound.iconRes: Int
    get() = when (this) {
        ClickSound.CLICK -> R.drawable.ic_sound_click
        ClickSound.WOOD -> R.drawable.ic_sound_wood
        ClickSound.ELECTRONIC -> R.drawable.ic_sound_electronic
        ClickSound.COWBELL -> R.drawable.ic_sound_cowbell
        ClickSound.CLAVES -> R.drawable.ic_sound_claves
        ClickSound.RIMSHOT -> R.drawable.ic_sound_rimshot
        ClickSound.HIHAT -> R.drawable.ic_sound_hihat
        ClickSound.SHAKER -> R.drawable.ic_sound_shaker
        ClickSound.TRIANGLE -> R.drawable.ic_sound_triangle
        ClickSound.MARIMBA -> R.drawable.ic_sound_marimba
    }
