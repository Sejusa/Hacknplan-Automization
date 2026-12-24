package com.sejusa.hacknplanfeedback

import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect

const val MY_GAME = 1
const val PROTOTYPE = 2

class FakeTask(
    val id: Int,
    val title: String,
    val description: String = "",
    val userId: Int = 7,
    val createdAt: Instant = Instant.now(),
    var stageId: Int = 1,
    val boardId: Int = 2,
    /** Cuerpo de la petición que la creó. */
    val request: JsonObject? = null,
)

enum class OnCreate { Create, CreateButLoseResponse, NeverArrives, Reject }

/** HacknPlan simulado: entra con cualquier key menos "mala". "Prototipo" no tiene ni "Revisar" ni "Planned". */
class FakeHacknPlan : Dispatcher() {
    /** Peticiones recibidas, como "GET projects". */
    val requests = CopyOnWriteArrayList<String>()
    val tasks = CopyOnWriteArrayList<FakeTask>()
    @Volatile var onCreate = OnCreate.Create
    @Volatile var rejectMoves = false
    @Volatile var firstStageId = 1

    override fun dispatch(request: RecordedRequest): MockResponse {
        val path = request.url.encodedPath.removePrefix("/v0/")
        requests += "${request.method} $path"
        if (request.headers["Authorization"] == "ApiKey mala") return MockResponse(code = 401)
        return when (request.method) {
            "POST" -> if (path == "projects/1/workitems") create(request) else MockResponse(code = 404)
            "PATCH" -> move(path.removePrefix("projects/1/workitems/").toInt(), request)
            else -> if (path == "projects/1/workitems") list(request) else read(path)
        }
    }

    private fun create(request: RecordedRequest): MockResponse {
        val lost = MockResponse.Builder().onResponseStart(SocketEffect.CloseSocket()).build()
        if (onCreate == OnCreate.Reject) return MockResponse(code = 400)
        if (onCreate == OnCreate.NeverArrives) return lost
        val body = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
        val task = FakeTask(
            id = (tasks.maxOfOrNull { it.id } ?: 0) + 1,
            title = body.getValue("title").jsonPrimitive.content,
            description = body.getValue("description").jsonPrimitive.content,
            stageId = firstStageId,
            boardId = body.getValue("boardId").jsonPrimitive.int,
            request = body,
        )
        tasks += task
        return if (onCreate == OnCreate.CreateButLoseResponse) lost else ok(json(task).toString())
    }

    private fun move(id: Int, request: RecordedRequest): MockResponse {
        if (rejectMoves) return MockResponse(code = 500)
        val body = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
        tasks.single { it.id == id }.stageId = body.getValue("stageId").jsonPrimitive.int
        return MockResponse()
    }

    private fun list(request: RecordedRequest): MockResponse {
        val offset = request.url.queryParameter("offset")!!.toInt()
        val limit = request.url.queryParameter("limit")!!.toInt()
        val boardId = request.url.queryParameter("boardId")?.toInt()
        val stageId = request.url.queryParameter("stageId")?.toInt()
        val found = tasks.filter { (boardId ?: it.boardId) == it.boardId && (stageId ?: it.stageId) == it.stageId }
        val page = found.sortedByDescending { it.id }.drop(offset).take(limit)
        val body = buildJsonObject {
            put("totalCount", found.size)
            putJsonArray("items") { page.forEach { add(json(it)) } }
        }
        return ok(body.toString())
    }

    private fun json(task: FakeTask) = buildJsonObject {
        put("projectId", 1)
        put("workItemId", task.id)
        put("title", task.title)
        put("description", task.description.ifEmpty { null })
        put("creationDate", task.createdAt.toString())
        putJsonObject("user") { put("id", task.userId) }
        put("category", JsonNull)
        put("tags", Json.parseToJsonElement(TAGS).jsonArray.filter { tag -> tag.id in task.tagIds }.let(::JsonArray))
        putJsonObject("stage") {
            put("stageId", task.stageId)
            put("name", if (task.stageId == 1) "Planned" else "In progress")
        }
    }

    private fun read(path: String) = when (path) {
        "users/me" -> ok("""{"id":7,"username":"ana","name":"Ana","email":"ana@example.invalid"}""")
        "projects" -> ok(
            """[
            {"id":$PROTOTYPE,"name":"Prototipo","closingDate":null,
             "moduleConfig":{"forceWorkItemDueDate":true,"forceWorkItemUser":true,"workItems":true}},
            {"id":$MY_GAME,"name":"Mi Juego","defaultBoardId":2,"moduleConfig":{"workItems":true}},
            {"id":3,"name":"Juego antiguo","closingDate":"2025-01-01T00:00:00Z"}]""",
        )
        "projects/1/boards" -> ok(
            """[{"projectId":1,"boardId":1,"name":"Sprint 1","isDefault":null},
            {"projectId":1,"boardId":2,"name":"Sprint 2","isDefault":true}]""",
        )
        "projects/1/tags" -> ok(TAGS)
        "projects/1/stages" -> ok(
            """[{"stageId":1,"name":"Planned","status":"created"},{"stageId":2,"name":"In progress"}]""",
        )
        "projects/1/categories" -> ok("""[{"categoryId":1,"name":"Programming"},{"categoryId":2,"name":"Art"}]""")
        "projects/1/importancelevels" -> ok(
            """[{"importanceLevelId":1,"isDefault":false},{"importanceLevelId":3,"isDefault":true}]""",
        )
        "projects/2/boards" -> ok("""[{"projectId":2,"boardId":1,"name":"Pruebas"}]""")
        "projects/2/tags" -> ok("""[{"tagId":1,"name":"Idea"}]""")
        "projects/2/stages" -> ok("""[{"stageId":1,"name":"Por hacer"}]""")
        "projects/2/categories", "projects/2/importancelevels" -> ok("[]")
        else -> MockResponse(code = 404)
    }

    private fun ok(json: String) = MockResponse(body = json)
}

private const val TAGS = """[{"tagId":10,"name":"Bug","color":"#E53935"},{"tagId":11,"name":"UI","color":"1E88E5"},
    {"tagId":12,"name":"revisar","color":"#FDD835"},{"tagId":13,"name":"Sin color","color":null}]"""

private val JsonElement.id get() = jsonObject.getValue("tagId").jsonPrimitive.int

/** Etiquetas con las que se creó la tarea. */
val FakeTask.tagIds get() = request?.getValue("tagIds")?.jsonArray?.map { it.jsonPrimitive.int }.orEmpty()
