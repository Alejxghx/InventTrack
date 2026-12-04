package com.inventtrack.data.repository

import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.TipoMovimiento
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDateTime

interface MovementRepository {
    /** Movimientos ordenados del más reciente al más antiguo. */
    fun observeMovements(): Flow<List<Movimiento>>

    /**
     * Registra el movimiento y actualiza el stock en [ProductRepository].
     * Falla si el producto no existe, la cantidad no es positiva o la salida supera el stock.
     */
    suspend fun register(
        productoId: Int,
        tipo: TipoMovimiento,
        cantidad: Int,
        fecha: LocalDateTime,
        nota: String
    ): Result<Movimiento>

    /** Vuelve a leer los movimientos del servidor. Los fakes no lo necesitan. */
    suspend fun refresh(): Result<Unit> = Result.success(Unit)

    /** Último error al cargar la lista, o null si la última carga fue bien. */
    fun observeLoadError(): Flow<String?> = flowOf(null)
}
