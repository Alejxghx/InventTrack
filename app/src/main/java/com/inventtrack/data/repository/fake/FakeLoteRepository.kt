package com.inventtrack.data.repository.fake

import com.inventtrack.data.model.Lote
import com.inventtrack.data.repository.LoteRepository
import com.inventtrack.data.source.MockDataSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

class FakeLoteRepository(
    private val ioDispatcher: CoroutineDispatcher
) : LoteRepository {

    private val _lotes = MutableStateFlow(MockDataSource().lotes().toList())

    override fun observeLotes(productoId: Int): Flow<List<Lote>> {
        return _lotes.map { lotes ->
            lotes.filter { it.productoId == productoId }
        }
    }

    override fun observeProximosAVencer(dias: Int): Flow<List<Lote>> {
        return _lotes.map { lotes ->
            val limitDate = LocalDate.now().plusDays(dias.toLong())
            lotes.filter { !it.fechaVencimiento.isAfter(limitDate) }
        }
    }

    override suspend fun upsert(lote: Lote): Result<Unit> = withContext(ioDispatcher) {
        delay(500)
        val current = _lotes.value.toMutableList()
        val index = current.indexOfFirst { it.id == lote.id }
        if (index != -1) {
            current[index] = lote
        } else {
            current.add(lote)
        }
        _lotes.value = current
        Result.success(Unit)
    }

    override suspend fun delete(id: String): Result<Unit> = withContext(ioDispatcher) {
        delay(500)
        val current = _lotes.value.toMutableList()
        current.removeAll { it.id == id }
        _lotes.value = current
        Result.success(Unit)
    }
}
