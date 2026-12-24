package com.sejusa.hacknplanfeedback

import java.util.concurrent.CopyOnWriteArrayList
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest

const val MY_GAME = 1
const val PROTOTYPE = 2

/** HacknPlan simulado: entra con cualquier key menos "mala". "Prototipo" no tiene ni "Revisar" ni "Planned". */
class FakeHacknPlan : Dispatcher() {
    /** Peticiones recibidas, como "GET /v0/projects". */
    val requests = CopyOnWriteArrayList<String>()

    override fun dispatch(request: RecordedRequest): MockResponse {
        val path = request.url.encodedPath.removePrefix("/v0/")
        requests += "${request.method} $path"
        if (request.headers["Authorization"] == "ApiKey mala") return MockResponse(code = 401)
        return when (path) {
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
            "projects/1/tags" -> ok(
                """[{"tagId":10,"name":"Bug","color":"#E53935"},{"tagId":11,"name":"UI","color":"1E88E5"},
                {"tagId":12,"name":"revisar","color":"#FDD835"},{"tagId":13,"name":"Sin color","color":null}]""",
            )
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
    }

    private fun ok(json: String) = MockResponse(body = json)
}
