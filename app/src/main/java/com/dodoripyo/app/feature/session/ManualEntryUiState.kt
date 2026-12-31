package com.dodoripyo.app.feature.session

import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.ManualItem
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.SessionSavedResult
import com.dodoripyo.app.domain.progress.ManualEntryError
import java.time.LocalDate
import java.time.LocalTime

private const val MAX_SET_REPS = 999
private const val MAX_SET_MINUTES = 600

/** 세트 입력값. 횟수형은 [reps], 시간형은 [minutes]·[seconds]를 쓴다. */
data class ManualSetInput(
    val reps: String = "",
    val minutes: String = "",
    val seconds: String = "",
    val bpm: String = ""
) {
    fun amount(type: ItemType): Int? {
        if (type == ItemType.REPS) return reps.toIntOrNull()?.takeIf { it in 1..MAX_SET_REPS }
        val m = if (minutes.isBlank()) 0 else minutes.toIntOrNull() ?: return null
        val s = if (seconds.isBlank()) 0 else seconds.toIntOrNull() ?: return null
        if (m !in 0..MAX_SET_MINUTES || s !in 0..59) return null
        return (m * 60 + s).takeIf { it > 0 }
    }

    val isBpmValid: Boolean
        get() = bpm.isBlank() || bpm.toIntOrNull() in MetronomeSettings.MIN_BPM..MetronomeSettings.MAX_BPM

    companion object {
        fun of(type: ItemType, target: Int) = if (type == ItemType.REPS) {
            ManualSetInput(reps = target.toString())
        } else {
            ManualSetInput(minutes = (target / 60).toString(), seconds = (target % 60).toString())
        }
    }
}

data class ManualItemInput(
    val key: String,
    val itemId: String,
    val name: String,
    val type: ItemType,
    val sets: List<ManualSetInput>
) {
    /** 입력이 잘못됐으면 null. */
    fun toItem(): ManualItem? {
        val done = sets.map { set ->
            val amount = set.amount(type)
            if (amount == null || !set.isBpmValid) return null
            DoneSet(amount, set.bpm.toIntOrNull())
        }
        return ManualItem(itemId, type, done)
    }
}

data class ManualEntryUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val date: LocalDate = LocalDate.MIN,
    val time: LocalTime = LocalTime.MIDNIGHT,
    val minutes: String = "30",
    val instruments: List<Instrument> = emptyList(),
    val instrumentId: String? = null,
    val items: List<ManualItemInput> = emptyList(),
    val pickerGroups: List<ItemGroup> = emptyList(),
    val isPickerOpen: Boolean = false,
    val memo: String = "",
    /** 저장을 눌러 본 뒤에만 입력 오류를 보여 준다. */
    val showErrors: Boolean = false,
    val error: ManualEntryError? = null,
    val minutesThatDay: Int = 0,
    /** 저장한 뒤에 채워진다. */
    val result: SessionSavedResult? = null
) {
    /** 저장을 눌렀는데 비었거나 범위를 벗어난 칸이 있다. */
    val hasInvalidInput: Boolean
        get() = showErrors && (minutes.toIntOrNull() == null || items.any { it.toItem() == null })
}

sealed interface ManualEntryEffect {
    data object Close : ManualEntryEffect
}
