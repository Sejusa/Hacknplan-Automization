package com.sejusa.hacknplanfeedback.data

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class HacknPlanApiTest {
    private val server = MockWebServer()
    private val api by lazy { createApi("k3y", server.url("/").toString()) }

    @Before fun start() = server.start()
    @After fun stop() = server.close()

    @Test
    fun `la key va en la cabecera Authorization y se lee el usuario`() = runBlocking {
        server.enqueue(MockResponse(body = """{"id":7,"username":"ana","name":"Ana","email":"a@example.invalid"}"""))

        assertEquals(User(7, "ana", "Ana"), api.me())

        val request = server.takeRequest()
        assertEquals("/v0/users/me", request.url.encodedPath)
        assertEquals("ApiKey k3y", request.headers["Authorization"])
    }

    @Test
    fun `una redireccion no se lleva la key a otro servidor`() = runBlocking {
        MockWebServer().use { other ->
            other.start()
            server.enqueue(MockResponse(code = 302).newBuilder().addHeader("Location", other.url("/")).build())

            assertEquals("HacknPlan ha respondido con un error (302). Inténtalo más tarde.", errorOf { api.me() })
            assertEquals(0, other.requestCount)
        }
    }

    @Test
    fun `espera y repite cuando HacknPlan pide calma`() = runBlocking {
        server.enqueue(MockResponse(code = 429))
        server.enqueue(MockResponse(body = "[]"))

        assertEquals(emptyList<Project>(), api.projects())
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `los errores no enseñan la key`() = runBlocking {
        for (code in listOf(401, 403, 500)) {
            server.enqueue(MockResponse(code = code, body = "k3y"))
            assertFalse(errorOf { api.me() }!!.contains("k3y"))
        }
    }
}
