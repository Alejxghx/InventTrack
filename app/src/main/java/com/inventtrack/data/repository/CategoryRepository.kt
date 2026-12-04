package com.inventtrack.data.repository

import com.inventtrack.data.model.Categoria
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface CategoryRepository {
    /** Categorías con [Categoria.cantidadProductos] calculado desde los productos actuales. */
    fun observeCategories(): Flow<List<Categoria>>

    /** Crea la categoría si su id es 0; si no, la renombra. Falla si el nombre está vacío o repetido. */
    suspend fun upsert(categoria: Categoria): Result<Categoria>

    /** Falla si todavía hay productos en la categoría. */
    suspend fun delete(id: Int): Result<Unit>

    /** Vuelve a leer los categorías del servidor. Los fakes no lo necesitan. */
    suspend fun refresh(): Result<Unit> = Result.success(Unit)

    /** Último error al cargar la lista, o null si la última carga fue bien. */
    fun observeLoadError(): Flow<String?> = flowOf(null)
}
