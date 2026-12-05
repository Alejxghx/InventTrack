package com.inventtrack.data.repository

import com.inventtrack.data.model.Lote
import kotlinx.coroutines.flow.Flow

interface LoteRepository {
    fun observeLotes(productoId: Int): Flow<List<Lote>>
    fun observeProximosAVencer(dias: Int): Flow<List<Lote>>
    suspend fun upsert(lote: Lote): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
}
