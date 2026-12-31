package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.database.dao.InstrumentDao
import com.dodoripyo.app.core.database.entity.InstrumentEntity
import com.dodoripyo.app.domain.model.Instrument
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 악기 저장소. 기본 악기는 DataStore의 default_instrument_id이며,
 * 보관하지 않은 악기가 있으면 항상 그중 하나를 가리키게 맞춘다.
 */
class InstrumentRepository @Inject constructor(
    private val instrumentDao: InstrumentDao,
    private val settingsRepository: SettingsRepository
) {
    /** 보관하지 않은 악기. */
    fun observeInstruments(): Flow<List<Instrument>> =
        instrumentDao.observeActive().map { list -> list.map { it.toInstrument() } }

    fun observeArchivedInstruments(): Flow<List<Instrument>> =
        instrumentDao.observeArchived().map { list -> list.map { it.toInstrument() } }

    /** 기본 악기 id. 악기가 없으면 null. */
    fun observeDefaultInstrumentId(): Flow<String?> =
        combine(observeInstruments(), settingsRepository.settings) { instruments, settings ->
            settings.defaultInstrumentId?.takeIf { id -> instruments.any { it.id == id } }
        }

    suspend fun add(name: String, color: Int): String {
        val id = UUID.randomUUID().toString()
        instrumentDao.insert(InstrumentEntity(id, name.trim(), color, null, System.currentTimeMillis()))
        ensureDefault()
        return id
    }

    /** 같은 이름의 악기가 있으면 그것을 쓰고(보관했으면 되살린다), 없으면 만든다. 악기의 id를 돌려준다. */
    suspend fun addOrRestore(name: String, color: Int): String {
        val sameName: (InstrumentEntity) -> Boolean = { it.name.trim().equals(name.trim(), ignoreCase = true) }
        instrumentDao.observeActive().first().firstOrNull(sameName)?.let { return it.id }
        val archived = instrumentDao.observeArchived().first().firstOrNull(sameName) ?: return add(name, color)
        unarchive(archived.id)
        return archived.id
    }

    suspend fun update(id: String, name: String, color: Int) {
        val current = instrumentDao.observeById(id).first() ?: return
        instrumentDao.update(current.copy(name = name.trim(), color = color, updatedAt = System.currentTimeMillis()))
    }

    suspend fun archive(id: String) {
        instrumentDao.archive(id, System.currentTimeMillis())
        ensureDefault()
    }

    suspend fun unarchive(id: String) {
        instrumentDao.unarchive(id, System.currentTimeMillis())
        ensureDefault()
    }

    suspend fun setDefault(id: String) = settingsRepository.setDefaultInstrumentId(id)

    // 기본 악기가 없거나 보관됐으면 남은 악기 중 이름순 첫 번째로 바꾸고, 남은 게 없으면 비운다.
    private suspend fun ensureDefault() {
        val active = instrumentDao.observeActive().first()
        val current = settingsRepository.settings.first().defaultInstrumentId
        if (active.any { it.id == current }) return
        settingsRepository.setDefaultInstrumentId(active.firstOrNull()?.id)
    }

    private fun InstrumentEntity.toInstrument() = Instrument(id, name, color)
}
