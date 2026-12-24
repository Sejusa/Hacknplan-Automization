package com.sejusa.hacknplanfeedback

import androidx.compose.ui.test.ExperimentalTestApi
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
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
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
    private val server = MockWebServer()

    @Before
    fun openApp() {
        server.dispatcher = FakeHacknPlan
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

private object FakeHacknPlan : Dispatcher() {
    override fun dispatch(request: RecordedRequest): MockResponse = when {
        request.headers["Authorization"] == "ApiKey mala" -> MockResponse(code = 401)
        request.url.encodedPath == "/v0/users/me" ->
            MockResponse(body = """{"id":7,"username":"ana","name":"Ana","email":"a@example.invalid"}""")
        else -> MockResponse(code = 404)
    }
}
