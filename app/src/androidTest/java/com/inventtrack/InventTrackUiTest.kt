package com.inventtrack

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventTrackUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun resetAppContainer() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .applicationContext as TestInventTrackApplication
        app.resetContainer()
    }

    private fun waitForText(text: String, timeoutMillis: Long = 8_000L) {
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun launchAndLoginDemo(): ActivityScenario<MainActivity> {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForText("Acceder en modo demo")
        composeRule.onNodeWithText("Acceder en modo demo").performClick()
        waitForText("Movim.")
        return scenario
    }

    @Test
    fun login_conErroresDeValidacion_muestraMensajesDeError() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Iniciar sesión")

            composeRule.onNodeWithText("Iniciar sesión").performClick()
            composeRule.onNodeWithText("Por favor ingresa tu correo electrónico.").assertIsDisplayed()

            composeRule.onNodeWithText("Correo electrónico").performTextInput("correo-invalido")
            composeRule.onNodeWithText("Iniciar sesión").performClick()
            composeRule.onNodeWithText("Ingresa un correo electrónico válido.").assertIsDisplayed()

            composeRule.onNodeWithText("Correo electrónico").performTextReplacement("demo@inventtrack.com")
            composeRule.onNodeWithText("Contraseña").performTextInput("123")
            composeRule.onNodeWithText("Iniciar sesión").performClick()
            composeRule.onNodeWithText("La contraseña debe tener al menos 8 caracteres.").assertIsDisplayed()
        }
    }

    @Test
    fun registrarSalidaMayorAlStock_muestraMensajeDeError() {
        launchAndLoginDemo().use {
            composeRule.onNodeWithText("Movim.").performClick()
            waitForText("Registrar movimiento")

            composeRule.onNodeWithText("Salida").performClick()
            composeRule.onNodeWithText("Producto").performClick()
            waitForText("Jarabe pediátrico")
            composeRule.onNodeWithText("Jarabe pediátrico").performClick()

            composeRule.onNodeWithText("Cantidad").performTextInput("10")
            composeRule.onNodeWithText("Confirmar movimiento").performScrollTo().performClick()

            waitForText("La salida supera las existencias disponibles (2).")
            composeRule.onNodeWithText("La salida supera las existencias disponibles (2).").assertIsDisplayed()
        }
    }

    @Test
    fun registrarEntrada_actualizaStockEnProductos() {
        launchAndLoginDemo().use {
            composeRule.onNodeWithText("Movim.").performClick()
            waitForText("Registrar movimiento")

            composeRule.onNodeWithText("Entrada").performClick()
            composeRule.onNodeWithText("Producto").performClick()
            waitForText("Paracetamol 500mg")
            composeRule.onNodeWithText("Paracetamol 500mg").performClick()

            composeRule.onNodeWithText("Cantidad").performTextInput("15")
            composeRule.onNodeWithText("Confirmar movimiento").performScrollTo().performClick()

            waitForText("Movimiento registrado")
            composeRule.onNodeWithText("Aceptar").performClick()

            composeRule.onNodeWithText("Productos").performClick()
            waitForText("Existencias: 75 unidades")
            composeRule.onNodeWithText("Existencias: 75 unidades").assertIsDisplayed()
        }
    }

    @Test
    fun navegacionConBarraInferior_noDuplicaDestinos() {
        launchAndLoginDemo().use { scenario ->
            composeRule.onNodeWithText("Productos").performClick()
            waitForText("Buscar producto (nombre o código)")

            // Repetir el mismo destino y navegar por el resto de pestañas
            composeRule.onNodeWithText("Productos").performClick()
            composeRule.onNodeWithText("Movim.").performClick()
            waitForText("Registrar movimiento")

            composeRule.onNodeWithText("Chatbot").performClick()
            waitForText("InvenBot")

            composeRule.onNodeWithText("Más").performClick()
            waitForText("Configuración")

            // Volver al inicio al presionar Atrás una sola vez (no hay destinos duplicados apilados)
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitForText("Buenos días,")
            composeRule.onNodeWithText("Buenos días,").assertIsDisplayed()
        }
    }
}
