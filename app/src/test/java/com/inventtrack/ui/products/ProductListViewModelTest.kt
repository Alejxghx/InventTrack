package com.inventtrack.ui.products

import com.inventtrack.data.repository.fake.FakeAuthRepository
import com.inventtrack.data.repository.fake.FakeCategoryRepository
import com.inventtrack.data.repository.fake.FakeLoteRepository
import com.inventtrack.data.repository.fake.FakeMovementRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductListViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var products: FakeProductRepository
    private lateinit var categories: FakeCategoryRepository
    private lateinit var movements: FakeMovementRepository
    private lateinit var lotes: FakeLoteRepository
    private lateinit var viewModel: ProductListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val source = MockDataSource()
        products = FakeProductRepository(source.productos(), dispatcher)
        categories = FakeCategoryRepository(source.categorias(), products, dispatcher)
        movements = FakeMovementRepository(source.movimientos(), products, FakeAuthRepository(emptyList(), dispatcher), dispatcher)
        lotes = FakeLoteRepository(dispatcher)
        viewModel = ProductListViewModel(products, categories, movements, lotes)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun TestScope.observe() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun deleteProduct_withMovements_archivesInstead() = runTest(dispatcher) {
        observe()
        
        // El producto 1 tiene movimientos.
        val info = viewModel.uiState.value.productos.find { it.producto.id == 1 }
        assertNotNull(info)
        assertTrue(info!!.tieneMovimientos)
        
        viewModel.onDeleteRequest(info)
        viewModel.confirmDelete()
        advanceUntilIdle()
        
        val deletedInfo = viewModel.uiState.value.productos.find { it.producto.id == 1 }
        assertNull(deletedInfo) // Ya no sale en la lista porque está archivado
    }
}