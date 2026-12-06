package com.inventtrack.data.export

import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class MovimientosCsvTest {

    @Test
    fun emptyList_returnsSpanishHeaders() {
        assertEquals(
            "fecha,producto,tipo,cantidad,usuario,nota\r\n",
            movimientosToCsv(emptyList())
        )
    }

    @Test
    fun movement_writesAllColumnsInSpanish() {
        val movement = Movimiento(
            id = 1,
            productoId = 7,
            productoNombre = "Paracetamol",
            tipo = TipoMovimiento.ENTRADA,
            cantidad = 12,
            fecha = LocalDateTime.of(2026, 12, 5, 9, 30),
            usuario = "Robert",
            nota = "Reposición"
        )

        assertEquals(
            "fecha,producto,tipo,cantidad,usuario,nota\r\n" +
                "05/12/2026 09:30,Paracetamol,Entrada,12,Robert,Reposición\r\n",
            movimientosToCsv(listOf(movement))
        )
    }

    @Test
    fun fieldsWithCommasQuotesAndNewLines_areEscaped() {
        val movement = Movimiento(
            id = 2,
            productoId = 8,
            productoNombre = "Producto, especial",
            tipo = TipoMovimiento.SALIDA,
            cantidad = 2,
            fecha = LocalDateTime.of(2026, 12, 5, 10, 0),
            usuario = "Ana \"A\"",
            nota = "Primera línea,\nsegunda línea"
        )

        assertEquals(
            "fecha,producto,tipo,cantidad,usuario,nota\r\n" +
                "05/12/2026 10:00,\"Producto, especial\",Salida,2,\"Ana \"\"A\"\"\",\"Primera línea,\nsegunda línea\"\r\n",
            movimientosToCsv(listOf(movement))
        )
    }
}
