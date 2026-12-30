package com.dodoripyo.app.domain.model

/** 곡 폴더. [id]가 비어 있으면 아직 저장하지 않은 새 폴더다. [songs]는 연주 순서이고 보관한 곡은 빠진다. */
data class SongFolder(
    val id: String = "",
    val name: String = "",
    val memo: String? = null,
    val songs: List<Song> = emptyList(),
    val archivedAt: Long? = null
)

/**
 * 보이는 것만 [reordered] 순서로 바꾼 전체 순서. [reordered]에 없는 것(보관한 곡)은 제자리에 둔다.
 */
fun mergeOrder(all: List<String>, reordered: List<String>): List<String> {
    val visible = all.toSet().let { known -> reordered.distinct().filter { it in known } }
    val moved = visible.toSet()
    val next = visible.iterator()
    return all.map { if (it in moved) next.next() else it }
}
