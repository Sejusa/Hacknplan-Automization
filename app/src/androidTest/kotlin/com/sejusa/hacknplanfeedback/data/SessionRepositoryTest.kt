package com.sejusa.hacknplanfeedback.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val KEY = "clave-secreta-123"

/** Con el Keystore y el DataStore de verdad; solo la API es simulada. */
@RunWith(AndroidJUnit4::class)
class SessionRepositoryTest {
    private val file = File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
        "${UUID.randomUUID()}.preferences_pb",
    )
    private val job = Job()
    private val sessions = repository(job)

    private fun repository(job: Job): SessionRepository {
        val scope = CoroutineScope(Dispatchers.IO + job)
        return SessionRepository(PreferenceDataStoreFactory.create(scope = scope) { file }, KeyCipher(), scope) { key ->
            object : HacknPlanApi by createApi(key) {
                override suspend fun me() =
                    if (key == KEY) User(7, "ana", "Ana") else throw UserError("key rechazada")
            }
        }
    }

    private suspend fun SessionRepository.settled() = state.first { it != SessionState.Loading }
    private suspend fun SessionRepository.loggedIn() = state.first { it is SessionState.LoggedIn } as SessionState.LoggedIn

    @After
    fun cleanUp() = runBlocking {
        job.cancelAndJoin()
        file.delete()
        Unit
    }

    @Test
    fun laSesionSobreviveAlReinicioYLaKeyNoQuedaEnClaro() = runBlocking {
        sessions.login("  $KEY\n")
        assertEquals("Ana", sessions.loggedIn().user.name)
        assertFalse(file.readBytes().toString(Charsets.ISO_8859_1).contains(KEY))

        job.cancelAndJoin()
        val restarted = Job()
        assertEquals("Ana", repository(restarted).loggedIn().user.name)
        restarted.cancelAndJoin()
    }

    @Test
    fun unaKeyMalaNoAbreSesion() = runBlocking {
        assertEquals("key rechazada", errorOf { sessions.login("otra") })
        assertNotNull(errorOf { sessions.login("con espacios en medio") })
        assertNotNull(errorOf { sessions.login("   ") })
        assertEquals(SessionState.LoggedOut, sessions.settled())
    }

    @Test
    fun cerrarSesionLoBorraTodo() = runBlocking {
        sessions.login(KEY)
        sessions.loggedIn()

        sessions.logout()

        sessions.state.first { it == SessionState.LoggedOut }
        assertEquals(0, file.length())
    }

    @Test
    fun loCifradoNoSeRepiteNiSobreviveASuClave() {
        val cipher = KeyCipher()
        val first = cipher.encrypt(KEY)
        val second = cipher.encrypt(KEY)

        assertTrue(first != second)
        assertEquals(KEY, cipher.decrypt(second))
        assertNull("cada cifrado estrena clave", cipher.decrypt(first))
        cipher.deleteKey()
        assertNull(cipher.decrypt(second))
    }
}
