package com.sejusa.hacknplanfeedback.data

import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/** Cuánto puede ir adelantado el reloj del móvil respecto al de HacknPlan al buscar una tarea por su fecha. */
private val CLOCK_MARGIN = Duration.ofMinutes(10)

class NoteRepository(private val dao: NoteDao) {
    private val sending = Mutex()

    suspend fun add(note: Note): Long = dao.insert(note)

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
            // Con un 4xx es seguro que no se ha creado, así que este intento no deja ninguna duda.
            if (e.code() in 400..499) dao.update(note)
            throw e
        }
    }

    /** Busca, de la más nueva a la más antigua, la tarea que pudo crear un envío que se quedó sin respuesta. */
    private suspend fun findCreated(note: Note, session: SessionState.LoggedIn): WorkItem? {
        val oldest = Instant.ofEpochMilli(note.attemptedAt ?: return null) - CLOCK_MARGIN
        var offset = 0
        while (true) {
            val page = session.api.workItems(note.projectId, offset)
            for (item in page.items) {
                if (item.createdAt?.isBefore(oldest) == true) return null
                val mine = item.user == null || item.user.id == session.user.id
                if (mine && item.title.trim() == note.title && item.description.sameTextAs(note.description)) return item
            }
            offset += page.items.size
            if (page.items.isEmpty() || offset >= page.totalCount) return null
        }
    }

    private fun String.sameTextAs(other: String) = replace("\r\n", "\n").trim() == other
}
