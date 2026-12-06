package com.inventtrack.data.export

import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.TipoMovimiento
import java.time.format.DateTimeFormatter

/**
 * Convierte movimientos a CSV RFC 4180 con encabezados en español.
 * No realiza operaciones de entrada/salida y puede probarse como función pura.
 */
fun movimientosToCsv(movimientos: List<Movimiento>): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    val rows = buildList {
        add(listOf("fecha", "producto", "tipo", "cantidad", "usuario", "nota"))
        movimientos.forEach { movimiento ->
            add(
                listOf(
                    movimiento.fecha.format(formatter),
                    movimiento.productoNombre,
                    if (movimiento.tipo == TipoMovimiento.ENTRADA) "Entrada" else "Salida",
                    movimiento.cantidad.toString(),
                    movimiento.usuario,
                    movimiento.nota
                )
            )
        }
    }
    return rows.joinToString(separator = "\r\n") { row ->
        row.joinToString(separator = ",") { value -> value.toCsvField() }
    } + "\r\n"
}

private fun String.toCsvField(): String {
    val escaped = replace("\"", "\"\"")
    return if (any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
        "\"$escaped\""
    } else {
        escaped
    }
}
