package com.sejusa.hacknplanfeedback.ui

import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
    val pending: StateFlow<List<Note>> = notes.pending.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Notas que se están enviando ahora mismo. */
    var sending by mutableStateOf(emptySet<Long>())
        private set

    /** Por qué falló el último envío de cada nota. */
    var errors by mutableStateOf(emptyMap<Long, String>())
        private set
    private var saving = false

    val formIsEmpty get() = title.isBlank() && description.isBlank()

    init {
        // El mismo id puede ser otra etiqueta en otro proyecto.
        viewModelScope.launch {
            projects.selection.map { it?.data?.project?.id }.distinctUntilChanged().drop(1).collect { tagIds = emptySet() }
        }
    }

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
        if (saving || title.isBlank() || board == null) return
        if (category == null && data.categories.isNotEmpty()) return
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
            if (message != null) return@launch
            var workItemId: Int? = null
            val error = deliver(noteId) { workItemId = notes.send(noteId, session, data) }
            message = if (error == null) "Tarea #$workItemId creada en Planned." else "$error La nota queda en borradores."
        }
    }

    /** Reintenta los borradores con los datos del proyecto recién descargados, por si han cambiado. */
    fun retry() {
        val drafts = pending.value.filter { it.id !in sending }
        viewModelScope.launch {
            var sent = 0
            var lastError: String? = null
            for ((projectId, group) in drafts.groupBy { it.projectId }) {
                var data: ProjectData? = null
                for (note in group) {
                    val error = deliver(note.id) {
                        val current = data ?: projects.load(session.api, projectId).also { data = it }
                        notes.send(note.id, session, current)
                    }
                    if (error == null) sent++ else lastError = error
                    // Si no se ha podido ni leer el proyecto, con las demás pasaría igual.
                    if (data == null) break
                }
            }
            message = if (lastError == null) "Enviadas: $sent." else "Enviadas: $sent de ${drafts.size}. $lastError"
        }
    }

    fun delete(note: Note) {
        viewModelScope.launch { notes.delete(note) }
    }

    /** Devuelve al formulario una nota que HacknPlan ha rechazado. */
    fun edit(note: Note) {
        title = note.title
        description = note.description
        viewModelScope.launch {
            tagIds = if (projects.selection.first()?.data?.project?.id == note.projectId) note.tagIds.toSet() else emptySet()
            notes.delete(note)
        }
    }

    /** Marca la nota como «enviándose» mientras dura [send]. Devuelve el error, o null si todo va bien. */
    private suspend fun deliver(noteId: Long, send: suspend () -> Unit): String? {
        sending += noteId
        val error = errorOf(send)
        errors = if (error == null) errors - noteId else errors + (noteId to error)
        sending -= noteId
        return error
    }
}
