package com.inventtrack.ui.splash

import app.cash.turbine.test
import com.inventtrack.data.model.Usuario
import com.inventtrack.data.repository.fake.FakeAuthRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import com.inventtrack.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val dataSource = MockDataSource()
    private lateinit var auth: FakeAuthRepository
    private lateinit var products: FakeProductRepository

    @Before
    fun setUp() {
        auth = FakeAuthRepository(listOf(dataSource.cuentaDemo()), testDispatcher)
        products = FakeProductRepository(dataSource.productos(), testDispatcher)
    }

    @Test
    fun sinSesion_vaALogin() = runTest(testDispatcher) {
        val viewModel = SplashViewModel(auth, products)

        advanceUntilIdle()

        assertEquals(SplashDestination.LOGIN, viewModel.uiState.value.destination)
        assertEquals(1f, viewModel.uiState.value.progress)
    }

    @Test
    fun conSesion_vaAInicio_yEmiteProgresoEnFlow() = runTest(testDispatcher) {
        auth.startSession(Usuario("Usuario Demo", "demo@inventtrack.com"))
        val viewModel = SplashViewModel(auth, products)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertNull(initial.destination)

            advanceUntilIdle()
            val finalState = expectMostRecentItem()
            assertEquals(SplashDestination.HOME, finalState.destination)
            assertEquals(1f, finalState.progress)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun cargaElInventarioYEsperaElTiempoMinimo() = runTest(testDispatcher) {
        val viewModel = SplashViewModel(auth, products)

        runCurrent()
        assertEquals("Cargando inventario...", viewModel.uiState.value.message)

        // El repositorio ya respondió, pero todavía no se cumple el tiempo mínimo.
        advanceTimeBy(1_000)
        assertEquals("Inventario listo: 6 productos", viewModel.uiState.value.message)
        assertNull(viewModel.uiState.value.destination)

        advanceTimeBy(SPLASH_MIN_DURATION_MS)
        assertEquals(SplashDestination.LOGIN, viewModel.uiState.value.destination)
    }
}
