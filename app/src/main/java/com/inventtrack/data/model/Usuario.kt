package com.inventtrack.data.model

data class Usuario(
    val nombre: String,
    val email: String,
    /** "admin" o "empleado". Solo un admin puede borrar en la base de datos. */
    val rol: String = "empleado"
)
