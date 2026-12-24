package com.sejusa.hacknplanfeedback.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import retrofit2.http.GET

const val HACKNPLAN_URL = "https://api.hacknplan.com/"

/** Endpoints que usa la app. Contrato: https://www.hacknplan.com/docs/developers/api-reference */
interface HacknPlanApi {
    @GET("v0/users/me")
    suspend fun me(): User
}

@Serializable
data class User(val id: Int, val username: String, val name: String = "")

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
        .build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}
