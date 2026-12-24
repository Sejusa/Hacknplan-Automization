package com.sejusa.hacknplanfeedback.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException

private val PROJECT_DATA = stringPreferencesKey("project_data")
private val BOARD_ID = intPreferencesKey("board_id")
private val CATEGORY_ID = intPreferencesKey("category_id")

/** Con qué se está trabajando. [category] es null hasta que el usuario elige una. */
data class Selection(val data: ProjectData, val board: Board?, val category: Category?)

/** Recuerda el último proyecto, tablero y categoría, con una copia de los datos para usarlos sin conexión. */
class ProjectRepository(private val store: DataStore<Preferences>) {
    /** Null si todavía no se ha elegido proyecto. */
    val selection: Flow<Selection?> = store.data.map { prefs ->
        prefs.projectData()?.let { data ->
            Selection(
                data,
                // Si el último tablero ya está cerrado, pasa al tablero por defecto del proyecto.
                board = data.boards.find { it.boardId == prefs[BOARD_ID] }
                    ?: data.boards.find { it.isDefault }
                    ?: data.boards.firstOrNull(),
                category = data.categories.find { it.categoryId == prefs[CATEGORY_ID] },
            )
        }
    }.distinctUntilChanged()

    suspend fun load(api: HacknPlanApi, projectId: Int): ProjectData = ProjectData(
        project = api.projects().find { it.id == projectId }
            ?: throw UserError("Ya no tienes acceso a ese proyecto en HacknPlan."),
        boards = api.boards(projectId),
        tags = api.tags(projectId),
        stages = api.stages(projectId),
        categories = api.categories(projectId),
        importanceLevels = api.importanceLevels(projectId),
    )

    /** Cambia de proyecto. Los ids de tablero y categoría son de cada proyecto, así que los olvida. */
    suspend fun select(api: HacknPlanApi, projectId: Int) {
        val data = load(api, projectId)
        store.edit {
            it.remove(BOARD_ID)
            it.remove(CATEGORY_ID)
            it[PROJECT_DATA] = json.encodeToString(data)
        }
    }

    /** Actualiza la copia del proyecto actual, salvo que mientras tanto se haya cambiado a otro. */
    suspend fun refresh(api: HacknPlanApi) {
        val projectId = selection.first()?.data?.project?.id ?: return
        val data = load(api, projectId)
        store.edit { if (it.projectData()?.project?.id == projectId) it[PROJECT_DATA] = json.encodeToString(data) }
    }

    suspend fun selectBoard(board: Board) {
        store.edit { it[BOARD_ID] = board.boardId }
    }

    suspend fun selectCategory(category: Category) {
        store.edit { it[CATEGORY_ID] = category.categoryId }
    }
}

/** Null también si la copia es de una versión de la app con otro formato: basta con volver a elegir proyecto. */
private fun Preferences.projectData(): ProjectData? = try {
    this[PROJECT_DATA]?.let { json.decodeFromString<ProjectData>(it) }
} catch (_: SerializationException) {
    null
}
