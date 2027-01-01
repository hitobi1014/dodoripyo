package com.dodoripyo.app.core.backup

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** 형식 [from]의 파일을 [from] + 1 형식으로 바꾼다. 바꿀 것이 없어도 등록해 빠진 단계를 테스트가 잡게 한다. */
internal typealias BackupMigration = (JsonObject) -> JsonObject

/**
 * 버전별 변환. 형식(`BackupData`, DB 구조)을 바꿔 [BackupData.FORMAT_VERSION]을 올릴 때마다
 * `현재 - 1` 키의 변환을 여기 추가하고, 예전 샘플 파일을 `src/test/resources/backup/`에 두고 테스트한다.
 */
internal val backupMigrations: Map<Int, BackupMigration> = mapOf(
    // 1 → 2: 리듬, 박별 강세, 예비 박, 템포 올리기가 생겼다. 모두 기본값이 있어 손댈 것이 없다.
    1 to { root -> root },
    // 2 → 3: 멈춘 세트 타이머의 남은 시간이 생겼다. 기본값(null)이 있어 손댈 것이 없다.
    2 to { root -> root },
    // 3 → 4: 미니 메트로놈을 펼쳐 둘지가 생겼다. 기본값(펼침)이 예전 동작과 같아 손댈 것이 없다.
    3 to { root -> root },
    // 4 → 5: 교재와 챕터가 생겼다. 예전 파일에는 교재가 없으므로 빈 목록으로 읽는다.
    4 to { root -> root },
    // 5 → 6: 곡 즐겨찾기가 생겼다. 기본값(꺼짐)이 있어 손댈 것이 없다.
    5 to { root -> root },
    // 6 → 7: 곡 폴더가 생겼다. 예전 파일에는 폴더가 없으므로 빈 목록으로 읽는다.
    6 to { root -> root },
    // 7 → 8: 곡의 구간별 템포와 구간 반복 설정이 생겼다. 기본값(구간 없음, 반복)이 있어 손댈 것이 없다.
    7 to { root -> root },
    // 8 → 9: 폴리리듬 설정이 생겼다. 기본값(기본 메트로놈, 3:2)이 있어 손댈 것이 없다.
    8 to { root -> root },
    // 9 → 10: 홈에 세워 둔 악기가 생겼다. 기본값(지금 레벨의 악기)이 예전 동작과 같아 손댈 것이 없다.
    9 to { root -> root },
    // 10 → 11: 연습 알림 설정이 생겼다. 기본값(꺼짐)이 있어 손댈 것이 없다.
    10 to { root -> root },
    // 11 → 12: 교재 섹션과 세트마다의 챕터가 생겼다. 예전 교재는 섹션이 없고, 세트의 챕터는 항목의 값을 따른다.
    11 to { root -> root },
    // 12 → 13: 연습마다 하나이던 항목 메모가 이력이 되었다. DB의 11 → 12 변환과 같게 옮긴다.
    12 to ::moveItemMemosToNotes,
    // 13 → 14: 튜너에서 고른 악기의 조가 생겼다. 기본값(기본 악기를 따라감)이 있어 손댈 것이 없다.
    13 to { root -> root },
    // 14 → 15: 악기의 조와 연습 중 튜너를 켰는지가 생겼다. 조가 없으면 이름으로 정하므로 손댈 것이 없다.
    14 to { root -> root }
)

private fun moveItemMemosToNotes(root: JsonObject): JsonObject {
    val tables = root["tables"] as? JsonObject ?: return root
    val rows = (tables["sessionItems"] as? JsonArray)?.map { it.jsonObject } ?: return root
    val notes = rows.mapNotNull { row ->
        val memo = (row["memo"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val id = row["id"] ?: return@mapNotNull null
        val updatedAt = row["updatedAt"] ?: return@mapNotNull null
        buildJsonObject {
            put("id", id)
            put("itemId", row["itemId"] ?: JsonNull)
            put("sessionItemId", id)
            put("body", memo)
            put("createdAt", updatedAt)
            put("updatedAt", updatedAt)
        }
    }
    val cleared = JsonArray(rows.map { JsonObject(it + ("memo" to JsonNull)) })
    return JsonObject(
        root + ("tables" to JsonObject(tables + mapOf("sessionItems" to cleared, "itemNotes" to JsonArray(notes))))
    )
}

/** [root]를 현재 형식까지 단계마다 변환한다. 현재 형식이면 그대로 돌려준다. */
internal fun migrateToCurrent(root: JsonObject, version: Int): JsonObject {
    var current = root
    for (from in version until BackupData.FORMAT_VERSION) {
        val migrate = backupMigrations[from] ?: throw SerializationException("no migration from format $from")
        current = JsonObject(migrate(current) + ("formatVersion" to JsonPrimitive(from + 1)))
    }
    return current
}
