package com.inventtrack.domain

import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.Producto
import com.inventtrack.data.model.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class InventoryCalculationsTest {
    @Test
    fun calcularCobertura_sinSalidas_retornaNull() {
        val producto = Producto(1, "Prod", "Cat", "Desc", 10.0, 100, 10)
        val movimientos = emptyList<Movimiento>()
        val result = InventoryCalculations.calcularCobertura(producto, movimientos)
        assertNull(result)
    }

    @Test
    fun calcularCobertura_conSalidas_calculaCorrectamente() {
        val producto = Producto(1, "Prod", "Cat", "Desc", 10.0, 50, 10)
        val fecha = LocalDate.now()
        val movimientos = listOf(
            Movimiento(1, 1, "Prod", TipoMovimiento.SALIDA, 15, fecha.atStartOfDay(), "User", "Obs"),
            Movimiento(2, 1, "Prod", TipoMovimiento.SALIDA, 15, fecha.minusDays(10).atStartOfDay(), "User", "Obs")
        )
        // 30 salidas en 30 dias -> 1 por dia.
        // 50 stock / 1 = 50.
        val result = InventoryCalculations.calcularCobertura(producto, movimientos, fecha)
        assertEquals(50, result)
    }

    @Test
    fun calcularCantidadSugerida_stockMenor_calculaPositivo() {
        val producto = Producto(1, "Prod", "Cat", "Desc", 10.0, 5, 10)
        val result = InventoryCalculations.calcularCantidadSugerida(producto)
        // max(0, 10*2 - 5) = 15
        assertEquals(15, result)
    }

    @Test
    fun calcularCantidadSugerida_stockSuficiente_calculaCero() {
        val producto = Producto(1, "Prod", "Cat", "Desc", 10.0, 30, 10)
        val result = InventoryCalculations.calcularCantidadSugerida(producto)
        // max(0, 10*2 - 30) = 0
        assertEquals(0, result)
    }
}