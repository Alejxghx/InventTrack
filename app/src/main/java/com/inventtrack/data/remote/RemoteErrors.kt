package com.inventtrack.data.remote

import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import kotlinx.coroutines.CancellationException
import java.io.IOException

/** Error ya traducido al español. La UI solo ve su [message], nunca la excepción de la librería. */
class RemoteDataException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal const val MENSAJE_SIN_CONEXION = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
internal const val MENSAJE_SIN_PERMISO = "No tienes permiso para realizar esta acción."

/**
 * Mensajes específicos de una operación. [duplicado] se usa con unique_violation (23505)
 * y [enUso] con foreign_key_violation (23503).
 */
internal data class MensajesError(
    val porDefecto: String,
    val duplicado: String? = null,
    val enUso: String? = null
)

internal fun Throwable.mensajeUsuario(mensajes: MensajesError): String = when (this) {
    is RemoteDataException -> message ?: mensajes.porDefecto
    is HttpRequestException, is IOException -> MENSAJE_SIN_CONEXION
    is PostgrestRestException -> when (code) {
        "23505" -> mensajes.duplicado ?: "Ya existe un registro con esos datos."
        "23503" -> mensajes.enUso ?: "El registro está en uso y no se puede modificar."
        "23514", "22P02", "22003" -> "Algún valor no es válido."
        "42501" -> if (error.startsWith("Debes")) error else MENSAJE_SIN_PERMISO
        // Errores lanzados por la RPC registrar_movimiento: ya vienen en español.
        "P0001" -> error
        else -> if (statusCode == 401 || statusCode == 403) MENSAJE_SIN_PERMISO else mensajes.porDefecto
    }
    is AuthRestException -> when (error) {
        "invalid_credentials" -> "Correo o contraseña incorrectos."
        "email_not_confirmed" -> "Confirma tu correo antes de iniciar sesión."
        "user_already_exists", "email_exists" -> "Ya existe una cuenta con ese correo."
        "weak_password" -> "La contraseña es demasiado débil."
        "same_password" -> "La nueva contraseña debe ser distinta de la actual."
        "over_email_send_rate_limit", "over_request_rate_limit" -> "Demasiados intentos. Espera un momento."
        "email_address_invalid" -> "Ingresa un correo electrónico válido."
        "signup_disabled" -> "El registro de cuentas está desactivado."
        else -> mensajes.porDefecto
    }
    is RestException -> if (statusCode == 401 || statusCode == 403) MENSAJE_SIN_PERMISO else mensajes.porDefecto
    else -> mensajes.porDefecto
}

/** Ejecuta una llamada a Supabase y convierte cualquier error en [Result.failure] con mensaje en español. */
internal suspend fun <T> runRemote(mensajes: MensajesError, block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(RemoteDataException(e.mensajeUsuario(mensajes), e))
    }

internal suspend fun <T> runRemote(porDefecto: String, block: suspend () -> T): Result<T> =
    runRemote(MensajesError(porDefecto), block)
