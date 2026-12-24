package com.sejusa.hacknplanfeedback.data

import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

/** Fallo cuyo mensaje ya está escrito para el usuario. */
class UserError(message: String) : Exception(message)

/** Mensaje para el usuario. No usa el texto de otras excepciones, que podría llevar datos de la petición. */
fun Throwable.userMessage(): String = when (this) {
    is UserError -> message.orEmpty()
    is HttpException -> when (code()) {
        401 -> "HacknPlan no acepta la API key. Comprueba que está completa y que no la has revocado."
        403 -> "A tu API key o a tu usuario le falta permiso para hacer esto en HacknPlan."
        else -> "HacknPlan ha respondido con un error (${code()}). Inténtalo más tarde."
    }
    is IOException -> "No hay conexión con HacknPlan."
    else -> "Ha fallado algo inesperado (${javaClass.simpleName})."
}

/** Ejecuta [block] y devuelve el mensaje de error para el usuario, o null si todo va bien. */
suspend fun errorOf(block: suspend () -> Unit): String? = try {
    block()
    null
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    e.userMessage()
}
