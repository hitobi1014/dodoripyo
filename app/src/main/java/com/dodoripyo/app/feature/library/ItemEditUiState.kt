package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.ItemCategory
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem

const val MAX_SETS = 20
const val MAX_REPS = 999
const val MAX_MINUTES = 180
const val MAX_REST_SECONDS = 3600
const val MAX_XP_PER_REP = 100

/** 세트 하나의 입력값. 타입을 바꿔도 다른 쪽 값이 남게 횟수와 시간을 따로 둔다. */
data class SetInput(val reps: String = "1", val minutes: String = "5", val seconds: String = "0") {
    fun repsOrNull(): Int? = reps.toIntOrNull()?.takeIf { it in 1..MAX_REPS }

    /** 분·초를 초로. 빈 칸은 0으로 보고, 합이 0이면 null. */
    fun durationOrNull(): Int? {
        val m = if (minutes.isBlank()) 0 else minutes.toIntOrNull() ?: return null
        val s = if (seconds.isBlank()) 0 else seconds.toIntOrNull() ?: return null
        if (m !in 0..MAX_MINUTES || s !in 0..59) return null
        return (m * 60 + s).takeIf { it > 0 }
    }
}

/** 편집 중인 입력값. 숫자는 지우고 다시 쓸 수 있게 문자열로 둔다. */
data class ItemForm(
    val name: String = "",
    val categoryId: String = "",
    val type: ItemType = ItemType.REPS,
    val sets: List<SetInput> = listOf(SetInput()),
    val restSeconds: String = "60",
    val xpPerRep: String = "1",
    val memo: String = ""
) {
    val isNameValid: Boolean get() = name.isNotBlank()
    val isRestValid: Boolean get() = restSeconds.toIntOrNull() in 0..MAX_REST_SECONDS

    // 시간형은 횟수를 XP로 세지 않아 무게를 입력받지 않는다.
    val isXpValid: Boolean get() = type == ItemType.TIME || xpPerRep.toIntOrNull() in 1..MAX_XP_PER_REP

    fun isSetValid(set: SetInput): Boolean =
        if (type == ItemType.REPS) set.repsOrNull() != null else set.durationOrNull() != null

    val isValid: Boolean
        get() = isNameValid && categoryId.isNotEmpty() && isRestValid && isXpValid &&
            sets.isNotEmpty() && sets.all { isSetValid(it) }

    /** 늘어난 세트는 마지막 세트 값을 이어받는다. */
    fun withSetCount(count: Int): ItemForm {
        val size = count.coerceIn(1, MAX_SETS)
        val last = sets.lastOrNull() ?: SetInput()
        return copy(sets = List(size) { sets.getOrElse(it) { last } })
    }

    /** 모든 세트를 첫 세트와 같게. */
    fun withSameSets(): ItemForm = copy(sets = List(sets.size) { sets.first() })

    /** [original]의 id를 유지한 항목을 만든다. [isValid]일 때만 부른다. */
    fun toItem(original: PracticeItem): PracticeItem = original.copy(
        name = name.trim(),
        categoryId = categoryId,
        type = type,
        targets = sets.mapNotNull { if (type == ItemType.REPS) it.repsOrNull() else it.durationOrNull() },
        restSeconds = restSeconds.toInt(),
        memo = memo.trim().ifEmpty { null },
        xpPerRep = xpPerRep.toIntOrNull()?.takeIf { it in 1..MAX_XP_PER_REP } ?: 1
    )

    companion object {
        fun from(item: PracticeItem) = ItemForm(
            name = item.name,
            categoryId = item.categoryId,
            type = item.type,
            sets = item.targets.map { target ->
                if (item.type == ItemType.REPS) {
                    SetInput(reps = target.toString())
                } else {
                    SetInput(minutes = (target / 60).toString(), seconds = (target % 60).toString())
                }
            }.ifEmpty { listOf(SetInput()) },
            restSeconds = item.restSeconds.toString(),
            xpPerRep = item.xpPerRep.toString(),
            memo = item.memo.orEmpty()
        )
    }
}

/** 같은 카테고리에 이름이 같은(대소문자 무시) 다른 항목이 있는지. */
fun isDuplicateName(others: List<PracticeItem>, form: ItemForm, itemId: String): Boolean = others.any {
    it.id != itemId && it.categoryId == form.categoryId && it.name.equals(form.name.trim(), ignoreCase = true)
}

data class ItemEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val form: ItemForm = ItemForm(),
    /** 고를 수 있는 카테고리. '곡'과 '교재'는 그쪽에서만 만들어지므로 빠진다. */
    val categories: List<ItemCategory> = emptyList(),
    val isDuplicateName: Boolean = false,
    /** 루틴에 담겼거나 연습 기록이 있는 항목은 타입을 바꿀 수 없다. */
    val isTypeLocked: Boolean = false,
    /** 저장을 눌러 본 뒤에만 오류를 보여 준다. */
    val showErrors: Boolean = false
)

sealed interface ItemEditEffect {
    data object Close : ItemEditEffect
}
