package com.inventtrack.data.remote.dto

import com.inventtrack.data.model.Categoria
import com.inventtrack.data.model.Producto
import com.inventtrack.data.model.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class MappersTest {

    @Test
    fun productoDto_toDomain_mapeaCamposYNombreDeCategoria() {
        val dto = ProductoDto(
            id = 42L,
            nombre = "Amoxicilina 500mg",
            categoriaId = 3L,
            descripcion = "Caja x 21",
            precio = 14.50,
            stockActual = 25,
            stockMinimo = 10,
            codigoBarras = "7701234567890",
            activo = true,
            categorias = CategoriaNombreDto(nombre = "Antibióticos")
        )

        val domain = dto.toDomain()

        assertEquals(42, domain.id)
        assertEquals("Amoxicilina 500mg", domain.nombre)
        assertEquals("Antibióticos", domain.categoria)
        assertEquals("Caja x 21", domain.descripcion)
        assertEquals(14.50, domain.precio, 0.001)
        assertEquals(25, domain.stockActual)
        assertEquals(10, domain.stockMinimo)
        assertEquals("7701234567890", domain.codigoBarras)
    }

    @Test
    fun productoDto_toDomain_conCategoriaYCodigoBarrasNulos_usaValoresPorDefecto() {
        val dto = ProductoDto(
            id = 7L,
            nombre = "Alcohol 70%",
            categoriaId = 1L,
            categorias = null,
            codigoBarras = null
        )

        val domain = dto.toDomain()

        assertEquals("", domain.categoria)
        assertNull(domain.codigoBarras)
    }

    @Test
    fun producto_toInsertYUpdateDto_recortaEspaciosYConvierteCodigoVacioANull() {
        val producto = Producto(
            id = 5,
            nombre = "  Paracetamol  ",
            categoria = "Analgésicos",
            descripcion = "  Tabletas  ",
            precio = 3.25,
            stockActual = 60,
            stockMinimo = 15,
            codigoBarras = "   "
        )

        val insertDto = producto.toInsertDto(categoriaId = 9L)
        assertEquals("Paracetamol", insertDto.nombre)
        assertEquals(9L, insertDto.categoriaId)
        assertEquals("Tabletas", insertDto.descripcion)
        assertEquals(60, insertDto.stockActual)
        assertNull(insertDto.codigoBarras)

        val updateDto = producto.copy(codigoBarras = " 12345 ").toUpdateDto(categoriaId = 9L)
        assertEquals("Paracetamol", updateDto.nombre)
        assertEquals("12345", updateDto.codigoBarras)
    }

    @Test
    fun movimientoDto_toDomain_convierteFechaTimestamptzYManejaNulos() {
        val guayaquil = ZoneId.of("America/Guayaquil") // UTC-5
        val dto = MovimientoDto(
            id = 101L,
            productoId = null,
            productoNombre = "Producto Eliminado",
            tipo = "SALIDA",
            cantidad = 4,
            fecha = "2026-12-04T15:30:00Z",
            usuarioId = null,
            usuarioNombre = "   ",
            nota = "Despacho"
        )

        val domain = dto.toDomain(guayaquil)

        assertEquals(101, domain.id)
        assertEquals(0, domain.productoId)
        assertEquals("Producto Eliminado", domain.productoNombre)
        assertEquals(TipoMovimiento.SALIDA, domain.tipo)
        assertEquals(4, domain.cantidad)
        assertEquals(LocalDateTime.of(2026, 12, 4, 10, 30), domain.fecha)
        assertEquals("Usuario", domain.usuario)
        assertEquals("Despacho", domain.nota)
    }

    @Test
    fun localDateTime_yTimestamptz_idaYVueltaConservanInstante() {
        val zone = ZoneOffset.ofHours(-5)
        val local = LocalDateTime.of(2026, 6, 15, 9, 45, 30)

        val timestamptz = local.toTimestamptz(zone)
        val parsed = timestamptz.toLocalDateTime(zone)

        assertEquals("2026-06-15T09:45:30-05:00", timestamptz)
        assertEquals(local, parsed)
    }

    @Test
    fun categoriaYProfile_mappersFuncionanCorrectamente() {
        val catDto = CategoriaDto(id = 4L, nombre = "Insumos", descripcion = "Material médico", cantidadProductos = 12)
        val cat = catDto.toDomain()
        assertEquals(Categoria(4, "Insumos", 12, "Material médico"), cat)

        val writeDto = cat.copy(nombre = "  Insumos  ", descripcion = "  Desc  ").toWriteDto()
        assertEquals("Insumos", writeDto.nombre)
        assertEquals("Desc", writeDto.descripcion)

        val profile = ProfileDto(id = "u1", nombre = "Deny", email = "deny@inventtrack.com", rol = "admin").toDomain()
        assertEquals("Deny", profile.nombre)
        assertEquals("deny@inventtrack.com", profile.email)
        assertEquals("admin", profile.rol)
    }
}
