package com.sejusa.hacknplanfeedback.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.sejusa.hacknplanfeedback.data.Board
import com.sejusa.hacknplanfeedback.data.Category
import com.sejusa.hacknplanfeedback.data.Note
import com.sejusa.hacknplanfeedback.data.NoteRepository
import com.sejusa.hacknplanfeedback.data.ProjectData
import com.sejusa.hacknplanfeedback.data.ProjectRepository
import com.sejusa.hacknplanfeedback.data.Selection
import com.sejusa.hacknplanfeedback.data.SessionState
import com.sejusa.hacknplanfeedback.data.Tag
import com.sejusa.hacknplanfeedback.data.errorOf
import kotlinx.coroutines.launch

@OptIn(SavedStateHandleSaveableApi::class)
class NoteViewModel(
    private val session: SessionState.LoggedIn,
    private val projects: ProjectRepository,
    private val notes: NoteRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    // En SavedState para no perder lo escrito si Android cierra la app mientras se está jugando.
    var title by savedState.saveable { mutableStateOf("") }
    var description by savedState.saveable { mutableStateOf("") }
    var tagIds by savedState.saveable { mutableStateOf(emptySet<Int>()) }
        private set

    /** Marca en rojo lo que falta por rellenar. Solo después de intentar enviar. */
    var showMissing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    var sending by mutableIntStateOf(0)
        private set
    private var saving = false

    /** Si falla no pasa nada: se sigue con la copia guardada. */
    fun refreshProject() {
        viewModelScope.launch { errorOf { projects.refresh(session.api) } }
    }

    fun selectBoard(board: Board) {
        viewModelScope.launch { projects.selectBoard(board) }
    }

    fun selectCategory(category: Category) {
        viewModelScope.launch { projects.selectCategory(category) }
    }

    fun toggle(tag: Tag) {
        tagIds = if (tag.tagId in tagIds) tagIds - tag.tagId else tagIds + tag.tagId
    }

    /** Guarda la nota en el móvil, deja el formulario listo para la siguiente y la envía. */
    fun send(selection: Selection) {
        val board = selection.board
        val category = selection.category
        val data = selection.data
        showMissing = true
        if (saving || title.isBlank() || board == null || category == null && data.categories.isNotEmpty()) return
        if (description.isBlank() && data.project.moduleConfig.forceWorkItemDescription) return

        saving = true
        viewModelScope.launch {
            var noteId = 0L
            message = errorOf {
                noteId = notes.add(
                    Note(
                        projectId = data.project.id,
                        boardId = board.boardId,
                        categoryId = category?.categoryId,
                        // Las que se hayan borrado en HacknPlan mientras se escribía ya no valen.
                        tagIds = data.tags.map { it.tagId }.filter { it in tagIds },
                        title = title.trim(),
                        description = description.trim(),
                    ),
                )
                title = ""
                description = ""
                tagIds = emptySet()
                showMissing = false
            }
            saving = false
            if (message == null) deliver(noteId, data)
        }
    }

    private suspend fun deliver(noteId: Long, data: ProjectData) {
        sending++
        val error = errorOf {
            val workItemId = notes.send(noteId, session, data)
            message = "Tarea #$workItemId creada en Planned."
        }
        if (error != null) message = "$error La nota queda en borradores."
        sending--
    }
}
