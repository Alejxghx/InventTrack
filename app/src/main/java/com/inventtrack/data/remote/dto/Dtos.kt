package com.inventtrack.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CategoriaNombreDto(val nombre: String)

/** Fila de productos con la categoría embebida: select("*, categorias(nombre)"). */
@Serializable
data class ProductoDto(
    val id: Long,
    val nombre: String,
    @SerialName("categoria_id") val categoriaId: Long,
    val descripcion: String = "",
    val precio: Double = 0.0,
    @SerialName("stock_actual") val stockActual: Int = 0,
    @SerialName("stock_minimo") val stockMinimo: Int = 0,
    @SerialName("codigo_barras") val codigoBarras: String? = null,
    val activo: Boolean = true,
    val categorias: CategoriaNombreDto? = null
)

@Serializable
data class ProductoInsertDto(
    val nombre: String,
    @SerialName("categoria_id") val categoriaId: Long,
    val descripcion: String,
    val precio: Double,
    @SerialName("stock_actual") val stockActual: Int,
    @SerialName("stock_minimo") val stockMinimo: Int,
    @SerialName("codigo_barras") val codigoBarras: String?
)

/** Sin stock_actual: el stock solo cambia con la RPC registrar_movimiento. */
@Serializable
data class ProductoUpdateDto(
    val nombre: String,
    @SerialName("categoria_id") val categoriaId: Long,
    val descripcion: String,
    val precio: Double,
    @SerialName("stock_minimo") val stockMinimo: Int,
    @SerialName("codigo_barras") val codigoBarras: String?
)

@Serializable
data class ProductoActivoDto(val activo: Boolean)

/** Fila de la vista categorias_con_conteo. */
@Serializable
data class CategoriaDto(
    val id: Long,
    val nombre: String,
    val descripcion: String = "",
    @SerialName("cantidad_productos") val cantidadProductos: Int = 0
)

@Serializable
data class CategoriaWriteDto(
    val nombre: String,
    val descripcion: String
)

@Serializable
data class MovimientoDto(
    val id: Long,
    @SerialName("producto_id") val productoId: Long? = null,
    @SerialName("producto_nombre") val productoNombre: String,
    val tipo: String,
    val cantidad: Int,
    /** timestamptz en ISO-8601, p. ej. 2026-12-04T14:32:00+00:00. */
    val fecha: String,
    @SerialName("usuario_id") val usuarioId: String? = null,
    @SerialName("usuario_nombre") val usuarioNombre: String = "",
    val nota: String = "",
    @SerialName("lote_id") val loteId: Long? = null
)

@Serializable
data class ProfileDto(
    val id: String,
    val nombre: String = "",
    val email: String = "",
    val rol: String = "empleado"
)

@Serializable
data class ProfileNombreDto(val nombre: String)

@Serializable
data class LoteDto(
    val id: Long = 0,
    @SerialName("producto_id") val productoId: Long,
    @SerialName("numero_lote") val numeroLote: String,
    /** date en formato YYYY-MM-DD. */
    @SerialName("fecha_vencimiento") val fechaVencimiento: String,
    val cantidad: Int = 0
)

@Serializable
data class IdDto(val id: Long)
