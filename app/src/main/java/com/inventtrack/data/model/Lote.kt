package com.inventtrack.data.model

import java.time.LocalDate

data class Lote(
    val id: String,
    val productoId: Int,
    val numeroLote: String,
    val fechaVencimiento: LocalDate,
    val cantidad: Int
)
