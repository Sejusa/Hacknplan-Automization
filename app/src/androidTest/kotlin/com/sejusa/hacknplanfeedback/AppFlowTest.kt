package com.sejusa.hacknplanfeedback

import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sejusa.hacknplanfeedback.ui.AppContent
import java.io.File
import java.util.UUID
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        compose.setContent { AppContent(container) }
    }

    @After
    fun cleanUp() {
        server.close()
        dir.deleteRecursively()
    }

    private fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), 10_000)

    /** Pulsa por accesibilidad: al abrirse el teclado el botón se mueve y un toque podría caer fuera. */
    private fun press(button: String) {
        compose.onNodeWithText(button).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun openTab(name: String) = compose.onNode(hasText(name) and isSelectable()).performClick()

    private fun login() {
        waitFor("API key")
        compose.onNodeWithText("API key").performTextInput("buena")
        press("Entrar")
        waitFor("Elige un proyecto")
    }

    @Test
    fun elegirProyecto() {
        login()
        waitFor("Mi Juego")
        compose.onNodeWithText("Juego antiguo").assertDoesNotExist()

        compose.onNodeWithText("Prototipo").performClick()
        compose.waitUntilAtLeastOneExists(hasText("no existe la etiqueta «Revisar»", substring = true), 10_000)

        openTab("Ajustes")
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
        press("Enviar")

        waitFor("Tarea #1 creada en Planned.")
        val message = compose.onNodeWithText("Tarea #1 creada en Planned.").getUnclippedBoundsInRoot()
        val sendButton = compose.onNodeWithText("Enviar").getUnclippedBoundsInRoot()
        assertTrue("el teclado taparía la confirmación", message.bottom <= sendButton.top)
        assertEquals("El salto atraviesa paredes", hacknPlan.tasks.single().title)
        assertEquals(listOf(10, 12), hacknPlan.tasks.single().tagIds)
        compose.onNodeWithText("El salto atraviesa paredes").assertDoesNotExist()

        openTab("Tablero")
        waitFor("En Planned: 1")
        compose.onNodeWithText("El salto atraviesa paredes").assertIsDisplayed()
    }

    @Test
    fun reintentarUnBorrador() {
        login()
        waitFor("Mi Juego")
        compose.onNodeWithText("Mi Juego").performClick()
        waitFor("Sprint 2")
        compose.onNodeWithText("Categoría").performClick()
        compose.onNodeWithText("Art").performClick()

        hacknPlan.onCreate = OnCreate.CreateButLoseResponse
        compose.onNodeWithText("Título").performTextInput("Sin respuesta")
        press("Enviar")
        waitFor("Borradores: 1")

        hacknPlan.onCreate = OnCreate.Create
        press("Reintentar")
        waitFor("Enviadas: 1.")
        compose.onNodeWithText("Borradores: 1").assertDoesNotExist()
        assertEquals("Sin respuesta", hacknPlan.tasks.single().title)
    }

    @Test
    fun elEstiloElegidoSeConservaAlCerrarSesion() {
        login()
        compose.onNodeWithText("Roninraver").assertIsSelected()
        compose.onNodeWithText("Sistema (colores del móvil)").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("Sistema (colores del móvil)") and isSelected(), 10_000)
        waitFor("Mi Juego")

        compose.onNodeWithText("Cerrar sesión").performScrollTo().performClick()
        compose.onAllNodesWithText("Cerrar sesión").onLast().performClick()
        login()
        compose.onNodeWithText("Sistema (colores del móvil)").assertIsSelected()
    }

    @Test
    fun entrarYCerrarSesion() {
        waitFor("API key")
        val withoutAutofill = SemanticsMatcher.expectValue(SemanticsProperties.ContentDataType, ContentDataType.None)
        compose.onNodeWithText("API key").assert(withoutAutofill)
        compose.onNodeWithText("API key").performTextInput("mala")
        press("Entrar")
        waitFor("HacknPlan no acepta la API key. Comprueba que está completa y que no la has revocado.")

        compose.onNodeWithText("API key").performTextInput("-pero-ya-buena")
        press("Entrar")
        waitFor("Ana")

        compose.onNodeWithText("Cerrar sesión").performClick()
        compose.onAllNodesWithText("Cerrar sesión").onLast().performClick()
        waitFor("Entra con tu API key")
    }
}
