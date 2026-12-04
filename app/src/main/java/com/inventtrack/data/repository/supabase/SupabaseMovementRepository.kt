package com.inventtrack.data.repository.supabase

import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.TipoMovimiento
import com.inventtrack.data.remote.RealtimeSync
import com.inventtrack.data.remote.dto.MovimientoDto
import com.inventtrack.data.remote.dto.toDomain
import com.inventtrack.data.remote.dto.toTimestamptz
import com.inventtrack.data.remote.runRemote
import com.inventtrack.data.repository.MovementRepository
import com.inventtrack.data.repository.ProductRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDateTime

class SupabaseMovementRepository(
    private val supabase: SupabaseClient,
    private val productRepository: ProductRepository,
    private val ioDispatcher: CoroutineDispatcher,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : MovementRepository {

    private val cache = MutableStateFlow<List<Movimiento>?>(null)
    private val loadError = MutableStateFlow<String?>(null)

    private val sync = RealtimeSync(
        supabase = supabase,
        scope = scope,
        channelName = "app-movimientos",
        tables = listOf("movimientos"),
        onRefresh = { refresh() },
        onSignedOut = {
            cache.value = emptyList()
            loadError.value = null
        }
    )

    override fun observeMovements(): Flow<List<Movimiento>> = cache
        .onStart { sync.start() }
        .filterNotNull()
        .flowOn(ioDispatcher)

    override fun observeLoadError(): Flow<String?> = loadError.asStateFlow()

    override suspend fun refresh(): Result<Unit> = withContext(ioDispatcher) {
        runRemote("No se pudieron cargar los movimientos.") {
            supabase.from("movimientos").select {
                order("fecha", Order.DESCENDING)
                limit(MAX_MOVIMIENTOS)
            }.decodeList<MovimientoDto>().map { it.toDomain() }
        }.onSuccess {
            cache.value = it
            loadError.value = null
        }.onFailure {
            if (cache.value == null) cache.value = emptyList()
            loadError.value = it.message
        }.map { }
    }

    /** Una sola transacción en el servidor: bloquea el producto, valida el stock, lo actualiza y audita. */
    override suspend fun register(
        productoId: Int,
        tipo: TipoMovimiento,
        cantidad: Int,
        fecha: LocalDateTime,
        nota: String
    ): Result<Movimiento> = withContext(ioDispatcher) {
        if (cantidad <= 0) {
            return@withContext Result.failure(IllegalArgumentException("La cantidad debe ser mayor que cero."))
        }
        runRemote("No se pudo registrar el movimiento.") {
            supabase.postgrest.rpc(
                "registrar_movimiento",
                buildJsonObject {
                    put("p_producto_id", productoId)
                    put("p_tipo", tipo.name)
                    put("p_cantidad", cantidad)
                    put("p_fecha", fecha.toTimestamptz())
                    put("p_nota", nota.trim())
                }
            ).decodeAs<MovimientoDto>().toDomain()
        }.onSuccess {
            refresh()
            productRepository.refresh()
        }
    }

    private companion object {
        const val MAX_MOVIMIENTOS = 1000L
    }
}
