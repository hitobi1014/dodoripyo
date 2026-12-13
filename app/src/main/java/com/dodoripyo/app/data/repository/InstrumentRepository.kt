package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.database.dao.InstrumentDao
import com.dodoripyo.app.domain.model.Instrument
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class InstrumentRepository @Inject constructor(private val instrumentDao: InstrumentDao) {
    fun observeInstruments(): Flow<List<Instrument>> =
        instrumentDao.observeActive().map { list -> list.map { Instrument(it.id, it.name) } }
}
