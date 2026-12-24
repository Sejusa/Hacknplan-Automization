package com.sejusa.hacknplanfeedback.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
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

/** Con el Keystore, el DataStore y la base de datos de verdad; solo la API es simulada. */
@RunWith(AndroidJUnit4::class)
class SessionRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
    private val database = Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java).build()
    private val notes = database.notes()
    private val job = Job()
    private val sessions = repository(job)

    private fun repository(job: Job): SessionRepository {
        val scope = CoroutineScope(Dispatchers.IO + job)
        val store = PreferenceDataStoreFactory.create(scope = scope) { file }
        return SessionRepository(store, KeyCipher(), notes, scope) { key ->
            object : HacknPlanApi by createApi(key) {
                override suspend fun me() = when (key) {
                    KEY, "$KEY-nueva" -> User(7, "ana", "Ana")
                    "de-otro" -> User(8, "leo", "Leo")
                    else -> throw UserError("key rechazada")
                }
            }
        }
    }

    private val note = Note(projectId = 1, boardId = 2, categoryId = null, tagIds = listOf(3, 4), title = "a", description = "")

    private suspend fun SessionRepository.settled() = state.first { it != SessionState.Loading }
    private suspend fun SessionRepository.loggedIn() = state.first { it is SessionState.LoggedIn } as SessionState.LoggedIn

    @After
    fun cleanUp() = runBlocking {
        job.cancelAndJoin()
        database.close()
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
        val noteId = notes.insert(note)
        assertEquals(note.copy(id = noteId), notes.get(noteId))

        sessions.logout()

        assertNull(notes.get(noteId))

        sessions.state.first { it == SessionState.LoggedOut }
        assertEquals(0, file.length())
    }

    @Test
    fun cambiarDeKeyConservaLosBorradoresPeroCambiarDeUsuarioNo() = runBlocking {
        sessions.login(KEY)
        val noteId = notes.insert(note)

        sessions.login("$KEY-nueva")
        assertNotNull(notes.get(noteId))

        sessions.login("de-otro")
        assertNull(notes.get(noteId))
        sessions.state.first { it is SessionState.LoggedIn && it.user.name == "Leo" }
        Unit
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
