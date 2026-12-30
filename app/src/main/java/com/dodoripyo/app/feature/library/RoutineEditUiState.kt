package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import com.dodoripyo.app.domain.model.RoutineEntry

/** 루틴 칸 하나의 목표·휴식을 고치는 중인 값. */
data class EntryEdit(val entryId: String, val name: String, val form: ItemForm, val showErrors: Boolean = false) {
    val isValid: Boolean get() = form.isRestValid && form.sets.all { form.isSetValid(it) }

    /** [isValid]일 때만 부른다. */
    fun applyTo(entry: RoutineEntry): RoutineEntry = entry.copy(
        targets = form.sets.mapNotNull {
            if (entry.type == ItemType.REPS) it.repsOrNull() else it.durationOrNull()
        },
        restSeconds = form.restSeconds.toInt()
    )

    companion object {
        fun from(entry: RoutineEntry) = EntryEdit(
            entryId = entry.id,
            name = entry.name,
            form = ItemForm.from(
                PracticeItem("", "", entry.name, entry.type, entry.targets, restSeconds = entry.restSeconds)
            )
        )
    }
}

/** 항목의 기본값을 복사한 새 칸. 이후 항목을 고쳐도 바뀌지 않는다. */
fun newEntry(id: String, item: PracticeItem) =
    RoutineEntry(id, item.id, item.name, item.type, item.targets, item.restSeconds)

/** 고른 순서대로 맨 뒤에 붙인다. 이미 담은 항목도 한 번 더 담는다. */
fun List<RoutineEntry>.withItems(items: List<PracticeItem>, newId: () -> String): List<RoutineEntry> =
    this + items.map { newEntry(newId(), it) }

data class RoutineEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val name: String = "",
    val folder: String = "",
    val instrumentId: String? = null,
    val entries: List<RoutineEntry> = emptyList(),
    val instruments: List<Instrument> = emptyList(),
    /** 이미 쓰고 있는 폴더 이름. */
    val folders: List<String> = emptyList(),
    val pickerGroups: List<ItemGroup> = emptyList(),
    val isPickerOpen: Boolean = false,
    val entryEdit: EntryEdit? = null,
    val showErrors: Boolean = false
)

sealed interface RoutineEditEffect {
    data object Close : RoutineEditEffect
}
