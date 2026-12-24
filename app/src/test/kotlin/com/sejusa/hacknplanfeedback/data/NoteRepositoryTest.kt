package com.sejusa.hacknplanfeedback.data

import com.sejusa.hacknplanfeedback.FakeHacknPlan
import com.sejusa.hacknplanfeedback.FakeNoteDao
import com.sejusa.hacknplanfeedback.FakeStore
import com.sejusa.hacknplanfeedback.FakeTask
import com.sejusa.hacknplanfeedback.MY_GAME
import com.sejusa.hacknplanfeedback.OnCreate
import com.sejusa.hacknplanfeedback.PROTOTYPE
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NoteRepositoryTest {
    private val hacknPlan = FakeHacknPlan()
    private val server = MockWebServer().apply { dispatcher = hacknPlan }
    private val dao = FakeNoteDao()
    private val notes = NoteRepository(dao)
    private lateinit var session: SessionState.LoggedIn
    private lateinit var data: ProjectData

    @Before
    fun start() = runBlocking {
        server.start()
        session = SessionState.LoggedIn(User(7), createApi("k3y", server.url("/").toString()))
        data = load(MY_GAME)
    }

    @After fun stop() = server.close()

    private suspend fun load(projectId: Int) = ProjectRepository(FakeStore()).load(session.api, projectId)

    private suspend fun addNote(title: String = "Salto roto", description: String = "Atraviesa\nparedes") = notes.add(
        Note(projectId = MY_GAME, boardId = 2, categoryId = 1, tagIds = listOf(10), title = title, description = description),
    )

    /** Peticiones de envío, sin las lecturas del proyecto. */
    private fun sent() = hacknPlan.requests.filter { "workitems" in it }.map { it.replace("projects/1/", "") }

    @Test
    fun `envia los campos del contrato y borra la nota`() = runBlocking {
        assertEquals(1, notes.send(addNote(), session, data))

        val expected = """{"title":"Salto roto","description":"Atraviesa\nparedes","isStory":false,"categoryId":1,
            "estimatedCost":0,"importanceLevelId":3,"boardId":2,"tagIds":[10,12]}"""
        assertEquals(Json.parseToJsonElement(expected), hacknPlan.tasks.single().request)
        assertEquals("nace en Planned, no hace falta moverla", listOf("POST workitems"), sent())
        assertTrue(dao.notes.isEmpty())
    }

    @Test
    fun `si la tarea no nace en Planned, la mueve`() = runBlocking {
        hacknPlan.firstStageId = 2

        notes.send(addNote(), session, data)

        assertEquals(1, hacknPlan.tasks.single().stageId)
        assertEquals(listOf("POST workitems", "PATCH workitems/1"), sent())
    }

    @Test
    fun `si falla moverla, el reintento completa la misma tarea`() = runBlocking {
        hacknPlan.firstStageId = 2
        hacknPlan.rejectMoves = true
        val id = addNote()
        assertNotNull(errorOf { notes.send(id, session, data) })
        assertEquals(1, dao.notes[id]?.workItemId)

        hacknPlan.rejectMoves = false
        assertEquals(1, notes.send(id, session, data))

        assertEquals(1, hacknPlan.tasks.single().stageId)
        assertEquals(listOf("POST workitems", "PATCH workitems/1", "PATCH workitems/1"), sent())
        assertTrue(dao.notes.isEmpty())
    }

    @Test
    fun `si se pierde la respuesta, el reintento encuentra la tarea y no crea otra`() = runBlocking {
        hacknPlan.onCreate = OnCreate.CreateButLoseResponse
        val id = addNote()
        assertEquals("No hay conexión con HacknPlan.", errorOf { notes.send(id, session, data) })
        assertEquals("OkHttp no debe repetir el POST", listOf("POST workitems"), sent())

        hacknPlan.onCreate = OnCreate.Create
        assertEquals(1, notes.send(id, session, data))

        assertEquals(1, hacknPlan.tasks.size)
        assertTrue(dao.notes.isEmpty())
    }

    @Test
    fun `la encuentra aunque despues se hayan creado muchas mas`() = runBlocking {
        hacknPlan.onCreate = OnCreate.CreateButLoseResponse
        val id = addNote()
        assertNotNull(errorOf { notes.send(id, session, data) })
        repeat(150) { hacknPlan.tasks += FakeTask(id = it + 2, title = "Otra") }

        assertEquals(1, notes.send(id, session, data))
        assertEquals(151, hacknPlan.tasks.size)
    }

    @Test
    fun `si el envio no llego, el reintento la crea aunque haya tareas parecidas`() = runBlocking {
        val anHourAgo = Instant.now() - Duration.ofHours(1)
        hacknPlan.tasks += FakeTask(1, "Salto roto", "Atraviesa\nparedes", createdAt = anHourAgo)
        hacknPlan.tasks += FakeTask(2, "Salto roto", "Atraviesa\nparedes", userId = 8)
        hacknPlan.tasks += FakeTask(3, "Salto roto", "Otra cosa")
        hacknPlan.onCreate = OnCreate.NeverArrives
        val id = addNote()
        assertNotNull(errorOf { notes.send(id, session, data) })

        hacknPlan.onCreate = OnCreate.Create
        assertEquals(4, notes.send(id, session, data))
    }

    @Test
    fun `dos notas con el mismo texto son dos tareas`() = runBlocking {
        notes.send(addNote(), session, data)
        hacknPlan.onCreate = OnCreate.NeverArrives
        val second = addNote()
        assertNotNull(errorOf { notes.send(second, session, data) })

        hacknPlan.onCreate = OnCreate.Create
        assertEquals(2, notes.send(second, session, data))
        assertEquals(2, hacknPlan.tasks.size)
    }

    @Test
    fun `un rechazo conserva la nota y no deja dudas de si se creo`() = runBlocking {
        hacknPlan.onCreate = OnCreate.Reject
        val id = addNote()
        assertNotNull(errorOf { notes.send(id, session, data) })
        assertNull(dao.notes.getValue(id).attemptedAt)

        hacknPlan.onCreate = OnCreate.Create
        notes.send(id, session, data)

        assertEquals("sin buscar antes", listOf("POST workitems", "POST workitems"), sent())
    }

    @Test
    fun `solo se puede corregir una nota si es seguro que no existe como tarea`() = runBlocking {
        val id = addNote()
        assertTrue(dao.notes.getValue(id).canBeEdited)

        hacknPlan.onCreate = OnCreate.NeverArrives
        assertNotNull(errorOf { notes.send(id, session, data) })
        assertFalse("puede que se haya creado", dao.notes.getValue(id).canBeEdited)

        hacknPlan.onCreate = OnCreate.Reject
        assertNotNull(errorOf { notes.send(id, session, data) })
        assertTrue("se ha buscado y no está, y HacknPlan la rechaza", dao.notes.getValue(id).canBeEdited)
    }

    @Test
    fun `dos envios a la vez de la misma nota crean una sola tarea`() = runBlocking {
        val id = addNote()

        val results = List(2) { async { notes.send(id, session, data) } }.awaitAll()

        assertEquals(setOf(1, null), results.toSet())
        assertEquals(1, hacknPlan.tasks.size)
    }

    @Test
    fun `sin Revisar o Planned no envia nada y conserva la nota`() = runBlocking {
        val id = addNote()

        val error = errorOf { notes.send(id, session, load(PROTOTYPE)) }

        assertEquals("En «Prototipo» no existe la etiqueta «Revisar». Créala en HacknPlan.", error)
        assertEquals(emptyList<String>(), sent())
        assertEquals(1, dao.notes.size)
    }

    @Test
    fun `entiende las fechas de HacknPlan con y sin Z`() {
        val expected = Instant.parse("2026-12-24T10:00:00.120Z")
        assertEquals(expected, WorkItem(1, creationDate = "2026-12-24T10:00:00.12Z").createdAt)
        assertEquals(expected, WorkItem(1, creationDate = "2026-12-24T10:00:00.12").createdAt)
        assertNull(WorkItem(1, creationDate = "ayer").createdAt)
    }
}
