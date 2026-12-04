package com.inventtrack.data.repository

import com.inventtrack.data.model.Usuario
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    /** Usuario con sesión iniciada, o null si no hay sesión. */
    val currentUser: StateFlow<Usuario?>

    /**
     * Suspende hasta que se haya restaurado la sesión guardada (si la hay), para que
     * [currentUser] ya sea confiable. En memoria no hay nada que esperar.
     */
    suspend fun awaitSessionRestored() {}

    suspend fun login(email: String, password: String): Result<Usuario>

    suspend fun register(nombre: String, email: String, password: String): Result<Usuario>

    suspend fun updateProfile(nombre: String, email: String): Result<Usuario>

    suspend fun changePassword(actual: String, nueva: String): Result<Unit>

    suspend fun sendPasswordRecovery(email: String): Result<Unit>

    suspend fun logout()

    /** Extrae un nombre visible para mostrar a partir del correo electrónico. */
    fun displayNameFromEmail(email: String): String
}
