package com.sejusa.hacknplanfeedback.ui

import androidx.lifecycle.SavedStateHandle
import com.sejusa.hacknplanfeedback.FakeHacknPlan
import com.sejusa.hacknplanfeedback.FakeNoteDao
import com.sejusa.hacknplanfeedback.FakeStore
import com.sejusa.hacknplanfeedback.MY_GAME
import com.sejusa.hacknplanfeedback.OnCreate
import com.sejusa.hacknplanfeedback.PROTOTYPE
import com.sejusa.hacknplanfeedback.data.Note
import com.sejusa.hacknplanfeedback.data.NoteRepository
import com.sejusa.hacknplanfeedback.data.ProjectRepository
import com.sejusa.hacknplanfeedback.data.Selection
import com.sejusa.hacknplanfeedback.data.SessionState
import com.sejusa.hacknplanfeedback.data.User
import com.sejusa.hacknplanfeedback.data.createApi
import com.sejusa.hacknplanfeedback.tagIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteViewModelTest {
    private val hacknPlan = FakeHacknPlan()
    private val server = MockWebServer().apply { dispatcher = hacknPlan }
    private val dao = FakeNoteDao()
    private val form = NoteForm(SavedStateHandle())
    private lateinit var projects: ProjectRepository
    private lateinit var session: SessionState.LoggedIn
    private lateinit var viewModel: NoteViewModel
    private lateinit var selection: Selection

    @Before
    fun start() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
        session = SessionState.LoggedIn(User(7), createApi("k3y", server.url("/").toString()))
        projects = ProjectRepository(FakeStore())
        projects.select(session.api, MY_GAME)
        selection = projects.selection.first()!!
        viewModel = NoteViewModel(session, projects, NoteRepository(dao), form)
    }

    @After
    fun stop() {
        server.close()
        Dispatchers.resetMain()
    }

    private suspend fun message(): String = withTimeout(5_000) {
        while (viewModel.message == null || viewModel.sending.isNotEmpty()) delay(5)
        viewModel.message!!.also { viewModel.message = null }
    }

    private fun writeNote(title: String = " Salto roto ") {
        form.title = title
        viewModel.toggle(selection.data.tags.single { it.name == "Bug" })
    }

    private fun withCategory() = selection.copy(category = selection.data.categories.first())

    @Test
    fun `tras enviar limpia el formulario y confirma, aunque se toque dos veces`() = runBlocking {
        writeNote()

        viewModel.send(withCategory())
        viewModel.send(withCategory())

        assertEquals("Tarea #1 creada en Planned.", message())
        assertEquals(listOf(10, 12), hacknPlan.tasks.single().tagIds)
        assertEquals("Salto roto", hacknPlan.tasks.single().title)
        assertEquals("", form.title)
        assertTrue(form.tagIds.isEmpty())
    }

    @Test
    fun `si falla el envio la nota queda guardada y lo dice`() = runBlocking {
        hacknPlan.onCreate = OnCreate.NeverArrives
        writeNote()

        viewModel.send(withCategory())

        assertEquals("No hay conexión con HacknPlan. La nota queda en borradores.", message())
        assertEquals("Salto roto", dao.notes.values.single().title)
    }

    @Test
    fun `reintentar envia los borradores de todos los proyectos y dice cuales no han podido`() = runBlocking {
        hacknPlan.onCreate = OnCreate.NeverArrives
        for (title in listOf("Uno", "Dos")) {
            writeNote(title)
            viewModel.send(withCategory())
            message()
        }
        val withoutTag = dao.insert(Note(projectId = PROTOTYPE, boardId = 1, categoryId = null, tagIds = emptyList(), title = "Tres", description = ""))
        hacknPlan.onCreate = OnCreate.Create

        viewModel.retry()

        val reason = "En «Prototipo» no existe la etiqueta «Revisar». Créala en HacknPlan."
        assertEquals("Enviadas: 2 de 3. $reason", message())
        assertEquals(listOf("Uno", "Dos"), hacknPlan.tasks.map { it.title })
        assertEquals(setOf(withoutTag), dao.notes.keys)
        assertEquals(mapOf(withoutTag to reason), viewModel.errors)
    }

    @Test
    fun `una nota rechazada vuelve al formulario con su tablero y su categoria`() = runBlocking {
        hacknPlan.onCreate = OnCreate.Reject
        writeNote()
        viewModel.send(withCategory())
        message()
        viewModel.selectBoard(selection.data.boards.single { it.name == "Sprint 1" })
        viewModel.selectCategory(selection.data.categories.single { it.name == "Art" })

        viewModel.edit(dao.notes.values.single(), selection.data)

        assertEquals("Salto roto", form.title)
        assertEquals(setOf(10), form.tagIds)
        val restored = projects.selection.first()!!
        assertEquals("Sprint 2", restored.board?.name)
        assertEquals("Programming", restored.category?.name)
        assertTrue(dao.notes.isEmpty())
    }

    @Test
    fun `una nota retirada para corregirla durante el reintento no cuenta como enviada`() = runBlocking {
        hacknPlan.onCreate = OnCreate.Reject
        for (title in listOf("Uno", "Dos")) {
            writeNote(title)
            viewModel.send(withCategory())
            message()
        }
        hacknPlan.onCreate = OnCreate.Create

        viewModel.retry()
        viewModel.edit(dao.notes.values.last(), selection.data)

        assertEquals("Enviadas: 1.", message())
        assertEquals(listOf("Uno"), hacknPlan.tasks.map { it.title })
        assertEquals("Dos", form.title)
    }

    @Test
    fun `al cambiar de proyecto olvida las etiquetas elegidas, pero no el texto`() = runBlocking {
        writeNote()

        projects.select(session.api, PROTOTYPE)

        assertTrue(form.tagIds.isEmpty())
        assertEquals(" Salto roto ", form.title)
    }

    @Test
    fun `sin titulo o sin categoria no envia y marca lo que falta`() {
        viewModel.send(withCategory())
        writeNote()
        viewModel.send(selection)

        assertTrue(viewModel.showMissing)
        assertEquals(" Salto roto ", form.title)
        assertTrue(dao.notes.isEmpty())
    }
}
