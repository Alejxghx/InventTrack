package com.inventtrack.domain

import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.Producto
import com.inventtrack.data.model.TipoMovimiento
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max

object InventoryCalculations {
    fun calcularCobertura(producto: Producto, movimientos: List<Movimiento>, fechaActual: LocalDate = LocalDate.now()): Int? {
        val hace30Dias = fechaActual.minusDays(30)
        
        val salidas30Dias = movimientos.filter { 
            it.productoId == producto.id && 
            it.tipo == TipoMovimiento.SALIDA && 
            !it.fecha.toLocalDate().isBefore(hace30Dias) && 
            !it.fecha.toLocalDate().isAfter(fechaActual) 
        }.sumOf { it.cantidad }
        
        val consumoDiario = salidas30Dias / 30.0
        
        if (consumoDiario == 0.0) return null
        
        return (producto.stockActual / consumoDiario).toInt()
    }
    
    fun calcularCantidadSugerida(producto: Producto): Int {
        return max(0, producto.stockMinimo * 2 - producto.stockActual)
    }
}