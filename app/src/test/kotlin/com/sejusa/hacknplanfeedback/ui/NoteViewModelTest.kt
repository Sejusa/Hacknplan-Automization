package com.sejusa.hacknplanfeedback.ui

import androidx.lifecycle.SavedStateHandle
import com.sejusa.hacknplanfeedback.FakeHacknPlan
import com.sejusa.hacknplanfeedback.FakeNoteDao
import com.sejusa.hacknplanfeedback.FakeStore
import com.sejusa.hacknplanfeedback.MY_GAME
import com.sejusa.hacknplanfeedback.OnCreate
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
    private lateinit var viewModel: NoteViewModel
    private lateinit var selection: Selection

    @Before
    fun start() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
        val session = SessionState.LoggedIn(User(7), createApi("k3y", server.url("/").toString()))
        val projects = ProjectRepository(FakeStore())
        projects.select(session.api, MY_GAME)
        selection = projects.selection.first()!!
        viewModel = NoteViewModel(session, projects, NoteRepository(dao), SavedStateHandle())
    }

    @After
    fun stop() {
        server.close()
        Dispatchers.resetMain()
    }

    private suspend fun message(): String = withTimeout(5_000) {
        while (viewModel.message == null || viewModel.sending > 0) delay(5)
        viewModel.message!!
    }

    private fun writeNote() {
        viewModel.title = " Salto roto "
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
        assertEquals("", viewModel.title)
        assertTrue(viewModel.tagIds.isEmpty())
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
    fun `sin titulo o sin categoria no envia y marca lo que falta`() {
        viewModel.send(withCategory())
        writeNote()
        viewModel.send(selection)

        assertTrue(viewModel.showMissing)
        assertEquals(" Salto roto ", viewModel.title)
        assertTrue(dao.notes.isEmpty())
    }
}
