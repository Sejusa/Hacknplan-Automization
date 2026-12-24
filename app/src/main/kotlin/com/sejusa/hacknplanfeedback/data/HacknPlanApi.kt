package com.sejusa.hacknplanfeedback.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

const val HACKNPLAN_URL = "https://api.hacknplan.com/"

/** Endpoints que usa la app. Contrato: https://www.hacknplan.com/docs/developers/api-reference */
interface HacknPlanApi {
    @GET("v0/users/me")
    suspend fun me(): User

    @GET("v0/projects")
    suspend fun projects(): List<Project>

    /** Solo devuelve los tableros abiertos. */
    @GET("v0/projects/{projectId}/boards")
    suspend fun boards(@Path("projectId") projectId: Int): List<Board>

    @GET("v0/projects/{projectId}/tags")
    suspend fun tags(@Path("projectId") projectId: Int): List<Tag>

    @GET("v0/projects/{projectId}/stages")
    suspend fun stages(@Path("projectId") projectId: Int): List<Stage>

    @GET("v0/projects/{projectId}/categories")
    suspend fun categories(@Path("projectId") projectId: Int): List<Category>

    @GET("v0/projects/{projectId}/importancelevels")
    suspend fun importanceLevels(@Path("projectId") projectId: Int): List<ImportanceLevel>

    /** De la más nueva a la más antigua. HacknPlan devuelve como mucho 100 por página. */
    @GET("v0/projects/{projectId}/workitems?sortField=id&sortMode=desc&limit=100")
    suspend fun workItems(
        @Path("projectId") projectId: Int,
        @Query("offset") offset: Int,
        @Query("boardId") boardId: Int?,
        @Query("stageId") stageId: Int?,
    ): WorkItemPage

    @POST("v0/projects/{projectId}/workitems")
    suspend fun createWorkItem(@Path("projectId") projectId: Int, @Body workItem: NewWorkItem): WorkItem

    @PATCH("v0/projects/{projectId}/workitems/{workItemId}")
    suspend fun moveToStage(
        @Path("projectId") projectId: Int,
        @Path("workItemId") workItemId: Int,
        @Body stage: StageChange,
    )
}

/** Todas las tareas, de la más nueva a la más antigua. Solo pide otra página si se sigue leyendo. */
fun HacknPlanApi.allWorkItems(projectId: Int, boardId: Int? = null, stageId: Int? = null): Flow<WorkItem> = flow {
    var offset = 0
    do {
        val page = workItems(projectId, offset, boardId, stageId)
        page.items.forEach { emit(it) }
        offset += page.items.size
    } while (page.items.isNotEmpty() && offset < page.totalCount)
}

internal val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/** Crea una API que envía [key] en cada petición. No sigue redirecciones: la key solo viaja a [baseUrl]. */
fun createApi(key: String, baseUrl: String = HACKNPLAN_URL): HacknPlanApi {
    val client = OkHttpClient.Builder()
        .followRedirects(false)
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("Authorization", "ApiKey $key").build())
        }
        .addInterceptor(::waitForRateLimit)
        .build()
    // Si se corta la conexión, OkHttp repite la petición por su cuenta. Con un POST eso duplicaría la tarea.
    val createClient = client.newBuilder().retryOnConnectionFailure(false).build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .callFactory { request -> (if (request.method == "POST") createClient else client).newCall(request) }
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}

/** HacknPlan admite 5 peticiones por segundo y por IP. Las que responde con 429 no las ha procesado: se repiten. */
private fun waitForRateLimit(chain: Interceptor.Chain): Response {
    repeat(3) {
        val response = chain.proceed(chain.request())
        if (response.code != 429) return response
        response.close()
        Thread.sleep(1_000)
    }
    return chain.proceed(chain.request())
}
