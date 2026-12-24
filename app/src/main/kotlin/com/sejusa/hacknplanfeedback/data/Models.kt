package com.sejusa.hacknplanfeedback.data

import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable

private const val REVIEW_TAG = "Revisar"
private const val PLANNED_STAGE = "Planned"

@Serializable
data class User(val id: Int, val username: String = "", val name: String = "") {
    val displayName get() = name.ifBlank { username }
}

@Serializable
data class Project(
    val id: Int,
    val name: String,
    val closingDate: String? = null,
    val moduleConfig: ModuleConfig = ModuleConfig(),
)

/** Campos que el administrador del proyecto puede hacer obligatorios al crear una tarea. */
@Serializable
data class ModuleConfig(
    val forceWorkItemDescription: Boolean = false,
    val forceWorkItemDesignElement: Boolean = false,
    val forceWorkItemDueDate: Boolean = false,
    val forceWorkItemEstimatedCost: Boolean = false,
    val forceWorkItemUser: Boolean = false,
)

@Serializable
data class Board(val boardId: Int, val name: String, val isDefault: Boolean = false)

@Serializable
data class Tag(val tagId: Int, val name: String, val color: String? = null)

@Serializable
data class Stage(val stageId: Int, val name: String)

@Serializable
data class Category(val categoryId: Int, val name: String)

@Serializable
data class ImportanceLevel(val importanceLevelId: Int, val isDefault: Boolean = false)

/** El contrato no admite la columna al crear la tarea: hay que cambiarla después, con [StageChange]. */
@Serializable
data class NewWorkItem(
    val title: String,
    val description: String,
    val isStory: Boolean,
    val categoryId: Int?,
    val estimatedCost: Int,
    val importanceLevelId: Int,
    val boardId: Int,
    val tagIds: List<Int>,
)

@Serializable
data class StageChange(val stageId: Int)

@Serializable
data class WorkItem(
    val workItemId: Int,
    val title: String = "",
    val description: String = "",
    val category: Category? = null,
    val stage: Stage? = null,
    val tags: List<Tag> = emptyList(),
    val user: User? = null,
    val creationDate: String? = null,
) {
    /** HacknPlan da las fechas en UTC. Null si no la da o no se entiende. */
    val createdAt: Instant?
        get() = try {
            creationDate?.let { DateTimeFormatter.ISO_DATE_TIME.withZone(ZoneOffset.UTC).parse(it, Instant::from) }
        } catch (_: DateTimeException) {
            null
        }
}

@Serializable
data class WorkItemPage(val totalCount: Int, val items: List<WorkItem>)

/** Lo que hace falta para escribir notas en un proyecto. Se guarda entero para poder usarlo sin conexión. */
@Serializable
data class ProjectData(
    val project: Project,
    val boards: List<Board>,
    val tags: List<Tag>,
    val stages: List<Stage>,
    val categories: List<Category>,
    val importanceLevels: List<ImportanceLevel>,
) {
    val reviewTag get() = tags.find { it.name.equals(REVIEW_TAG, ignoreCase = true) }
    val plannedStage get() = stages.find { it.name.equals(PLANNED_STAGE, ignoreCase = true) }

    /** Lo que impide, o puede impedir, crear tareas en este proyecto. */
    val warnings: List<String>
        get() = buildList {
            if (reviewTag == null) add("En «${project.name}» no existe la etiqueta «$REVIEW_TAG». Créala en HacknPlan.")
            if (plannedStage == null) add("En «${project.name}» no existe la columna «$PLANNED_STAGE». Créala en HacknPlan.")
            if (boards.isEmpty()) add("«${project.name}» no tiene ningún tablero abierto.")
            val unsupported = with(project.moduleConfig) {
                listOfNotNull(
                    "elemento de diseño".takeIf { forceWorkItemDesignElement },
                    "fecha límite".takeIf { forceWorkItemDueDate },
                    "estimación".takeIf { forceWorkItemEstimatedCost },
                    "persona asignada".takeIf { forceWorkItemUser },
                )
            }
            if (unsupported.isNotEmpty()) {
                add(
                    "«${project.name}» obliga a rellenar ${unsupported.joinToString()} al crear tareas y la app no lo " +
                        "envía: HacknPlan puede rechazar las notas.",
                )
            }
        }
}
