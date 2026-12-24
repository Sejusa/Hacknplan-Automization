package com.sejusa.hacknplanfeedback.data

import com.sejusa.hacknplanfeedback.FakeHacknPlan
import com.sejusa.hacknplanfeedback.FakeStore
import com.sejusa.hacknplanfeedback.MY_GAME
import com.sejusa.hacknplanfeedback.PROTOTYPE
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProjectRepositoryTest {
    private val server = MockWebServer().apply { dispatcher = FakeHacknPlan() }
    private val api by lazy { createApi("k3y", server.url("/").toString()) }
    private val store = FakeStore()
    private val projects = ProjectRepository(store)

    private suspend fun selection() = projects.selection.first()!!

    @Before fun start() = server.start()
    @After fun stop() = server.close()

    @Test
    fun `al elegir proyecto propone su tablero por defecto y ninguna categoria`() = runBlocking {
        assertNull(projects.selection.first())

        projects.select(api, MY_GAME)

        assertEquals("Mi Juego", selection().data.project.name)
        assertEquals("Sprint 2", selection().board?.name)
        assertNull(selection().category)
        assertEquals(12, selection().data.reviewTag?.tagId)
        assertEquals(1, selection().data.plannedStage?.stageId)
        assertEquals(emptyList<String>(), selection().data.warnings)
    }

    @Test
    fun `recuerda tablero y categoria sin conexion, y los olvida al cambiar de proyecto`() = runBlocking {
        projects.select(api, MY_GAME)
        projects.selectBoard(Board(1, "Sprint 1"))
        projects.selectCategory(Category(2, "Art"))
        projects.refresh(api)

        val restarted = ProjectRepository(store).selection.first()!!
        assertEquals("Sprint 1", restarted.board?.name)
        assertEquals("Art", restarted.category?.name)

        projects.select(api, PROTOTYPE)
        assertEquals("Pruebas", selection().board?.name)
        assertNull(selection().category)
    }

    @Test
    fun `avisa de lo que le falta al proyecto`() = runBlocking {
        projects.select(api, PROTOTYPE)

        val (tag, stage, fields) = selection().data.warnings
        assertTrue(tag.contains("etiqueta «Revisar»"))
        assertTrue(stage.contains("columna «Planned»"))
        assertTrue(fields.contains("fecha límite, persona asignada"))
    }

    @Test
    fun `si falla la descarga se conserva el proyecto anterior`() = runBlocking {
        projects.select(api, MY_GAME)

        assertEquals("Ya no tienes acceso a ese proyecto en HacknPlan.", errorOf { projects.select(api, 99) })
        server.close()
        assertEquals("No hay conexión con HacknPlan.", errorOf { projects.refresh(api) })

        assertEquals("Mi Juego", selection().data.project.name)
    }
}
