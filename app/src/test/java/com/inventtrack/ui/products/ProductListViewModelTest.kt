package com.inventtrack.ui.products

import app.cash.turbine.test
import com.inventtrack.data.model.Producto
import com.inventtrack.data.repository.fake.FakeAuthRepository
import com.inventtrack.data.repository.fake.FakeCategoryRepository
import com.inventtrack.data.repository.fake.FakeLoteRepository
import com.inventtrack.data.repository.fake.FakeMovementRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import com.inventtrack.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductListViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private lateinit var products: FakeProductRepository
    private lateinit var categories: FakeCategoryRepository
    private lateinit var movements: FakeMovementRepository
    private lateinit var lotes: FakeLoteRepository
    private lateinit var viewModel: ProductListViewModel

    @Before
    fun setUp() {
        val source = MockDataSource()
        val seedProducts = source.productos().map {
            if (it.id == 1) it.copy(codigoBarras = "770111222333") else it
        }
        products = FakeProductRepository(seedProducts, dispatcher)
        categories = FakeCategoryRepository(source.categorias(), products, dispatcher)
        movements = FakeMovementRepository(
            source.movimientos(),
            products,
            FakeAuthRepository(emptyList(), dispatcher),
            dispatcher
        )
        lotes = FakeLoteRepository(dispatcher)
        viewModel = ProductListViewModel(products, categories, movements, lotes)
    }

    @Test
    fun busquedaPorNombreYCodigoDeBarras_filtraCorrectamente() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            viewModel.onQueryChange("paracetamol")
            val byName = awaitItem()
            assertEquals(listOf("Paracetamol 500mg"), byName.productos.map { it.producto.nombre })

            viewModel.onQueryChange("770111222")
            val byBarcode = awaitItem()
            assertEquals(listOf("Paracetamol 500mg"), byBarcode.productos.map { it.producto.nombre })

            viewModel.onQueryChange("NO_EXISTE")
            val empty = awaitItem()
            assertTrue(empty.productos.isEmpty())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun filtrosDeCategoriaStockBajoYPorVencer_aplicanEnConjunto() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            awaitItem()

            viewModel.onCategoryChange("Antibióticos")
            val byCat = awaitItem()
            assertTrue(byCat.productos.isNotEmpty())
            assertTrue(byCat.productos.all { it.producto.categoria == "Antibióticos" })

            viewModel.onCategoryChange("Todos")
            viewModel.onSoloStockBajoChange(true)
            val lowStock = awaitItem()
            assertTrue(lowStock.productos.isNotEmpty())
            assertTrue(lowStock.productos.all { it.producto.tieneStockBajo })

            viewModel.onSoloStockBajoChange(false)
            viewModel.onPorVencerChange(true)
            val expiring = awaitItem()
            assertEquals(setOf(1, 2), expiring.productos.map { it.producto.id }.toSet())
            assertTrue(expiring.productos.all { it.lotesPorVencer })

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun ordenamiento_porNombreStockYPrecio_ordenaLaLista() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            val byName = awaitItem()
            val names = byName.productos.map { it.producto.nombre }
            assertEquals(names.sorted(), names)

            viewModel.onOrdenChange("Stock")
            val byStock = awaitItem()
            val stocks = byStock.productos.map { it.producto.stockActual }
            assertEquals(stocks.sorted(), stocks)

            viewModel.onOrdenChange("Precio")
            val byPrice = awaitItem()
            val prices = byPrice.productos.map { it.producto.precio }
            assertEquals(prices.sorted(), prices)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteProduct_withMovements_archivesInstead_andWithoutMovements_deletes() = runTest(dispatcher) {
        val sinMovimientos = Producto(0, "Termómetro Digital", "Insumos", "Digital", 20.0, 10, 2)
        val saved = products.upsert(sinMovimientos)
        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem()
            val loaded = awaitItem()

            // Producto 1 tiene movimientos -> se archiva (activo = false)
            val infoConMovs = loaded.productos.first { it.producto.id == 1 }
            assertTrue(infoConMovs.tieneMovimientos)
            viewModel.onDeleteRequest(infoConMovs)
            viewModel.confirmDelete()
            advanceUntilIdle()

            val afterArchive = expectMostRecentItem()
            assertNull(afterArchive.productos.find { it.producto.id == 1 })
            assertFalse(products.getProduct(1)!!.activo)

            // Producto nuevo sin movimientos -> se elimina físicamente
            val infoSinMovs = afterArchive.productos.first { it.producto.id == saved.id }
            assertFalse(infoSinMovs.tieneMovimientos)
            viewModel.onDeleteRequest(infoSinMovs)
            viewModel.confirmDelete()
            advanceUntilIdle()

            val afterDelete = expectMostRecentItem()
            assertNull(afterDelete.productos.find { it.producto.id == saved.id })
            assertNull(products.getProduct(saved.id))

            cancelAndIgnoreRemainingEvents()
        }
    }
}
