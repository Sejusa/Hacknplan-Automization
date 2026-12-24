package com.sejusa.hacknplanfeedback.data

import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/** Cuánto puede ir adelantado el reloj del móvil respecto al de HacknPlan al buscar una tarea por su fecha. */
private val CLOCK_MARGIN = Duration.ofMinutes(10)

class NoteRepository(private val dao: NoteDao) {
    private val sending = Mutex()

    /** Tareas que ya son de alguna nota: así, dos notas con el mismo texto no se confunden al buscar. */
    private val knownTasks = mutableSetOf<Int>()

    /** Notas sin enviar, en el orden en que se escribieron. */
    val pending: Flow<List<Note>> = dao.all()

    suspend fun add(note: Note): Long = dao.insert(note)

    /** Si la nota se está enviando, espera a que acabe. */
    suspend fun delete(note: Note) = sending.withLock { dao.delete(note) }

    /**
     * Crea la tarea en HacknPlan, la deja en Planned y borra la nota del móvil. Devuelve el número de la tarea, o null
     * si la nota ya se había enviado.
     *
     * Si falla, la nota se conserva y se puede volver a llamar sin duplicar la tarea: si ya se creó, solo la mueve a
     * Planned; si no se sabe porque se perdió la respuesta, antes la busca.
     */
    suspend fun send(noteId: Long, session: SessionState.LoggedIn, data: ProjectData): Int? = sending.withLock {
        val note = dao.get(noteId) ?: return@withLock null
        val reviewTag = data.reviewTag
        val planned = data.plannedStage
        if (reviewTag == null || planned == null) throw UserError(data.warnings.first())

        var workItemId = note.workItemId
        var stageId: Int? = null
        if (workItemId == null) {
            val item = findCreated(note, session) ?: create(note, session.api, data, reviewTag)
            workItemId = item.workItemId
            stageId = item.stage?.stageId
            dao.update(note.copy(workItemId = workItemId))
        }
        knownTasks += workItemId
        if (stageId != planned.stageId) {
            session.api.moveToStage(note.projectId, workItemId, StageChange(planned.stageId))
        }
        dao.delete(note)
        workItemId
    }

    private suspend fun create(note: Note, api: HacknPlanApi, data: ProjectData, reviewTag: Tag): WorkItem {
        val importance = data.importanceLevels.find { it.isDefault } ?: data.importanceLevels.firstOrNull()
            ?: throw UserError("«${data.project.name}» no tiene niveles de importancia y HacknPlan los exige.")
        val workItem = NewWorkItem(
            title = note.title,
            description = note.description,
            isStory = false,
            categoryId = note.categoryId,
            estimatedCost = 0,
            importanceLevelId = importance.importanceLevelId,
            boardId = note.boardId,
            tagIds = (note.tagIds + reviewTag.tagId).distinct(),
        )
        // Se apunta antes de enviar: si la app muere a medias, el siguiente intento sabrá que tiene que buscarla.
        dao.update(note.copy(attemptedAt = note.attemptedAt ?: System.currentTimeMillis()))
        try {
            return api.createWorkItem(note.projectId, workItem)
        } catch (e: HttpException) {
            // Con un 4xx es seguro que no se ha creado. Tampoco en envíos anteriores: se acaba de buscar.
            if (e.code() in 400..499) dao.update(note.copy(attemptedAt = null))
            throw e
        }
    }

    /** Busca, de la más nueva a la más antigua, la tarea que pudo crear un envío que se quedó sin respuesta. */
    private suspend fun findCreated(note: Note, session: SessionState.LoggedIn): WorkItem? {
        val oldest = Instant.ofEpochMilli(note.attemptedAt ?: return null) - CLOCK_MARGIN
        return session.api.allWorkItems(note.projectId)
            .takeWhile { it.createdAt?.isBefore(oldest) != true }
            .firstOrNull {
                val mine = it.user == null || it.user.id == session.user.id
                mine && it.workItemId !in knownTasks &&
                    it.title.trim() == note.title && it.description.sameTextAs(note.description)
            }
    }

    private fun String.sameTextAs(other: String) = replace("\r\n", "\n").trim() == other
}
