package com.inventtrack.ui.products

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.inventtrack.data.model.Producto
import com.inventtrack.data.repository.ProductRepository
import com.inventtrack.data.repository.fake.FakeCategoryRepository
import com.inventtrack.data.repository.fake.FakeLoteRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import com.inventtrack.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private lateinit var products: FakeProductRepository
    private lateinit var categories: FakeCategoryRepository
    private lateinit var lotes: FakeLoteRepository

    @Before
    fun setUp() {
        val source = MockDataSource()
        products = FakeProductRepository(source.productos(), dispatcher)
        categories = FakeCategoryRepository(source.categorias(), products, dispatcher)
        lotes = FakeLoteRepository(dispatcher)
    }

    private fun createViewModel(
        id: String? = null,
        productRepo: ProductRepository = products
    ): ProductFormViewModel {
        val handle = id?.let { SavedStateHandle(mapOf("id" to it)) } ?: SavedStateHandle()
        return ProductFormViewModel(handle, productRepo, categories, lotes)
    }

    @Test
    fun validaciones_nombreVacioPrecioNegativoYStockMinimoInvalido_marcanErroresYNoGuardan() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onNombreChange("   ")
        viewModel.onCategoriaChange("Inexistente")
        viewModel.onPrecioChange("-10")
        viewModel.onStockActualChange("-1")
        viewModel.onStockMinimoChange("-5")
        viewModel.saveProduct()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("El nombre no puede estar vacío", state.nameError)
        assertEquals("Precio inválido o negativo", state.priceError)
        assertEquals("Stock inválido o negativo", state.stockError)
        assertEquals("Stock mínimo inválido o negativo", state.stockMinimoError)
        assertEquals("Categoría no válida", state.categoryError)
        assertFalse(state.isSaving)

        // Stock mínimo no numérico también debe marcar error
        viewModel.onNombreChange("Vitamina C")
        viewModel.onCategoriaChange("Analgésicos")
        viewModel.onPrecioChange("12.5")
        viewModel.onStockActualChange("10")
        viewModel.onStockMinimoChange("abc")
        viewModel.saveProduct()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.stockMinimoError)
        assertNull(viewModel.uiState.value.nameError)
        assertNull(viewModel.uiState.value.priceError)
        assertNull(viewModel.uiState.value.stockError)
        assertNull(viewModel.uiState.value.categoryError)
    }

    @Test
    fun crearProductoValido_guardaYEmiteNavigateBack() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.navigateBack.test {
            viewModel.onNombreChange("Loratadina 10mg")
            viewModel.onCategoriaChange("Analgésicos")
            viewModel.onPrecioChange("18.50")
            viewModel.onStockActualChange("25")
            viewModel.onStockMinimoChange("5")
            viewModel.saveProduct()
            advanceUntilIdle()

            assertEquals(Unit, awaitItem())
            val allProducts = products.observeProducts().first()
            assertTrue(allProducts.any { it.nombre == "Loratadina 10mg" })
            assertFalse(viewModel.uiState.value.isSaving)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun errorEnRepositorio_alGuardar_muestraSaveErrorYLiberaIsSaving() = runTest(dispatcher) {
        val failingRepo = object : ProductRepository {
            override fun observeProducts(): Flow<List<Producto>> = products.observeProducts()
            override fun observeProduct(id: Int): Flow<Producto?> = products.observeProduct(id)
            override suspend fun getProduct(id: Int): Producto? = products.getProduct(id)
            override suspend fun upsert(producto: Producto): Producto =
                throw IllegalStateException("Código de barras repetido")
            override suspend fun delete(id: Int) = Unit
            override suspend fun adjustStock(id: Int, delta: Int): Result<Producto> =
                Result.failure(IllegalStateException("Sin conexión"))
            override suspend fun replaceCategory(anterior: String, nueva: String) = Unit
        }
        val viewModel = createViewModel(productRepo = failingRepo)
        advanceUntilIdle()

        viewModel.onNombreChange("Producto Falla")
        viewModel.onCategoriaChange("Analgésicos")
        viewModel.onPrecioChange("10.0")
        viewModel.onStockActualChange("5")
        viewModel.onStockMinimoChange("2")
        viewModel.saveProduct()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals("Código de barras repetido", state.saveError)
    }

    @Test
    fun editProduct_loadsDataAndLotes() = runTest(dispatcher) {
        val viewModel = createViewModel("1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertEquals("Paracetamol 500mg", state.nombre)
        assertEquals(2, state.lotes.size)
    }
}
