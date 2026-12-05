package com.inventtrack.data.repository.fake

import app.cash.turbine.test
import com.inventtrack.data.model.Lote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class FakeLoteRepositoryTest {

    @Test
    fun observeLotes_filtraPorProductoYActualizaEnUpsertYDelete() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = FakeLoteRepository(dispatcher)

        repo.observeLotes(1).test {
            val initial = awaitItem()
            assertEquals(2, initial.size)
            assertTrue(initial.all { it.productoId == 1 })

            val nuevo = Lote("L-NEW", 1, "PAR-03", LocalDate.now().plusDays(90), 15)
            repo.upsert(nuevo)
            val afterInsert = awaitItem()
            assertEquals(3, afterInsert.size)
            assertTrue(afterInsert.any { it.id == "L-NEW" && it.cantidad == 15 })

            repo.upsert(nuevo.copy(cantidad = 5))
            val afterUpdate = awaitItem()
            assertEquals(5, afterUpdate.first { it.id == "L-NEW" }.cantidad)

            repo.delete("L-NEW")
            val afterDelete = awaitItem()
            assertFalse(afterDelete.any { it.id == "L-NEW" })

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeProximosAVencer_incluyeSoloLotesDentroDelRangoDeDias() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = FakeLoteRepository(dispatcher)

        // Semilla: L1 (+10 días), L2 (+40 días), L3 (-5 días)
        repo.observeProximosAVencer(30).test {
            val expiringSoon = awaitItem()
            assertTrue(expiringSoon.any { it.id == "L1" })
            assertTrue(expiringSoon.any { it.id == "L3" })
            assertFalse(expiringSoon.any { it.id == "L2" })
            cancelAndIgnoreRemainingEvents()
        }
    }
}
