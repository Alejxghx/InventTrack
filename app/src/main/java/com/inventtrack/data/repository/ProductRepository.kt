package com.inventtrack.data.repository

import com.inventtrack.data.model.Producto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface ProductRepository {
    fun observeProducts(): Flow<List<Producto>>

    fun observeProduct(id: Int): Flow<Producto?>

    suspend fun getProduct(id: Int): Producto?

    /**
     * Crea el producto si su id es 0; si no, lo reemplaza. Devuelve el producto guardado.
     * Lanza una excepción con un mensaje en español si no se puede guardar.
     */
    suspend fun upsert(producto: Producto): Producto

    /** Con Supabase es un borrado lógico (archiva): el historial de movimientos se conserva. */
    suspend fun delete(id: Int)

    /**
     * Suma [delta] al stock. Falla si el producto no existe o si el stock quedaría negativo.
     * Uso interno de los fakes: con Supabase el stock solo cambia mediante
     * [MovementRepository.register] (RPC registrar_movimiento) y esta función siempre falla.
     */
    suspend fun adjustStock(id: Int, delta: Int): Result<Producto>

    /** Cambia la categoría de todos los productos que usan [anterior]. Con Supabase no hace falta (FK). */
    suspend fun replaceCategory(anterior: String, nueva: String)

    /** Vuelve a leer los productos del servidor. Los fakes no lo necesitan. */
    suspend fun refresh(): Result<Unit> = Result.success(Unit)

    /** Último error al cargar la lista (p. ej. "Sin conexión"), o null si la última carga fue bien. */
    fun observeLoadError(): Flow<String?> = flowOf(null)
}
