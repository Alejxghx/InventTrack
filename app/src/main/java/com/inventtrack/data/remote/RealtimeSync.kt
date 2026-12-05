package com.inventtrack.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Mantiene al día la caché de un repositorio: al iniciar sesión hace [onRefresh] y se suscribe
 * a un canal Realtime con los cambios de [tables]; al cerrar sesión se desuscribe y llama a [onSignedOut].
 */
internal class RealtimeSync(
    private val supabase: SupabaseClient,
    private val scope: CoroutineScope,
    private val channelName: String,
    private val tables: List<String>,
    private val onRefresh: suspend () -> Unit,
    private val onSignedOut: () -> Unit
) {
    private val started = AtomicBoolean(false)
    private var channel: RealtimeChannel? = null
    private var changesJob: Job? = null

    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            // Carga inicial inmediata para asegurar que la caché no quede en null si sessionStatus se retrasa
            launch { runCatching { onRefresh() } }
            supabase.auth.sessionStatus
                // Solo importa quién tiene la sesión; la renovación del token no recarga nada.
                .mapNotNull { status ->
                    when (status) {
                        is SessionStatus.Authenticated -> status.session.user?.id ?: ""
                        is SessionStatus.NotAuthenticated -> NO_SESSION
                        else -> null
                    }
                }
                .distinctUntilChanged()
                .collect { userId ->
                    if (userId == NO_SESSION) {
                        unsubscribe()
                        onSignedOut()
                    } else {
                        launch { runCatching { onRefresh() } }
                        subscribe()
                    }
                }
        }
    }

    private suspend fun subscribe() {
        if (channel != null) return
        val newChannel = supabase.channel(channelName)
        val changes = tables.map { name ->
            newChannel.postgresChangeFlow<PostgresAction>(schema = "public") { table = name }
        }
        changesJob = merge(*changes.toTypedArray()).onEach { onRefresh() }.launchIn(scope)
        channel = newChannel
        // Sin Realtime la app sigue funcionando: cada escritura hace su propio refresh.
        runCatching { newChannel.subscribe() }
    }

    private suspend fun unsubscribe() {
        changesJob?.cancel()
        changesJob = null
        channel?.let { runCatching { supabase.realtime.removeChannel(it) } }
        channel = null
    }

    private companion object {
        const val NO_SESSION = "<sin-sesion>"
    }
}
