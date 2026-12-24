package com.sejusa.hacknplanfeedback.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sejusa.hacknplanfeedback.FakeStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class StyleRepositoryTest {
    private val store = FakeStore()
    private val styles = StyleRepository(store)

    @Test
    fun `empieza con el de Roninraver y recuerda el elegido`() = runBlocking {
        assertEquals(Style.Roninraver, styles.style.first())
        styles.select(Style.System)
        assertEquals(Style.System, StyleRepository(store).style.first())
    }

    @Test
    fun `si el guardado ya no existe vuelve al de Roninraver`() = runBlocking {
        store.edit { it[stringPreferencesKey("style")] = "Retirado" }
        assertEquals(Style.Roninraver, styles.style.first())
    }
}
