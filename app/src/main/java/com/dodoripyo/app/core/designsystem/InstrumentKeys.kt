package com.dodoripyo.app.core.designsystem

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.InstrumentKey

/** "Bb 악기"처럼 조를 부르는 이름. */
@get:StringRes
val InstrumentKey.labelRes: Int
    get() = when (this) {
        InstrumentKey.C -> R.string.tuner_key_c
        InstrumentKey.B_FLAT -> R.string.tuner_key_b_flat
        InstrumentKey.E_FLAT -> R.string.tuner_key_e_flat
        InstrumentKey.F -> R.string.tuner_key_f
        InstrumentKey.A -> R.string.tuner_key_a
        InstrumentKey.G -> R.string.tuner_key_g
    }

@get:ArrayRes
private val InstrumentKey.namesRes: Int
    get() = when (this) {
        InstrumentKey.C -> R.array.tuner_key_names_c
        InstrumentKey.B_FLAT -> R.array.tuner_key_names_b_flat
        InstrumentKey.E_FLAT -> R.array.tuner_key_names_e_flat
        InstrumentKey.F -> R.array.tuner_key_names_f
        InstrumentKey.A -> R.array.tuner_key_names_a
        InstrumentKey.G -> R.array.tuner_key_names_g
    }

@Composable
internal fun instrumentKeyNames(): Map<InstrumentKey, List<String>> =
    InstrumentKey.entries.associateWith { stringArrayResource(it.namesRes).toList() }

/** 악기 이름에 맞는 조. 모르는 이름이거나 악기가 없으면 실음 그대로인 C다. */
internal fun instrumentKeyOf(name: String?, names: Map<InstrumentKey, List<String>>): InstrumentKey =
    names.entries.firstOrNull { name?.trim() in it.value }?.key ?: InstrumentKey.C

/** 악기에 저장한 조. 저장하지 않았으면 이름에 맞는 조이고, 악기가 없으면 C다. */
internal fun Instrument?.keyOr(names: Map<InstrumentKey, List<String>>): InstrumentKey =
    this?.key ?: instrumentKeyOf(this?.name, names)

@Composable
fun Instrument?.resolvedKey(): InstrumentKey = keyOr(instrumentKeyNames())

/** 조를 고를 때의 목록. 이름 아래에 그 조의 악기를 적는다. */
@Composable
fun instrumentKeyOptions(): List<SelectOption<InstrumentKey>> = instrumentKeyNames().map { (key, names) ->
    SelectOption(key, stringResource(key.labelRes), description = names.joinToString())
}
