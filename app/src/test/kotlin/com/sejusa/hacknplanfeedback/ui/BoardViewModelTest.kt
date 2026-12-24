package com.sejusa.hacknplanfeedback.ui

import com.sejusa.hacknplanfeedback.FakeHacknPlan
import com.sejusa.hacknplanfeedback.FakeStore
import com.sejusa.hacknplanfeedback.FakeTask
import com.sejusa.hacknplanfeedback.MY_GAME
import com.sejusa.hacknplanfeedback.PROTOTYPE
import com.sejusa.hacknplanfeedback.data.ProjectRepository
import com.sejusa.hacknplanfeedback.data.Selection
import com.sejusa.hacknplanfeedback.data.SessionState
import com.sejusa.hacknplanfeedback.data.User
import com.sejusa.hacknplanfeedback.data.createApi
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BoardViewModelTest {
    private val hacknPlan = FakeHacknPlan()
    private val server = MockWebServer().apply { dispatcher = hacknPlan }
    private lateinit var viewModel: BoardViewModel
    private lateinit var sprint1: Selection
    private lateinit var sprint2: Selection
    private lateinit var prototype: Selection

    @Before
    fun start() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
        val session = SessionState.LoggedIn(User(7), createApi("k3y", server.url("/").toString()))
        val projects = ProjectRepository(FakeStore()).apply { select(session.api, MY_GAME) }
        sprint2 = projects.selection.first()!!
        sprint1 = sprint2.copy(board = sprint2.data.boards.single { it.name == "Sprint 1" })
        projects.select(session.api, PROTOTYPE)
        prototype = projects.selection.first()!!
        viewModel = BoardViewModel(session)
    }

    @After
    fun stop() {
        server.close()
        Dispatchers.resetMain()
    }

    private suspend fun loaded() = withTimeout(5_000) { while (viewModel.loading) delay(5) }

    @Test
    fun `carga todas las tareas en Planned del tablero elegido, y ninguna mas`() = runBlocking {
        repeat(120) { hacknPlan.tasks += FakeTask(it + 1, "Tarea ${it + 1}") }
        hacknPlan.tasks += FakeTask(121, "Empezada", stageId = 2)
        hacknPlan.tasks += FakeTask(122, "De otro sprint", boardId = 1)

        viewModel.load(sprint2)
        loaded()
        assertEquals((120 downTo 1).toList(), viewModel.tasks?.map { it.workItemId })

        viewModel.load(sprint1)
        assertNull("no enseña las del tablero anterior mientras carga", viewModel.tasks)
        loaded()
        assertEquals(listOf("De otro sprint"), viewModel.tasks?.map { it.title })
    }

    @Test
    fun `en un proyecto sin Planned no quedan a la vista las tareas del anterior`() = runBlocking {
        hacknPlan.tasks += FakeTask(1, "Tarea")
        viewModel.load(sprint2)
        loaded()

        viewModel.load(prototype)

        assertNull(viewModel.tasks)
        assertFalse(viewModel.loading)
    }

    @Test
    fun `al pasar a un proyecto sin Planned no queda el error del anterior`() = runBlocking {
        server.close()
        viewModel.load(sprint2)
        loaded()

        viewModel.load(prototype)

        assertNull(viewModel.error)
    }

    @Test
    fun `si falla al recargar avisa y conserva lo que habia`() = runBlocking {
        hacknPlan.tasks += FakeTask(1, "Tarea")
        viewModel.load(sprint2)
        loaded()

        server.close()
        viewModel.load(sprint2)
        loaded()

        assertEquals("No hay conexión con HacknPlan.", viewModel.error)
        assertEquals(1, viewModel.tasks?.size)
    }
}
