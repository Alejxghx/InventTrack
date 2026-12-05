package com.inventtrack.data.repository

import com.inventtrack.data.model.Categoria
import com.inventtrack.data.model.Lote
import com.inventtrack.data.model.Producto
import com.inventtrack.data.model.TipoMovimiento
import com.inventtrack.data.repository.fake.FakeAuthRepository
import com.inventtrack.data.repository.fake.FakeCategoryRepository
import com.inventtrack.data.repository.fake.FakeChatRepository
import com.inventtrack.data.repository.fake.FakeLoteRepository
import com.inventtrack.data.repository.fake.FakeMovementRepository
import com.inventtrack.data.repository.fake.FakeProductRepository
import com.inventtrack.data.source.MockDataSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class MainSafetyTest {

    private class RecordingDispatcher(
        private val delegate: CoroutineDispatcher
    ) : CoroutineDispatcher() {
        var dispatchCount: Int = 0
            private set

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatchCount++
            delegate.dispatch(context, block)
        }
    }

    @Test
    fun repositorios_usanElIoDispatcherInyectadoParaOperacionesSuspendYFlows() = runTest {
        val scheduler: TestCoroutineScheduler = testScheduler
        val ioBase = StandardTestDispatcher(scheduler)
        val recordingIo = RecordingDispatcher(ioBase)
        val source = MockDataSource()

        val auth = FakeAuthRepository(listOf(source.cuentaDemo()), recordingIo)
        val products = FakeProductRepository(source.productos(), recordingIo)
        val categories = FakeCategoryRepository(source.categorias(), products, recordingIo)
        val movements = FakeMovementRepository(source.movimientos(), products, auth, recordingIo)
        val chat = FakeChatRepository(products, movements, recordingIo)
        val lotes = FakeLoteRepository(recordingIo)

        val beforeProducts = recordingIo.dispatchCount
        products.upsert(Producto(0, "Ibuprofeno Test", "Analgésicos", "Desc", 5.0, 10, 2))
        products.observeProducts().first()
        assertTrue(
            "ProductRepository debe despachar trabajo en el ioDispatcher inyectado",
            recordingIo.dispatchCount > beforeProducts
        )

        val beforeCategories = recordingIo.dispatchCount
        categories.upsert(Categoria(0, "Dermatología", 0, "Cremas"))
        categories.observeCategories().first()
        assertTrue(
            "CategoryRepository debe despachar trabajo en el ioDispatcher inyectado",
            recordingIo.dispatchCount > beforeCategories
        )

        val beforeAuth = recordingIo.dispatchCount
        auth.login("demo@inventtrack.com", "demo1234")
        assertTrue(
            "AuthRepository debe despachar login en el ioDispatcher inyectado",
            recordingIo.dispatchCount > beforeAuth
        )

        val beforeMovements = recordingIo.dispatchCount
        movements.register(1, TipoMovimiento.ENTRADA, 2, LocalDateTime.now(), "Main-safety")
        assertTrue(
            "MovementRepository debe despachar register en el ioDispatcher inyectado",
            recordingIo.dispatchCount > beforeMovements
        )

        val beforeChat = recordingIo.dispatchCount
        chat.ask("Stock de Paracetamol")
        assertTrue(
            "ChatRepository debe despachar ask en el ioDispatcher inyectado",
            recordingIo.dispatchCount > beforeChat
        )

        val beforeLotes = recordingIo.dispatchCount
        lotes.upsert(Lote("L-MS", 1, "MS-01", LocalDate.now().plusDays(60), 5))
        assertTrue(
            "LoteRepository debe despachar upsert en el ioDispatcher inyectado",
            recordingIo.dispatchCount > beforeLotes
        )
    }
}
