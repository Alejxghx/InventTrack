package com.inventtrack.data.repository.supabase

import com.inventtrack.data.model.Usuario
import com.inventtrack.data.remote.MensajesError
import com.inventtrack.data.remote.RemoteDataException
import com.inventtrack.data.remote.dto.ProfileDto
import com.inventtrack.data.remote.dto.ProfileNombreDto
import com.inventtrack.data.remote.dto.toDomain
import com.inventtrack.data.remote.runRemote
import com.inventtrack.data.repository.AuthRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Autenticación real con Supabase Auth. La sesión se guarda en el dispositivo y se restaura
 * al abrir la app; [currentUser] combina el usuario de Auth con su fila de profiles.
 */
class SupabaseAuthRepository(
    private val supabase: SupabaseClient,
    private val ioDispatcher: CoroutineDispatcher,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : AuthRepository {

    private val _currentUser = MutableStateFlow<Usuario?>(null)
    override val currentUser: StateFlow<Usuario?> = _currentUser.asStateFlow()

    private val restored = MutableStateFlow(false)
    @Volatile private var currentUid: String? = null

    init {
        scope.launch {
            // Timeout de seguridad: si en 3 segundos no hay respuesta del estado de sesión, marcamos restored = true
            launch {
                kotlinx.coroutines.delay(3_000L)
                restored.value = true
            }
            supabase.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user ?: supabase.auth.currentUserOrNull()
                        if (user != null && user.id != currentUid) {
                            setUser(user)
                        } else {
                            restored.value = true
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        currentUid = null
                        _currentUser.value = null
                        restored.value = true
                    }
                    // Sin red al renovar el token: se mantiene la sesión guardada.
                    is SessionStatus.RefreshFailure -> {
                        val user = supabase.auth.currentUserOrNull()
                        if (_currentUser.value == null && user != null) setUser(user)
                        restored.value = true
                    }
                    is SessionStatus.Initializing -> Unit
                }
            }
        }
    }

    override suspend fun awaitSessionRestored() {
        restored.first { it }
    }

    override suspend fun login(email: String, password: String): Result<Usuario> = withContext(ioDispatcher) {
        runRemote("No se pudo iniciar sesión.") {
            supabase.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            val user = supabase.auth.currentUserOrNull() ?: throw RemoteDataException("No se pudo iniciar sesión.")
            setUser(user)
        }
    }

    override suspend fun register(nombre: String, email: String, password: String): Result<Usuario> =
        withContext(ioDispatcher) {
            runRemote("No se pudo crear la cuenta.") {
                supabase.auth.signUpWith(Email) {
                    this.email = email.trim()
                    this.password = password
                    data = buildJsonObject { put("nombre", nombre.trim()) }
                }
                // Si el proyecto exige confirmar el correo, no hay sesión todavía.
                val user = supabase.auth.currentSessionOrNull()?.user
                    ?: throw RemoteDataException(
                        "Cuenta creada. Revisa tu correo para confirmarla y luego inicia sesión."
                    )
                setUser(user)
            }
        }

    override suspend fun updateProfile(nombre: String, email: String): Result<Usuario> = withContext(ioDispatcher) {
        val uid = currentUid
            ?: return@withContext Result.failure(IllegalStateException("No hay una sesión iniciada."))
        val actual = _currentUser.value
        runRemote(MensajesError("No se pudo actualizar el perfil.", duplicado = "Ese correo ya pertenece a otra cuenta.")) {
            supabase.from("profiles").update(ProfileNombreDto(nombre.trim())) {
                filter { eq("id", uid) }
            }
            val nuevoCorreo = email.trim()
            // El cambio de correo se confirma por email; profiles.email se actualiza al confirmarlo.
            if (actual != null && !nuevoCorreo.equals(actual.email, ignoreCase = true)) {
                supabase.auth.updateUser { this.email = nuevoCorreo }
            }
            val actualizado = (actual ?: Usuario(nombre.trim(), nuevoCorreo)).copy(nombre = nombre.trim())
            _currentUser.value = actualizado
            actualizado
        }
    }

    override suspend fun changePassword(actual: String, nueva: String): Result<Unit> = withContext(ioDispatcher) {
        val email = _currentUser.value?.email ?: supabase.auth.currentUserOrNull()?.email
            ?: return@withContext Result.failure(IllegalStateException("No hay una sesión iniciada."))
        // Reautentica con la contraseña actual antes de cambiarla.
        try {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = actual
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthRestException) {
            if (e.error == "invalid_credentials") {
                return@withContext Result.failure(IllegalArgumentException("La contraseña actual no es correcta."))
            }
            return@withContext runRemote("No se pudo cambiar la contraseña.") { throw e }
        } catch (e: Exception) {
            return@withContext runRemote("No se pudo cambiar la contraseña.") { throw e }
        }
        runRemote("No se pudo cambiar la contraseña.") {
            supabase.auth.updateUser { password = nueva }
            Unit
        }
    }

    override suspend fun sendPasswordRecovery(email: String): Result<Unit> = withContext(ioDispatcher) {
        runRemote("No se pudo enviar el correo de recuperación.") {
            supabase.auth.resetPasswordForEmail(email.trim())
        }
    }

    override suspend fun logout() = withContext(ioDispatcher) {
        try {
            supabase.auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin red no se puede revocar el token en el servidor, pero se borra la sesión local.
            supabase.auth.clearSession()
        }
        currentUid = null
        _currentUser.value = null
    }

    override fun displayNameFromEmail(email: String): String =
        email.substringBefore("@")
            .split('.', '_', '-')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ") { it.replaceFirstChar { first -> first.uppercaseChar() } }
            .ifEmpty { "Usuario" }

    private suspend fun setUser(user: UserInfo): Usuario {
        currentUid = user.id
        restored.value = true
        val usuario = cargarPerfil(user)
        _currentUser.value = usuario
        return usuario
    }

    /** Lee profiles; sin red usa los metadatos del token para no bloquear la sesión. */
    private suspend fun cargarPerfil(user: UserInfo): Usuario {
        val perfil = runRemote("No se pudo cargar el perfil.") {
            supabase.from("profiles").select {
                filter { eq("id", user.id) }
            }.decodeSingleOrNull<ProfileDto>()
        }.getOrNull()
        if (perfil != null) return perfil.toDomain()
        val email = user.email.orEmpty()
        val nombre = user.userMetadata?.get("nombre")?.jsonPrimitive?.contentOrNull
        return Usuario(nombre = nombre?.ifBlank { null } ?: displayNameFromEmail(email), email = email)
    }
}
