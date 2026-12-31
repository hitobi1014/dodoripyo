package com.dodoripyo.app.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.LevelPortrait
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.levelIconIntro
import com.dodoripyo.app.core.designsystem.levelIconName
import com.dodoripyo.app.domain.progress.InstrumentFamily
import com.dodoripyo.app.domain.progress.LevelIcon
import com.dodoripyo.app.domain.progress.Orchestra
import com.dodoripyo.app.domain.progress.OrchestraSeat
import java.time.LocalDate

private const val SEATS_PER_ROW = 5
private val DetailPortraitWidth = 128.dp
private val StageWidth = 220.dp

/** 지금까지 만난 악기를 악기군별로 앉힌 화면. */
@Composable
fun OrchestraScreen(onBack: () -> Unit, viewModel: OrchestraViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    OrchestraContent(uiState, onBack)
}

@Composable
internal fun OrchestraContent(uiState: OrchestraUiState, onBack: () -> Unit) {
    var openedIcon by rememberSaveable { mutableStateOf<LevelIcon?>(null) }
    val orchestra = uiState.orchestra
    orchestra?.seats?.firstOrNull { it.icon == openedIcon }?.let { seat ->
        SeatDialog(seat, uiState.today) { openedIcon = null }
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
    ) {
        DodoTopBar(stringResource(R.string.orchestra_title), stringResource(R.string.back), onBack)
        if (orchestra == null) return@Column
        if (orchestra.concert.isMet) StageCard(orchestra.concert, uiState.today)
        CountCard(orchestra)
        InstrumentFamily.entries.forEach { family ->
            FamilySection(family, orchestra.seats.filter { it.icon.family == family }) { openedIcon = it }
        }
        if (orchestra.next != null) {
            Caption(stringResource(R.string.orchestra_concert_hint, orchestra.concert.level))
        }
    }
}

/** 모두 모인 뒤 맨 위에 열리는 합주 무대. */
@Composable
private fun StageCard(concert: OrchestraSeat, today: LocalDate) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            LevelPortrait(concert.icon, isMet = true, modifier = Modifier.width(StageWidth))
            Text(text = stringResource(R.string.orchestra_concert), style = MaterialTheme.typography.titleLarge)
            Caption(levelIconIntro(concert.icon))
            concert.metOn?.let { Caption(dayText(it, today)) }
        }
    }
}

@Composable
private fun CountCard(orchestra: Orchestra) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(
                text = stringResource(R.string.orchestra_count, orchestra.seats.size, orchestra.metCount),
                style = MaterialTheme.typography.titleMedium
            )
            XpBar(orchestra.metCount.toFloat() / orchestra.seats.size)
            val next = orchestra.next
            if (next != null) {
                Caption(stringResource(R.string.orchestra_next, next.level))
            } else if (!orchestra.concert.isMet) {
                Caption(stringResource(R.string.orchestra_concert_next, orchestra.concert.level))
            }
        }
    }
}

@Composable
private fun FamilySection(family: InstrumentFamily, seats: List<OrchestraSeat>, onOpen: (LevelIcon) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        Text(
            text = familyName(family),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() }
        )
        seats.chunked(SEATS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                row.forEach { seat -> SeatTile(seat, Modifier.weight(1f)) { onOpen(seat.icon) } }
                // 줄이 덜 차도 칸 너비를 맞춘다.
                repeat(SEATS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SeatTile(seat: OrchestraSeat, modifier: Modifier, onClick: () -> Unit) {
    val label = if (seat.isMet) levelIconName(seat.icon) else stringResource(R.string.home_level, seat.level)
    val description = if (seat.isMet) label else stringResource(R.string.orchestra_locked_description, seat.level)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DodoRadius.card))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
    ) {
        LevelPortrait(seat.icon, seat.isMet, Modifier.fillMaxWidth())
        Text(
            text = label,
            // 두 줄이 되는 이름은 고르게 나눈다.
            style = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

/** 만난 악기는 소개와 처음 만난 날을, 아직인 악기는 만나는 레벨만 알려 준다. */
@Composable
private fun SeatDialog(seat: OrchestraSeat, today: LocalDate, onDismiss: () -> Unit) {
    DodoDialog(
        onDismiss = onDismiss,
        title = if (seat.isMet) levelIconName(seat.icon) else stringResource(R.string.orchestra_locked),
        confirm = DodoDialogAction(stringResource(R.string.settings_close), onDismiss)
    ) {
        LevelPortrait(
            seat.icon,
            seat.isMet,
            Modifier.width(DetailPortraitWidth).align(Alignment.CenterHorizontally)
        )
        if (!seat.isMet) {
            Text(
                text = stringResource(R.string.orchestra_locked_level, seat.level),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            return@DodoDialog
        }
        seat.icon.family?.let { Caption(familyName(it)) }
        Text(
            text = levelIconIntro(seat.icon),
            style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Heading)
        )
        seat.metOn?.let { Caption(stringResource(R.string.orchestra_met_on, dayText(it, today))) }
    }
}

@Composable
private fun familyName(family: InstrumentFamily): String = stringResource(
    when (family) {
        InstrumentFamily.PERCUSSION -> R.string.orchestra_family_percussion
        InstrumentFamily.BRASS -> R.string.orchestra_family_brass
        InstrumentFamily.WOODWIND -> R.string.orchestra_family_woodwind
        InstrumentFamily.STRINGS -> R.string.orchestra_family_strings
        InstrumentFamily.KEYBOARD_AND_BATON -> R.string.orchestra_family_keyboard
    }
)
