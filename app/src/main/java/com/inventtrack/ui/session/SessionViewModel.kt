package com.inventtrack.ui.session

import androidx.lifecycle.ViewModel
import com.inventtrack.data.model.Usuario
import com.inventtrack.data.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Sesión compartida por la navegación. Reemplaza el userName/userEmail que vivía en
 * AppNavigation: el usuario ahora sale de [AuthRepository]. La sesión solo se abre con
 * login o registro reales (se eliminó el modo demo que aceptaba cualquier correo).
 */
class SessionViewModel(
    authRepository: AuthRepository
) : ViewModel() {

    val currentUser: StateFlow<Usuario?> = authRepository.currentUser
}
