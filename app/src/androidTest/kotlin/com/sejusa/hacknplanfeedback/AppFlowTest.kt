package com.sejusa.hacknplanfeedback

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sejusa.hacknplanfeedback.ui.AppContent
import com.sejusa.hacknplanfeedback.ui.AppTheme
import java.io.File
import java.util.UUID
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Recorre la app entera contra un HacknPlan simulado. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dir = File(context.cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
    private val hacknPlan = FakeHacknPlan()
    private val server = MockWebServer()

    @Before
    fun openApp() {
        server.dispatcher = hacknPlan
        server.start()
        val container = AppContainer(context, server.url("/").toString(), dir)
        compose.setContent { AppTheme { AppContent(container) } }
    }

    @After
    fun cleanUp() {
        server.close()
        dir.deleteRecursively()
    }

    private fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), 10_000)

    private fun login() {
        waitFor("API key")
        compose.onNodeWithText("API key").performTextInput("buena")
        compose.onNodeWithText("Entrar").performClick()
        waitFor("Elige un proyecto")
    }

    @Test
    fun elegirProyecto() {
        login()
        waitFor("Mi Juego")
        compose.onNodeWithText("Juego antiguo").assertDoesNotExist()

        compose.onNodeWithText("Prototipo").performClick()
        compose.waitUntilAtLeastOneExists(hasText("no existe la etiqueta «Revisar»", substring = true), 10_000)

        compose.onNodeWithText("Ajustes").performClick()
        waitFor("Mi Juego")
        compose.onNodeWithText("Mi Juego").performClick()
        compose.waitUntilDoesNotExist(hasText("no existe la etiqueta «Revisar»", substring = true), 10_000)
        compose.onNodeWithText("Mi Juego").assertIsSelected()
    }

    @Test
    fun apuntarUnaNota() {
        login()
        waitFor("Mi Juego")
        compose.onNodeWithText("Mi Juego").performClick()
        waitFor("Sprint 2")

        compose.onNodeWithText("Categoría").performClick()
        compose.onNodeWithText("Programming").performClick()
        compose.onNodeWithText("Título").performTextInput("El salto atraviesa paredes")
        compose.onNodeWithText("Bug").performClick()
        compose.onNodeWithText("Enviar").performClick()

        waitFor("Tarea #1 creada en Planned.")
        assertEquals("El salto atraviesa paredes", hacknPlan.tasks.single().title)
        assertEquals(listOf(10, 12), hacknPlan.tasks.single().tagIds)
        compose.onNodeWithText("El salto atraviesa paredes").assertDoesNotExist()
    }

    @Test
    fun entrarYCerrarSesion() {
        waitFor("API key")
        compose.onNodeWithText("API key").performTextInput("mala")
        compose.onNodeWithText("Entrar").performClick()
        waitFor("HacknPlan no acepta la API key. Comprueba que está completa y que no la has revocado.")

        compose.onNodeWithText("API key").performTextInput("-pero-ya-buena")
        compose.onNodeWithText("Entrar").performClick()
        waitFor("Ana")

        compose.onNodeWithText("Cerrar sesión").performClick()
        compose.onAllNodesWithText("Cerrar sesión").onLast().performClick()
        waitFor("Entra con tu API key")
    }
}
