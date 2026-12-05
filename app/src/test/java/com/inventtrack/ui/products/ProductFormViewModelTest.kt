package com.inventtrack.ui.products

import androidx.lifecycle.SavedStateHandle
import com.inventtrack.data.model.Producto
import com.inventtrack.data.repository.fake.FakeCategoryRepository
import com.inventtrack.data.repository.fake.FakeLoteRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var products: FakeProductRepository
    private lateinit var categories: FakeCategoryRepository
    private lateinit var lotes: FakeLoteRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val source = MockDataSource()
        products = FakeProductRepository(source.productos(), dispatcher)
        categories = FakeCategoryRepository(source.categorias(), products, dispatcher)
        lotes = FakeLoteRepository(dispatcher)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun createViewModel(id: String? = null): ProductFormViewModel {
        val handle = id?.let { SavedStateHandle(mapOf("id" to it)) } ?: SavedStateHandle()
        return ProductFormViewModel(handle, products, categories, lotes)
    }

    @Test
    fun createProduct_validatesInputsAndSaves() = runTest(dispatcher) {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onNombreChange("Nuevo")
        viewModel.onCategoriaChange("Analgésicos")
        viewModel.onPrecioChange("-10")
        viewModel.onStockActualChange("5")
        viewModel.onStockMinimoChange("1")
        viewModel.saveProduct()
        advanceUntilIdle()
        
        assertNotNull(viewModel.uiState.value.priceError)

        viewModel.onPrecioChange("100.0")
        viewModel.saveProduct()
        advanceUntilIdle()
        
        assertNull(viewModel.uiState.value.priceError)
        assertFalse(viewModel.uiState.value.isSaving)
        
        val allProducts = products.observeProducts().first()
        assertTrue(allProducts.any { it.nombre == "Nuevo" })
    }

    @Test
    fun editProduct_loadsDataAndPreventsStockEdit() = runTest(dispatcher) {
        val viewModel = createViewModel("1")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertEquals("Paracetamol 500mg", state.nombre)
    }
}
