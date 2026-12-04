package com.inventtrack.data.repository.supabase

import com.inventtrack.data.model.Categoria
import com.inventtrack.data.remote.MensajesError
import com.inventtrack.data.remote.RealtimeSync
import com.inventtrack.data.remote.RemoteDataException
import com.inventtrack.data.remote.dto.CategoriaDto
import com.inventtrack.data.remote.dto.IdDto
import com.inventtrack.data.remote.dto.toDomain
import com.inventtrack.data.remote.dto.toWriteDto
import com.inventtrack.data.remote.runRemote
import com.inventtrack.data.repository.AuthRepository
import com.inventtrack.data.repository.CategoryRepository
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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

class SupabaseCategoryRepository(
    private val supabase: SupabaseClient,
    private val productRepository: ProductRepository,
    private val authRepository: AuthRepository,
    private val ioDispatcher: CoroutineDispatcher,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : CategoryRepository {

    private val cache = MutableStateFlow<List<Categoria>?>(null)
    private val loadError = MutableStateFlow<String?>(null)

    // Escucha productos porque el conteo por categoría cambia con ellos.
    private val sync = RealtimeSync(
        supabase = supabase,
        scope = scope,
        channelName = "app-categorias",
        tables = listOf("productos"),
        onRefresh = { refresh() },
        onSignedOut = {
            cache.value = emptyList()
            loadError.value = null
        }
    )

    override fun observeCategories(): Flow<List<Categoria>> = cache
        .onStart { sync.start() }
        .filterNotNull()
        .flowOn(ioDispatcher)

    override fun observeLoadError(): Flow<String?> = loadError.asStateFlow()

    override suspend fun refresh(): Result<Unit> = withContext(ioDispatcher) {
        runRemote("No se pudieron cargar las categorías.") {
            supabase.from(VISTA).select {
                order("nombre", Order.ASCENDING)
            }.decodeList<CategoriaDto>().map { it.toDomain() }
        }.onSuccess {
            cache.value = it
            loadError.value = null
        }.onFailure {
            if (cache.value == null) cache.value = emptyList()
            loadError.value = it.message
        }.map { }
    }

    override suspend fun upsert(categoria: Categoria): Result<Categoria> = withContext(ioDispatcher) {
        val nombre = categoria.nombre.trim()
        if (nombre.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("El nombre de la categoría no puede estar vacío."))
        }
        val limpia = categoria.copy(nombre = nombre)
        runRemote(ERRORES_GUARDAR) {
            val id = if (limpia.id == 0) {
                supabase.from(TABLA).insert(limpia.toWriteDto()) {
                    select(Columns.list("id"))
                }.decodeSingle<IdDto>().id
            } else {
                supabase.from(TABLA).update(limpia.toWriteDto()) {
                    select(Columns.list("id"))
                    filter { eq("id", limpia.id) }
                }.decodeSingleOrNull<IdDto>()?.id ?: throw RemoteDataException("La categoría no existe.")
            }
            limpia.copy(id = id.toInt())
        }.onSuccess { guardada ->
            refresh()
            // Los productos muestran el nombre de la categoría: se recargan si cambió.
            if (categoria.id != 0) productRepository.refresh()
            cache.value?.find { it.id == guardada.id }?.let { return@withContext Result.success(it) }
        }
    }

    override suspend fun delete(id: Int): Result<Unit> = withContext(ioDispatcher) {
        val categoria = cache.value?.find { it.id == id }
        if (categoria != null && categoria.cantidadProductos > 0) {
            return@withContext Result.failure(
                IllegalStateException(
                    "No se puede eliminar ${categoria.nombre}: tiene ${categoria.cantidadProductos} productos."
                )
            )
        }
        runRemote(ERRORES_ELIMINAR) {
            val borradas = supabase.from(TABLA).delete {
                select(Columns.list("id"))
                filter { eq("id", id) }
            }.decodeList<IdDto>()
            // Con RLS, un empleado no recibe error: simplemente no borra ninguna fila.
            if (borradas.isEmpty()) {
                val esAdmin = authRepository.currentUser.value?.rol == "admin"
                throw RemoteDataException(
                    if (esAdmin) "La categoría no existe."
                    else "Solo un administrador puede eliminar categorías."
                )
            }
        }.onSuccess { refresh() }
    }

    private companion object {
        const val TABLA = "categorias"
        const val VISTA = "categorias_con_conteo"
        val ERRORES_GUARDAR = MensajesError(
            porDefecto = "No se pudo guardar la categoría.",
            duplicado = "Ya existe una categoría con ese nombre."
        )
        val ERRORES_ELIMINAR = MensajesError(
            porDefecto = "No se pudo eliminar la categoría.",
            enUso = "No se puede eliminar: la categoría tiene productos (incluidos los archivados)."
        )
    }
}
