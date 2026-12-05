package com.inventtrack.ui.categories

import app.cash.turbine.test
import com.inventtrack.data.model.Categoria
import com.inventtrack.data.repository.CategoryRepository
import com.inventtrack.data.repository.fake.FakeCategoryRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import com.inventtrack.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
class CategoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private lateinit var products: FakeProductRepository
    private lateinit var categories: FakeCategoryRepository
    private lateinit var viewModel: CategoryViewModel

    @Before
    fun setUp() {
        val source = MockDataSource()
        products = FakeProductRepository(source.productos(), dispatcher)
        categories = FakeCategoryRepository(source.categorias(), products, dispatcher)
        viewModel = CategoryViewModel(categories)
    }

    @Test
    fun cargaInicial_emiteCategoriasExistentesConConteo() = runTest(dispatcher) {
        viewModel.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.isLoading)

            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertTrue(loaded.categorias.isNotEmpty())
            assertTrue(loaded.categorias.any { it.nombre == "Antibióticos" && it.cantidadProductos == 2 })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun crearCategoriaValida_laAgregaYCierraFormulario() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            viewModel.openAddForm()
            val opened = awaitItem()
            assertTrue(opened.isFormVisible)

            viewModel.onFormNombreChange("Vitaminas")
            viewModel.onFormDescripcionChange("Suplementos")
            viewModel.saveCategory()
            advanceUntilIdle()

            val latest = expectMostRecentItem()
            assertFalse(latest.isFormVisible)
            assertNull(latest.actionError)
            assertTrue(latest.categorias.any { it.nombre == "Vitaminas" })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun crearCategoriaDuplicada_muestraErrorDeAccionYMantieneFormularioAbierto() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            awaitItem()

            viewModel.openAddForm()
            viewModel.onFormNombreChange("analgésicos") // ya existe en MockDataSource (case-insensitive)
            viewModel.saveCategory()
            advanceUntilIdle()

            val latest = expectMostRecentItem()
            assertTrue(latest.isFormVisible)
            assertNotNull(latest.actionError)
            assertTrue(latest.actionError!!.contains("Ya existe", ignoreCase = true))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun guardarNombreEnBlanco_noCierraNiGuarda() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            val before = awaitItem()

            viewModel.openAddForm()
            viewModel.onFormNombreChange("   ")
            viewModel.saveCategory()
            advanceUntilIdle()

            val latest = expectMostRecentItem()
            assertTrue(latest.isFormVisible)
            assertEquals(before.categorias.size, latest.categorias.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun eliminarCategoriaConProductos_fallaYMuestraError() = runTest(dispatcher) {
        viewModel.uiState.test {
            awaitItem()
            val loaded = awaitItem()
            val conProductos = loaded.categorias.first { it.cantidadProductos > 0 }

            viewModel.requestDelete(conProductos)
            viewModel.confirmDelete()
            advanceUntilIdle()

            val latest = expectMostRecentItem()
            assertNotNull(latest.actionError)
            assertNotNull(latest.categoriaAEliminar)
            assertTrue(latest.categorias.any { it.id == conProductos.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun eliminarCategoriaSinProductos_laEliminaYCierraConfirmacion() = runTest(dispatcher) {
        categories.upsert(Categoria(0, "Temporal"))
        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem()
            val loaded = awaitItem()
            val temporal = loaded.categorias.first { it.nombre == "Temporal" }

            viewModel.requestDelete(temporal)
            viewModel.confirmDelete()
            advanceUntilIdle()

            val latest = expectMostRecentItem()
            assertNull(latest.actionError)
            assertNull(latest.categoriaAEliminar)
            assertFalse(latest.categorias.any { it.id == temporal.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun errorDeRepositorio_enUpsertYDelete_propagaActionError() = runTest(dispatcher) {
        val sample = Categoria(1, "Analgésicos", 2)
        val failingRepo = object : CategoryRepository {
            private val flow = MutableStateFlow(listOf(sample))
            override fun observeCategories(): Flow<List<Categoria>> = flow
            override fun observeLoadError(): Flow<String?> = flowOf(null)
            override suspend fun upsert(categoria: Categoria): Result<Categoria> =
                Result.failure(IllegalStateException("Sin conexión"))
            override suspend fun delete(id: Int): Result<Unit> =
                Result.failure(IllegalStateException("No tienes permiso"))
        }
        val failingVm = CategoryViewModel(failingRepo)

        failingVm.uiState.test {
            awaitItem()
            awaitItem()

            failingVm.openAddForm()
            failingVm.onFormNombreChange("Nueva")
            failingVm.saveCategory()
            advanceUntilIdle()
            assertEquals("Sin conexión", expectMostRecentItem().actionError)

            failingVm.dismissForm()
            failingVm.requestDelete(sample)
            failingVm.confirmDelete()
            advanceUntilIdle()
            assertEquals("No tienes permiso", expectMostRecentItem().actionError)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
