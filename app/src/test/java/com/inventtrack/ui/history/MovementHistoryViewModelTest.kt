package com.inventtrack.ui.history

import app.cash.turbine.test
import com.inventtrack.data.model.Movimiento
import com.inventtrack.data.model.TipoMovimiento
import com.inventtrack.data.repository.MovementRepository
import com.inventtrack.data.repository.fake.FakeAuthRepository
import com.inventtrack.data.repository.fake.FakeMovementRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import com.inventtrack.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class MovementHistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val zone = ZoneId.of("UTC")
    // Fecha fija a mitad de mes para probar Hoy, Ayer, 7 días y Este mes sin flakiness.
    private val fixedToday = LocalDate.of(2026, 6, 15)
    private val fixedClock = Clock.fixed(
        fixedToday.atTime(12, 0).atZone(zone).toInstant(),
        zone
    )

    private val dataSource = MockDataSource(fixedToday)
    private lateinit var movementRepository: FakeMovementRepository
    private lateinit var viewModel: MovementHistoryViewModel

    @Before
    fun setUp() {
        val auth = FakeAuthRepository(listOf(dataSource.cuentaDemo()), dispatcher)
        val products = FakeProductRepository(dataSource.productos(), dispatcher)
        movementRepository = FakeMovementRepository(dataSource.movimientos(), products, auth, dispatcher)
        viewModel = MovementHistoryViewModel(movementRepository, fixedClock)
    }

    @Test
    fun cargaInicial_agrupaMovimientosPorFecha() = runTest(dispatcher) {
        viewModel.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.isLoading)

            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertTrue(loaded.groupedMovements.isNotEmpty())
            assertTrue(loaded.productOptions.contains("Todos"))
            assertTrue(loaded.productOptions.size > 1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun filtroTipo_filtraSoloEntradasYSalidas() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            awaitItem()

            viewModel.onTypeFilterChange("ENTRADA")
            val soloEntradas = awaitItem().groupedMovements.values.flatten()
            assertTrue(soloEntradas.isNotEmpty())
            assertTrue(soloEntradas.all { it.tipo == TipoMovimiento.ENTRADA })

            viewModel.onTypeFilterChange("SALIDA")
            val soloSalidas = awaitItem().groupedMovements.values.flatten()
            assertTrue(soloSalidas.isNotEmpty())
            assertTrue(soloSalidas.all { it.tipo == TipoMovimiento.SALIDA })

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun filtrosDeFecha_hoyAyer7DiasYEsteMes_funcionanCorrectamente() = runTest(dispatcher) {
        val sampleMovements = listOf(
            Movimiento(1, 1, "Paracetamol", TipoMovimiento.ENTRADA, 5, fixedToday.atTime(10, 0), "User", ""),
            Movimiento(2, 1, "Paracetamol", TipoMovimiento.SALIDA, 2, fixedToday.minusDays(1).atTime(10, 0), "User", ""),
            Movimiento(3, 1, "Paracetamol", TipoMovimiento.ENTRADA, 4, fixedToday.minusDays(5).atTime(10, 0), "User", ""),
            Movimiento(4, 1, "Paracetamol", TipoMovimiento.SALIDA, 1, fixedToday.minusDays(12).atTime(10, 0), "User", ""),
            Movimiento(5, 1, "Paracetamol", TipoMovimiento.ENTRADA, 8, fixedToday.minusMonths(1).atTime(10, 0), "User", "")
        )
        val repo = object : MovementRepository {
            override fun observeMovements(): Flow<List<Movimiento>> = flowOf(sampleMovements)
            override suspend fun register(
                productoId: Int,
                tipo: TipoMovimiento,
                cantidad: Int,
                fecha: LocalDateTime,
                nota: String
            ): Result<Movimiento> = error("No usado")
        }
        val vm = MovementHistoryViewModel(repo, fixedClock)

        vm.uiState.test {
            awaitItem() // initial
            assertEquals(5, awaitItem().groupedMovements.values.flatten().size)

            vm.onDateFilterChange("Hoy")
            assertEquals(listOf(1), awaitItem().groupedMovements.values.flatten().map { it.id })

            vm.onDateFilterChange("Ayer")
            assertEquals(listOf(2), awaitItem().groupedMovements.values.flatten().map { it.id })

            vm.onDateFilterChange("7 días")
            assertEquals(listOf(1, 2, 3), awaitItem().groupedMovements.values.flatten().map { it.id })

            vm.onDateFilterChange("Este mes")
            assertEquals(listOf(1, 2, 3, 4), awaitItem().groupedMovements.values.flatten().map { it.id })

            vm.clearFilters()
            val cleared = awaitItem()
            assertFalse(cleared.isAnyFilterActive)
            assertEquals(5, cleared.groupedMovements.values.flatten().size)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun filtroProducto_filtraCorrectamente() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            awaitItem()

            val targetProduct = "Azitromicina 500mg"
            viewModel.onProductFilterChange(targetProduct)
            val allFiltered = awaitItem().groupedMovements.values.flatten()
            assertTrue(allFiltered.isNotEmpty())
            assertTrue(allFiltered.all { it.productoNombre == targetProduct })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun seleccionDetalle_actualizaEstado() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            awaitItem()

            val sample = Movimiento(
                id = 99,
                productoId = 1,
                productoNombre = "Producto Test",
                tipo = TipoMovimiento.ENTRADA,
                cantidad = 10,
                fecha = LocalDateTime.ofInstant(Instant.now(fixedClock), zone),
                usuario = "Tester",
                nota = "Nota test"
            )

            viewModel.selectMovement(sample)
            assertEquals(sample, awaitItem().selectedMovement)

            viewModel.dismissDetail()
            assertNull(awaitItem().selectedMovement)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
