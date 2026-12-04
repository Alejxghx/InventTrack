package com.inventtrack.data.remote.dto

import com.inventtrack.data.model.Categoria
import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.Producto
import com.inventtrack.data.model.TipoMovimiento
import com.inventtrack.data.model.Usuario
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

fun ProductoDto.toDomain(): Producto = Producto(
    id = id.toInt(),
    nombre = nombre,
    categoria = categorias?.nombre.orEmpty(),
    descripcion = descripcion,
    precio = precio,
    stockActual = stockActual,
    stockMinimo = stockMinimo,
    codigoBarras = codigoBarras
)

fun Producto.toInsertDto(categoriaId: Long): ProductoInsertDto = ProductoInsertDto(
    nombre = nombre.trim(),
    categoriaId = categoriaId,
    descripcion = descripcion.trim(),
    precio = precio,
    stockActual = stockActual,
    stockMinimo = stockMinimo,
    codigoBarras = codigoBarras?.trim()?.ifEmpty { null }
)

fun Producto.toUpdateDto(categoriaId: Long): ProductoUpdateDto = ProductoUpdateDto(
    nombre = nombre.trim(),
    categoriaId = categoriaId,
    descripcion = descripcion.trim(),
    precio = precio,
    stockMinimo = stockMinimo,
    codigoBarras = codigoBarras?.trim()?.ifEmpty { null }
)

fun CategoriaDto.toDomain(): Categoria = Categoria(
    id = id.toInt(),
    nombre = nombre,
    cantidadProductos = cantidadProductos,
    descripcion = descripcion
)

fun Categoria.toWriteDto(): CategoriaWriteDto = CategoriaWriteDto(nombre.trim(), descripcion.trim())

fun MovimientoDto.toDomain(zone: ZoneId = ZoneId.systemDefault()): Movimiento = Movimiento(
    id = id.toInt(),
    // 0 si el producto fue eliminado físicamente (on delete set null); el nombre queda en el snapshot.
    productoId = productoId?.toInt() ?: 0,
    productoNombre = productoNombre,
    tipo = TipoMovimiento.valueOf(tipo),
    cantidad = cantidad,
    fecha = fecha.toLocalDateTime(zone),
    usuario = usuarioNombre.ifBlank { "Usuario" },
    nota = nota
)

fun ProfileDto.toDomain(): Usuario = Usuario(nombre = nombre, email = email, rol = rol)

/** timestamptz → hora local del dispositivo. */
fun String.toLocalDateTime(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    OffsetDateTime.parse(this).atZoneSameInstant(zone).toLocalDateTime()

/** Hora local del dispositivo → timestamptz ISO-8601 con zona. */
fun LocalDateTime.toTimestamptz(zone: ZoneId = ZoneId.systemDefault()): String =
    atZone(zone).toOffsetDateTime().toString()
