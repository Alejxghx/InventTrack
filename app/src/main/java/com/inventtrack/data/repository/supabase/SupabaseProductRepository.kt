package com.inventtrack.data.repository.supabase

import com.inventtrack.data.model.Producto
import com.inventtrack.data.remote.MensajesError
import com.inventtrack.data.remote.RealtimeSync
import com.inventtrack.data.remote.RemoteDataException
import com.inventtrack.data.remote.dto.IdDto
import com.inventtrack.data.remote.dto.ProductoActivoDto
import com.inventtrack.data.remote.dto.ProductoDto
import com.inventtrack.data.remote.dto.toDomain
import com.inventtrack.data.remote.dto.toInsertDto
import com.inventtrack.data.remote.dto.toUpdateDto
import com.inventtrack.data.remote.runRemote
import com.inventtrack.data.repository.ProductRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

class SupabaseProductRepository(
    private val supabase: SupabaseClient,
    private val ioDispatcher: CoroutineDispatcher,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : ProductRepository {

    // Caché y fuente única de verdad de la app. null = todavía no se cargó.
    private val cache = MutableStateFlow<List<Producto>?>(null)
    private val loadError = MutableStateFlow<String?>(null)

    private val sync = RealtimeSync(
        supabase = supabase,
        scope = scope,
        channelName = "app-productos",
        tables = listOf("productos"),
        onRefresh = { refresh() },
        onSignedOut = {
            cache.value = emptyList()
            loadError.value = null
        }
    )

    override fun observeProducts(): Flow<List<Producto>> = cache
        .onStart { sync.start() }
        .filterNotNull()
        .flowOn(ioDispatcher)

    override fun observeProduct(id: Int): Flow<Producto?> = observeProducts()
        .map { list -> list.find { it.id == id } }
        .distinctUntilChanged()

    override fun observeLoadError(): Flow<String?> = loadError.asStateFlow()

    override suspend fun refresh(): Result<Unit> = withContext(ioDispatcher) {
        runRemote("No se pudieron cargar los productos.") {
            supabase.from(TABLA).select(Columns.raw(SELECT)) {
                filter { eq("activo", true) }
                order("nombre", Order.ASCENDING)
            }.decodeList<ProductoDto>().map { it.toDomain() }
        }.onSuccess {
            cache.value = it
            loadError.value = null
        }.onFailure {
            if (cache.value == null) cache.value = emptyList()
            loadError.value = it.message
        }.map { }
    }

    override suspend fun getProduct(id: Int): Producto? = withContext(ioDispatcher) {
        cache.value?.find { it.id == id } ?: runRemote("No se pudo cargar el producto.") {
            supabase.from(TABLA).select(Columns.raw(SELECT)) {
                filter {
                    eq("id", id)
                    eq("activo", true)
                }
            }.decodeSingleOrNull<ProductoDto>()?.toDomain()
        }.getOrNull()
    }

    override suspend fun upsert(producto: Producto): Producto = withContext(ioDispatcher) {
        runRemote(ERRORES_GUARDAR) {
            val categoriaId = categoriaIdPorNombre(producto.categoria)
            val dto = if (producto.id == 0) {
                supabase.from(TABLA).insert(producto.toInsertDto(categoriaId)) {
                    select(Columns.raw(SELECT))
                }.decodeSingle<ProductoDto>()
            } else {
                supabase.from(TABLA).update(producto.toUpdateDto(categoriaId)) {
                    select(Columns.raw(SELECT))
                    filter { eq("id", producto.id) }
                }.decodeSingleOrNull<ProductoDto>() ?: throw RemoteDataException("El producto no existe.")
            }
            dto.toDomain()
        }.onSuccess { refresh() }.getOrThrow()
    }

    /**
     * Borrado lógico (B4): marca activo = false. Los movimientos conservan su producto.
     * El contrato no devuelve Result, así que un fallo se expone por [observeLoadError].
     */
    override suspend fun delete(id: Int) = withContext(ioDispatcher) {
        runRemote("No se pudo eliminar el producto.") {
            supabase.from(TABLA).update(ProductoActivoDto(activo = false)) {
                filter { eq("id", id) }
            }
        }.onSuccess { refresh() }
            .onFailure { loadError.value = it.message }
        Unit
    }

    override suspend fun adjustStock(id: Int, delta: Int): Result<Producto> =
        Result.failure(UnsupportedOperationException("El stock solo cambia registrando un movimiento."))

    // El producto apunta a la categoría por id: el renombre no requiere tocar productos.
    override suspend fun replaceCategory(anterior: String, nueva: String) {
        refresh()
    }

    private suspend fun categoriaIdPorNombre(nombre: String): Long {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) throw RemoteDataException("Selecciona una categoría.")
        return supabase.from("categorias").select(Columns.list("id")) {
            filter { eq("nombre", limpio) }
        }.decodeSingleOrNull<IdDto>()?.id ?: throw RemoteDataException("La categoría $limpio no existe.")
    }

    private companion object {
        const val TABLA = "productos"
        const val SELECT = "*, categorias(nombre)"
        val ERRORES_GUARDAR = MensajesError(
            porDefecto = "No se pudo guardar el producto.",
            duplicado = "Ya existe un producto con ese código de barras.",
            enUso = "La categoría seleccionada no existe."
        )
    }
}
