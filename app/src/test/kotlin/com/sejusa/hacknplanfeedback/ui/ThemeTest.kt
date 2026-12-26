package com.sejusa.hacknplanfeedback.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    /** Mínimos de WCAG AA: 4,5 para texto y 3 para bordes. */
    @Test
    fun `los colores de Roninraver se leen`() = with(RoninraverColors) {
        val backgrounds = listOf(surface, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest)
        val texts = backgrounds.flatMap { listOf(onSurface to it, onSurfaceVariant to it, primary to it, error to it) } +
            listOf(
                onPrimary to primary,
                onSecondary to secondary,
                onSecondaryContainer to secondaryContainer,
                onError to error,
                onErrorContainer to errorContainer,
                inverseOnSurface to inverseSurface,
            )
        texts.forEach { (text, background) ->
            assertTrue("texto $text sobre $background", contrast(text, background) >= 4.5f)
        }
        assertTrue("borde de los campos", contrast(outline, surface) >= 3f)
    }
}
